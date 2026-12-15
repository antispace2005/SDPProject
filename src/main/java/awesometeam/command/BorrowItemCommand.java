package awesometeam.command;

import awesometeam.domain.Loan;
import awesometeam.facade.LibraryFacade;

import java.util.Objects;

public class BorrowItemCommand implements Command {
    private final LibraryFacade facade;
    private final String memberId;
    private final String itemId;

    public BorrowItemCommand(LibraryFacade facade, String memberId, String itemId) {
        this.facade = Objects.requireNonNull(facade, "facade");
        this.memberId = Objects.requireNonNull(memberId, "memberId");
        this.itemId = Objects.requireNonNull(itemId, "itemId");
    }

    /** {@inheritDoc} */
    @Override
    public String execute() {
        if (memberId.isBlank() || itemId.isBlank()) {
            return "Member ID and item ID are required.";
        }
        try {
            Loan loan = facade.borrowItem(memberId, itemId);
            if (loan == null) {
                return "Unable to borrow item: member %s or item %s was not found.".formatted(memberId, itemId);
            }
            return "Borrowed item %s for member %s (Loan ID: %s, due %s)."
                    .formatted(loan.getItem().getItemId(), loan.getMember().getMemberId(),
                            loan.getLoanId(), loan.getDueDate());
        } catch (IllegalStateException failure) {
            return failure.getMessage();
        }
    }
}
