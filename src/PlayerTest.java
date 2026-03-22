import engine.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class PlayerTest {

    @Test
    void budgetAdd(){

        Player p = new Player("P",100);

        p.addBudget(20);

        assertEquals(120,p.getBudget());
    }

    @Test
    void budgetSpend(){

        Player p = new Player("P",100);

        p.spendBudget(30);

        assertEquals(70,p.getBudget());
    }

    @Test
    void minionList(){

        Player p = new Player("P",100);

        MinionType t = new MinionType("Warrior",20,5);

        Minion m = new Minion(t,p,0,0);

        p.addMinion(m);

        assertEquals(1,p.getMinions().size());

        p.removeMinion(m);

        assertEquals(0,p.getMinions().size());
    }
}