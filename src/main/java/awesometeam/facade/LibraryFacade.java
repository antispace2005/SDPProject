package awesometeam.facade;

import awesometeam.domain.ItemType;
import awesometeam.domain.LibraryItem;
import awesometeam.domain.Loan;
import awesometeam.domain.Member;
import awesometeam.domain.Reservation;
import awesometeam.loanstrategy.BorrowingStrategy;
import awesometeam.loanstrategy.PremiumStrategy;
import awesometeam.loanstrategy.RegularStrategy;
import awesometeam.loanstrategy.TeachingAssistantStrategy;
import awesometeam.subsystems.LibraryCatalog;
import awesometeam.subsystems.LibraryDataStore;
import awesometeam.subsystems.MemberRegistry;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Exposes the restored library and saves changes made through the console. */
public class LibraryFacade {
    private final LibraryDataStore dataStore;
    private final LibraryDataStore.LoadedLibrary library;

    public LibraryFacade(LibraryDataStore dataStore) throws IOException {
        this.dataStore = dataStore;
        this.library = dataStore.load();
    }

    public Loan borrowItem(String memberId, String itemId) {
        Member member = library.registry().findMember(memberId);
        LibraryItem item = library.catalog().findItem(itemId);
        return member == null || item == null ? null : library.circulation().borrowItem(member, item);
    }

    public void returnItem(String loanId) {
        library.circulation().returnItem(loanId);
    }

    public Reservation reserveItem(String memberId, String itemId) {
        Member member = library.registry().findMember(memberId);
        LibraryItem item = library.catalog().findItem(itemId);
        return member == null || item == null ? null : library.circulation().reserveItem(member, item);
    }

    public void cancelReservation(String reservationId) {
        library.circulation().cancelReservation(reservationId);
    }

    public synchronized Member registerMember(String id, String name, String email, String type) throws IOException {
        BorrowingStrategy strategy = switch (type.strip().toUpperCase(Locale.ROOT)) {
            case "REGULAR", "STUDENT", "GUEST" -> new RegularStrategy();
            case "PREMIUM", "FACULTY" -> new PremiumStrategy();
            case "TEACHING_ASSISTANT" -> new TeachingAssistantStrategy();
            default -> throw new IllegalArgumentException("Choose Regular, Premium, or Teaching_Assistant.");
        };
        Member member = new Member(id, name, email, strategy);
        MemberRegistry snapshot = new MemberRegistry();
        library.registry().getAllMembers().forEach(snapshot::addMember);
        snapshot.addMember(member);
        dataStore.saveMembers(snapshot);
        library.registry().addMember(member);
        return member;
    }

    public synchronized LibraryItem addItem(String id, String title, ItemType type) throws IOException {
        LibraryItem item = new LibraryItem(id, title, type);
        LibraryCatalog snapshot = new LibraryCatalog();
        library.catalog().getAllItems().forEach(snapshot::addItem);
        snapshot.addItem(item);
        dataStore.saveCatalog(snapshot);
        library.catalog().addItem(item);
        return item;
    }

    public List<LibraryItem> searchItems(String keyword) {
        String query = keyword == null ? "" : keyword.strip().toLowerCase(Locale.ROOT);
        Set<LibraryItem> matches = new HashSet<>(library.catalog().searchItems(query));
        return library.catalog().getAllItems().stream()
                .filter(item -> matches.contains(item) || item.getType().name().toLowerCase(Locale.ROOT).contains(query))
                .toList();
    }

    public List<LibraryItem> getAllItems() {
        return library.catalog().getAllItems();
    }

    public List<Member> getAllMembers() {
        return library.registry().getAllMembers();
    }

    public List<Loan> getActiveLoans() {
        return library.circulation().getActiveLoans();
    }

    public List<Reservation> getActiveReservations() {
        return library.circulation().getActiveReservations();
    }

    public List<String> getNotifications(String memberId) {
        return library.notifications().getMessages(memberId);
    }

    public List<String> getActivityLog() {
        return library.activityLog().getLogs();
    }
}
