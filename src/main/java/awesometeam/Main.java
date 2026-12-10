package awesometeam;

import awesometeam.subsystems.LibraryDataStore;

import java.io.IOException;
import java.nio.file.Path;

/** Loads the library's saved catalog, members, and circulation history at startup. */
public class Main {
    /** Creates the application entry point. */
    public Main() {
    }

    /**
     * Starts the library using a supplied data directory, or the default data directory.
     *
     * @param args optional path to the data directory
     * @throws IOException if saved data cannot be loaded
     */
    public static void main(String[] args) throws IOException {
        Path dataDirectory = Path.of(args.length == 0 ? "data" : args[0]);
        LibraryDataStore.LoadedLibrary library = new LibraryDataStore(dataDirectory).load();
        IO.println("Loaded %d items, %d members, %d active loans, and %d active reservations."
                .formatted(library.catalog().getAllItems().size(), library.registry().getAllMembers().size(),
                        library.circulation().getActiveLoans().size(),
                        library.circulation().getActiveReservations().size()));
    }
}
