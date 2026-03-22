import engine.*;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class MinionTest {

    @Test
    void damage(){

        Player p = new Player("P",100);

        MinionType t = new MinionType("Warrior",20,5);

        Minion m = new Minion(t,p,0,0);

        m.takeDamage(5);

        assertEquals(15,m.getHP());
    }

    @Test
    void death(){

        Player p = new Player("P",100);

        MinionType t = new MinionType("Warrior",20,5);

        Minion m = new Minion(t,p,0,0);

        m.takeDamage(25);

        assertTrue(m.isDead());
    }

    @Test
    void movePosition(){

        Player p = new Player("P",100);

        MinionType t = new MinionType("Warrior",20,5);

        Minion m = new Minion(t,p,0,0);

        m.setPosition(2,3);

        assertEquals(2,m.getRow());
        assertEquals(3,m.getCol());
    }
}