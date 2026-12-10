package awesometeam.domain;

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
    BORROW_FAILED_MEMBER_NOT_FOUND(true, "Member %s could not borrow item %s because the member was not found."),

    /** The member has no borrowing strategy assigned. */
    BORROW_FAILED_NO_STRATEGY(true, "Member %s could not borrow item %s because no borrowing strategy is assigned."),

    /** The item is available for immediate borrowing. */
    RESERVATION_FAILED_ITEM_AVAILABLE(true, "Member %s could not reserve item %s because it is available to borrow."),

    /** The member is already in the waiting queue. */
    RESERVATION_FAILED_ALREADY_QUEUED(true, "Member %s already has an active reservation for item %s."),

    /** The loan was already closed. */
    RETURN_FAILED_LOAN_INACTIVE(true, "Member %s could not return item %s because the loan is inactive."),

    /** The reservation was already closed. */
    RESERVATION_CANCEL_FAILED_INACTIVE(true, "Member %s could not cancel the reservation for item %s because it is inactive."),

    /** The loan ID did not identify any loan. */
    RETURN_FAILED_LOAN_NOT_FOUND(true, "Loan %s could not be returned because it was not found."),

    /** The reservation ID did not identify any reservation. */
    RESERVATION_CANCEL_FAILED_NOT_FOUND(true, "Reservation %s could not be cancelled because it was not found.");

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
        if (isUnknownRecordFailure()) {
            throw new IllegalArgumentException("This event requires a loan or reservation ID.");
        }
        return messageTemplate.formatted(
                Objects.requireNonNull(memberId, "memberId"),
                Objects.requireNonNull(itemId, "itemId"));
    }

    /**
     * Formats a failure referencing only an unresolved loan or reservation ID.
     *
     * @param recordId the requested loan or reservation ID
     * @return the formatted failure message
     * @throws IllegalArgumentException if the event type requires a member and item ID
     */
    String formatUnknownRecord(String recordId) {
        if (!isUnknownRecordFailure()) {
            throw new IllegalArgumentException("This event requires member and item IDs.");
        }
        return messageTemplate.formatted(Objects.requireNonNull(recordId, "recordId"));
    }

    /** Identifies failures that cannot be associated with a member and item. */
    private boolean isUnknownRecordFailure() {
        return this == RETURN_FAILED_LOAN_NOT_FOUND || this == RESERVATION_CANCEL_FAILED_NOT_FOUND;
    }
}
