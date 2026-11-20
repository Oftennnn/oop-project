package com.example.kombat.language.ast;

import com.example.kombat.language.evaluator.Evaluator;

/** done: จบการประเมินกลยุทธ์ของเทิร์นนี้ (เหมือน return) */
public class DoneNode implements Node {
    public long eval(Evaluator e) {
        e.halt();
        return 0;
    }
}
