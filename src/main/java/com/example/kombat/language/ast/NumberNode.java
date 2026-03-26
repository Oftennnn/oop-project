package com.example.kombat.language.ast;

import com.example.kombat.language.evaluator.Evaluator;

public class NumberNode implements Node {

    int v;
    public NumberNode(int x){v=x;}

    public int eval(Evaluator e){ return v; }
}
