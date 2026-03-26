package com.example.kombat.language.ast;

import com.example.kombat.language.evaluator.Evaluator;

public interface Node{
    int eval(Evaluator e);
}
