package language.ast;

import language.evaluator.Evaluator;

public class MoveNode implements Node{

    String dir;
    public MoveNode(String d){dir=d;}

    public int eval(Evaluator e){
        System.out.println("Move "+dir);
        return 0;
    }
}
