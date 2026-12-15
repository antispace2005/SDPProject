package awesometeam.command;

import awesometeam.facade.LibraryFacade;

import java.util.Objects;

public class ReturnItemCommand implements Command {
    private final LibraryFacade facade;
    private final String loanId;

    public ReturnItemCommand(LibraryFacade facade, String loanId) {
        this.facade = Objects.requireNonNull(facade, "facade");
        this.loanId = Objects.requireNonNull(loanId, "loanId");
    }

    /** {@inheritDoc} */
    @Override
    public String execute() {
        if (loanId.isBlank()) {
            return "Loan ID is required.";
        }
        try {
            facade.returnItem(loanId);
            return "Returned loan %s.".formatted(loanId);
        } catch (IllegalStateException failure) {
            return failure.getMessage();
        }
    }
}
