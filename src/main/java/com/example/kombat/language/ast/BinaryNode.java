package com.example.kombat.language.ast;

import com.example.kombat.language.evaluator.Evaluator;
import com.example.kombat.language.lexer.TokenType;

public class BinaryNode implements Node {

    Node l,r;
    TokenType op;

    public BinaryNode(Node a, TokenType o, Node b){
        l=a; op=o; r=b;
    }

    public int eval(Evaluator e){
        int A=l.eval(e);
        int B=r.eval(e);

        switch(op){
            case PLUS: return A+B;
            case MINUS: return A-B;
            case STAR: return A*B;
            case SLASH: if(B==0) throw new RuntimeException("Divide by zero"); return A/B;
            case MOD: return A%B;
            case POW: return (int)Math.pow(A,B);
        }
        return 0;
    }
}
