package awesometeam.domain;

import awesometeam.loanstrategy.BorrowingStrategy;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DomainTest {
    private final Member member = new Member("m1", "Sam", "sam@example.com");
    private final LibraryItem item = new LibraryItem("b1", "Design Patterns", ItemType.BOOK);
    private final LocalDate borrowDate = LocalDate.of(2026, 12, 10);
    private final LocalDate dueDate = borrowDate.plusDays(14);

    @Test
    void libraryItemStoresCatalogDetails() {
        assertEquals("b1", item.getItemId());
        assertEquals("Design Patterns", item.getTitle());
        assertEquals(ItemType.BOOK, item.getType());
    }

    @Test
    void memberStoresContactDetailsAndCanReceiveAStrategyLater() {
        assertEquals("m1", member.getMemberId());
        assertEquals("Sam", member.getName());
        assertEquals("sam@example.com", member.getEmail());
        assertNull(member.getStrategy());

        BorrowingStrategy strategy = new TestStrategy(2);
        member.setStrategy(strategy);

        assertSame(strategy, member.getStrategy());
    }

    @Test
    void memberCanReplaceItsInitialStrategy() {
        BorrowingStrategy initial = new TestStrategy(2);
        BorrowingStrategy updated = new TestStrategy(5);
        Member configuredMember = new Member("m2", "Alex", "alex@example.com", initial);
        assertSame(initial, configuredMember.getStrategy());

        configuredMember.setStrategy(updated);

        assertSame(updated, configuredMember.getStrategy());
        assertThrows(NullPointerException.class, () -> configuredMember.setStrategy(null));
        assertSame(updated, configuredMember.getStrategy());
    }

    @Test
    void loanStartsActiveAndRetainsItsDetailsAfterDeactivation() {
        Loan loan = new Loan("l1", member, item, borrowDate, dueDate);
        assertTrue(loan.isActive());

        loan.deactivate();
        loan.deactivate();

        assertFalse(loan.isActive());
        assertEquals("l1", loan.getLoanId());
        assertSame(member, loan.getMember());
        assertSame(item, loan.getItem());
        assertEquals(borrowDate, loan.getBorrowDate());
        assertEquals(dueDate, loan.getDueDate());
    }

    @Test
    void loanRejectsDueDateBeforeBorrowDate() {
        assertThrows(IllegalArgumentException.class,
                () -> new Loan("l1", member, item, borrowDate, borrowDate.minusDays(1)));
    }

    @Test
    void loanCanBeDueOnItsBorrowDate() {
        Loan loan = new Loan("l1", member, item, borrowDate, borrowDate);

        assertEquals(borrowDate, loan.getDueDate());
    }

    @Test
    void reservationStartsActiveAndRetainsItsDetailsAfterDeactivation() {
        Reservation reservation = new Reservation("r1", member, item);
        assertTrue(reservation.isActive());

        reservation.deactivate();
        reservation.deactivate();

        assertFalse(reservation.isActive());
        assertEquals("r1", reservation.getReservationId());
        assertSame(member, reservation.getMember());
        assertSame(item, reservation.getItem());
    }

    private record TestStrategy(int maxLoans) implements BorrowingStrategy {
        @Override
        public boolean canBorrow(int activeLoans, ItemType itemType) {
            return activeLoans < maxLoans;
        }

        @Override
        public int getMaxLoans() {
            return maxLoans;
        }

        @Override
        public int getLoanDays() {
            return 14;
        }
    }
}
