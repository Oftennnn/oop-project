package language.ast;

import language.evaluator.Evaluator;

public class WhileNode implements Node{

    Node cond,body;

    public WhileNode(Node c,Node b){
        cond=c; body=b;
    }

    public int eval(Evaluator e){
        int guard=10000;
        while(cond.eval(e)>0 && guard-- >0)
            body.eval(e);
        return 0;
    }
}
