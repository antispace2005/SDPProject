package awesometeam.loanstrategy;

import awesometeam.domain.ItemType;

/** Allows regular members to borrow up to 3 items for 14 days each. */
public class RegularStrategy implements BorrowingStrategy {
    /** Creates the borrowing strategy for regular members. */
    public RegularStrategy() {
    }

    /** {@inheritDoc} */
    @Override
    public boolean canBorrow(int activeLoans, ItemType itemType) {
        return itemType != null && activeLoans >= 0 && activeLoans < getMaxLoans();
    }

    /** {@inheritDoc} */
    @Override
    public int getMaxLoans() {
        return 3;
    }

    /** {@inheritDoc} */
    @Override
    public int getLoanDays() {
        return 14;
    }
}
