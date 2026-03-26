package com.example.kombat.language.lexer;

public class Lexer {

    private String input;
    private int pos=0;

    public Lexer(String s){
        input=s.toLowerCase();
    }

    private char peek(){
        return input.charAt(pos);
    }

    public TokenType peekTokenType(){

        int save = pos;
        Token t = next();
        pos = save;
        return t.type;
    }


    private void skip(){
        while(pos<input.length() && Character.isWhitespace(peek()))
            pos++;
    }

    public Token next(){

        skip();

        if(pos>=input.length())
            return new Token(TokenType.EOF,"");

        // comment
        if(peek()=='#'){
            while(pos<input.length() && peek()!='\n')
                pos++;
            return next();
        }

        char c=peek();

        if(Character.isDigit(c))
            return number();

        if(Character.isLetter(c))
            return word();

        pos++;

        switch(c){
            case '{': return t(TokenType.LBRACE,"{");
            case '}': return t(TokenType.RBRACE,"}");
            case '(': return t(TokenType.LPAREN,"(");
            case ')': return t(TokenType.RPAREN,")");
            case '+': return t(TokenType.PLUS,"+");
            case '-': return t(TokenType.MINUS,"-");
            case '*': return t(TokenType.STAR,"*");
            case '/': return t(TokenType.SLASH,"/");
            case '%': return t(TokenType.MOD,"%");
            case '^': return t(TokenType.POW,"^");
            case '=': return t(TokenType.ASSIGN,"=");
        }

        throw new RuntimeException("Invalid char "+c);
    }

    private Token t(TokenType t, String s){ return new Token(t,s); }

    private Token number(){
        int start=pos;
        while(pos<input.length() && Character.isDigit(peek()))
            pos++;
        return new Token(TokenType.NUMBER,input.substring(start,pos));
    }

    private Token word(){

        int start=pos;
        while(pos<input.length() && Character.isLetter(peek()))
            pos++;

        String w=input.substring(start,pos);

        switch(w){
            case "move": return t(TokenType.MOVE,w);
            case "shoot": return t(TokenType.SHOOT,w);
            case "done": return t(TokenType.DONE,w);
            case "if": return t(TokenType.IF,w);
            case "then": return t(TokenType.THEN,w);
            case "else": return t(TokenType.ELSE,w);
            case "while": return t(TokenType.WHILE,w);

            case "up": return t(TokenType.UP,w);
            case "down": return t(TokenType.DOWN,w);
            case "upleft": return t(TokenType.UPLEFT,w);
            case "upright": return t(TokenType.UPRIGHT,w);
            case "downleft": return t(TokenType.DOWNLEFT,w);
            case "downright": return t(TokenType.DOWNRIGHT,w);

            case "ally": return t(TokenType.ALLY,w);
            case "opponent": return t(TokenType.OPPONENT,w);
            case "nearby": return t(TokenType.NEARBY,w);
            case "budget": return t(TokenType.BUDGET,w);
            case "random": return t(TokenType.RANDOM,w);
        }

        return new Token(TokenType.IDENT,w);
    }

}
