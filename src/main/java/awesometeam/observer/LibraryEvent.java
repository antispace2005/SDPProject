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

    /** {@return the kind of circulation event} */
    public LibraryEventType getType() {
        return type;
    }

    /** {@return when the event occurred} */
    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    /** {@return the identifier of the affected member} */
    public String getMemberId() {
        return memberId;
    }

    /** {@return the identifier of the affected item} */
    public String getItemId() {
        return itemId;
    }

    /** {@return the event description} */
    public String getMessage() {
        return message;
    }
}
