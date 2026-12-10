package awesometeam.subsystems;

import awesometeam.domain.ItemType;
import awesometeam.domain.LibraryItem;
import awesometeam.domain.Member;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LibraryDirectoryTest {
    @Test
    void catalogFindsItemsAndSearchesByTitleOrId() {
        LibraryCatalog catalog = new LibraryCatalog();
        LibraryItem book = new LibraryItem("b1", "Design Patterns", ItemType.BOOK);
        LibraryItem magazine = new LibraryItem("m1", "Design Monthly", ItemType.MAGAZINE);
        catalog.addItem(book);
        catalog.addItem(magazine);

        assertSame(book, catalog.findItem("b1"));
        assertNull(catalog.findItem("missing"));
        assertEquals(List.of(book, magazine), catalog.searchItems(" DESIGN "));
        assertEquals(List.of(magazine), catalog.searchItems("M1"));
        assertEquals(List.of(book, magazine), catalog.searchItems(""));
        assertTrue(catalog.searchItems("missing").isEmpty());
        assertThrows(IllegalArgumentException.class,
                () -> catalog.addItem(new LibraryItem("b1", "Duplicate", ItemType.BOOK)));
        assertEquals(List.of(book, magazine), catalog.getAllItems());
        assertThrows(UnsupportedOperationException.class, () -> catalog.getAllItems().clear());
    }

    @Test
    void registryLooksUpMembersAndRejectsDuplicateIds() {
        MemberRegistry registry = new MemberRegistry();
        Member first = new Member("m1", "First", "first@example.com");
        Member second = new Member("m2", "Second", "second@example.com");
        registry.addMember(first);
        List<Member> snapshot = registry.getAllMembers();
        registry.addMember(second);

        assertSame(first, registry.findMember("m1"));
        assertNull(registry.findMember("missing"));
        assertThrows(IllegalArgumentException.class, () -> registry.addMember(
                new Member("m1", "Duplicate", "duplicate@example.com")));
        assertEquals(List.of(first), snapshot);
        assertEquals(List.of(first, second), registry.getAllMembers());
        assertThrows(UnsupportedOperationException.class, () -> registry.getAllMembers().clear());
    }
}
