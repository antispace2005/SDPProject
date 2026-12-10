package awesometeam.itemstate;

import awesometeam.domain.ItemStatus;
import awesometeam.domain.LibraryItem;
import awesometeam.domain.Member;

import java.util.Objects;

/** An item held for a specific member. */
public class ReservedState implements ItemState {
    private final Member reservedFor;

    /**
     * Creates a hold for the given member.
     *
     * @param reservedFor the member entitled to borrow the item
     */
    public ReservedState(Member reservedFor) {
        this.reservedFor = Objects.requireNonNull(reservedFor, "reservedFor");
    }

    /** {@inheritDoc} */
    @Override
    public void borrow(LibraryItem item, Member member) {
        if (!reservedFor.getMemberId().equals(member.getMemberId())) {
            throw new IllegalStateException("The item is reserved for another member.");
        }
        item.setState(new BorrowedState());
    }

    /** {@inheritDoc} */
    @Override
    public void returnItem(LibraryItem item, Member nextMember) {
        throw new IllegalStateException("A reserved item cannot be returned.");
    }

    /** {@inheritDoc} */
    @Override
    public void reserve(LibraryItem item) {
        // The circulation service can queue another reservation behind the current hold.
    }

    /** {@inheritDoc} */
    @Override
    public void cancelHold(LibraryItem item, Member nextMember) {
        item.setState(nextMember == null ? new AvailableState() : new ReservedState(nextMember));
    }

    /** {@inheritDoc} */
    @Override
    public ItemStatus getStatus() {
        return ItemStatus.RESERVED;
    }
}
