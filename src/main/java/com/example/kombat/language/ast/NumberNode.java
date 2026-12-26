package com.example.kombat.language.ast;

import com.example.kombat.language.evaluator.Evaluator;

public class NumberNode implements Node {
    private final long value;

    public NumberNode(long value) {
        this.value = value;
    }

    public long eval(Evaluator e) {
        return value;
    }
}
