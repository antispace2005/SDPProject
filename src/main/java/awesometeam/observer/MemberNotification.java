package awesometeam.observer;

import awesometeam.domain.LibraryEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Collects successful circulation messages for each affected member. */
public class MemberNotification implements LibraryObserver {
    private final Map<String, List<String>> messages = new HashMap<>();

    /** Creates an empty notification history. */
    public MemberNotification() {
    }

    /** {@inheritDoc} */
    @Override
    public void update(LibraryEvent event) {
        if (event.getType().isFailure()) {
            return;
        }
        messages.computeIfAbsent(event.getMemberId(), memberId -> new ArrayList<>())
                .add(event.getMessage());
    }

    /**
     * Returns an immutable snapshot of a member's messages in publication order.
     *
     * @param memberId the member whose messages to retrieve
     * @return the member's messages, or an empty list if there are none
     */
    public List<String> getMessages(String memberId) {
        return List.copyOf(messages.getOrDefault(memberId, List.of()));
    }
}
