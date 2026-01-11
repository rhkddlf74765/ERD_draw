package parser.erdParser;

import application.dto.CommandDTO;
import application.dto.EntityDTO;

import java.util.ArrayList;
import java.util.List;

public class QueryRepository {
    private final List<CommandDTO> history = new ArrayList<>();

    public void save(CommandDTO dto) {
        history.add(dto);
    }

    public boolean existsEntity(String entityName){
        return history.stream()
                .filter(dto -> dto instanceof EntityDTO)
                .map(dto -> (EntityDTO) dto)
                .anyMatch(e -> e.getName().equals(entityName));

    }

    public List<CommandDTO> getAll() {
        return new ArrayList<>(history);
    }
}
