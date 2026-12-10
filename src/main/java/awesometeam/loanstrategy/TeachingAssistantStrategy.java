package awesometeam.loanstrategy;

import awesometeam.domain.ItemType;

/** Allows teaching assistants to borrow up to 10 items for 30 days each. */
public class TeachingAssistantStrategy implements BorrowingStrategy {
    /** Creates the borrowing strategy for teaching assistants. */
    public TeachingAssistantStrategy() {
    }

    /** {@inheritDoc} */
    @Override
    public boolean canBorrow(int activeLoans, ItemType itemType) {
        return itemType != null && activeLoans >= 0 && activeLoans < getMaxLoans();
    }

    /** {@inheritDoc} */
    @Override
    public int getMaxLoans() {
        return 10;
    }

    /** {@inheritDoc} */
    @Override
    public int getLoanDays() {
        return 30;
    }
}
