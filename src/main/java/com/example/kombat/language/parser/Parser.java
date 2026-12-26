package com.example.kombat.language.parser;

import com.example.kombat.engine.Direction;
import com.example.kombat.language.ast.*;
import com.example.kombat.language.lexer.Lexer;
import com.example.kombat.language.lexer.Token;
import com.example.kombat.language.lexer.TokenType;

/**
 * Recursive-descent parser ตาม grammar ในสเปค
 *
 * Strategy   → Statement+
 * Statement  → Command | BlockStatement | IfStatement | WhileStatement
 * Command    → AssignmentStatement | ActionCommand
 * Expression → Expression (+|-) Term | Term
 * Term       → Term (*|/|%) Factor | Factor
 * Factor     → Power ^ Factor | Power          (ขวา-ไป-ซ้าย)
 * Power      → <number> | <identifier> | ( Expression ) | InfoExpression
 */
public class Parser {

    /**
     * ซ้อนกันได้ลึกสุดกี่ชั้น (block/if/while/วงเล็บ/^ รวมกัน)
     * กันกลยุทธ์ที่ซ้อนลึกมากจน stack ของเซิร์ฟเวอร์ล้น ตอน parse หรือตอนรัน
     */
    public static final int MAX_NESTING_DEPTH = 200;

    private final Lexer lex;
    private Token cur;
    private int depth = 0;

    public Parser(String s) {
        lex = new Lexer(s);
        cur = lex.next();
    }

    private void next() {
        cur = lex.next();
    }

    private boolean match(TokenType t) {
        if (cur.type == t) {
            next();
            return true;
        }
        return false;
    }

    private void eat(TokenType t, String what) {
        if (cur.type != t)
            error("expected " + what + " but got '" + cur.text + "'");
        next();
    }

    private RuntimeException error(String msg) {
        throw new RuntimeException("Syntax error (line " + cur.line + "): " + msg);
    }

    public Node parseStrategy() {
        if (cur.type == TokenType.EOF)
            error("strategy must contain at least one statement");
        BlockNode b = new BlockNode();
        try {
            while (cur.type != TokenType.EOF)
                b.add(parseStatement());
        } catch (StackOverflowError e) {
            // กันไว้อีกชั้น (ปกติชนเพดาน MAX_NESTING_DEPTH ก่อน)
            throw new RuntimeException("Syntax error (line " + cur.line + "): strategy is nested too deeply");
        }
        return b;
    }

    /** เข้าไปซ้อนอีก 1 ชั้น ถ้าลึกเกินเพดานให้แจ้ง syntax error */
    private void enter() {
        if (++depth > MAX_NESTING_DEPTH)
            error("nested too deeply (more than " + MAX_NESTING_DEPTH + " levels)");
    }

    private Node parseStatement() {
        enter();
        try {
            return parseStatementBody();
        } finally {
            depth--;
        }
    }

    private Node parseStatementBody() {

        if (match(TokenType.LBRACE)) {
            BlockNode b = new BlockNode();
            while (!match(TokenType.RBRACE)) {
                if (cur.type == TokenType.EOF)
                    error("missing '}'");
                b.add(parseStatement());
            }
            return b;
        }

        if (match(TokenType.IF)) {
            eat(TokenType.LPAREN, "'('");
            Node c = parseExpression();
            eat(TokenType.RPAREN, "')'");
            eat(TokenType.THEN, "'then'");
            Node t = parseStatement();
            eat(TokenType.ELSE, "'else'");
            Node f = parseStatement();
            return new IfNode(c, t, f);
        }

        if (match(TokenType.WHILE)) {
            eat(TokenType.LPAREN, "'('");
            Node c = parseExpression();
            eat(TokenType.RPAREN, "')'");
            return new WhileNode(c, parseStatement());
        }

        return parseCommand();
    }

    private Node parseCommand() {

        if (cur.type == TokenType.IDENT) {
            String name = cur.text;
            next();
            eat(TokenType.ASSIGN, "'=' after '" + name + "'");
            return new AssignNode(name, parseExpression());
        }

        if (match(TokenType.DONE))
            return new DoneNode();

        if (match(TokenType.MOVE))
            return new MoveNode(parseDirection());

        if (match(TokenType.SHOOT)) {
            Direction d = parseDirection();
            return new ShootNode(d, parseExpression());
        }

        throw error("unexpected '" + cur.text + "'");
    }

    private Direction parseDirection() {
        if (!cur.type.isDirection())
            error("expected a direction (up, down, upleft, upright, downleft, downright) but got '" + cur.text + "'");
        Direction d = Direction.valueOf(cur.type.name());
        next();
        return d;
    }

    private Node parseExpression() {
        enter();
        try {
            return parseExpressionBody();
        } finally {
            depth--;
        }
    }

    private Node parseExpressionBody() {
        Node n = parseTerm();
        while (cur.type == TokenType.PLUS || cur.type == TokenType.MINUS) {
            TokenType op = cur.type;
            next();
            n = new BinaryNode(n, op, parseTerm());
        }
        return n;
    }

    private Node parseTerm() {
        Node n = parseFactor();
        while (cur.type == TokenType.STAR || cur.type == TokenType.SLASH || cur.type == TokenType.MOD) {
            TokenType op = cur.type;
            next();
            n = new BinaryNode(n, op, parseFactor());
        }
        return n;
    }

    private Node parseFactor() {
        Node n = parsePower();
        if (match(TokenType.POW)) {
            enter();   // a ^ b ^ c ... ซ้อนไปทางขวา นับเป็นชั้นด้วย
            try {
                n = new BinaryNode(n, TokenType.POW, parseFactor());
            } finally {
                depth--;
            }
        }
        return n;
    }

    private Node parsePower() {

        if (cur.type == TokenType.NUMBER) {
            long v = cur.value;
            next();
            return new NumberNode(v);
        }

        if (cur.type == TokenType.IDENT) {
            String name = cur.text;
            next();
            return new VarNode(name);
        }

        if (match(TokenType.OPPONENT))
            return new InfoNode(InfoNode.Kind.OPPONENT, null);

        if (match(TokenType.ALLY))
            return new InfoNode(InfoNode.Kind.ALLY, null);

        if (match(TokenType.NEARBY))
            return new InfoNode(InfoNode.Kind.NEARBY, parseDirection());

        if (match(TokenType.LPAREN)) {
            Node n = parseExpression();
            eat(TokenType.RPAREN, "')'");
            return n;
        }

        throw error("expected an expression but got '" + cur.text + "'");
    }
}
