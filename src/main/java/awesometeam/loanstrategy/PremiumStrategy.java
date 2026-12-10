package awesometeam.loanstrategy;

import awesometeam.domain.ItemType;

/** Allows premium members to borrow up to 5 items for 21 days each. */
public class PremiumStrategy implements BorrowingStrategy {
    /** Creates the borrowing strategy for premium members. */
    public PremiumStrategy() {
    }

    /** {@inheritDoc} */
    @Override
    public boolean canBorrow(int activeLoans, ItemType itemType) {
        return itemType != null && activeLoans >= 0 && activeLoans < getMaxLoans();
    }

    /** {@inheritDoc} */
    @Override
    public int getMaxLoans() {
        return 5;
    }

    /** {@inheritDoc} */
    @Override
    public int getLoanDays() {
        return 21;
    }
}
