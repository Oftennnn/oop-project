package com.example.kombat.language.ast;

import com.example.kombat.language.evaluator.Evaluator;

/** โหนดของต้นไม้ไวยากรณ์ ทุกค่าในภาษาเป็น long (สเปค: Java long, overflow ได้) */
public interface Node {
    long eval(Evaluator e);
}
