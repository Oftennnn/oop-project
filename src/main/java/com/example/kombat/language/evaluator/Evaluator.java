package com.example.kombat.language.evaluator;

import com.example.kombat.engine.GameState;
import com.example.kombat.engine.Minion;
import com.example.kombat.engine.Player;
import com.example.kombat.language.ast.Node;

import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * ตัวรันกลยุทธ์ของมินเนี่ยน 1 ตัว ใน 1 เทิร์น
 *
 * ตัวแปร (ตามสเปค):
 * - ค่าเริ่มต้นเป็น 0 และค่าคงอยู่ข้ามเทิร์น
 * - ชื่อขึ้นต้นด้วยตัวเล็ก = local ของมินเนี่ยนตัวนั้น (เก็บใน Minion)
 * - ชื่อขึ้นต้นด้วยตัวใหญ่ = global ของผู้เล่น ใช้ร่วมกันทุกตัว (เก็บใน Player)
 * - ตัวแปรพิเศษ (อ่านอย่างเดียว ถ้า assign = no-op): row, col, Budget, Int, MaxBudget, SpawnsLeft, random
 */
public class Evaluator {

    /** สเปค: while วนได้สูงสุด 10000 รอบ */
    public static final int MAX_LOOP_ITERATIONS = 10000;

    /**
     * กันเซิร์ฟเวอร์ค้าง: รอบ while รวมทุกลูป (รวมลูปซ้อน) ต่อมินเนี่ยน 1 ตัวใน 1 เทิร์น
     * ไม่งั้น while ซ้อน 3 ชั้นจะวน 10000^3 รอบ เกินแล้วจบการประเมินเหมือน done
     */
    public static final long MAX_TOTAL_LOOP_ITERATIONS = 100_000;

    private static final Set<String> SPECIAL_VARIABLES =
            Set.of("row", "col", "Budget", "Int", "MaxBudget", "SpawnsLeft", "random");

    private final GameState state;
    private final Minion minion;
    private long loopIterations = 0;

    public Evaluator(GameState state, Minion minion) {
        this.state = state;
        this.minion = minion;
    }

    /** รันกลยุทธ์จนจบ หรือจนเจอ done / หารด้วยศูนย์ / งบไม่พอเดิน */
    public void run(Node program) {
        try {
            program.eval(this);
        } catch (StopEvaluation ignored) {
            // จบการประเมินของเทิร์นนี้ตามปกติ
        } catch (StackOverflowError tooDeep) {
            // นิพจน์ยาวมาก (เช่น 1+1+1+... หลายหมื่นตัว) ทำให้ stack ล้น: จบเทิร์นของตัวนี้เหมือน done
        }
    }

    /** หยุดการประเมินของมินเนี่ยนตัวนี้ทันที (เหมือนคำสั่ง done) */
    public void halt() {
        throw new StopEvaluation();
    }

    /** นับรอบ while 1 รอบ ถ้าเกินโควต้ารวมของเทิร์นนี้ ให้จบการประเมิน */
    public void countLoopIteration() {
        if (++loopIterations > MAX_TOTAL_LOOP_ITERATIONS) halt();
    }

    public GameState getState() {
        return state;
    }

    public Minion getMinion() {
        return minion;
    }

    public static boolean isSpecialVariable(String name) {
        return SPECIAL_VARIABLES.contains(name);
    }

    public long getVar(String name) {
        Player owner = minion.getOwner();
        switch (name) {
            case "row": return minion.getRow() + 1;           // สเปคใช้พิกัด 1-based
            case "col": return minion.getCol() + 1;
            case "Budget": return (long) Math.floor(owner.getBudget());
            case "Int": return (long) state.interestRatePct(owner);
            case "MaxBudget": return state.getConfig().getMaxBudget();
            case "SpawnsLeft": return state.spawnsLeft(owner);
            case "random": return ThreadLocalRandom.current().nextLong(1000); // 0..999
            default:
                if (isGlobal(name)) return owner.getGlobals().getOrDefault(name, 0L);
                return minion.getLocals().getOrDefault(name, 0L);
        }
    }

    public void setVar(String name, long value) {
        if (isSpecialVariable(name)) return; // ตัวแปรพิเศษ: assign แล้วไม่มีผล
        if (isGlobal(name)) {
            minion.getOwner().getGlobals().put(name, value);
        } else {
            minion.getLocals().put(name, value);
        }
    }

    private static boolean isGlobal(String name) {
        return Character.isUpperCase(name.charAt(0));
    }

    /** ใช้ภายในเพื่อกระโดดออกจากการประเมินทั้งหมด (ไม่ใช่ error) */
    private static final class StopEvaluation extends RuntimeException {
        StopEvaluation() {
            super(null, null, false, false);
        }
    }
}
