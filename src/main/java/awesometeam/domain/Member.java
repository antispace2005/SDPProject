package awesometeam.domain;

import awesometeam.loanstrategy.BorrowingStrategy;

import java.util.Objects;

/** Identifies a registered library member. */
public class Member {
    private final String memberId;
    private final String name;
    private final String email;
    private BorrowingStrategy strategy;

    /**
     * Creates a member whose borrowing strategy can be assigned later.
     *
     * @param memberId the member's unique identifier
     * @param name the member's display name
     * @param email the member's email address
     */
    public Member(String memberId, String name, String email) {
        this.memberId = Objects.requireNonNull(memberId, "memberId");
        this.name = Objects.requireNonNull(name, "name");
        this.email = Objects.requireNonNull(email, "email");
    }

    /**
     * Creates a member with a borrowing strategy.
     *
     * @param memberId the member's unique identifier
     * @param name the member's display name
     * @param email the member's email address
     * @param strategy the member's initial borrowing strategy
     */
    public Member(String memberId, String name, String email, BorrowingStrategy strategy) {
        this(memberId, name, email);
        this.strategy = Objects.requireNonNull(strategy, "strategy");
    }

    /** {@return the member's unique identifier} */
    public String getMemberId() {
        return memberId;
    }

    /** {@return the member's display name} */
    public String getName() {
        return name;
    }

    /** {@return the member's email address} */
    public String getEmail() {
        return email;
    }

    /** {@return the borrowing strategy, or null if none has been assigned} */
    public BorrowingStrategy getStrategy() {
        return strategy;
    }

    /**
     * Changes the borrowing strategy for this member.
     *
     * @param strategy the new borrowing strategy
     */
    public void setStrategy(BorrowingStrategy strategy) {
        this.strategy = Objects.requireNonNull(strategy, "strategy");
    }
}
