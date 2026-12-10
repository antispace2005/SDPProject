package awesometeam.subsystems;

import awesometeam.domain.ItemStatus;
import awesometeam.domain.ItemType;
import awesometeam.domain.LibraryItem;
import awesometeam.domain.Loan;
import awesometeam.domain.Member;
import awesometeam.domain.Reservation;
import awesometeam.loanstrategy.RegularStrategy;
import awesometeam.observer.ActivityLog;
import awesometeam.observer.LibraryEvent;
import awesometeam.observer.LibraryEventPublisher;
import awesometeam.observer.LibraryEventType;
import awesometeam.observer.MemberNotification;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static awesometeam.observer.LibraryEventType.*;
import static org.junit.jupiter.api.Assertions.*;

class CirculationServiceTest {
    private final LibraryEventPublisher publisher = new LibraryEventPublisher();
    private final CirculationService service = new CirculationService(publisher);
    private final List<LibraryEvent> events = new ArrayList<>();
    private final Member borrower = member("m1");
    private final Member first = member("m2");
    private final Member second = member("m3");
    private final LibraryItem item = new LibraryItem("b1", "Design Patterns", ItemType.BOOK);

    CirculationServiceTest() {
        publisher.subscribe(events::add);
    }

    @Test
    void returnsToFirstWaitingMemberAndClosesTheirReservationOnBorrow() {
        Loan loan = service.borrowItem(borrower, item);
        assertEquals(loan.getBorrowDate().plusDays(14), loan.getDueDate());
        assertEquals(List.of(loan), service.getActiveLoans());
        Reservation firstReservation = service.reserveItem(first, item);
        Reservation secondReservation = service.reserveItem(second, item);

        service.returnItem(loan.getLoanId());

        assertTrue(service.getActiveLoans().isEmpty());
        assertFalse(loan.isActive());
        assertEquals(ItemStatus.RESERVED, item.getStatus());
        assertThrows(IllegalStateException.class, () -> service.borrowItem(second, item));
        assertEquals(ItemStatus.RESERVED, item.getStatus());

        service.borrowItem(first, item);

        assertFalse(firstReservation.isActive());
        assertEquals(List.of(secondReservation), service.getActiveReservations());
        assertEquals(ItemStatus.BORROWED, item.getStatus());
        assertEquals(List.of(LOAN_BORROWED, RESERVATION_CREATED, RESERVATION_CREATED, LOAN_RETURNED,
                RESERVATION_READY, BORROW_FAILED_ITEM_UNAVAILABLE, LOAN_BORROWED), eventTypes());
        assertEquals(first.getMemberId(), events.get(4).getMemberId());
        assertEquals(item.getItemId(), events.get(4).getItemId());
    }

    @Test
    void cancellingHeldReservationAdvancesTheQueueAndCancellingLastReleasesTheItem() {
        Loan loan = service.borrowItem(borrower, item);
        Reservation firstReservation = service.reserveItem(first, item);
        Reservation secondReservation = service.reserveItem(second, item);
        service.returnItem(loan.getLoanId());

        service.cancelReservation(firstReservation.getReservationId());

        assertEquals(ItemStatus.RESERVED, item.getStatus());
        assertEquals(RESERVATION_READY, events.getLast().getType());
        assertEquals(second.getMemberId(), events.getLast().getMemberId());

        service.cancelReservation(secondReservation.getReservationId());

        assertEquals(ItemStatus.AVAILABLE, item.getStatus());
        assertEquals(RESERVATION_CANCELLED, events.getLast().getType());
        assertTrue(service.getActiveReservations().isEmpty());
    }

    @Test
    void cancellingAQueuedReservationLeavesTheCurrentHoldInPlace() {
        Loan loan = service.borrowItem(borrower, item);
        Reservation hold = service.reserveItem(first, item);
        Reservation queued = service.reserveItem(second, item);
        service.returnItem(loan.getLoanId());

        service.cancelReservation(queued.getReservationId());

        assertEquals(ItemStatus.RESERVED, item.getStatus());
        assertEquals(List.of(hold), service.getActiveReservations());
        assertEquals(RESERVATION_CANCELLED, events.getLast().getType());
        service.borrowItem(first, item);
        assertEquals(ItemStatus.BORROWED, item.getStatus());
    }

    @Test
    void logsLoanLimitFailureWithoutNotifyingTheMemberOrOpeningALoan() {
        ActivityLog log = new ActivityLog();
        MemberNotification notifications = new MemberNotification();
        publisher.subscribe(log);
        publisher.subscribe(notifications);
        for (int index = 0; index < 3; index++) {
            LibraryItem book = new LibraryItem("loan-" + index, "Book", ItemType.BOOK);
            service.borrowItem(borrower, book);
        }

        assertThrows(IllegalStateException.class, () -> service.borrowItem(borrower, item));

        assertEquals(BORROW_FAILED_MAX_LOANS, events.getLast().getType());
        assertTrue(log.getLogs().getLast().contains("active loan limit was reached"));
        assertEquals(3, notifications.getMessages(borrower.getMemberId()).size());
        assertEquals(3, service.getActiveLoans().size());
        assertEquals(ItemStatus.AVAILABLE, item.getStatus());

        service.returnItem(service.getActiveLoans().getFirst().getLoanId());
        assertEquals(borrower, service.borrowItem(borrower, item).getMember());
    }

    @Test
    void rejectsReservationsForAvailableItemsAndDuplicateReservations() {
        assertThrows(IllegalStateException.class, () -> service.reserveItem(first, item));
        service.borrowItem(borrower, item);
        Reservation reservation = service.reserveItem(first, item);
        assertThrows(IllegalStateException.class, () -> service.reserveItem(first, item));

        assertEquals(List.of(reservation), service.getActiveReservations());
        assertEquals(List.of(RESERVATION_FAILED_ITEM_AVAILABLE, LOAN_BORROWED,
                RESERVATION_CREATED, RESERVATION_FAILED_ALREADY_QUEUED), eventTypes());
    }

    @Test
    void publishesFailuresForUnknownAndClosedRecords() {
        assertThrows(IllegalStateException.class, () -> service.returnItem("missing-loan"));
        assertThrows(IllegalStateException.class, () -> service.cancelReservation("missing-reservation"));
        Loan loan = service.borrowItem(borrower, item);
        Reservation reservation = service.reserveItem(first, item);
        service.cancelReservation(reservation.getReservationId());
        service.returnItem(loan.getLoanId());
        assertThrows(IllegalStateException.class, () -> service.returnItem(loan.getLoanId()));
        assertThrows(IllegalStateException.class, () -> service.cancelReservation(reservation.getReservationId()));

        assertEquals(List.of(RETURN_FAILED_LOAN_NOT_FOUND, RESERVATION_CANCEL_FAILED_NOT_FOUND, LOAN_BORROWED,
                RESERVATION_CREATED, RESERVATION_CANCELLED, LOAN_RETURNED, RETURN_FAILED_LOAN_INACTIVE,
                RESERVATION_CANCEL_FAILED_INACTIVE), eventTypes());
        assertTrue(events.getFirst().getMessage().contains("missing-loan"));
        assertTrue(events.get(1).getMessage().contains("missing-reservation"));
        assertEquals(ItemStatus.AVAILABLE, item.getStatus());
    }

    @Test
    void publishesFailuresForMissingStrategiesAndDisallowedItemTypes() {
        Member unconfigured = new Member("m4", "Unconfigured", "m4@example.com");
        Member booksOnly = new Member("m5", "Books only", "m5@example.com", new RegularStrategy() {
            @Override
            public boolean canBorrow(int activeLoans, ItemType itemType) {
                return itemType == ItemType.BOOK && super.canBorrow(activeLoans, itemType);
            }
        });
        LibraryItem magazine = new LibraryItem("mag1", "Design Monthly", ItemType.MAGAZINE);

        assertThrows(IllegalStateException.class, () -> service.borrowItem(unconfigured, item));
        assertThrows(IllegalStateException.class, () -> service.borrowItem(booksOnly, magazine));

        assertEquals(List.of(BORROW_FAILED_NO_STRATEGY, BORROW_FAILED_ITEM_TYPE_NOT_ALLOWED), eventTypes());
        assertTrue(service.getActiveLoans().isEmpty());
        assertEquals(ItemStatus.AVAILABLE, magazine.getStatus());
    }

    private List<LibraryEventType> eventTypes() {
        return events.stream().map(LibraryEvent::getType).toList();
    }

    private static Member member(String id) {
        return new Member(id, id, id + "@example.com", new RegularStrategy());
    }
}
