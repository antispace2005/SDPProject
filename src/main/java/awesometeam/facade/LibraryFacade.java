package awesometeam.facade;

import awesometeam.domain.ItemType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class LibraryFacade {
    private final LibraryCatalog catalog;
    private final MemberRegistry memberRegistry;
    private final CirculationService circulationService;
    private final MemberNotification notifications;
    private final ActivityLog activityLog;

    public LibraryFacade() {
        this.catalog = new LibraryCatalog();
        this.memberRegistry = new MemberRegistry();
        this.circulationService = new CirculationService();
        this.notifications = new MemberNotification();
        this.activityLog = new ActivityLog();
    }

    public Loan borrowItem(String memberId, String itemId) {
        Loan loan = circulationService.borrow(catalog, memberRegistry, memberId, itemId);
        if (loan != null) {
            activityLog.addLog("Borrowed item " + itemId + " by member " + memberId + " (Loan: " + loan.getLoanId() + ")");
            notifications.notifyMember(memberId, "You borrowed item: " + itemId);
        } else {
            activityLog.addLog("Failed borrow attempt for item " + itemId + " by member " + memberId);
        }
        return loan;
    }

    public void returnItem(String loanId) {
        boolean ok = circulationService.returnItem(catalog, loanId);
        if (ok) {
            activityLog.addLog("Returned loan: " + loanId);
        } else {
            activityLog.addLog("Failed return attempt for loan: " + loanId);
        }
    }

    public Reservation reserveItem(String memberId, String itemId) {
        Reservation res = circulationService.reserve(catalog, memberRegistry, memberId, itemId);
        if (res != null) {
            activityLog.addLog("Reserved item " + itemId + " by member " + memberId + " (Res: " + res.getReservationId() + ")");
            notifications.notifyMember(memberId, "You reserved item: " + itemId);
        } else {
            activityLog.addLog("Failed reservation attempt for item " + itemId + " by member " + memberId);
        }
        return res;
    }

    public void cancelReservation(String reservationId) {
        boolean ok = circulationService.cancelReservation(reservationId);
        if (ok) {
            activityLog.addLog("Cancelled reservation: " + reservationId);
        } else {
            activityLog.addLog("Failed cancel reservation attempt: " + reservationId);
        }
    }

    public Member registerMember(String id, String name, String email, String type) {
        Member member = new Member(id, name, email, type);
        memberRegistry.register(member);
        activityLog.addLog("Registered member: " + id + " (" + name + ")");
        notifications.notifyMember(id, "Welcome to the library, " + name + "!");
        return member;
    }

    public LibraryItem addItem(String id, String title, ItemType type) {
        LibraryItem item = new LibraryItem(id, title, type);
        catalog.addItem(item);
        activityLog.addLog("Added item: " + id + " (" + title + ")");
        return item;
    }

    public List<LibraryItem> searchItems(String keyword) {
        return catalog.search(keyword);
    }

    public List<LibraryItem> getAllItems() {
        return catalog.getAll();
    }

    public List<Member> getAllMembers() {
        return memberRegistry.getAll();
    }

    public List<Loan> getActiveLoans() {
        return circulationService.getActiveLoans();
    }

    public List<Reservation> getActiveReservations() {
        return circulationService.getActiveReservations();
    }

    public List<String> getNotifications(String memberId) {
        return notifications.getNotifications(memberId);
    }

    public List<String> getActivityLog() {
        return activityLog.getLogs();
    }

    public static class LibraryItem {
        private final String id;
        private final String title;
        private final ItemType type;
        private boolean available = true;

        public LibraryItem(String id, String title, ItemType type) {
            this.id = id;
            this.title = title;
            this.type = Objects.requireNonNull(type, "type");
        }

        public String getId() { return id; }
        public String getTitle() { return title; }
        public ItemType getType() { return type; }
        public boolean isAvailable() { return available; }
        public void setAvailable(boolean available) { this.available = available; }

        @Override
        public String toString() {
            return String.format("[%s] %s (%s) - %s", id, title, type, available ? "Available" : "Unavailable");
        }
    }

    public static class Member {
        private final String id;
        private final String name;
        private final String email;
        private final String type;

        public Member(String id, String name, String email, String type) {
            this.id = id;
            this.name = name;
            this.email = email;
            this.type = type;
        }

        public String getId() { return id; }
        public String getName() { return name; }

        @Override
        public String toString() {
            return String.format("[%s] %s <%s> (%s)", id, name, email, type);
        }
    }

    public static class Loan {
        private final String loanId;
        private final String memberId;
        private final String itemId;

        public Loan(String loanId, String memberId, String itemId) {
            this.loanId = loanId;
            this.memberId = memberId;
            this.itemId = itemId;
        }

        public String getLoanId() { return loanId; }
        public String getMemberId() { return memberId; }
        public String getItemId() { return itemId; }

        @Override
        public String toString() {
            return String.format("Loan{id='%s', member='%s', item='%s'}", loanId, memberId, itemId);
        }
    }

    public static class Reservation {
        private final String reservationId;
        private final String memberId;
        private final String itemId;

        public Reservation(String reservationId, String memberId, String itemId) {
            this.reservationId = reservationId;
            this.memberId = memberId;
            this.itemId = itemId;
        }

        public String getReservationId() { return reservationId; }
        public String getMemberId() { return memberId; }
        public String getItemId() { return itemId; }

        @Override
        public String toString() {
            return String.format("Reservation{id='%s', member='%s', item='%s'}", reservationId, memberId, itemId);
        }
    }

    private static class LibraryCatalog {
        private final Map<String, LibraryItem> items = new LinkedHashMap<>();

        public void addItem(LibraryItem item) {
            items.put(item.getId(), item);
        }

        public LibraryItem findById(String itemId) {
            return items.get(itemId);
        }

        public List<LibraryItem> search(String keyword) {
            String q = keyword == null ? "" : keyword.toLowerCase(Locale.ROOT);
            List<LibraryItem> result = new ArrayList<>();
            for (LibraryItem item : items.values()) {
                if (item.getTitle().toLowerCase(Locale.ROOT).contains(q)
                        || item.getType().name().toLowerCase(Locale.ROOT).contains(q)
                        || item.getId().toLowerCase(Locale.ROOT).contains(q)) {
                    result.add(item);
                }
            }
            return result;
        }

        public List<LibraryItem> getAll() {
            return new ArrayList<>(items.values());
        }
    }

    private static class MemberRegistry {
        private final Map<String, Member> members = new LinkedHashMap<>();

        public void register(Member member) {
            members.put(member.getId(), member);
        }

        public Member findById(String memberId) {
            return members.get(memberId);
        }

        public List<Member> getAll() {
            return new ArrayList<>(members.values());
        }
    }

    private static class CirculationService {
        private final Map<String, Loan> activeLoans = new LinkedHashMap<>();
        private final Map<String, Reservation> activeReservations = new LinkedHashMap<>();
        private int loanCounter = 1;
        private int reservationCounter = 1;

        public Loan borrow(LibraryCatalog catalog, MemberRegistry registry, String memberId, String itemId) {
            Member member = registry.findById(memberId);
            LibraryItem item = catalog.findById(itemId);
            if (member == null || item == null || !item.isAvailable()) {
                return null;
            }
            item.setAvailable(false);
            String id = "L" + (loanCounter++);
            Loan loan = new Loan(id, memberId, itemId);
            activeLoans.put(id, loan);
            return loan;
        }

        public boolean returnItem(LibraryCatalog catalog, String loanId) {
            Loan loan = activeLoans.remove(loanId);
            if (loan == null) {
                return false;
            }
            LibraryItem item = catalog.findById(loan.getItemId());
            if (item != null) {
                item.setAvailable(true);
            }
            return true;
        }

        public Reservation reserve(LibraryCatalog catalog, MemberRegistry registry, String memberId, String itemId) {
            Member member = registry.findById(memberId);
            LibraryItem item = catalog.findById(itemId);
            if (member == null || item == null) {
                return null;
            }
            String id = "R" + (reservationCounter++);
            Reservation reservation = new Reservation(id, memberId, itemId);
            activeReservations.put(id, reservation);
            return reservation;
        }

        public boolean cancelReservation(String reservationId) {
            return activeReservations.remove(reservationId) != null;
        }

        public List<Loan> getActiveLoans() {
            return new ArrayList<>(activeLoans.values());
        }

        public List<Reservation> getActiveReservations() {
            return new ArrayList<>(activeReservations.values());
        }
    }

    private static class MemberNotification {
        private final Map<String, List<String>> notificationsByMember = new HashMap<>();

        public void notifyMember(String memberId, String message) {
            notificationsByMember.computeIfAbsent(memberId, k -> new ArrayList<>()).add(message);
        }

        public List<String> getNotifications(String memberId) {
            return new ArrayList<>(notificationsByMember.getOrDefault(memberId, Collections.emptyList()));
        }
    }

    private static class ActivityLog {
        private final List<String> logs = new ArrayList<>();

        public void addLog(String entry) {
            logs.add(entry);
        }

        public List<String> getLogs() {
            return new ArrayList<>(logs);
        }
    }
}
