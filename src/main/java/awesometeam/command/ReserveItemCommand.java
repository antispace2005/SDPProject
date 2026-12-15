package awesometeam.command;

import awesometeam.domain.Reservation;
import awesometeam.facade.LibraryFacade;
import java.util.Objects;

public class ReserveItemCommand implements Command {
    private final LibraryFacade facade;
    private final String memberId;
    private final String itemId;

    public ReserveItemCommand(LibraryFacade facade, String memberId, String itemId) {
        this.facade = Objects.requireNonNull(facade, "facade");
        this.memberId = Objects.requireNonNull(memberId, "memberId");
        this.itemId = Objects.requireNonNull(itemId, "itemId");
    }

    /** {@inheritDoc} */
    @Override
    public String execute() {
        if (memberId.isBlank() || itemId.isBlank()) {
            return "Member ID and item ID are required.";
        }
        try {
            Reservation reservation = facade.reserveItem(memberId, itemId);
            if (reservation == null) {
                return "Unable to reserve item: member %s or item %s was not found.".formatted(memberId, itemId);
            }
            return "Reserved item %s for member %s (Reservation ID: %s)."
                    .formatted(reservation.getItem().getItemId(), reservation.getMember().getMemberId(),
                            reservation.getReservationId());
        } catch (IllegalStateException failure) {
            return failure.getMessage();
        }
    }
}
