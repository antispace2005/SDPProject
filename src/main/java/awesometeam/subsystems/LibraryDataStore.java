package awesometeam.subsystems;

import awesometeam.domain.ItemType;
import awesometeam.domain.LibraryItem;
import awesometeam.domain.Member;
import awesometeam.loanstrategy.BorrowingStrategy;
import awesometeam.loanstrategy.PremiumStrategy;
import awesometeam.loanstrategy.RegularStrategy;
import awesometeam.loanstrategy.TeachingAssistantStrategy;
import awesometeam.observer.ActivityLog;
import awesometeam.observer.LibraryEvent;
import awesometeam.observer.LibraryEventPublisher;
import awesometeam.observer.LibraryEventType;
import awesometeam.observer.MemberNotification;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Stores catalog and member snapshots and an ordered circulation history in UTF-8 CSV files.
 * Use one active writer per directory and save new catalog entries and members before circulating them.
 */
public final class LibraryDataStore {
    private static final List<String> ITEMS_HEADER = List.of("item_id", "title", "type");
    private static final List<String> MEMBERS_HEADER = List.of("member_id", "name", "email", "strategy");
    private static final List<String> EVENTS_HEADER = List.of(
            "type", "timestamp", "member_id", "item_id", "record_id", "borrow_date", "due_date");

    private final Path directory;

    /**
     * Selects the directory containing the three CSV files.
     *
     * @param directory the data directory
     */
    public LibraryDataStore(Path directory) {
        this.directory = Objects.requireNonNull(directory, "directory");
    }

    /**
     * Loads catalog and member snapshots, then replays events in file order.
     *
     * @return the restored library and its write-through circulation service
     * @throws IOException if a file cannot be read or replayed
     */
    public synchronized LoadedLibrary load() throws IOException {
        LibraryCatalog catalog = new LibraryCatalog();
        CsvFile.read(directory.resolve("items.csv"), ITEMS_HEADER, row ->
                catalog.addItem(new LibraryItem(required(row.get(0), "Item ID"), row.get(1),
                        ItemType.valueOf(row.get(2)))));

        MemberRegistry registry = new MemberRegistry();
        CsvFile.read(directory.resolve("members.csv"), MEMBERS_HEADER, row -> {
            Member member = new Member(required(row.get(0), "Member ID"), row.get(1), row.get(2));
            String strategy = row.get(3);
            if (!strategy.isEmpty()) {
                member.setStrategy(readStrategy(strategy));
            }
            registry.addMember(member);
        });

        LibraryEventPublisher publisher = new LibraryEventPublisher();
        MemberNotification notifications = new MemberNotification();
        ActivityLog activityLog = new ActivityLog();
        publisher.subscribe(notifications);
        publisher.subscribe(activityLog);
        CirculationService circulation = new CirculationService(publisher, this::appendEvents);
        CsvFile.read(directory.resolve("events.csv"), EVENTS_HEADER, row ->
                circulation.replay(readEvent(row), catalog, registry));
        return new LoadedLibrary(catalog, registry, circulation, notifications, activityLog);
    }

    /**
     * Saves item IDs, titles and types. Circulation history determines their status on reload.
     *
     * @param catalog the catalog to save
     * @throws IOException if the snapshot cannot be written
     */
    public synchronized void saveCatalog(LibraryCatalog catalog) throws IOException {
        List<List<String>> rows = catalog.getAllItems().stream()
                .map(item -> List.of(required(item.getItemId(), "Item ID"), item.getTitle(), item.getType().name()))
                .toList();
        write(directory.resolve("items.csv"), ITEMS_HEADER, rows, false);
    }

    /**
     * Saves the members and their assigned borrowing strategies.
     *
     * @param registry the member registry to save
     * @throws IOException if the snapshot cannot be written
     * @throws IllegalArgumentException if a strategy has no supported CSV name
     */
    public synchronized void saveMembers(MemberRegistry registry) throws IOException {
        List<List<String>> rows = registry.getAllMembers().stream()
                .map(member -> List.of(required(member.getMemberId(), "Member ID"), member.getName(),
                        member.getEmail(), strategyName(member.getStrategy())))
                .toList();
        write(directory.resolve("members.csv"), MEMBERS_HEADER, rows, false);
    }

    /**
     * Appends a complete operation batch to the circulation history.
     *
     * @param events the records in publication order
     * @throws UncheckedIOException if the journal batch cannot be saved
     */
    private synchronized void appendEvents(List<CirculationRecord> events) {
        List<List<String>> rows = events.stream().map(LibraryDataStore::eventRow).toList();
        try {
            write(directory.resolve("events.csv"), EVENTS_HEADER, rows, true);
        } catch (IOException failure) {
            throw new UncheckedIOException("Could not save circulation events.", failure);
        }
    }

    /**
     * Writes and flushes a replacement beside the destination before moving it into place atomically.
     * In append mode the replacement contains the existing history followed by the new rows.
     *
     * @param file the destination CSV file
     * @param header the header to write when starting a new file
     * @param rows the rows to write
     * @param append whether to keep the existing rows
     * @throws IOException if the replacement cannot be written or moved into place
     */
    private void write(Path file, List<String> header, List<List<String>> rows, boolean append) throws IOException {
        Files.createDirectories(directory);
        Path temporary = Files.createTempFile(directory, file.getFileName().toString(), ".tmp");
        try {
            boolean existing = append && Files.exists(file);
            if (existing) {
                Files.copy(file, temporary, StandardCopyOption.REPLACE_EXISTING);
            }
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.WRITE, StandardOpenOption.APPEND);
                 BufferedWriter writer = new BufferedWriter(Channels.newWriter(channel, StandardCharsets.UTF_8))) {
                if (!existing) {
                    CsvFile.writeRow(writer, header);
                } else if (channel.size() > 0) {
                    // CSV permits a final record without a newline.
                    ensureTrailingNewline(temporary, channel.size(), writer);
                }
                for (List<String> row : rows) {
                    CsvFile.writeRow(writer, row);
                }
                writer.flush();
                channel.force(true);
            }
            Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    /** Inserts a record separator when an existing CSV ends without one. */
    private static void ensureTrailingNewline(Path file, long size, BufferedWriter writer) throws IOException {
        try (var tail = FileChannel.open(file, StandardOpenOption.READ)) {
            var lastByte = java.nio.ByteBuffer.allocate(1);
            if (tail.read(lastByte, size - 1) == 1 && lastByte.get(0) != '\n' && lastByte.get(0) != '\r') {
                writer.write('\n');
            }
        }
    }

    /** Decodes an event row with its original timestamp and any loan or reservation data. */
    private static CirculationRecord readEvent(List<String> row) {
        LibraryEventType type = LibraryEventType.valueOf(row.get(0));
        LocalDateTime timestamp = LocalDateTime.parse(row.get(1));
        String recordId = row.get(4).isEmpty() ? null : row.get(4);
        LibraryEvent event;
        if (type == LibraryEventType.RETURN_FAILED_LOAN_NOT_FOUND
                || type == LibraryEventType.RESERVATION_CANCEL_FAILED_NOT_FOUND) {
            if (!row.get(2).isEmpty() || !row.get(3).isEmpty()) {
                throw new IllegalArgumentException("An unknown record cannot identify a member or item.");
            }
            event = LibraryEvent.forUnknownRecord(type, timestamp, recordId);
        } else {
            event = new LibraryEvent(type, timestamp, required(row.get(2), "Member ID"),
                    required(row.get(3), "Item ID"));
        }
        LocalDate borrowDate = row.get(5).isEmpty() ? null : LocalDate.parse(row.get(5));
        LocalDate dueDate = row.get(6).isEmpty() ? null : LocalDate.parse(row.get(6));
        return new CirculationRecord(event, recordId, borrowDate, dueDate);
    }

    /** Encodes the structured event and leaves unused record and date fields blank. */
    private static List<String> eventRow(CirculationRecord record) {
        LibraryEvent event = record.event();
        return List.of(event.getType().name(), event.getTimestamp().toString(),
                optional(event.getMemberId()), optional(event.getItemId()), optional(record.recordId()),
                optional(record.borrowDate()), optional(record.dueDate()));
    }

    /** Encodes a nullable CSV field as an empty string when absent. */
    private static String optional(Object value) {
        return value == null ? "" : value.toString();
    }

    /** Rejects a blank required field and preserves its original value otherwise. */
    private static String required(String value, String field) {
        if (value.isBlank()) {
            throw new IllegalArgumentException(field + " is required.");
        }
        return value;
    }

    /** Restores a built-in borrowing strategy from its stored CSV name. */
    private static BorrowingStrategy readStrategy(String name) {
        return switch (name) {
            case "REGULAR" -> new RegularStrategy();
            case "PREMIUM" -> new PremiumStrategy();
            case "TEACHING_ASSISTANT" -> new TeachingAssistantStrategy();
            default -> throw new IllegalArgumentException("Unknown borrowing strategy: " + name);
        };
    }

    /** Returns the stored name of a supported strategy, or an empty field for an unassigned strategy. */
    private static String strategyName(BorrowingStrategy strategy) {
        if (strategy == null) {
            return "";
        }
        Class<?> type = strategy.getClass();
        if (type == RegularStrategy.class) {
            return "REGULAR";
        }
        if (type == PremiumStrategy.class) {
            return "PREMIUM";
        }
        if (type == TeachingAssistantStrategy.class) {
            return "TEACHING_ASSISTANT";
        }
        throw new IllegalArgumentException("Unsupported borrowing strategy: " + type.getName());
    }

    /**
     * Holds the restored components, including a circulation service that saves new events automatically.
     *
     * @param catalog the loaded catalog
     * @param registry the loaded member registry
     * @param circulation the write-through circulation service
     * @param notifications the rebuilt member notifications
     * @param activityLog the rebuilt activity log
     */
    public record LoadedLibrary(LibraryCatalog catalog, MemberRegistry registry, CirculationService circulation,
                                MemberNotification notifications, ActivityLog activityLog) {
    }
}
