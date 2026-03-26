package com.example.kombat.language.ast;

import com.example.kombat.language.evaluator.Evaluator;

import java.util.ArrayList;
import java.util.List;

public class BlockNode implements Node {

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
