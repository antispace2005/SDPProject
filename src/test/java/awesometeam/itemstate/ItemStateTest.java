package awesometeam.itemstate;

import awesometeam.domain.ItemStatus;
import awesometeam.domain.ItemType;
import awesometeam.domain.LibraryItem;
import awesometeam.domain.Member;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ItemStateTest {
    private final LibraryItem item = new LibraryItem("book-1", "Design Patterns", ItemType.BOOK);
    private final Member borrower = new Member("m1", "Borrower", "borrower@example.com");
    private final Member firstWaiting = new Member("m2", "First", "first@example.com");
    private final Member secondWaiting = new Member("m3", "Second", "second@example.com");

    @Test
    void newItemIsAvailableAndCanBeBorrowed() {
        assertEquals(ItemStatus.AVAILABLE, item.getStatus());

        item.borrow(borrower);

        assertEquals(ItemStatus.BORROWED, item.getStatus());
    }

    @Test
    void availableItemRejectsReturnReservationAndHoldCancellation() {
        assertThrows(IllegalStateException.class, () -> item.returnItem(null));
        assertThrows(IllegalStateException.class, item::reserve);
        assertThrows(IllegalStateException.class, () -> item.cancelHold(null));
        assertEquals(ItemStatus.AVAILABLE, item.getStatus());
    }

    @Test
    void borrowedItemRejectsAnotherLoanAndHoldCancellation() {
        item.borrow(borrower);

        assertThrows(IllegalStateException.class, () -> item.borrow(firstWaiting));
        assertThrows(IllegalStateException.class, () -> item.cancelHold(firstWaiting));
        assertEquals(ItemStatus.BORROWED, item.getStatus());
    }

    @Test
    void reservationLeavesBorrowedItemOnLoan() {
        item.borrow(borrower);
        item.reserve();

        assertEquals(ItemStatus.BORROWED, item.getStatus());
    }

    @Test
    void returnedItemWithoutWaitingMembersBecomesAvailable() {
        item.borrow(borrower);
        item.returnItem(null);

        assertEquals(ItemStatus.AVAILABLE, item.getStatus());
    }

    @Test
    void returnedItemIsHeldForTheNextWaitingMemberById() {
        item.borrow(borrower);
        item.returnItem(firstWaiting);

        assertEquals(ItemStatus.RESERVED, item.getStatus());
        assertThrows(IllegalStateException.class, () -> item.borrow(secondWaiting));
        assertThrows(IllegalStateException.class, () -> item.returnItem(null));

        Member sameMember = new Member("m2", "First", "first@example.com");
        item.borrow(sameMember);

        assertEquals(ItemStatus.BORROWED, item.getStatus());
    }

    @Test
    void anotherReservationLeavesTheCurrentHoldInPlace() {
        item.borrow(borrower);
        item.returnItem(firstWaiting);
        item.reserve();

        assertEquals(ItemStatus.RESERVED, item.getStatus());
        assertThrows(IllegalStateException.class, () -> item.borrow(secondWaiting));
        item.borrow(firstWaiting);
        assertEquals(ItemStatus.BORROWED, item.getStatus());
    }

    @Test
    void cancellingHoldPassesItToTheNextWaitingMember() {
        item.borrow(borrower);
        item.returnItem(firstWaiting);
        item.cancelHold(secondWaiting);

        assertEquals(ItemStatus.RESERVED, item.getStatus());
        assertThrows(IllegalStateException.class, () -> item.borrow(firstWaiting));
        item.borrow(secondWaiting);
        assertEquals(ItemStatus.BORROWED, item.getStatus());
    }

    @Test
    void cancellingHoldWithoutWaitingMembersMakesItemAvailable() {
        item.borrow(borrower);
        item.returnItem(firstWaiting);
        item.cancelHold(null);

        assertEquals(ItemStatus.AVAILABLE, item.getStatus());
    }
}
