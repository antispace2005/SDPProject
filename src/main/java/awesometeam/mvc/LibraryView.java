package awesometeam.mvc;

import awesometeam.domain.LibraryItem;
import awesometeam.domain.Member;
import awesometeam.domain.Loan;
import awesometeam.domain.Reservation;

import java.util.List;
import java.util.Scanner;

public class LibraryView {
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
            System.out.println(describeItem(item));
        }
    }

    public void showMembers(List<Member> members) {
        System.out.println("\n--- Members ---");
        if (members.isEmpty()) {
            System.out.println("No members found.");
            return;
        }
        for (Member member : members) {
            System.out.println(describeMember(member));
        }
    }

    public void showLoans(List<Loan> loans) {
        System.out.println("\n--- Active Loans ---");
        if (loans.isEmpty()) {
            System.out.println("No active loans.");
            return;
        }
        for (Loan loan : loans) {
            System.out.printf("[%s] Member %s, item %s, due %s%n", loan.getLoanId(),
                    loan.getMember().getMemberId(), loan.getItem().getItemId(), loan.getDueDate());
        }
    }

    public void showReservations(List<Reservation> reservations) {
        System.out.println("\n--- Active Reservations ---");
        if (reservations.isEmpty()) {
            System.out.println("No active reservations.");
            return;
        }
        for (Reservation r : reservations) {
            System.out.printf("[%s] Member %s, item %s%n", r.getReservationId(),
                    r.getMember().getMemberId(), r.getItem().getItemId());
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

    static String describeItem(LibraryItem item) {
        return "[%s] %s (%s) - %s".formatted(item.getItemId(), item.getTitle(), item.getType(), item.getStatus());
    }

    static String describeMember(Member member) {
        return "[%s] %s <%s>".formatted(member.getMemberId(), member.getName(), member.getEmail());
    }

    public void showMessage(String msg) {
        System.out.println(msg);
    }
}
