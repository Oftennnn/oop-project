package com.example.kombat.language.lexer;

/**
 * แยกสคริปต์กลยุทธ์เป็น token
 * - แยกตัวพิมพ์เล็ก/ใหญ่ (x กับ X เป็นคนละตัวแปร: local กับ global)
 * - identifier: ขึ้นต้นด้วยตัวอักษร ตามด้วยตัวอักษรหรือตัวเลข
 * - # คือ comment ถึงท้ายบรรทัด
 */
public class Lexer {

    private final String input;
    private int pos = 0;
    private int line = 1;

    public Lexer(String s) {
        input = s;
    }

    private char peek() {
        return input.charAt(pos);
    }

    public TokenType peekTokenType() {
        int savePos = pos;
        int saveLine = line;
        Token t = next();
        pos = savePos;
        line = saveLine;
        return t.type;
    }

    private void skipWhitespaceAndComments() {
        while (pos < input.length()) {
            char c = peek();
            if (c == '\n') {
                line++;
                pos++;
            } else if (Character.isWhitespace(c)) {
                pos++;
            } else if (c == '#') {
                while (pos < input.length() && peek() != '\n') pos++;
            } else {
                break;
            }
        }
    }

    public Token next() {
        skipWhitespaceAndComments();

        if (pos >= input.length())
            return new Token(TokenType.EOF, "end of strategy", line);

        char c = peek();
        if (Character.isDigit(c))
            return number();
        if (Character.isLetter(c))
            return word();

        pos++;
        switch (c) {
            case '{': return t(TokenType.LBRACE, "{");
            case '}': return t(TokenType.RBRACE, "}");
            case '(': return t(TokenType.LPAREN, "(");
            case ')': return t(TokenType.RPAREN, ")");
            case '+': return t(TokenType.PLUS, "+");
            case '-': return t(TokenType.MINUS, "-");
            case '*': return t(TokenType.STAR, "*");
            case '/': return t(TokenType.SLASH, "/");
            case '%': return t(TokenType.MOD, "%");
            case '^': return t(TokenType.POW, "^");
            case '=': return t(TokenType.ASSIGN, "=");
        }
        throw new RuntimeException("Syntax error (line " + line + "): invalid character '" + c + "'");
    }

    private Token t(TokenType type, String s) {
        return new Token(type, s, line);
    }

    private Token number() {
        int start = pos;
        while (pos < input.length() && Character.isDigit(peek()))
            pos++;
        String digits = input.substring(start, pos);
        try {
            return new Token(TokenType.NUMBER, digits, Long.parseLong(digits), line);
        } catch (NumberFormatException e) {
            throw new RuntimeException("Syntax error (line " + line + "): number too large for long: " + digits);
        }
    }

    private Token word() {
        int start = pos;
        while (pos < input.length() && Character.isLetterOrDigit(peek()))
            pos++;
        String w = input.substring(start, pos);

        // คำสงวนตามสเปค (ตัวพิมพ์เล็กเท่านั้น)
        switch (w) {
            case "move": return t(TokenType.MOVE, w);
            case "shoot": return t(TokenType.SHOOT, w);
            case "done": return t(TokenType.DONE, w);
            case "if": return t(TokenType.IF, w);
            case "then": return t(TokenType.THEN, w);
            case "else": return t(TokenType.ELSE, w);
            case "while": return t(TokenType.WHILE, w);
            case "up": return t(TokenType.UP, w);
            case "down": return t(TokenType.DOWN, w);
            case "upleft": return t(TokenType.UPLEFT, w);
            case "upright": return t(TokenType.UPRIGHT, w);
            case "downleft": return t(TokenType.DOWNLEFT, w);
            case "downright": return t(TokenType.DOWNRIGHT, w);
            case "ally": return t(TokenType.ALLY, w);
            case "opponent": return t(TokenType.OPPONENT, w);
            case "nearby": return t(TokenType.NEARBY, w);
        }
        return t(TokenType.IDENT, w);
    }
}
