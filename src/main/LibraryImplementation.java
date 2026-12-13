package library;

import java.util.*;

// ==================== Command Interface & Invoker ====================
interface Command {
    String execute();
}

class CommandInvoker {
    public String run(Command command) {
        if (command == null) {
            return "No command provided.";
        }
        return command.execute();
    }
}

// ==================== Domain Models & Subsystems ====================
class LibraryItem {
    private final String id;
    private final String title;
    private final String type;
    private boolean available = true;

    public LibraryItem(String id, String title, String type) {
        this.id = id;
        this.title = title;
        this.type = type;
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getType() { return type; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }

    @Override
    public String toString() {
        return String.format("[%s] %s (%s) - %s", id, title, type, available ? "Available" : "Unavailable");
    }
}

class Member {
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

class Loan {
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

class Reservation {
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

class LibraryCatalog {
    private final Map<String, LibraryItem> items = new LinkedHashMap<>();

    public void addItem(LibraryItem item) {
        items.put(item.getId(), item);
    }

    public LibraryItem findById(String itemId) {
        return items.get(itemId);
    }

    public List<LibraryItem> search(String keyword) {
        String q = keyword == null ? "" : keyword.toLowerCase();
        List<LibraryItem> result = new ArrayList<>();
        for (LibraryItem item : items.values()) {
            if (item.getTitle().toLowerCase().contains(q)
                    || item.getType().toLowerCase().contains(q)
                    || item.getId().toLowerCase().contains(q)) {
                result.add(item);
            }
        }
        return result;
    }

    public List<LibraryItem> getAll() {
        return new ArrayList<>(items.values());
    }
}

class MemberRegistry {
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

class CirculationService {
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

class MemberNotification {
    private final Map<String, List<String>> notificationsByMember = new HashMap<>();

    public void notifyMember(String memberId, String message) {
        notificationsByMember.computeIfAbsent(memberId, k -> new ArrayList<>()).add(message);
    }

    public List<String> getNotifications(String memberId) {
        return new ArrayList<>(notificationsByMember.getOrDefault(memberId, Collections.emptyList()));
    }
}

class ActivityLog {
    private final List<String> logs = new ArrayList<>();

    public void addLog(String entry) {
        logs.add(entry);
    }

    public List<String> getLogs() {
        return new ArrayList<>(logs);
    }
}

// ==================== LibraryFacade ====================
class LibraryFacade {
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

    public LibraryItem addItem(String id, String title, String type) {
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
}

// ==================== MVC (UI & Control) ====================
class LibraryView {
    private final Scanner scanner = new Scanner(System.in);

    public void showMenu() {
        System.out.println("\n=== Library Management Menu ===");
        System.out.println("1. Show All Items");
        System.out.println("2. Search Items");
        System.out.println("3. Add Item");
        System.out.println("4. Register Member");
        System.out.println("5. Show All Members");
        System.out.println("6. Borrow Item");
        System.out.println("7. Return Item");
        System.out.println("8. Reserve Item");
        System.out.println("9. Cancel Reservation");
        System.out.println("10. Show Active Loans");
        System.out.println("11. Show Active Reservations");
        System.out.println("12. Show Member Notifications");
        System.out.println("13. Show Activity Logs");
        System.out.println("0. Exit");
        System.out.print("Choose an option: ");
    }

    public String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    public void showItems(List<LibraryItem> items) {
        System.out.println("\n--- Items ---");
        if (items.isEmpty()) {
            System.out.println("No items found.");
            return;
        }
        for (LibraryItem item : items) {
            System.out.println(item);
        }
    }

    public void showMembers(List<Member> members) {
        System.out.println("\n--- Members ---");
        if (members.isEmpty()) {
            System.out.println("No members found.");
            return;
        }
        for (Member member : members) {
            System.out.println(member);
        }
    }

    public void showLoans(List<Loan> loans) {
        System.out.println("\n--- Active Loans ---");
        if (loans.isEmpty()) {
            System.out.println("No active loans.");
            return;
        }
        for (Loan loan : loans) {
            System.out.println(loan);
        }
    }

    public void showReservations(List<Reservation> reservations) {
        System.out.println("\n--- Active Reservations ---");
        if (reservations.isEmpty()) {
            System.out.println("No active reservations.");
            return;
        }
        for (Reservation r : reservations) {
            System.out.println(r);
        }
    }

    public void showNotifications(List<String> messages) {
        System.out.println("\n--- Notifications ---");
        if (messages.isEmpty()) {
            System.out.println("No notifications.");
            return;
        }
        for (String msg : messages) {
            System.out.println("- " + msg);
        }
    }

    public void showLogiLogs(List<String> logs) {
        System.out.println("\n--- Activity Logs ---");
        if (logs.isEmpty()) {
            System.out.println("No logs recorded.");
            return;
        }
        for (String log : logs) {
            System.out.println(log);
        }
    }

    public void showMessage(String msg) {
        System.out.println(msg);
    }
}

class LibraryController {
    private final LibraryView view;
    private final LibraryFacade facade;
    private final CommandInvoker invoker;

    public LibraryController(LibraryView view, LibraryFacade facade, CommandInvoker invoker) {
        this.view = view;
        this.facade = facade;
        this.invoker = invoker;
    }

    public void start() {
        loadSampleData();
        boolean running = true;
        while (running) {
            view.showMenu();
            String choice = view.readLine("");
            switch (choice) {
                case "1":
                    view.showItems(facade.getAllItems());
                    break;
                case "2": {
                    String kw = view.readLine("Enter keyword: ");
                    view.showItems(facade.searchItems(kw));
                    break;
                }
                case "3": {
                    String id = view.readLine("Item ID: ");
                    String title = view.readLine("Title: ");
                    String type = view.readLine("Type (Book/Journal/etc.): ");
                    LibraryItem item = facade.addItem(id, title, type);
                    view.showMessage("Added: " + item);
                    break;
                }
                case "4": {
                    String id = view.readLine("Member ID: ");
                    String name = view.readLine("Name: ");
                    String email = view.readLine("Email: ");
                    String type = view.readLine("Type (Student/Faculty/Guest): ");
                    Member m = facade.registerMember(id, name, email, type);
                    view.showMessage("Registered: " + m);
                    break;
                }
                case "5":
                    view.showMembers(facade.getAllMembers());
                    break;
                case "6": {
                    String memberId = view.readLine("Member ID: ");
                    String itemId = view.readLine("Item ID: ");
                    Loan loan = facade.borrowItem(memberId, itemId);
                    view.showMessage(loan != null ? "Borrowed successfully: " + loan : "Unable to borrow item.");
                    break;
                }
                case "7": {
                    String loanId = view.readLine("Loan ID: ");
                    facade.returnItem(loanId);
                    view.showMessage("Return operation processed for " + loanId);
                    break;
                }
                case "8": {
                    String memberId = view.readLine("Member ID: ");
                    String itemId = view.readLine("Item ID: ");
                    Reservation res = facade.reserveItem(memberId, itemId);
                    view.showMessage(res != null ? "Reserved successfully: " + res : "Unable to reserve item.");
                    break;
                }
                case "9": {
                    String resId = view.readLine("Reservation ID: ");
                    facade.cancelReservation(resId);
                    view.showMessage("Cancel reservation processed for " + resId);
                    break;
                }
                case "10":
                    view.showLoans(facade.getActiveLoans());
                    break;
                case "11":
                    view.showReservations(facade.getActiveReservations());
                    break;
                case "12": {
                    String memberId = view.readLine("Member ID: ");
                    view.showNotifications(facade.getNotifications(memberId));
                    break;
                }
                case "13":
                    view.showLogiLogs(facade.getActivityLog());
                    break;
                case "0":
                    running = false;
                    view.showMessage("Exiting system. Goodbye!");
                    break;
                default:
                    view.showMessage("Invalid choice. Please try again.");
            }
        }
    }

    private void loadSampleData() {
        facade.addItem("I1", "Clean Code", "Book");
        facade.addItem("I2", "Design Patterns", "Book");
        facade.addItem("I3", "Discrete Mathematics", "Book");
        facade.registerMember("M1", "Abdalrahman", "abdalrahman@example.com", "Student");
        facade.registerMember("M2", "Sara", "sara@example.com", "Faculty");
    }
}

public class Main {
    public static void main(String[] args) {
        LibraryView view = new LibraryView();
        LibraryFacade facade = new LibraryFacade();
        CommandInvoker invoker = new CommandInvoker();
        LibraryController controller = new LibraryController(view, facade, invoker);
        controller.start();
    }
}