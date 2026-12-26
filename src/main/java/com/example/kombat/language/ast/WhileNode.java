package com.example.kombat.language.ast;

import com.example.kombat.language.evaluator.Evaluator;

/**
 * while (e) s — สเปค: ทำงานเหมือน
 * for (int counter = 0; counter < 10000 && e > 0; counter++) s
 */
public class WhileNode implements Node {
    private final Node cond, body;

    public WhileNode(Node cond, Node body) {
        this.cond = cond;
        this.body = body;
    }

    public long eval(Evaluator e) {
        for (int counter = 0; counter < Evaluator.MAX_LOOP_ITERATIONS && cond.eval(e) > 0; counter++) {
            e.countLoopIteration();
            body.eval(e);
        }
        return 0;
    }
}
