package awesometeam.observer;

import awesometeam.domain.LibraryEvent;
import awesometeam.domain.LibraryEventType;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ObserverTest {
    private final LocalDateTime timestamp = LocalDateTime.of(2026, 12, 10, 9, 30);
    private final LibraryEvent borrowed = new LibraryEvent(
            LibraryEventType.LOAN_BORROWED, timestamp, "m1", "b12");
    private final LibraryEvent returned = new LibraryEvent(
            LibraryEventType.LOAN_RETURNED, timestamp.plusDays(1), "m1", "b12");
    private final LibraryEvent ready = new LibraryEvent(
            LibraryEventType.RESERVATION_READY, timestamp.plusDays(1), "m2", "b12");

    @Test
    void publishesToBothObserversInEventOrder() {
        LibraryEventPublisher publisher = new LibraryEventPublisher();
        MemberNotification notifications = new MemberNotification();
        ActivityLog activityLog = new ActivityLog();
        publisher.subscribe(notifications);
        publisher.subscribe(activityLog);

        publisher.publish(borrowed);
        publisher.publish(returned);
        publisher.publish(ready);

        assertEquals(List.of("Member m1 borrowed item b12.", "Member m1 returned item b12."), notifications.getMessages("m1"));
        assertEquals(List.of("Member m2 can pick up reserved item b12."), notifications.getMessages("m2"));
        assertEquals(List.of(), notifications.getMessages("unknown"));
        assertEquals(List.of(
                "2026-12-10T09:30 [LOAN_BORROWED] Member m1 borrowed item b12.",
                "2026-12-11T09:30 [LOAN_RETURNED] Member m1 returned item b12.",
                "2026-12-11T09:30 [RESERVATION_READY] Member m2 can pick up reserved item b12."), activityLog.getLogs());
    }

    @ParameterizedTest
    @CsvSource({
        "BORROW_FAILED_MAX_LOANS, their active loan limit was reached",
        "BORROW_FAILED_ITEM_UNAVAILABLE, it is unavailable",
        "BORROW_FAILED_ITEM_TYPE_NOT_ALLOWED, its type is not allowed",
        "BORROW_FAILED_ITEM_NOT_FOUND, it was not found",
        "BORROW_FAILED_MEMBER_NOT_FOUND, the member was not found"
    })
    void generatesFailureMessagesAndRecordsThemOnlyInTheActivityLog(LibraryEventType type, String reason) {
        LibraryEventPublisher publisher = new LibraryEventPublisher();
        MemberNotification notifications = new MemberNotification();
        ActivityLog activityLog = new ActivityLog();
        publisher.subscribe(notifications);
        publisher.subscribe(activityLog);

        LibraryEvent failed = new LibraryEvent(type, timestamp, "m3", "b47");
        publisher.publish(failed);

        String expectedMessage = "Member m3 could not borrow item b47 because " + reason + ".";
        assertEquals("m3", failed.getMemberId());
        assertEquals("b47", failed.getItemId());
        assertEquals(expectedMessage, failed.getMessage());
        assertEquals(List.of(), notifications.getMessages("m3"));
        assertEquals(List.of("2026-12-10T09:30 [" + type + "] " + expectedMessage), activityLog.getLogs());
    }

    @Test
    void duplicateSubscriptionDoesNotDeliverTwiceAndUnsubscribeStopsDelivery() {
        LibraryEventPublisher publisher = new LibraryEventPublisher();
        List<LibraryEvent> received = new ArrayList<>();
        LibraryObserver observer = received::add;
        publisher.subscribe(observer);
        publisher.subscribe(observer);

        publisher.publish(borrowed);
        publisher.unsubscribe(observer);
        publisher.publish(returned);

        assertEquals(List.of(borrowed), received);
    }

    @Test
    void changesToSubscriptionsDuringDeliveryApplyToTheNextEvent() {
        LibraryEventPublisher publisher = new LibraryEventPublisher();
        List<String> deliveries = new ArrayList<>();
        LibraryObserver second = event -> deliveries.add("second");
        publisher.subscribe(event -> {
            deliveries.add("first");
            publisher.unsubscribe(second);
        });
        publisher.subscribe(second);

        publisher.publish(borrowed);
        publisher.publish(returned);

        assertEquals(List.of("first", "second", "first"), deliveries);
    }

    @Test
    void observersReturnImmutableSnapshots() {
        MemberNotification notifications = new MemberNotification();
        ActivityLog activityLog = new ActivityLog();
        notifications.update(borrowed);
        activityLog.update(borrowed);
        List<String> messages = notifications.getMessages("m1");
        List<String> logs = activityLog.getLogs();

        assertThrows(UnsupportedOperationException.class, messages::clear);
        assertThrows(UnsupportedOperationException.class, () -> logs.remove(0));
        assertThrows(UnsupportedOperationException.class, () -> logs.set(0, "Replacement"));
        assertThrows(UnsupportedOperationException.class, () -> logs.add("External entry"));
        notifications.update(returned);
        activityLog.update(returned);

        assertEquals(1, messages.size());
        assertEquals(1, logs.size());
        assertEquals(2, notifications.getMessages("m1").size());
        assertEquals(2, activityLog.getLogs().size());
    }
}
