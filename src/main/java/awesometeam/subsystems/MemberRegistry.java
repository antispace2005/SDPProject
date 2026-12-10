package awesometeam.subsystems;

import awesometeam.domain.Member;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Stores registered library members by ID. */
public class MemberRegistry {
    private final Map<String, Member> members = new LinkedHashMap<>();

    /** Creates an empty member registry. */
    public MemberRegistry() {
    }

    /**
     * Adds a member to the registry.
     *
     * @param member the member to add
     * @throws IllegalArgumentException if the ID already exists
     */
    public void addMember(Member member) {
        Objects.requireNonNull(member, "member");
        if (members.putIfAbsent(member.getMemberId(), member) != null) {
            throw new IllegalArgumentException("Member ID already exists: " + member.getMemberId());
        }
    }

    /**
     * Looks up a member by their exact ID.
     *
     * @param memberId the member ID
     * @return the matching member, or null if no member has that ID
     */
    public Member findMember(String memberId) {
        return members.get(Objects.requireNonNull(memberId, "memberId"));
    }

    /** {@return an immutable snapshot of registered members in insertion order} */
    public List<Member> getAllMembers() {
        return List.copyOf(members.values());
    }
}
