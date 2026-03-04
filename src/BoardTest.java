import engine.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class BoardTest {

    @Test
    void boardPlace(){

        Board b = new Board(8);

        Player p = new Player("A",100);

        MinionType t = new MinionType("Warrior",20,5);

        Minion m = new Minion(t,p,0,0);

        b.place(m);

        assertNotNull(b.get(0,0));
    }

    @Test
    void boardMove(){

        Board b = new Board(8);

        Player p = new Player("A",100);

        MinionType t = new MinionType("Warrior",20,5);

        Minion m = new Minion(t,p,0,0);

        b.place(m);

        b.move(m,0,1);

        assertNull(b.get(0,0));
        assertNotNull(b.get(0,1));
    }

    @Test
    void boardRemove(){

        Board b = new Board(8);

        Player p = new Player("A",100);

        MinionType t = new MinionType("Warrior",20,5);

        Minion m = new Minion(t,p,0,0);

        b.place(m);

        b.remove(m);

        assertNull(b.get(0,0));
    }

    @Test
    void boardInside(){

        Board b = new Board(8);

        assertTrue(b.isInside(0,0));
        assertFalse(b.isInside(-1,0));
    }
}