import language.parser.*;
import language.ast.Node;
import language.evaluator.Evaluator;

import engine.GameState;
import engine.GameConfig;

public class Main {

    public static void main(String[] args){

        String script = StrategyLoader.load("src/strategy1.txt");

        Parser parser = new Parser(script);
        Node program = parser.parseStrategy();

        GameConfig config = new GameConfig("src/config.txt");
        GameState state = new GameState(config);

        Evaluator eval = new Evaluator(state);

        program.eval(eval);

        System.out.println("Finished");
    }
}