package awesometeam.subsystems;

import awesometeam.domain.LibraryItem;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/** Stores library items by ID and supports case-insensitive catalog searches. */
public class LibraryCatalog {
    private final Map<String, LibraryItem> items = new LinkedHashMap<>();

    /** Creates an empty catalog. */
    public LibraryCatalog() {
    }

    /**
     * Adds an item to the catalog.
     *
     * @param item the item to add
     * @throws IllegalArgumentException if the ID already exists
     */
    public void addItem(LibraryItem item) {
        Objects.requireNonNull(item, "item");
        if (items.putIfAbsent(item.getItemId(), item) != null) {
            throw new IllegalArgumentException("Item ID already exists: " + item.getItemId());
        }
    }

    /**
     * Looks up an item by its exact ID.
     *
     * @param itemId the item ID
     * @return the matching item, or null if no item has that ID
     */
    public LibraryItem findItem(String itemId) {
        return items.get(Objects.requireNonNull(itemId, "itemId"));
    }

    /**
     * Searches for partial title or ID matches in insertion order.
     *
     * @param keyword the case-insensitive search text, or blank to match every item
     * @return an immutable snapshot of the matching items
     */
    public List<LibraryItem> searchItems(String keyword) {
        String query = Objects.requireNonNull(keyword, "keyword").strip().toLowerCase(Locale.ROOT);
        return items.values().stream()
                .filter(item -> item.getTitle().toLowerCase(Locale.ROOT).contains(query)
                        || item.getItemId().toLowerCase(Locale.ROOT).contains(query))
                .toList();
    }

    /** {@return an immutable snapshot of catalog items in insertion order} */
    public List<LibraryItem> getAllItems() {
        return List.copyOf(items.values());
    }
}
