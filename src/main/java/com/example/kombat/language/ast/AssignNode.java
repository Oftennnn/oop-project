package com.example.kombat.language.ast;

import com.example.kombat.language.evaluator.Evaluator;

public class AssignNode implements Node {

    String name;
    Node value;

    public AssignNode(String n, Node v){
        name=n;
        value=v;
    }

    public int eval(Evaluator e){
        int val=value.eval(e);
        e.vars.put(name,val);
        return val;
    }
}
