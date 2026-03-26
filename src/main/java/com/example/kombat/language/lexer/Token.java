package com.example.kombat.language.lexer;

public class Token {

    public TokenType type;
    public String text;
    public int value;

    public Token(TokenType t, String s){
        type=t;
        text=s;
        if(t== TokenType.NUMBER)
            value=Integer.parseInt(s);
    }
}
