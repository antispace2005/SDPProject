package awesometeam.loanstrategy;

import awesometeam.domain.ItemType;

/** Defines a member's borrowing eligibility, loan limit, and loan duration. */
public interface BorrowingStrategy {
    /**
     * Checks whether a member may borrow an item of the given type.
     *
     * @param activeLoans the number of loans the member currently has
     * @param itemType the catalog type of the item
     * @return whether the member can borrow the item
     */
    boolean canBorrow(int activeLoans, ItemType itemType);

    /** {@return the maximum number of simultaneous loans} */
    int getMaxLoans();

    /** {@return the loan duration in days} */
    int getLoanDays();
}
