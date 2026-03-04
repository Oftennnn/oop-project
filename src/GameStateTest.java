import engine.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class GameStateTest {

    GameConfig config = new GameConfig("src/config.txt");

    private GameState createGame(){

        GameState g = new GameState(config);

        g.registerMinionType(new MinionType("Warrior",20,5));
        g.registerMinionType(new MinionType("Archer",15,4));

        return g;
    }

    @Test
    void spawnMinion_success(){

        GameState g = createGame();

        Minion m =
                g.spawnMinion(g.getPlayer1(),"Warrior",0,0);

        assertNotNull(m);
        assertEquals(1,g.getPlayer1().getMinions().size());
    }

    @Test
    void spawnMinion_invalidType(){

        GameState g = createGame();

        Minion m =
                g.spawnMinion(g.getPlayer1(),"Unknown",0,0);

        assertNull(m);
    }

    @Test
    void spawnMinion_outsideBoard(){

        GameState g = createGame();

        Minion m =
                g.spawnMinion(g.getPlayer1(),"Warrior",-1,0);

        assertNull(m);
    }

    @Test
    void moveMinion_success(){

        GameState g = createGame();

        Minion m =
                g.spawnMinion(g.getPlayer1(),"Warrior",0,0);

        g.moveMinion(m, Direction.RIGHT);

        assertEquals(1,m.getCol());
    }

    @Test
    void moveMinion_blocked(){

        GameState g = createGame();

        Minion a =
                g.spawnMinion(g.getPlayer1(),"Warrior",0,0);

        g.spawnMinion(g.getPlayer1(),"Archer",0,1);

        g.moveMinion(a,Direction.RIGHT);

        assertEquals(0,a.getCol());
    }

    @Test
    void attack_damage(){

        GameState g = createGame();

        Minion a =
                g.spawnMinion(g.getPlayer1(),"Warrior",0,0);

        Minion b =
                g.spawnMinion(g.getPlayer2(),"Archer",0,1);

        int before = b.getHP();

        g.attack(a,b);

        assertTrue(b.getHP() < before);
    }

    @Test
    void attack_kill(){

        GameState g = createGame();

        g.registerMinionType(new MinionType("Glass",5,1));

        Minion a =
                g.spawnMinion(g.getPlayer1(),"Warrior",0,0);

        Minion b =
                g.spawnMinion(g.getPlayer2(),"Glass",0,1);

        g.attack(a,b);

        assertTrue(b.isDead());
        assertEquals(0,g.getPlayer2().getMinions().size());
    }

    @Test
    void opponentDistance(){

        GameState g = createGame();

        Minion a =
                g.spawnMinion(g.getPlayer1(),"Warrior",0,0);

        g.spawnMinion(g.getPlayer2(),"Archer",0,2);

        int d = g.getOpponentDist(a);

        assertEquals(2,d);
    }

    @Test
    void opponentDistance_none(){

        GameState g = createGame();

        Minion a =
                g.spawnMinion(g.getPlayer1(),"Warrior",0,0);

        int d = g.getOpponentDist(a);

        assertEquals(-1,d);
    }

    @Test
    void nearby_enemy(){

        GameState g = createGame();

        Minion a =
                g.spawnMinion(g.getPlayer1(),"Warrior",0,0);

        g.spawnMinion(g.getPlayer2(),"Archer",0,1);

        int result = g.nearby(a,Direction.RIGHT);

        assertEquals(2,result);
    }

    @Test
    void nearby_friend(){

        GameState g = createGame();

        Minion a =
                g.spawnMinion(g.getPlayer1(),"Warrior",0,0);

        g.spawnMinion(g.getPlayer1(),"Archer",0,1);

        int result = g.nearby(a,Direction.RIGHT);

        assertEquals(1,result);
    }

    @Test
    void nearby_empty(){

        GameState g = createGame();

        Minion a =
                g.spawnMinion(g.getPlayer1(),"Warrior",0,0);

        int result = g.nearby(a,Direction.RIGHT);

        assertEquals(0,result);
    }

    @Test
    void nextTurn_budgetIncrease(){

        GameState g = createGame();

        Player p1 = g.getPlayer1();

        int before = p1.getBudget();

        g.nextTurn();
        g.nextTurn();

        assertTrue(p1.getBudget() > before);
    }
}