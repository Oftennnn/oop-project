package com.example.kombat.language.ast;

import com.example.kombat.engine.Direction;
import com.example.kombat.engine.Minion;
import com.example.kombat.language.evaluator.Evaluator;

public class MoveNode implements Node {

    String dir;

    public MoveNode(String d) {
        dir = d;
    }

    public int eval(Evaluator e) {
        System.out.println("กำลังสั่ง Move " + dir); // เก็บไว้ดู Log

        // 1. ดึงตัวมินเนี่ยนที่กำลังรันคำสั่งนี้อยู่
        Minion currentMinion = e.state.getCurrentMinion();

        if (currentMinion != null) {
            try {
                // 2. แปลงข้อความทิศทาง (เช่น "up", "downleft") ให้เป็น Enum Direction ของเกม
                Direction d = Direction.valueOf(dir.toUpperCase());

                // 3. สั่ง GameState ให้ย้ายตำแหน่งมินเนี่ยนตัวนี้
                e.state.moveMinion(currentMinion, d);

                System.out.println("✅ ย้ายสำเร็จ! ไปที่พิกัดใหม่ "+d);

            } catch (IllegalArgumentException ex) {
                System.out.println("❌ ทิศทางไม่ถูกต้อง หรือสะกดผิด: " + dir);
            }
        }

        return 0;
    }
}