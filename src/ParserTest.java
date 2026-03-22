import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import language.parser.Parser;
import language.ast.Node;
import language.evaluator.Evaluator;

import engine.GameState;
import engine.GameConfig;

public class ParserTest {

    Node run(String code){

        Parser p = new Parser(code);
        Node program = p.parseStrategy();

        GameConfig config = new GameConfig("src/config.txt");
        Evaluator eval = new Evaluator(new GameState(config));

        program.eval(eval);

        return program;
    }

    // ---------------- PARSE TEST ----------------

    @Test
    void testMove(){
        assertDoesNotThrow(() -> run("move up"));
    }

    @Test
    void testAssignment(){
        assertDoesNotThrow(() -> run("x = 5"));
    }

    @Test
    void testMath(){
        assertDoesNotThrow(() -> run("x = 5 + 3 * 2"));
    }

    @Test
    void testIf(){
        assertDoesNotThrow(() ->
                run("if (1) then move up else move down")
        );
    }

    @Test
    void testWhile(){
        assertDoesNotThrow(() ->
                run("while (3) { move up }")
        );
    }

    // ---------------- ERROR TEST ----------------

    @Test
    void invalidCommand(){

        Exception e = assertThrows(RuntimeException.class,
                () -> run("mov up"));

        assertTrue(e.getMessage().contains("unknown"));
    }

    @Test
    void missingThen(){

        Exception e = assertThrows(RuntimeException.class,
                () -> run("if (1) move up else move down"));

        assertTrue(e.getMessage().contains("expected"));
    }

    @Test
    void invalidExpression(){

        assertThrows(RuntimeException.class,
                () -> run("x = 5 ** 2"));
    }

    // ---------------- STATE TEST ----------------

    @Test
    void stateUsage(){

        GameConfig config = new GameConfig("src/config.txt");

        GameState s = new GameState(config);

        Parser p = new Parser("x = budget");
        Node n = p.parseStrategy();

        Evaluator e = new Evaluator(s);
        n.eval(e);

        assertEquals(s.getPlayer1().getBudget(), e.vars.get("x"));
    }
}