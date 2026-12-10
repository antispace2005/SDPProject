package awesometeam.observer;

import awesometeam.domain.LibraryEvent;

import java.util.ArrayList;
import java.util.List;

/** Records successful and failed circulation events in an append-only log. */
public class ActivityLog implements LibraryObserver {
    private final AppendOnlyEntries logs = new AppendOnlyEntries();

    /** Creates an empty activity log. */
    public ActivityLog() {
    }

    /** {@inheritDoc} */
    @Override
    public void update(LibraryEvent event) {
        logs.append("%s [%s] %s".formatted(
                event.getTimestamp(), event.getType(), event.getMessage()));
    }

    /** {@return an immutable snapshot of all entries in publication order} */
    public List<String> getLogs() {
        return logs.snapshot();
    }

    private static final class AppendOnlyEntries {
        private final List<String> entries = new ArrayList<>();

        void append(String entry) {
            entries.add(entry);
        }

        List<String> snapshot() {
            return List.copyOf(entries);
        }
    }
}
