package com.example.kombat.language.lexer;

public class Token {

    public final TokenType type;
    public final String text;
    public final long value;   // ใช้เฉพาะ NUMBER
    public final int line;     // บรรทัดในสคริปต์ (เริ่มที่ 1) ไว้บอกตำแหน่ง error

    public Token(TokenType type, String text, long value, int line) {
        this.type = type;
        this.text = text;
        this.value = value;
        this.line = line;
    }

    public Token(TokenType type, String text, int line) {
        this(type, text, 0, line);
    }
}
