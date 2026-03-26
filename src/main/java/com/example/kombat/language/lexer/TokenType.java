package com.example.kombat.language.lexer;

public enum TokenType {

    MOVE, SHOOT, DONE,
    IF, THEN, ELSE, WHILE,

    LBRACE, RBRACE,
    LPAREN, RPAREN,

    PLUS, MINUS, STAR, SLASH, MOD, POW,
    ASSIGN,

    NUMBER, IDENT,

    UP,DOWN,UPLEFT,UPRIGHT,DOWNLEFT,DOWNRIGHT,

    ALLY, OPPONENT, NEARBY,
    BUDGET, RANDOM,

    EOF
}
