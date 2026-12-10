package awesometeam.observer;

import awesometeam.domain.LibraryEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Dispatches circulation events synchronously in subscription order. */
public class LibraryEventPublisher {
    private final List<LibraryObserver> observers = new ArrayList<>();

    /** Creates a publisher with no subscribers. */
    public LibraryEventPublisher() {
    }

    /**
     * Subscribes an observer once.
     *
     * @param observer the observer to subscribe
     */
    public void subscribe(LibraryObserver observer) {
        Objects.requireNonNull(observer, "observer");
        if (!observers.contains(observer)) {
            observers.add(observer);
        }
    }

    /**
     * Removes an observer from future publications.
     *
     * @param observer the observer to unsubscribe
     */
    public void unsubscribe(LibraryObserver observer) {
        observers.remove(observer);
    }

    /**
     * Delivers an event to the observers subscribed when publication starts.
     *
     * @param event the event to publish
     */
    public void publish(LibraryEvent event) {
        Objects.requireNonNull(event, "event");
        for (LibraryObserver observer : List.copyOf(observers)) {
            observer.update(event);
        }
    }
}
