package awesometeam.subsystems;

import awesometeam.domain.Loan;
import awesometeam.domain.Reservation;
import awesometeam.observer.LibraryEvent;
import awesometeam.observer.LibraryEventType;

import java.time.LocalDate;
import java.util.Objects;

/** A published event and the original record data needed for replay. */
record CirculationRecord(LibraryEvent event, String recordId, LocalDate borrowDate, LocalDate dueDate) {
    /** Validates that the journal metadata is appropriate for the event type. */
    CirculationRecord {
        Objects.requireNonNull(event, "event");
        boolean requiresId = switch (event.getType()) {
            case LOAN_BORROWED, LOAN_RETURNED, RESERVATION_CREATED, RESERVATION_CANCELLED,
                    RESERVATION_READY, RETURN_FAILED_LOAN_NOT_FOUND, RESERVATION_CANCEL_FAILED_NOT_FOUND -> true;
            default -> false;
        };
        if (requiresId != (recordId != null) || (recordId != null && recordId.isBlank())) {
            throw new IllegalArgumentException("Unexpected or missing loan or reservation ID.");
        }
        boolean borrowed = event.getType() == LibraryEventType.LOAN_BORROWED;
        if ((borrowed && (borrowDate == null || dueDate == null))
                || (!borrowed && (borrowDate != null || dueDate != null))) {
            throw new IllegalArgumentException("Only a borrowed event requires loan dates.");
        }
    }

    /** Creates a loan record, including the original dates when the loan opens. */
    static CirculationRecord forLoan(LibraryEventType type, Loan loan) {
        LibraryEvent event = new LibraryEvent(type, loan.getMember().getMemberId(), loan.getItem().getItemId());
        if (type == LibraryEventType.LOAN_BORROWED) {
            return new CirculationRecord(event, loan.getLoanId(), loan.getBorrowDate(), loan.getDueDate());
        }
        return new CirculationRecord(event, loan.getLoanId(), null, null);
    }

    /** Creates a reservation record that retains the reservation ID for replay. */
    static CirculationRecord forReservation(LibraryEventType type, Reservation reservation) {
        LibraryEvent event = new LibraryEvent(type, reservation.getMember().getMemberId(),
                reservation.getItem().getItemId());
        return new CirculationRecord(event, reservation.getReservationId(), null, null);
    }
}
