package awesometeam.itemstate;

import awesometeam.domain.ItemStatus;
import awesometeam.domain.LibraryItem;
import awesometeam.domain.Member;

/** An item that is currently on loan. */
public class BorrowedState implements ItemState {
    /** Creates a borrowed state. */
    public BorrowedState() {
    }

    /** {@inheritDoc} */
    @Override
    public void borrow(LibraryItem item, Member member) {
        throw new IllegalStateException("The item is already borrowed.");
    }

    /** {@inheritDoc} */
    @Override
    public void returnItem(LibraryItem item, Member nextMember) {
        item.setState(nextMember == null ? new AvailableState() : new ReservedState(nextMember));
    }

    /** {@inheritDoc} */
    @Override
    public void reserve(LibraryItem item) {
        // The circulation service can queue a reservation while the loan is active.
    }

    /** {@inheritDoc} */
    @Override
    public void cancelHold(LibraryItem item, Member nextMember) {
        throw new IllegalStateException("A borrowed item has no hold to cancel.");
    }

    /** {@inheritDoc} */
    @Override
    public ItemStatus getStatus() {
        return ItemStatus.BORROWED;
    }
}
