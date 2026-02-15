package language.ast;

import language.evaluator.Evaluator;

public class ShootNode implements Node{

    String dir;
    Node power;

    public ShootNode(String d,Node p){
        dir=d; power=p;
    }

    public int eval(Evaluator e){
        System.out.println("Shoot "+dir+" "+power.eval(e));
        return 0;
    }
}
