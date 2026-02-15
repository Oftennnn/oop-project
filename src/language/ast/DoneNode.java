package language.ast;

import language.evaluator.Evaluator;

public class DoneNode implements Node{
    public int eval(Evaluator e){
        e.stop=true;
        return 0;
    }
}
