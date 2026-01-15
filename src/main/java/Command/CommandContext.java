package Command;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class CommandContext {

    // index = line number, value = id
    private final List<String> objectsByLine = new ArrayList<>();

    // lineNumber로 UUID 조회
    public String resolve(int lineNumber){
        validateLine(lineNumber);
        return objectsByLine.get(lineNumber);
    }

    // 새 줄 추가
    public void add(String id){
        objectsByLine.add(id);
    }

    // 줄 삭제
    public void delete(int lineNumber){
        validateLine(lineNumber);
        objectsByLine.remove(lineNumber);
    }

    public void replace(int lineNumber, String newId){
        validateLine(lineNumber);
        objectsByLine.set(lineNumber, newId);
    }

    private void validateLine(int lineNumber){
        if (lineNumber < 0 || lineNumber >= objectsByLine.size()){
            throw new IllegalArgumentException("Invalid line number: " + lineNumber);
        }
    }
}
