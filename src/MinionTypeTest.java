import engine.*;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class MinionTypeTest {

    @Test
    void createType(){

        MinionType t = new MinionType("Mage",10,7);

        assertEquals("Mage",t.getName());
        assertEquals(10,t.getHp());
        assertEquals(7,t.getDamage());
    }
}