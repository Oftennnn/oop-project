package com.example.kombat.language.parser;

import com.example.kombat.language.ast.*;
import com.example.kombat.language.lexer.Lexer;
import com.example.kombat.language.lexer.Token;
import com.example.kombat.language.lexer.TokenType;

public class Parser {

    Lexer lex;
    Token cur,prev;
    boolean hasError = false;


    public Parser(String s){
        lex=new Lexer(s);
        cur=lex.next();
    }

    void next(){ prev=cur; cur=lex.next(); }

    boolean match(TokenType t){
        if(cur.type==t){ next(); return true;}
        return false;
    }

    void eat(TokenType t){

        if(cur.type!=t){
            error("expected "+t+" but got '"+cur.text+"'");
            return;
        }

        next();
    }


    void error(String msg){

        if(!hasError){
            hasError = true;
            throw new RuntimeException("Syntax error: "+msg);
        }

        throw new RuntimeException();
    }



    public Node parseStrategy(){
        BlockNode b=new BlockNode();
        while(cur.type!= TokenType.EOF)
            b.add(parseStatement());
        return b;
    }

    Node parseStatement(){

        if(match(TokenType.LBRACE)){
            BlockNode b=new BlockNode();
            while(!match(TokenType.RBRACE))
                b.add(parseStatement());
            return b;
        }

        if(match(TokenType.IF)){
            eat(TokenType.LPAREN);
            Node c=parseExpression();
            eat(TokenType.RPAREN);
            eat(TokenType.THEN);
            Node t=parseStatement();
            eat(TokenType.ELSE);
            Node f=parseStatement();
            return new IfNode(c,t,f);
        }

        if(match(TokenType.WHILE)){
            eat(TokenType.LPAREN);
            Node c=parseExpression();
            eat(TokenType.RPAREN);
            return new WhileNode(c,parseStatement());
        }

        return parseCommand();
    }

    TokenType peekType(){
        return lex.peekTokenType();
    }

    Node parseCommand(){

        if(cur.type== TokenType.IDENT){

            String name=cur.text;

            if(peekType()== TokenType.ASSIGN){
                next();
                eat(TokenType.ASSIGN);
                return new AssignNode(name,parseExpression());
            }

            error("unknown command '"+name+"'");
        }


        if(match(TokenType.DONE)) return new DoneNode();

        if(match(TokenType.MOVE))
            return new MoveNode(parseDir());

        if(match(TokenType.SHOOT))
            return new ShootNode(parseDir(),parseExpression());

        error("Invalid command");
        return null;
    }

    String parseDir(){
        String d=cur.text;
        next();
        return d;
    }

    Node parseExpression(){
        Node n=parseTerm();
        while(cur.type== TokenType.PLUS || cur.type== TokenType.MINUS){
            TokenType op=cur.type; next();
            n=new BinaryNode(n,op,parseTerm());
        }
        return n;
    }

    Node parseTerm(){
        Node n=parseFactor();
        while(cur.type== TokenType.STAR||cur.type== TokenType.SLASH||cur.type== TokenType.MOD){
            TokenType op=cur.type; next();
            n=new BinaryNode(n,op,parseFactor());
        }
        return n;
    }

    Node parseFactor(){
        Node n=parsePower();
        if(match(TokenType.POW))
            n=new BinaryNode(n, TokenType.POW,parseFactor());
        return n;
    }

    Node parsePower(){

        if(match(TokenType.NUMBER))
            return new NumberNode(prev.value);

        if(match(TokenType.IDENT))
            return new VarNode(prev.text);

        if(match(TokenType.BUDGET))
            return new InfoNode("budget",null);

        if(match(TokenType.RANDOM))
            return new InfoNode("random",null);

        if(match(TokenType.OPPONENT))
            return new InfoNode("opponent",null);

        if(match(TokenType.ALLY))
            return new InfoNode("ally",null);

        if(match(TokenType.NEARBY)){
            String d=parseDir();
            return new InfoNode("nearby",d);
        }

        if(match(TokenType.LPAREN)){
            Node n=parseExpression();
            eat(TokenType.RPAREN);
            return n;
        }

        error("Invalid expression");
        return null;
    }
}
