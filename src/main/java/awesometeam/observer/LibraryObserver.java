package awesometeam.observer;

import awesometeam.domain.LibraryEvent;

/** Receives circulation events from the library event publisher. */
@FunctionalInterface
public interface LibraryObserver {
    /**
     * Handles a published circulation event.
     *
     * @param event the circulation event to handle
     */
    void update(LibraryEvent event);
}
