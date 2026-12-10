package awesometeam.itemstate;

import awesometeam.domain.ItemStatus;
import awesometeam.domain.LibraryItem;
import awesometeam.domain.Member;

/** Defines the circulation operations allowed in a library item's current state. */
public interface ItemState {
    /**
     * Borrows the item for the given member.
     *
     * @param item the item to borrow
     * @param member the member borrowing the item
     * @throws IllegalStateException if the member cannot borrow the item in this state
     */
    void borrow(LibraryItem item, Member member);

    /**
     * Returns the item and places it on hold if a member is waiting.
     *
     * @param item the item being returned
     * @param nextMember the next waiting member, or null if nobody is waiting
     * @throws IllegalStateException if the item is not borrowed
     */
    void returnItem(LibraryItem item, Member nextMember);

    /**
     * Checks whether a reservation can be queued without changing the item's state.
     *
     * @param item the item to reserve
     * @throws IllegalStateException if the item is available to borrow
     */
    void reserve(LibraryItem item);

    /**
     * Cancels the current hold and passes it to the next waiting member, if any.
     *
     * @param item the item whose hold is being cancelled
     * @param nextMember the next waiting member, or null if nobody is waiting
     * @throws IllegalStateException if the item has no current hold
     */
    void cancelHold(LibraryItem item, Member nextMember);

    /**
     * Returns the circulation status for this state.
     *
     * @return the item's circulation status
     */
    ItemStatus getStatus();
}
