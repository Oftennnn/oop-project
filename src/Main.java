import language.parser.*;
import language.ast.Node;
import language.evaluator.Evaluator;
import engine.GameState;

public class Main {
    public static void main(String[] args){

        String script = StrategyLoader.load("src/strategy1.txt");

        Parser parser = new Parser(script);
        Node program = parser.parseStrategy();

        GameState state = new GameState();
        Evaluator eval = new Evaluator(state);


        program.eval(eval);

        System.out.println("Finished");
    }
}
