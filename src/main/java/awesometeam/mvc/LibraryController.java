package awesometeam.mvc;

import awesometeam.command.BorrowItemCommand;
import awesometeam.command.CancelReservationCommand;
import awesometeam.command.Command;
import awesometeam.command.ReserveItemCommand;
import awesometeam.command.ReturnItemCommand;
import awesometeam.domain.ItemType;
import awesometeam.facade.LibraryFacade;
import awesometeam.facade.LibraryFacade.LibraryItem;
import awesometeam.facade.LibraryFacade.Member;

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
                case "6":
                    runCommand(new BorrowItemCommand());
                    break;
                case "7":
                    runCommand(new ReturnItemCommand());
                    break;
                case "8":
                    runCommand(new ReserveItemCommand());
                    break;
                case "9":
                    runCommand(new CancelReservationCommand());
                    break;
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

    private void runCommand(Command command) {
        try {
            view.showMessage(invoker.run(command));
        } catch (UnsupportedOperationException e) {
            view.showMessage(e.getMessage());
        }
    }

    private void loadSampleData() {
        facade.addItem("I1", "Clean Code", ItemType.BOOK);
        facade.addItem("I2", "Design Patterns", ItemType.BOOK);
        facade.addItem("I3", "Discrete Mathematics", ItemType.BOOK);
        facade.registerMember("M1", "Abdalrahman", "abdalrahman@example.com", "Student");
        facade.registerMember("M2", "Sara", "sara@example.com", "Faculty");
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
