package awesometeam.command;

public class CommandInvoker {
    public CommandInvoker() {
    }

    public String run(Command command) {
        if (command == null) {
            return "No command provided.";
        }
        return command.execute();
    }
}
