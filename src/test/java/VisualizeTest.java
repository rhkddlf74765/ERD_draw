import ERDEngine.Domain.Attribute;
import ERDEngine.Domain.AttributeType;
import ERDEngine.Domain.EntityType;
import ERDEngine.Domain.Relationship.Cardinality;
import ERDEngine.Domain.Relationship.RelationshipParticipant;
import ERDEngine.Domain.Relationship.RelationshipType;
import ERDEngine.Repository.SchemaElementRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import ERDEngine.Service.SchemaService;

import java.nio.charset.StandardCharsets;
import java.util.*;

public class VisualizeTest {

    private SchemaElementRepository repo;
    private SchemaService service;
    private WebDriver driver;

    @BeforeEach
    void setUp() {
        // 매 테스트 시작 전 독립적인 환경을 구축합니다.
        repo = new SchemaElementRepository();
        service = new SchemaService(repo);
        driver = new ChromeDriver();
    }

    @Test
    @DisplayName("생성된 ERD를 Mermaid Live Editor에서 즉시 확인한다")
    void openMermaidLiveEditor() throws InterruptedException {

        for (int i = 0; i < 5; i++){
            EntityType entity = randomEntityGenerator(5);
        }
        for (int i = 0; i < 3; i++){
            randomRelationshipGenerator(2);
        }

        // 테스트 코드 내 URL 생성 부분
        String mermaidCode = service.exportToMermaid();

        // 1. 코드를 JSON 객체 형태로 감쌉니다.
        String jsonState = "{\"code\":\"" + mermaidCode.replace("\n", "\\n").replace("\"", "\\\"") + "\",\"mermaid\":\"{\\\"theme\\\":\\\"default\\\"}\",\"updateEditor\":false,\"autoSync\":true,\"updateDiagram\":false}";

        // 2. Base64 인코딩
        String encodedState = Base64.getEncoder().encodeToString(jsonState.getBytes(StandardCharsets.UTF_8));

        // 3. 최종 URL
        String url = "https://mermaid.live/edit#base64:" + encodedState;
        driver.get(url);

        // 5. 눈으로 확인할 시간을 벌기 위해 잠시 대기
        Thread.sleep(500);
    }

    private EntityType randomEntityGenerator(int attrCount){
        String randomString = "E_"+UUID.randomUUID().toString();
        Random rand = new Random();
        List<AttributeType> attrtypes = Arrays.asList(AttributeType.values());


        EntityType entity = service.createEntity(randomString);
        String entityId = entity.getId();

        for (int i = 0; i < attrCount; i++) {
            randomString = "A_"+UUID.randomUUID().toString();

            AttributeType attrType = attrtypes.get(rand.nextInt(attrCount));
            Attribute attr = new Attribute(randomString, attrType, null);
            service.addAttributeToEntity(entityId, attr);
        }

        return entity;
    }

    private void randomRelationshipGenerator(int participantsCount){

        List<EntityType> entities = repo.getAllEntities();
        if (entities.size() < participantsCount){return;}

        // 1. 원본 리스트 복사 (원본 보호)
        List<EntityType> copy = new ArrayList<>(entities);

        // 2. 무작위로 섞기
        Collections.shuffle(copy);

        List<EntityType> entitiesArray = new ArrayList<>();

        // 3. 앞에서부터 두 개 추출
        for (int i = 0; i < participantsCount; i++){
            EntityType entity = copy.get(i);
            entitiesArray.add(entity);

        }

        // relationshiptype 생성
        String randomString = "R_"+UUID.randomUUID().toString();
        RelationshipType rel = service.createRelationship(randomString);

        Random rand = new Random();
        List<Cardinality> cards = Arrays.asList(Cardinality.values());

        // relationship 연결
        for (int i = 0; i < participantsCount; i++){
            Cardinality card = cards.get(rand.nextInt(cards.size()));
            repo.addParticipant(rel, new RelationshipParticipant(card, entitiesArray.get(i), null));
        }

    }
}
