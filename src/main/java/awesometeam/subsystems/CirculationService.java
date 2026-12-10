package awesometeam.subsystems;

import awesometeam.domain.ItemStatus;
import awesometeam.domain.LibraryItem;
import awesometeam.domain.Loan;
import awesometeam.domain.Member;
import awesometeam.domain.Reservation;
import awesometeam.itemstate.ItemState;
import awesometeam.loanstrategy.BorrowingStrategy;
import awesometeam.observer.LibraryEvent;
import awesometeam.observer.LibraryEventPublisher;
import awesometeam.observer.LibraryEventType;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

import static awesometeam.observer.LibraryEventType.*;

/** Coordinates loans, reservations, item state transitions, and circulation events. */
public class CirculationService {
    private final List<Loan> loans = new ArrayList<>();
    private final List<Reservation> reservations = new ArrayList<>();
    private final LibraryEventPublisher publisher;
    private final Consumer<List<CirculationRecord>> journal;

    /**
     * Creates an empty circulation service.
     *
     * @param publisher the publisher for circulation results
     */
    public CirculationService(LibraryEventPublisher publisher) {
        this(publisher, records -> { });
    }

    /**
     * Creates a service that records each operation as a single journal batch.
     *
     * @param publisher the publisher for circulation results
     * @param journal the writer that must save each batch before publication
     */
    CirculationService(LibraryEventPublisher publisher, Consumer<List<CirculationRecord>> journal) {
        this.publisher = Objects.requireNonNull(publisher, "publisher");
        this.journal = Objects.requireNonNull(journal, "journal");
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
        Reservation hold = currentHold(item);
        List<CirculationRecord> records = List.of(CirculationRecord.forLoan(LOAN_BORROWED, loan));
        ItemState previous = item.getState();
        try {
            item.borrow(member);
        } catch (IllegalStateException rejected) {
            throw failure(BORROW_FAILED_ITEM_UNAVAILABLE, member, item);
        }
        persistTransition(item, previous, records);
        finishBorrow(loan, hold);
        publish(records);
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
        Loan loan = findLoan(loanId);
        if (loan == null) {
            throw unknownRecord(RETURN_FAILED_LOAN_NOT_FOUND, loanId);
        }
        LibraryItem item = loan.getItem();
        if (!loan.isActive()) {
            throw failure(RETURN_FAILED_LOAN_INACTIVE, loan.getMember(), item);
        }

        Reservation next = findNextWaiting(item, null);
        List<CirculationRecord> records = withReadyEvent(CirculationRecord.forLoan(LOAN_RETURNED, loan), next);
        ItemState previous = item.getState();
        item.returnItem(waitingMember(next));
        persistTransition(item, previous, records);
        loan.deactivate();
        publish(records);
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
        if (alreadyWaiting(member, item)) {
            throw failure(RESERVATION_FAILED_ALREADY_QUEUED, member, item);
        }
        try {
            item.reserve();
        } catch (IllegalStateException rejected) {
            throw failure(RESERVATION_FAILED_ITEM_AVAILABLE, member, item);
        }

        Reservation reservation = new Reservation(UUID.randomUUID().toString(), member, item);
        List<CirculationRecord> records = List.of(CirculationRecord.forReservation(RESERVATION_CREATED, reservation));
        journal.accept(records);
        reservations.add(reservation);
        publish(records);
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
        Reservation reservation = findReservation(reservationId);
        if (reservation == null) {
            throw unknownRecord(RESERVATION_CANCEL_FAILED_NOT_FOUND, reservationId);
        }
        LibraryItem item = reservation.getItem();
        if (!reservation.isActive()) {
            throw failure(RESERVATION_CANCEL_FAILED_INACTIVE, reservation.getMember(), item);
        }

        boolean cancellingHold = currentHold(item) == reservation;
        Reservation next = cancellingHold ? findNextWaiting(item, reservation) : null;
        List<CirculationRecord> records = withReadyEvent(
                CirculationRecord.forReservation(RESERVATION_CANCELLED, reservation), next);
        ItemState previous = item.getState();
        if (cancellingHold) {
            item.cancelHold(waitingMember(next));
        }
        persistTransition(item, previous, records);
        reservation.deactivate();
        publish(records);
    }

    /** {@return a snapshot of active loans in borrowing order} */
    public List<Loan> getActiveLoans() {
        return loans.stream().filter(Loan::isActive).toList();
    }

    /** {@return a snapshot of active reservations in queue order} */
    public List<Reservation> getActiveReservations() {
        return reservations.stream().filter(Reservation::isActive).toList();
    }

    /**
     * Finds the first active reservation for the item in queue order.
     *
     * @param item the queued item
     * @param excluded the reservation being cancelled, or null to consider the whole queue
     * @return the first eligible reservation, or null if the queue is empty
     */
    private Reservation findNextWaiting(LibraryItem item, Reservation excluded) {
        return reservations.stream()
                .filter(Reservation::isActive)
                .filter(reservation -> reservation != excluded && sameItem(reservation, item))
                .findFirst()
                .orElse(null);
    }

    /**
     * Compares catalog IDs so equivalent item instances identify the same queue.
     *
     * @param reservation the reservation whose item is being compared
     * @param item the candidate catalog item
     * @return whether the two items have the same catalog ID
     */
    private boolean sameItem(Reservation reservation, LibraryItem item) {
        return reservation.getItem().getItemId().equals(item.getItemId());
    }

    /**
     * Applies one saved record in journal order and republishes its original event to the observers.
     * Replay bypasses current borrowing policies and does not write to the journal.
     * Failure events rebuild the activity log without changing circulation state.
     *
     * @param record the saved event and any loan or reservation data needed to apply it
     * @param catalog the loaded catalog used to resolve item IDs
     * @param registry the loaded registry used to resolve member IDs
     * @throws IllegalArgumentException if a saved success refers to an unknown or inconsistent record
     * @throws IllegalStateException if a saved success cannot be applied to the reconstructed item state
     */
    void replay(CirculationRecord record, LibraryCatalog catalog, MemberRegistry registry) {
        LibraryEvent event = record.event();
        if (!event.getType().isFailure()) {
            Member member = registry.findMember(event.getMemberId());
            LibraryItem item = catalog.findItem(event.getItemId());
            if (member == null || item == null) {
                throw new IllegalArgumentException("Unknown member or item in circulation history.");
            }
            replaySuccess(record, member, item);
        }
        publisher.publish(event);
    }

    /**
     * Reconstructs a successful operation from the saved IDs and dates. A pickup notification
     * checks that the hold matches the queue because the preceding operation already set that hold.
     *
     * @param record the saved successful operation
     * @param member the member resolved from the registry
     * @param item the item resolved from the catalog
     */
    private void replaySuccess(CirculationRecord record, Member member, LibraryItem item) {
        String id = record.recordId();
        switch (record.event().getType()) {
            case LOAN_BORROWED -> {
                if (findLoan(id) != null) {
                    throw new IllegalArgumentException("Duplicate loan ID: " + id);
                }
                Loan loan = new Loan(id, member, item, record.borrowDate(), record.dueDate());
                Reservation hold = currentHold(item);
                item.borrow(member);
                finishBorrow(loan, hold);
            }
            case LOAN_RETURNED -> {
                Loan loan = findLoan(id);
                if (loan == null || !loan.isActive() || loan.getItem() != item || loan.getMember() != member) {
                    throw new IllegalArgumentException("Return does not match an active loan: " + id);
                }
                item.returnItem(waitingMember(findNextWaiting(item, null)));
                loan.deactivate();
            }
            case RESERVATION_CREATED -> {
                if (findReservation(id) != null || alreadyWaiting(member, item)) {
                    throw new IllegalArgumentException("Duplicate reservation: " + id);
                }
                item.reserve();
                reservations.add(new Reservation(id, member, item));
            }
            case RESERVATION_CANCELLED -> {
                Reservation reservation = findReservation(id);
                if (reservation == null || !reservation.isActive()
                        || reservation.getItem() != item || reservation.getMember() != member) {
                    throw new IllegalArgumentException("Cancellation does not match an active reservation: " + id);
                }
                if (currentHold(item) == reservation) {
                    item.cancelHold(waitingMember(findNextWaiting(item, reservation)));
                }
                reservation.deactivate();
            }
            case RESERVATION_READY -> {
                Reservation hold = currentHold(item);
                if (hold == null || !hold.getReservationId().equals(id) || hold.getMember() != member) {
                    throw new IllegalArgumentException("Pickup notification does not match a current hold: " + id);
                }
            }
            default -> throw new IllegalArgumentException("Unexpected success event: " + record.event().getType());
        }
    }

    /** Looks up a loan by ID, including loans that have already closed. */
    private Loan findLoan(String id) {
        return loans.stream().filter(loan -> loan.getLoanId().equals(id)).findFirst().orElse(null);
    }

    /** Looks up a reservation by ID, including inactive reservations. */
    private Reservation findReservation(String id) {
        return reservations.stream()
                .filter(reservation -> reservation.getReservationId().equals(id))
                .findFirst().orElse(null);
    }

    /** Returns the first reservation only when the item is already on hold. */
    private Reservation currentHold(LibraryItem item) {
        return item.getStatus() == ItemStatus.RESERVED ? findNextWaiting(item, null) : null;
    }

    /** Checks whether the member already has an active reservation for the item. */
    private boolean alreadyWaiting(Member member, LibraryItem item) {
        return reservations.stream().filter(Reservation::isActive)
                .anyMatch(reservation -> sameItem(reservation, item)
                        && reservation.getMember().getMemberId().equals(member.getMemberId()));
    }

    /** Adds the loan and closes the borrower's hold after the item has been borrowed. */
    private void finishBorrow(Loan loan, Reservation hold) {
        if (hold != null && hold.getMember().getMemberId().equals(loan.getMember().getMemberId())) {
            hold.deactivate();
        }
        loans.add(loan);
    }

    /** Returns the member receiving the next hold, or null if nobody is waiting. */
    private static Member waitingMember(Reservation next) {
        return next == null ? null : next.getMember();
    }

    /** Puts the pickup notification after the operation that creates the hold in the same batch. */
    private static List<CirculationRecord> withReadyEvent(CirculationRecord operation, Reservation next) {
        return next == null ? List.of(operation)
                : List.of(operation, CirculationRecord.forReservation(RESERVATION_READY, next));
    }

    /**
     * Saves the operation after the item transition succeeds and restores the previous state on a write failure.
     * Callers update loan and reservation records only after this method returns successfully.
     *
     * @param item the item whose state has changed
     * @param previous the item state before the operation
     * @param records the journal batch for the operation
     */
    private void persistTransition(LibraryItem item, ItemState previous, List<CirculationRecord> records) {
        try {
            journal.accept(records);
        } catch (RuntimeException failure) {
            item.setState(previous);
            throw failure;
        }
    }

    /** Delivers saved events to observers in journal order. */
    private void publish(List<CirculationRecord> records) {
        records.forEach(record -> publisher.publish(record.event()));
    }

    /** Records a rejected operation whose member and item are known. */
    private IllegalStateException failure(LibraryEventType type, Member member, LibraryItem item) {
        LibraryEvent event = new LibraryEvent(type, member.getMemberId(), item.getItemId());
        return publishFailure(new CirculationRecord(event, null, null, null));
    }

    /** Records an attempt involving an unknown loan or reservation ID. */
    private IllegalStateException unknownRecord(LibraryEventType type, String recordId) {
        return publishFailure(new CirculationRecord(LibraryEvent.forUnknownRecord(type, recordId), recordId, null, null));
    }

    /** Saves and publishes a rejection before returning the exception that reports it. */
    private IllegalStateException publishFailure(CirculationRecord record) {
        List<CirculationRecord> records = List.of(record);
        journal.accept(records);
        publish(records);
        return new IllegalStateException(record.event().getMessage());
    }
}
