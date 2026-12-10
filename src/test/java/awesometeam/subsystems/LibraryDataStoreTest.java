package awesometeam.subsystems;

import awesometeam.domain.ItemStatus;
import awesometeam.domain.ItemType;
import awesometeam.domain.LibraryItem;
import awesometeam.domain.Loan;
import awesometeam.domain.Member;
import awesometeam.domain.Reservation;
import awesometeam.loanstrategy.PremiumStrategy;
import awesometeam.loanstrategy.RegularStrategy;
import awesometeam.loanstrategy.TeachingAssistantStrategy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LibraryDataStoreTest {
    @TempDir
    Path directory;

    @Test
    void restartRestoresLoansHoldsQueueAndObserverHistoryWithoutAppendingEvents() throws IOException {
        LibraryDataStore.LoadedLibrary live = seedLibrary();
        CirculationService circulation = live.circulation();
        LibraryItem book = live.catalog().findItem("b1");
        LibraryItem magazine = live.catalog().findItem("mag1");
        Member borrower = live.registry().findMember("m1");
        Member first = live.registry().findMember("m2");
        Member second = live.registry().findMember("m3");
        Loan returned = circulation.borrowItem(borrower, book);
        Loan active = circulation.borrowItem(borrower, magazine);
        circulation.reserveItem(borrower, book);
        Reservation hold = circulation.reserveItem(first, book);
        Reservation queued = circulation.reserveItem(second, book);
        circulation.cancelReservation(circulation.getActiveReservations().getFirst().getReservationId());
        circulation.returnItem(returned.getLoanId());
        assertThrows(IllegalStateException.class, () -> circulation.borrowItem(second, book));
        assertThrows(IllegalStateException.class, () -> circulation.returnItem("missing-loan"));

        // A strategy change must not recalculate dates on existing loans.
        borrower.setStrategy(new TeachingAssistantStrategy());
        new LibraryDataStore(directory).saveMembers(live.registry());
        Path journal = directory.resolve("events.csv");
        String before = Files.readString(journal);
        LibraryDataStore.LoadedLibrary restored = new LibraryDataStore(directory).load();

        Loan reloadedLoan = restored.circulation().getActiveLoans().getFirst();
        assertEquals(active.getLoanId(), reloadedLoan.getLoanId());
        assertEquals(active.getBorrowDate(), reloadedLoan.getBorrowDate());
        assertEquals(active.getDueDate(), reloadedLoan.getDueDate());
        assertInstanceOf(TeachingAssistantStrategy.class, reloadedLoan.getMember().getStrategy());
        assertEquals(ItemStatus.BORROWED, restored.catalog().findItem("mag1").getStatus());
        LibraryItem restoredBook = restored.catalog().findItem("b1");
        assertEquals(ItemStatus.RESERVED, restoredBook.getStatus());
        assertEquals(List.of(hold.getReservationId(), queued.getReservationId()),
                reservationIds(restored.circulation()));
        assertEquals(live.activityLog().getLogs(), restored.activityLog().getLogs());
        for (String memberId : List.of("m1", "m2", "m3")) {
            assertEquals(live.notifications().getMessages(memberId), restored.notifications().getMessages(memberId));
        }
        assertEquals(before, Files.readString(journal));

        restored.circulation().cancelReservation(hold.getReservationId());
        LibraryDataStore.LoadedLibrary restartedAgain = new LibraryDataStore(directory).load();
        assertEquals(List.of(queued.getReservationId()), reservationIds(restartedAgain.circulation()));
        assertEquals(ItemStatus.RESERVED, restartedAgain.catalog().findItem("b1").getStatus());
        assertTrue(restartedAgain.notifications().getMessages("m3").getLast().contains("can pick up"));
        restartedAgain.circulation().borrowItem(restartedAgain.registry().findMember("m3"),
                restartedAgain.catalog().findItem("b1"));
        LibraryDataStore.LoadedLibrary afterPickup = new LibraryDataStore(directory).load();
        assertTrue(afterPickup.circulation().getActiveReservations().isEmpty());
        assertEquals(2, afterPickup.circulation().getActiveLoans().size());
    }

    @Test
    void replayKeepsLoansThatExceedTheMembersCurrentLimit() throws IOException {
        LibraryDataStore store = new LibraryDataStore(directory);
        LibraryDataStore.LoadedLibrary library = seedLibrary();
        Member premiumMember = library.registry().findMember("m2");
        for (int index = 1; index <= 4; index++) {
            library.catalog().addItem(new LibraryItem("extra-" + index, "Extra book", ItemType.BOOK));
        }
        store.saveCatalog(library.catalog());
        for (int index = 1; index <= 4; index++) {
            library.circulation().borrowItem(premiumMember, library.catalog().findItem("extra-" + index));
        }
        premiumMember.setStrategy(new RegularStrategy());
        store.saveMembers(library.registry());

        LibraryDataStore.LoadedLibrary restored = store.load();

        assertEquals(4, restored.circulation().getActiveLoans().size());
        assertThrows(IllegalStateException.class, () -> restored.circulation().borrowItem(
                restored.registry().findMember("m2"), restored.catalog().findItem("b1")));
        assertEquals(ItemStatus.AVAILABLE, restored.catalog().findItem("b1").getStatus());
    }

    @Test
    void persistsQuotedFieldsAndStrategyNames() throws IOException {
        LibraryDataStore store = new LibraryDataStore(directory);
        LibraryDataStore.LoadedLibrary library = seedLibrary();
        String itemId = "édition,1";
        String title = "Monthly \"Design\"\nSupplement";
        library.catalog().addItem(new LibraryItem(itemId, title, ItemType.MAGAZINE));
        library.registry().addMember(new Member("m4", "Last, First", "m4@example.com"));
        store.saveCatalog(library.catalog());
        store.saveMembers(library.registry());
        library.circulation().borrowItem(library.registry().findMember("m2"), library.catalog().findItem(itemId));

        LibraryDataStore.LoadedLibrary restored = store.load();
        assertEquals(title, restored.catalog().findItem(itemId).getTitle());
        assertEquals("Last, First", restored.registry().findMember("m4").getName());
        assertInstanceOf(RegularStrategy.class, restored.registry().findMember("m1").getStrategy());
        assertInstanceOf(PremiumStrategy.class, restored.registry().findMember("m2").getStrategy());
        assertInstanceOf(TeachingAssistantStrategy.class, restored.registry().findMember("m3").getStrategy());
        assertEquals(itemId, restored.circulation().getActiveLoans().getFirst().getItem().getItemId());
    }

    @Test
    void loadReportsTheSourceRowForMalformedDataAndUnknownEventReferences() throws IOException {
        String header = "type,timestamp,member_id,item_id,record_id,borrow_date,due_date\n";
        Files.writeString(directory.resolve("events.csv"), header
                + "LOAN_BORROWED,2026-12-10T09:00,m1,b1,l1,2026-12-10,2026-12-24\n");
        LibraryDataStore store = new LibraryDataStore(directory);
        IOException badReference = assertThrows(IOException.class, store::load);
        assertTrue(badReference.getMessage().contains("events.csv row 2"));
        assertTrue(badReference.getMessage().contains("Unknown member or item"));

        Files.writeString(directory.resolve("items.csv"), "item_id,title,type\nb1,\"Unclosed title");
        IOException malformed = assertThrows(IOException.class, store::load);
        assertTrue(malformed.getMessage().contains("items.csv row 2"));
    }

    @Test
    void journalWriteFailureLeavesCirculationStateAndObserversUntouched() throws IOException {
        LibraryDataStore.LoadedLibrary library = seedLibrary();
        Path journal = Files.createDirectory(directory.resolve("events.csv"));
        Files.createFile(journal.resolve("blocker"));
        LibraryItem book = library.catalog().findItem("b1");
        Member member = library.registry().findMember("m1");

        assertThrows(UncheckedIOException.class, () -> library.circulation().borrowItem(member, book));

        assertEquals(ItemStatus.AVAILABLE, book.getStatus());
        assertTrue(library.circulation().getActiveLoans().isEmpty());
        assertTrue(library.activityLog().getLogs().isEmpty());
        assertTrue(library.notifications().getMessages(member.getMemberId()).isEmpty());
        assertTrue(Files.exists(journal.resolve("blocker")));
    }

    private LibraryDataStore.LoadedLibrary seedLibrary() throws IOException {
        LibraryCatalog catalog = new LibraryCatalog();
        catalog.addItem(new LibraryItem("b1", "Design Patterns", ItemType.BOOK));
        catalog.addItem(new LibraryItem("mag1", "Design Monthly", ItemType.MAGAZINE));
        MemberRegistry registry = new MemberRegistry();
        registry.addMember(new Member("m1", "Borrower", "m1@example.com", new RegularStrategy()));
        registry.addMember(new Member("m2", "First", "m2@example.com", new PremiumStrategy()));
        registry.addMember(new Member("m3", "Second", "m3@example.com", new TeachingAssistantStrategy()));
        LibraryDataStore store = new LibraryDataStore(directory);
        store.saveCatalog(catalog);
        store.saveMembers(registry);
        return store.load();
    }

    private static List<String> reservationIds(CirculationService circulation) {
        return circulation.getActiveReservations().stream().map(Reservation::getReservationId).toList();
    }
}
