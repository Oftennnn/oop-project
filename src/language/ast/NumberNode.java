package language.ast;

import language.evaluator.Evaluator;

public class NumberNode implements Node{

    int v;
    public NumberNode(int x){v=x;}

    public int eval(Evaluator e){ return v; }
}
