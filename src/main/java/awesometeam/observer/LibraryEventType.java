package awesometeam.observer;

import java.util.Objects;

/** Identifies a circulation event and provides its message. */
public enum LibraryEventType {
    /** A loan started. */
    LOAN_BORROWED(false, "Member %s borrowed item %s."),

    /** An item was returned. */
    LOAN_RETURNED(false, "Member %s returned item %s."),

    /** A reservation was added. */
    RESERVATION_CREATED(false, "Member %s reserved item %s."),

    /** A reservation was cancelled. */
    RESERVATION_CANCELLED(false, "Member %s cancelled the reservation for item %s."),

    /** A reserved item is ready for pickup. */
    RESERVATION_READY(false, "Member %s can pick up reserved item %s."),

    /** The member has reached their active loan limit. */
    BORROW_FAILED_MAX_LOANS(true, "Member %s could not borrow item %s because their active loan limit was reached."),

    /** The item is on loan or held for another member. */
    BORROW_FAILED_ITEM_UNAVAILABLE(true, "Member %s could not borrow item %s because it is unavailable."),

    /** The member's borrowing strategy disallows the item type. */
    BORROW_FAILED_ITEM_TYPE_NOT_ALLOWED(true, "Member %s could not borrow item %s because its type is not allowed."),

    /** The requested item could not be found. */
    BORROW_FAILED_ITEM_NOT_FOUND(true, "Member %s could not borrow item %s because it was not found."),

    /** The member identifier could not be found. */
    BORROW_FAILED_MEMBER_NOT_FOUND(true, "Member %s could not borrow item %s because the member was not found.");

    private final boolean failure;
    private final String messageTemplate;

    LibraryEventType(boolean failure, String messageTemplate) {
        this.failure = failure;
        this.messageTemplate = messageTemplate;
    }

    /** {@return whether this event represents a failed circulation attempt} */
    public boolean isFailure() {
        return failure;
    }

    /**
     * Formats the event message with the member and item identifiers.
     *
     * @param memberId the affected member's identifier
     * @param itemId the affected item's identifier
     * @return the formatted event message
     */
    public String formatMessage(String memberId, String itemId) {
        return messageTemplate.formatted(
                Objects.requireNonNull(memberId, "memberId"),
                Objects.requireNonNull(itemId, "itemId"));
    }
}
