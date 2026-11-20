package com.example.kombat.language.lexer;

public enum TokenType {
    MOVE, SHOOT, DONE,
    IF, THEN, ELSE, WHILE,
    LBRACE, RBRACE,
    LPAREN, RPAREN,
    PLUS, MINUS, STAR, SLASH, MOD, POW,
    ASSIGN,
    NUMBER, IDENT,
    UP, DOWN, UPLEFT, UPRIGHT, DOWNLEFT, DOWNRIGHT,
    ALLY, OPPONENT, NEARBY,
    EOF;

    public boolean isDirection() {
        return this == UP || this == DOWN || this == UPLEFT
                || this == UPRIGHT || this == DOWNLEFT || this == DOWNRIGHT;
    }
}
