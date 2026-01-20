package relationalModel;

import java.util.UUID;

public abstract class RelationalSchema {
    private final UUID id;
    private String name;

    public RelationalSchema(UUID id,String name) {
        this.id = id;
        this.name = name;
    }

    public UUID getId(){
        return id;
    }

}
