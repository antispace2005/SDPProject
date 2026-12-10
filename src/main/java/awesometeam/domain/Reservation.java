package awesometeam.domain;

import java.util.Objects;

/** Records a member's reservation for a library item. */
public class Reservation {
    private final String reservationId;
    private final Member member;
    private final LibraryItem item;
    private boolean active = true;

    /**
     * Creates an active reservation.
     *
     * @param reservationId the unique reservation identifier
     * @param member the member requesting the item
     * @param item the requested item
     */
    public Reservation(String reservationId, Member member, LibraryItem item) {
        this.reservationId = Objects.requireNonNull(reservationId, "reservationId");
        this.member = Objects.requireNonNull(member, "member");
        this.item = Objects.requireNonNull(item, "item");
    }

    /** {@return the unique reservation identifier} */
    public String getReservationId() {
        return reservationId;
    }

    /** {@return the member who requested the item} */
    public Member getMember() {
        return member;
    }

    /** {@return the requested item} */
    public LibraryItem getItem() {
        return item;
    }

    /** {@return whether the reservation is active} */
    public boolean isActive() {
        return active;
    }

    /** Marks the reservation inactive. Repeated calls leave it inactive. */
    public void deactivate() {
        active = false;
    }
}
