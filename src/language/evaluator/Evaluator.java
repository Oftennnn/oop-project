package language.evaluator;

import java.util.*;
import engine.GameState;

public class Evaluator{

    public Map<String,Integer> vars = new HashMap<>();

    public boolean stop=false;

    public GameState state;

    public Evaluator(GameState s){
        state=s;
    }
}
