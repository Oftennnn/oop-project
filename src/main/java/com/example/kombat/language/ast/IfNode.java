package com.example.kombat.language.ast;

import com.example.kombat.language.evaluator.Evaluator;

public class IfNode implements Node {

    Node cond,t,f;

    public IfNode(Node c, Node a, Node b){
        cond=c;t=a;f=b;
    }

    public int eval(Evaluator e){
        if(cond.eval(e)>0)
            t.eval(e);
        else
            f.eval(e);
        return 0;
    }
}
