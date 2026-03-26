package com.example.kombat.language.ast;

import com.example.kombat.language.evaluator.Evaluator;

public class WhileNode implements Node {

    Node cond,body;

    public WhileNode(Node c, Node b){
        cond=c; body=b;
    }

    public int eval(Evaluator e){
        int guard=10000;
        // 🚨 เพิ่ม !e.stop ตรงนี้ เพื่อให้ลูปเบรกตัวเองเมื่อเจอคำสั่ง done
        while(!e.stop && cond.eval(e)>0 && guard-- >0) {
            body.eval(e);
        }
        return 0;
    }
}