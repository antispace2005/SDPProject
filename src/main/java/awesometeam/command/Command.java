package awesometeam.command;

/** An operation that returns a message for the caller. */
@FunctionalInterface
public interface Command {
    /**
     * Performs the operation.
     *
     * @return the result message
     */
    String execute();
}
