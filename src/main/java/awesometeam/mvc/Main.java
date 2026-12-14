package awesometeam.mvc;

import awesometeam.facade.LibraryFacade;
import awesometeam.mvc.LibraryController.CommandInvoker;
import awesometeam.subsystems.LibraryDataStore;

import java.io.IOException;
import java.nio.file.Path;

public class Main {
    public static void main(String[] args) throws IOException {
        Path directory = Path.of(args.length == 0 ? "data" : args[0]);
        LibraryFacade facade = new LibraryFacade(new LibraryDataStore(directory));
        LibraryView view = new LibraryView();
        CommandInvoker invoker = new CommandInvoker();
        LibraryController controller = new LibraryController(view, facade, invoker);
        controller.start();
    }
}
