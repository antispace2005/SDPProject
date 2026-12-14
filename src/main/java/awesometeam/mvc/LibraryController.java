package awesometeam.mvc;

import awesometeam.domain.ItemType;
import awesometeam.facade.LibraryFacade;
import awesometeam.facade.LibraryFacade.LibraryItem;
import awesometeam.facade.LibraryFacade.Member;
import awesometeam.facade.LibraryFacade.Loan;
import awesometeam.facade.LibraryFacade.Reservation;

import java.util.Locale;

public class LibraryController {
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
                    String input = view.readLine("Type (Book/Magazine): ");
                    ItemType type;
                    try {
                        type = ItemType.valueOf(input.toUpperCase(Locale.ROOT));
                    } catch (IllegalArgumentException e) {
                        view.showMessage("Invalid item type. Choose Book or Magazine.");
                        break;
                    }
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
        facade.addItem("I1", "Clean Code", ItemType.BOOK);
        facade.addItem("I2", "Design Patterns", ItemType.BOOK);
        facade.addItem("I3", "Discrete Mathematics", ItemType.BOOK);
        facade.registerMember("M1", "Abdalrahman", "abdalrahman@example.com", "Student");
        facade.registerMember("M2", "Sara", "sara@example.com", "Faculty");
    }

    interface Command {
        String execute();
    }

    static class CommandInvoker {
        public String run(Command command) {
            if (command == null) {
                return "No command provided.";
            }
            return command.execute();
        }
    }
}
