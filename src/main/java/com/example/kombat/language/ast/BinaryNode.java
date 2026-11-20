package com.example.kombat.language.ast;

import com.example.kombat.language.evaluator.Evaluator;
import com.example.kombat.language.lexer.TokenType;

/**
 * เลขคณิตจำนวนเต็ม long ตามสเปค:
 * - overflow/underflow เกิดได้ตามปกติของ long
 * - / ปัดเศษทิ้ง (integer division)
 * - หาร (หรือ mod) ด้วยศูนย์ => จบการประเมินเหมือนคำสั่ง done
 */
public class BinaryNode implements Node {
    private final Node left, right;
    private final TokenType op;

    public BinaryNode(Node left, TokenType op, Node right) {
        this.left = left;
        this.op = op;
        this.right = right;
    }

    public long eval(Evaluator e) {
        long a = left.eval(e);
        long b = right.eval(e);
        switch (op) {
            case PLUS: return a + b;
            case MINUS: return a - b;
            case STAR: return a * b;
            case SLASH:
                if (b == 0) e.halt();
                return a / b;
            case MOD:
                if (b == 0) e.halt();
                return a % b;
            case POW: return power(a, b, e);
            default: throw new IllegalStateException("unknown operator " + op);
        }
    }

    /** a^b แบบจำนวนเต็ม (overflow ได้เหมือนการคูณ long ปกติ) */
    static long power(long a, long b, Evaluator e) {
        if (b < 0) {
            // a^(-n) = 1 / a^n แบบจำนวนเต็ม
            if (a == 0) { e.halt(); }          // 1/0 => หารด้วยศูนย์
            if (a == 1) return 1;
            if (a == -1) return (b % 2 == 0) ? 1 : -1;
            return 0;
        }
        long result = 1;
        long base = a;
        long exp = b;
        while (exp > 0) {
            if ((exp & 1) == 1) result *= base;
            base *= base;
            exp >>= 1;
        }
        return result;
    }
}
