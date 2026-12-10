package awesometeam.domain;

/** Describes the current circulation status of a library item. */
public enum ItemStatus {
    /** The item is available to borrow. */
    AVAILABLE,

    /** The item is on loan. */
    BORROWED,

    /** The item is on hold for a member. */
    RESERVED
}
