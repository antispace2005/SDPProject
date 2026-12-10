package awesometeam.subsystems;

import awesometeam.domain.ItemStatus;
import awesometeam.domain.LibraryItem;
import awesometeam.domain.Loan;
import awesometeam.domain.Member;
import awesometeam.domain.Reservation;
import awesometeam.loanstrategy.BorrowingStrategy;
import awesometeam.observer.LibraryEvent;
import awesometeam.observer.LibraryEventPublisher;
import awesometeam.observer.LibraryEventType;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import static awesometeam.observer.LibraryEventType.*;

/** Coordinates loans, reservations, item state transitions, and circulation events. */
public class CirculationService {
    private final List<Loan> loans = new ArrayList<>();
    private final List<Reservation> reservations = new ArrayList<>();
    private final LibraryEventPublisher publisher;

    /**
     * Creates an empty circulation service.
     *
     * @param publisher the publisher for circulation results
     */
    public CirculationService(LibraryEventPublisher publisher) {
        this.publisher = Objects.requireNonNull(publisher, "publisher");
    }

    /**
     * Opens a loan using the member's borrowing strategy.
     *
     * @param member the registered borrower
     * @param item the catalog item to borrow
     * @return the active loan
     * @throws IllegalStateException if the strategy or item state prevents the loan
     */
    public Loan borrowItem(Member member, LibraryItem item) {
        Objects.requireNonNull(member, "member");
        Objects.requireNonNull(item, "item");
        BorrowingStrategy strategy = member.getStrategy();
        if (strategy == null) {
            throw failure(BORROW_FAILED_NO_STRATEGY, member, item);
        }

        String memberId = member.getMemberId();
        int activeLoans = (int) loans.stream()
                .filter(Loan::isActive)
                .filter(loan -> loan.getMember().getMemberId().equals(memberId))
                .count();
        if (activeLoans >= strategy.getMaxLoans()) {
            throw failure(BORROW_FAILED_MAX_LOANS, member, item);
        }
        if (!strategy.canBorrow(activeLoans, item.getType())) {
            throw failure(BORROW_FAILED_ITEM_TYPE_NOT_ALLOWED, member, item);
        }

        LocalDate today = LocalDate.now();
        Loan loan = new Loan(UUID.randomUUID().toString(), member, item, today,
                today.plusDays(strategy.getLoanDays()));
        Reservation hold = item.getStatus() == ItemStatus.RESERVED ? findNextWaiting(item, null) : null;
        try {
            item.borrow(member);
        } catch (IllegalStateException rejected) {
            throw failure(BORROW_FAILED_ITEM_UNAVAILABLE, member, item);
        }

        if (hold != null && hold.getMember().getMemberId().equals(memberId)) {
            hold.deactivate();
        }
        loans.add(loan);
        publish(LOAN_BORROWED, member, item);
        return loan;
    }

    /**
     * Closes a loan and offers the returned item to the first waiting member.
     *
     * @param loanId the ID of the active loan
     * @throws IllegalStateException if the loan is unknown or inactive
     */
    public void returnItem(String loanId) {
        Objects.requireNonNull(loanId, "loanId");
        Loan loan = loans.stream()
                .filter(candidate -> candidate.getLoanId().equals(loanId))
                .findFirst()
                .orElseThrow(() -> unknownRecord(RETURN_FAILED_LOAN_NOT_FOUND, loanId));
        LibraryItem item = loan.getItem();
        if (!loan.isActive()) {
            throw failure(RETURN_FAILED_LOAN_INACTIVE, loan.getMember(), item);
        }

        Reservation next = findNextWaiting(item, null);
        item.returnItem(next == null ? null : next.getMember());
        loan.deactivate();
        publish(LOAN_RETURNED, loan.getMember(), item);
        if (next != null) {
            publish(RESERVATION_READY, next.getMember(), item);
        }
    }

    /**
     * Adds a member to the waiting queue for an unavailable item.
     *
     * @param member the member requesting the item
     * @param item the item to reserve
     * @return the active reservation
     * @throws IllegalStateException if the item is available or the member is already waiting
     */
    public Reservation reserveItem(Member member, LibraryItem item) {
        Objects.requireNonNull(member, "member");
        Objects.requireNonNull(item, "item");
        boolean alreadyWaiting = reservations.stream()
                .filter(Reservation::isActive)
                .anyMatch(reservation -> sameItem(reservation, item)
                        && reservation.getMember().getMemberId().equals(member.getMemberId()));
        if (alreadyWaiting) {
            throw failure(RESERVATION_FAILED_ALREADY_QUEUED, member, item);
        }
        try {
            item.reserve();
        } catch (IllegalStateException rejected) {
            throw failure(RESERVATION_FAILED_ITEM_AVAILABLE, member, item);
        }

        Reservation reservation = new Reservation(UUID.randomUUID().toString(), member, item);
        reservations.add(reservation);
        publish(RESERVATION_CREATED, member, item);
        return reservation;
    }

    /**
     * Cancels a reservation and transfers its hold if it was first in line.
     *
     * @param reservationId the ID of the active reservation
     * @throws IllegalStateException if the reservation is unknown or inactive
     */
    public void cancelReservation(String reservationId) {
        Objects.requireNonNull(reservationId, "reservationId");
        Reservation reservation = reservations.stream()
                .filter(candidate -> candidate.getReservationId().equals(reservationId))
                .findFirst()
                .orElseThrow(() -> unknownRecord(RESERVATION_CANCEL_FAILED_NOT_FOUND, reservationId));
        LibraryItem item = reservation.getItem();
        if (!reservation.isActive()) {
            throw failure(RESERVATION_CANCEL_FAILED_INACTIVE, reservation.getMember(), item);
        }

        Reservation next = null;
        if (item.getStatus() == ItemStatus.RESERVED && findNextWaiting(item, null) == reservation) {
            next = findNextWaiting(item, reservation);
            item.cancelHold(next == null ? null : next.getMember());
        }
        reservation.deactivate();
        publish(RESERVATION_CANCELLED, reservation.getMember(), item);
        if (next != null) {
            publish(RESERVATION_READY, next.getMember(), item);
        }
    }

    /** {@return a snapshot of active loans in borrowing order} */
    public List<Loan> getActiveLoans() {
        return loans.stream().filter(Loan::isActive).toList();
    }

    /** {@return a snapshot of active reservations in queue order} */
    public List<Reservation> getActiveReservations() {
        return reservations.stream().filter(Reservation::isActive).toList();
    }

    private Reservation findNextWaiting(LibraryItem item, Reservation excluded) {
        return reservations.stream()
                .filter(Reservation::isActive)
                .filter(reservation -> reservation != excluded && sameItem(reservation, item))
                .findFirst()
                .orElse(null);
    }

    private boolean sameItem(Reservation reservation, LibraryItem item) {
        return reservation.getItem().getItemId().equals(item.getItemId());
    }

    private void publish(LibraryEventType type, Member member, LibraryItem item) {
        publisher.publish(new LibraryEvent(type, member.getMemberId(), item.getItemId()));
    }

    private IllegalStateException failure(LibraryEventType type, Member member, LibraryItem item) {
        return publishFailure(new LibraryEvent(type, member.getMemberId(), item.getItemId()));
    }

    private IllegalStateException unknownRecord(LibraryEventType type, String recordId) {
        return publishFailure(LibraryEvent.forUnknownRecord(type, recordId));
    }

    private IllegalStateException publishFailure(LibraryEvent event) {
        publisher.publish(event);
        return new IllegalStateException(event.getMessage());
    }
}
