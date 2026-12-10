package awesometeam.itemstate;

import awesometeam.domain.ItemStatus;
import awesometeam.domain.LibraryItem;
import awesometeam.domain.Member;

/** An item that any eligible member can borrow. */
public class AvailableState implements ItemState {
    /** Creates an available state. */
    public AvailableState() {
    }

    /** {@inheritDoc} */
    @Override
    public void borrow(LibraryItem item, Member member) {
        item.setState(new BorrowedState());
    }

    /** {@inheritDoc} */
    @Override
    public void returnItem(LibraryItem item, Member nextMember) {
        throw new IllegalStateException("An available item cannot be returned.");
    }

    /** {@inheritDoc} */
    @Override
    public void reserve(LibraryItem item) {
        throw new IllegalStateException("An available item can be borrowed immediately.");
    }

    /** {@inheritDoc} */
    @Override
    public void cancelHold(LibraryItem item, Member nextMember) {
        throw new IllegalStateException("An available item has no hold to cancel.");
    }

    /** {@inheritDoc} */
    @Override
    public ItemStatus getStatus() {
        return ItemStatus.AVAILABLE;
    }
}
