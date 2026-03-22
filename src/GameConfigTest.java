import engine.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class GameConfigTest {

    @Test
    void loadConfig(){

        GameConfig c = new GameConfig("src/config.txt");

        assertTrue(c.getBoardSize() > 0);
        assertTrue(c.getInitialBudget() > 0);
    }
}