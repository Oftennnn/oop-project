package com.example.kombat.language.ast;

import com.example.kombat.language.evaluator.Evaluator;

public class VarNode implements Node {

    String name;
    public VarNode(String n){name=n;}

    public int eval(Evaluator e){
        return e.vars.getOrDefault(name,0);
    }
}
