package awesometeam.domain;

import awesometeam.itemstate.AvailableState;
import awesometeam.itemstate.ItemState;

import java.util.Objects;

/** A catalog item that delegates circulation operations to its current state. */
public class LibraryItem {
    private final String itemId;
    private final String title;
    private final ItemType type;
    private ItemState state = new AvailableState();

    /**
     * Creates a catalog item in the available state.
     *
     * @param itemId the item's unique identifier
     * @param title the title displayed in the catalog
     * @param type the item's catalog type
     */
    public LibraryItem(String itemId, String title, ItemType type) {
        this.itemId = Objects.requireNonNull(itemId, "itemId");
        this.title = Objects.requireNonNull(title, "title");
        this.type = Objects.requireNonNull(type, "type");
    }

    /** {@return the item's unique identifier} */
    public String getItemId() {
        return itemId;
    }

    /** {@return the item's catalog title} */
    public String getTitle() {
        return title;
    }

    /** {@return the item's catalog type} */
    public ItemType getType() {
        return type;
    }

    /**
     * Borrows this item if its state allows the given member to do so.
     *
     * @param member the borrowing member
     */
    public void borrow(Member member) {
        state.borrow(this, Objects.requireNonNull(member, "member"));
    }

    /**
     * Returns this item and places it on hold if a member is waiting.
     *
     * @param nextMember the next waiting member, or null if nobody is waiting
     */
    public void returnItem(Member nextMember) {
        state.returnItem(this, nextMember);
    }

    /** Checks whether a reservation can be queued for this item. */
    public void reserve() {
        state.reserve(this);
    }

    /**
     * Cancels this item's current hold and advances it to the next waiting member.
     *
     * @param nextMember the next waiting member, or null if nobody is waiting
     */
    public void cancelHold(Member nextMember) {
        state.cancelHold(this, nextMember);
    }

    /**
     * Updates the item's circulation state.
     *
     * @param state the new circulation state
     */
    public void setState(ItemState state) {
        this.state = Objects.requireNonNull(state, "state");
    }

    /** {@return the current state, which can be restored if a circulation operation fails} */
    public ItemState getState() {
        return state;
    }

    /** {@return the current circulation status} */
    public ItemStatus getStatus() {
        return state.getStatus();
    }
}
