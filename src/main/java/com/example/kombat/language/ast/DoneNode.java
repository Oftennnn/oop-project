package com.example.kombat.language.ast;

import com.example.kombat.language.evaluator.Evaluator;

public class DoneNode implements Node {
    public int eval(Evaluator e){
        e.stop=true;
        return 0;
    }
}
