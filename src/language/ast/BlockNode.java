package language.ast;

import java.util.*;
import language.evaluator.Evaluator;

public class BlockNode implements Node{

    List<Node> list=new ArrayList<>();

    public void add(Node n){ list.add(n); }

    public int eval(Evaluator e){
        for(Node n:list){
            n.eval(e);
            if(e.stop) break;
        }
        return 0;
    }
}
