package awesometeam.domain;

import java.time.LocalDate;
import java.util.Objects;

/** Records an item's loan to a member, including its due date and current status. */
public class Loan {
    private final String loanId;
    private final Member member;
    private final LibraryItem item;
    private final LocalDate borrowDate;
    private final LocalDate dueDate;
    private boolean active = true;

    /**
     * Creates an active loan.
     *
     * @param loanId the unique loan identifier
     * @param member the member borrowing the item
     * @param item the item being borrowed
     * @param borrowDate the date the loan starts
     * @param dueDate the date the item is due
     * @throws IllegalArgumentException if the due date precedes the borrow date
     */
    public Loan(String loanId, Member member, LibraryItem item, LocalDate borrowDate, LocalDate dueDate) {
        this.loanId = Objects.requireNonNull(loanId, "loanId");
        this.member = Objects.requireNonNull(member, "member");
        this.item = Objects.requireNonNull(item, "item");
        this.borrowDate = Objects.requireNonNull(borrowDate, "borrowDate");
        this.dueDate = Objects.requireNonNull(dueDate, "dueDate");

        if (this.dueDate.isBefore(this.borrowDate)) {
            throw new IllegalArgumentException("The due date cannot precede the borrow date.");
        }
    }

    /** {@return the unique loan identifier} */
    public String getLoanId() {
        return loanId;
    }

    /** {@return the member borrowing the item} */
    public Member getMember() {
        return member;
    }

    /** {@return the borrowed item} */
    public LibraryItem getItem() {
        return item;
    }

    /** {@return the date the loan started} */
    public LocalDate getBorrowDate() {
        return borrowDate;
    }

    /** {@return the date the item is due} */
    public LocalDate getDueDate() {
        return dueDate;
    }

    /** {@return whether the loan is active} */
    public boolean isActive() {
        return active;
    }

    /** Marks the loan inactive. Repeated calls leave it inactive. */
    public void deactivate() {
        active = false;
    }
}
