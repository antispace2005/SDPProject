package awesometeam.command;

import awesometeam.facade.LibraryFacade;

import java.util.Objects;

public class CancelReservationCommand implements Command {
    private final LibraryFacade facade;
    private final String reservationId;

    public CancelReservationCommand(LibraryFacade facade, String reservationId) {
        this.facade = Objects.requireNonNull(facade, "facade");
        this.reservationId = Objects.requireNonNull(reservationId, "reservationId");
    }

    /** {@inheritDoc} */
    @Override
    public String execute() {
        if (reservationId.isBlank()) {
            return "Reservation ID is required.";
        }
        try {
            facade.cancelReservation(reservationId);
            return "Cancelled reservation %s.".formatted(reservationId);
        } catch (IllegalStateException failure) {
            return failure.getMessage();
        }
    }
}
