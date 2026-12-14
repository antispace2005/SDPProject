package awesometeam.mvc;

import awesometeam.facade.LibraryFacade;
import awesometeam.mvc.LibraryController.CommandInvoker;

public class Main {
    public static void main(String[] args) {
        LibraryView view = new LibraryView();
        LibraryFacade facade = new LibraryFacade();
        CommandInvoker invoker = new CommandInvoker();
        LibraryController controller = new LibraryController(view, facade, invoker);
        controller.start();
    }
}
