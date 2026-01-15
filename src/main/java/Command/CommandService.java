package Command;

import application.dto.CommandDTO;

public class CommandService {
    private final CommandExecutor executor;

    public CommandService(CommandExecutor executor) {
        this.executor = executor;
    }

    public void execute(CommandDTO dto){
        executor.execute(dto);
    }
}
