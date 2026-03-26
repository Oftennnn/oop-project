package com.example.kombat.language.ast;

import com.example.kombat.language.evaluator.Evaluator;

public class ShootNode implements Node {

    String dir;
    Node power;

    public ShootNode(String d, Node p){
        dir=d; power=p;
    }

    public int eval(Evaluator e){
        // แปลง Node power ให้กลายเป็นตัวเลข (เช่น 15)
        int powerValue = power.eval(e);

        // 🚨 สั่ง GameState ให้รันระบบยิง พร้อมส่งทิศทางและพลังไป
        if (e.state != null) {
            e.state.executeShoot(dir, powerValue);
            System.out.println("✅ shoot "+ dir  + powerValue);
        }

        return 0;
    }
}