package awesometeam.observer;

import java.time.LocalDateTime;
import java.util.Objects;

/** An immutable record of a circulation event concerning a library member. */
public final class LibraryEvent {
    private final LibraryEventType type;
    private final LocalDateTime timestamp;
    private final String memberId;
    private final String itemId;
    private final String message;

    /**
     * Creates an event timestamped with the current local time.
     *
     * @param type the kind of circulation event
     * @param memberId the member affected by the event
     * @param itemId the item affected by the event
     */
    public LibraryEvent(LibraryEventType type, String memberId, String itemId) {
        this(type, LocalDateTime.now(), memberId, itemId);
    }

    /**
     * Creates an event with a supplied timestamp.
     *
     * @param type the kind of circulation event
     * @param timestamp when the event occurred
     * @param memberId the member affected by the event
     * @param itemId the item affected by the event
     */
    public LibraryEvent(LibraryEventType type, LocalDateTime timestamp, String memberId, String itemId) {
        this.type = Objects.requireNonNull(type, "type");
        this.timestamp = Objects.requireNonNull(timestamp, "timestamp");
        this.memberId = Objects.requireNonNull(memberId, "memberId");
        this.itemId = Objects.requireNonNull(itemId, "itemId");
        this.message = type.formatMessage(memberId, itemId);
    }

    /** Restores a failure for which the loan or reservation ID is the only known identifier. */
    private LibraryEvent(LibraryEventType type, LocalDateTime timestamp, String recordId) {
        this.type = Objects.requireNonNull(type, "type");
        this.timestamp = Objects.requireNonNull(timestamp, "timestamp");
        this.memberId = null;
        this.itemId = null;
        this.message = type.formatUnknownRecord(recordId);
    }

    /**
     * Creates a failure event when a loan or reservation ID cannot be resolved.
     *
     * @param type the unknown loan or reservation event type
     * @param recordId the requested loan or reservation ID
     * @return the failure event
     */
    public static LibraryEvent forUnknownRecord(LibraryEventType type, String recordId) {
        return forUnknownRecord(type, LocalDateTime.now(), recordId);
    }

    /**
     * Restores an unknown-record failure with its original timestamp.
     *
     * @param type the unknown loan or reservation event type
     * @param timestamp when the attempt occurred
     * @param recordId the requested loan or reservation ID
     * @return the failure event
     */
    public static LibraryEvent forUnknownRecord(LibraryEventType type, LocalDateTime timestamp, String recordId) {
        return new LibraryEvent(type, timestamp, recordId);
    }

    /** {@return the kind of circulation event} */
    public LibraryEventType getType() {
        return type;
    }

    /** {@return when the event occurred} */
    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    /** {@return the affected member ID, or null for an unknown record} */
    public String getMemberId() {
        return memberId;
    }

    /** {@return the affected item ID, or null for an unknown record} */
    public String getItemId() {
        return itemId;
    }

    /** {@return the event description} */
    public String getMessage() {
        return message;
    }
}
