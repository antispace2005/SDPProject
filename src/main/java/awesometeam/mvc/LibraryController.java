package awesometeam.mvc;

import awesometeam.command.BorrowItemCommand;
import awesometeam.command.CancelReservationCommand;
import awesometeam.command.Command;
import awesometeam.command.ReserveItemCommand;
import awesometeam.command.ReturnItemCommand;
import awesometeam.domain.ItemType;
import awesometeam.domain.LibraryItem;
import awesometeam.domain.Member;
import awesometeam.facade.LibraryFacade;

import java.io.IOException;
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
                    try {
                        LibraryItem item = facade.addItem(id, title, type);
                        view.showMessage("Added: " + LibraryView.describeItem(item));
                    } catch (IOException | IllegalArgumentException e) {
                        view.showMessage("Unable to add item. " + e.getMessage());
                    }
                    break;
                }
                case "4": {
                    String id = view.readLine("Member ID: ");
                    String name = view.readLine("Name: ");
                    String email = view.readLine("Email: ");
                    String type = view.readLine("Strategy (Regular/Premium/Teaching_Assistant): ");
                    try {
                        Member member = facade.registerMember(id, name, email, type);
                        view.showMessage("Registered: " + LibraryView.describeMember(member));
                    } catch (IOException | IllegalArgumentException e) {
                        view.showMessage("Unable to register member. " + e.getMessage());
                    }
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

    static class CommandInvoker {
        public String run(Command command) {
            if (command == null) {
                return "No command provided.";
            }
            return command.execute();
        }
    }
}
