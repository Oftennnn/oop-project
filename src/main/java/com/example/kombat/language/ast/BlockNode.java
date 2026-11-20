package com.example.kombat.language.ast;

import com.example.kombat.language.evaluator.Evaluator;

import java.util.ArrayList;
import java.util.List;

public class BlockNode implements Node {
    private final List<Node> statements = new ArrayList<>();

    public void add(Node n) {
        statements.add(n);
    }

    public long eval(Evaluator e) {
        for (Node n : statements) {
            n.eval(e); // done / หารศูนย์ จะกระโดดออกผ่าน Evaluator.halt()
        }
        return 0;
    }
}
