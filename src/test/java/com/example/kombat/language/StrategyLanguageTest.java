package com.example.kombat.language;

import com.example.kombat.engine.Direction;
import com.example.kombat.engine.GameConfig;
import com.example.kombat.engine.GameState;
import com.example.kombat.engine.Minion;
import com.example.kombat.engine.MinionType;
import com.example.kombat.engine.Player;
import com.example.kombat.language.evaluator.Evaluator;
import com.example.kombat.language.parser.Parser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * ทดสอบภาษากลยุทธ์ตามสเปค (projectSpec/261200 2568-2 project specifications.md)
 * พิกัดในเทสเป็น 0-based; สเปคเป็น 1-based
 */
class StrategyLanguageTest {

    private GameState gs;
    private Player p1, p2;

    @BeforeEach
    void setUp() {
        gs = new GameState(new GameConfig()); // ค่าตาม sample config: init_budget 10000, init_hp 100
        gs.registerMinionType(new MinionType("A", 0));
        gs.registerMinionType(new MinionType("D5", 5));
        p1 = gs.getPlayer1();
        p2 = gs.getPlayer2();
    }

    private Minion spawn(Player p, String type, int r, int c) {
        return gs.placeMinion(p, type, r, c);
    }

    private void run(Minion m, String script) {
        new Evaluator(gs, m).run(new Parser(script).parseStrategy());
    }

    private long local(Minion m, String name) {
        return m.getLocals().getOrDefault(name, 0L);
    }

    // ---------------- geometry (รูปในสเปค) ----------------

    @Test
    void directionsMatchSpecFigure() {
        // สเปค (2,2) => 0-based (1,1): คอลัมน์คู่แบบ 1-based ถูกยกขึ้น
        assertThat(Direction.UP.step(1, 1)).containsExactly(0, 1);        // (1,2)
        assertThat(Direction.DOWN.step(1, 1)).containsExactly(2, 1);      // (3,2)
        assertThat(Direction.UPLEFT.step(1, 1)).containsExactly(0, 0);    // (1,1)
        assertThat(Direction.DOWNLEFT.step(1, 1)).containsExactly(1, 0);  // (2,1)
        assertThat(Direction.UPRIGHT.step(1, 1)).containsExactly(0, 2);   // (1,3)
        assertThat(Direction.DOWNRIGHT.step(1, 1)).containsExactly(1, 2); // (2,3)
        // สเปค (2,3) => 0-based (1,2): คอลัมน์คี่แบบ 1-based ไม่ถูกยก
        assertThat(Direction.UPLEFT.step(1, 2)).containsExactly(1, 1);    // (2,2)
        assertThat(Direction.DOWNLEFT.step(1, 2)).containsExactly(2, 1);  // (3,2)
        assertThat(Direction.UPRIGHT.step(1, 2)).containsExactly(1, 3);   // (2,4)
        assertThat(Direction.DOWNRIGHT.step(1, 2)).containsExactly(2, 3); // (3,4)
    }

    // ---------------- lexer / parser ----------------

    @Test
    void identifiersAreCaseSensitiveAndMayContainDigits() {
        Minion m = spawn(p1, "A", 4, 4);
        run(m, "x1 = 3  X1 = 7  y = x1 + X1");
        assertThat(local(m, "x1")).isEqualTo(3);
        assertThat(local(m, "y")).isEqualTo(10);
        assertThat(p1.getGlobals().get("X1")).isEqualTo(7);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",                       // ต้องมีอย่างน้อย 1 statement
            "mov up",                 // ไม่ใช่คำสั่ง
            "if (5) move up else move down",   // ลืม then
            "while 5 { move up }",   // ลืมวงเล็บ
            "x = 5 **",              // operator ผิด
            "move north",            // ทิศผิด
            "move left",             // left/right ไม่มีในสเปค
            "shoot up",              // ไม่มี expression
            "while (3) { move up",   // ปิด block ไม่ครบ
            "= 5",                   // assignment ผิด
            "if (1) then move up",   // if ต้องมี else
            "@#$%^",                 // ตัวอักษรแปลก
            "Move up",               // คำสงวนแยกตัวพิมพ์: Move เป็น identifier ต้องตามด้วย =
            "x = 99999999999999999999" // เกิน long
    })
    void invalidStrategiesAreRejected(String script) {
        assertThatThrownBy(() -> new Parser(script).parseStrategy())
                .isInstanceOf(RuntimeException.class)
                .hasMessageStartingWith("Syntax error");
    }

    @Test
    void sampleInvalidCasesFileIsRejectedCaseByCase() throws IOException {
        String all = Files.readString(Path.of("src/test/resources/strategies/strategy2.txt"));
        String[] cases = all.split("# -------- CASE");
        int checked = 0;
        for (String c : cases) {
            if (c.isBlank()) continue;
            String script = "#" + c; // บรรทัดแรกที่เหลือเป็น comment
            assertThatThrownBy(() -> new Parser(script).parseStrategy())
                    .as("case: %s", c.lines().findFirst().orElse(""))
                    .hasMessageStartingWith("Syntax error");
            checked++;
        }
        assertThat(checked).isEqualTo(10);
    }

    /** กลยุทธ์เริ่มต้นที่หน้าเว็บใช้จริง (อ่านจาก js/game.js) */
    private static String defaultFrontendStrategy() throws IOException {
        String js = Files.readString(Path.of("src/main/resources/static/js/game.js"));
        int start = js.indexOf("const defaultStrategy =");
        int open = js.indexOf('`', start);
        int close = js.indexOf('`', open + 1);
        return js.substring(open + 1, close);
    }

    @Test
    void defaultFrontendStrategyParses() throws IOException {
        new Parser(defaultFrontendStrategy()).parseStrategy(); // ต้องไม่ throw
    }

    @Test
    void defaultStrategyDoesNotLeaveMinionsStuckOnTheEdges() throws IOException {
        String script = defaultFrontendStrategy();
        // ไม่มีศัตรูอยู่ในแนวสายตา: P1 อยู่ขอบบน, P2 อยู่ขอบล่าง (คนละคอลัมน์ ไม่เห็นกัน)
        Minion[] top = { spawn(p1, "A", 0, 0), spawn(p1, "A", 0, 2), spawn(p1, "A", 0, 4) };
        Minion bottom = spawn(p2, "A", 7, 7);
        for (int turn = 0; turn < 6; turn++) {
            for (Minion m : top) run(m, script);
            run(bottom, script);
        }
        // ต้องออกจากขอบแล้วไปอยู่แถวกลางกระดาน (สเปคแถว 3-6 => 0-based 2-5)
        for (Minion m : top) assertThat(m.getRow()).as("P1 minion row").isBetween(2, 5);
        assertThat(bottom.getRow()).as("P2 minion row").isBetween(2, 5);
    }

    @Test
    void defaultStrategyShootsAnAdjacentEnemy() throws IOException {
        Minion me = spawn(p1, "A", 4, 4);
        Minion enemy = spawn(p2, "A", 3, 4); // ทิศ up ระยะ 1 => opponent = 11
        run(me, defaultFrontendStrategy());
        assertThat(enemy.getHP()).isEqualTo(100 - 20); // shoot up 20, defense 0
        assertThat(me.getRow()).isEqualTo(4);           // ยิง ไม่เดิน
    }

    // ---------------- arithmetic ----------------

    @Test
    void arithmeticUsesLongWithPrecedenceAndRightAssociativePower() {
        Minion m = spawn(p1, "A", 4, 4);
        run(m, """
                a = 2 + 3 * 4
                b = 2 ^ 3 ^ 2
                c = 7 / 2
                d = 7 % 3
                e = 0 - 7 / 2
                f = 4000000000 * 3
                g = 9223372036854775807 + 1
                h = (1 + 2) * 3
                """);
        assertThat(local(m, "a")).isEqualTo(14);
        assertThat(local(m, "b")).isEqualTo(512);
        assertThat(local(m, "c")).isEqualTo(3);
        assertThat(local(m, "d")).isEqualTo(1);
        assertThat(local(m, "e")).isEqualTo(-3);          // ตัดทศนิยมทิ้ง
        assertThat(local(m, "f")).isEqualTo(12000000000L); // เกิน int ได้
        assertThat(local(m, "g")).isEqualTo(Long.MIN_VALUE); // overflow ได้
        assertThat(local(m, "h")).isEqualTo(9);
    }

    @Test
    void divisionByZeroEndsEvaluationLikeDone() {
        Minion m = spawn(p1, "A", 4, 4);
        run(m, "a = 1  b = 5 / 0  c = 3");
        assertThat(local(m, "a")).isEqualTo(1);
        assertThat(m.getLocals()).doesNotContainKeys("b", "c");

        Minion m2 = spawn(p1, "A", 4, 6);
        run(m2, "a = 1  b = 5 % 0  c = 3");
        assertThat(m2.getLocals()).doesNotContainKeys("b", "c");
    }

    @Test
    void doneStopsEvaluation() {
        Minion m = spawn(p1, "A", 4, 4);
        run(m, "a = 1 { done } a = 2");
        assertThat(local(m, "a")).isEqualTo(1);
    }

    @Test
    void conditionsArePositiveMeansTrue() {
        Minion m = spawn(p1, "A", 4, 4);
        run(m, "if (1) then a = 1 else a = 2  if (0) then b = 1 else b = 2  if (0 - 5) then c = 1 else c = 2");
        assertThat(local(m, "a")).isEqualTo(1);
        assertThat(local(m, "b")).isEqualTo(2);
        assertThat(local(m, "c")).isEqualTo(2);
    }

    @Test
    void whileLoopStopsAfter10000Iterations() {
        Minion m = spawn(p1, "A", 4, 4);
        run(m, "while (1) n = n + 1  after = 1");
        assertThat(local(m, "n")).isEqualTo(10000);
        assertThat(local(m, "after")).isEqualTo(1);
    }

    // ---------------- variables ----------------

    @Test
    void localsPersistAcrossTurnsAndAreNotShared() {
        Minion a = spawn(p1, "A", 4, 4);
        Minion b = spawn(p1, "A", 4, 6);
        run(a, "t = t + 1");
        run(a, "t = t + 1");
        run(b, "t = t + 1");
        assertThat(local(a, "t")).isEqualTo(2);
        assertThat(local(b, "t")).isEqualTo(1);
    }

    @Test
    void globalsAreSharedPerPlayerOnly() {
        Minion a = spawn(p1, "A", 4, 4);
        Minion b = spawn(p1, "A", 4, 6);
        Minion enemy = spawn(p2, "A", 6, 6);
        run(a, "Count = Count + 1");
        run(b, "Count = Count + 1");
        run(enemy, "Count = Count + 1");
        assertThat(p1.getGlobals().get("Count")).isEqualTo(2);
        assertThat(p2.getGlobals().get("Count")).isEqualTo(1);
    }

    @Test
    void specialVariablesAreReadOnly() {
        Minion m = spawn(p1, "A", 2, 5);
        run(m, """
                row = 99  col = 99  Budget = 1  MaxBudget = 1  SpawnsLeft = 1  Int = 1  random = 1
                r = row  c = col  b = Budget  mb = MaxBudget  sl = SpawnsLeft  i = Int
                """);
        assertThat(local(m, "r")).isEqualTo(3);    // 1-based
        assertThat(local(m, "c")).isEqualTo(6);
        assertThat(local(m, "b")).isEqualTo(10000);
        assertThat(local(m, "mb")).isEqualTo(23456);
        assertThat(local(m, "sl")).isEqualTo(46);  // max_spawns 47 - 1 ที่ spawn ไปแล้ว
        assertThat(local(m, "i")).isEqualTo(0);    // ยังไม่ได้เล่นเทิร์นไหน (ln 0 ใช้ไม่ได้)
        assertThat(m.getLocals()).doesNotContainKeys("row", "col", "random");
        assertThat(p1.getGlobals()).isEmpty();
    }

    @Test
    void randomIsBetween0And999() {
        Minion m = spawn(p1, "A", 4, 4);
        run(m, "lo = 1000  hi = 0  i = 0  while (2000 - i) { x = random  if (lo - x) then lo = x else {}  if (x - hi) then hi = x else {}  i = i + 1 }");
        assertThat(local(m, "lo")).isBetween(0L, 999L);
        assertThat(local(m, "hi")).isBetween(0L, 999L);
        assertThat(local(m, "hi")).isGreaterThan(local(m, "lo"));
    }

    @Test
    void interestRateVariableFollowsSpecFormula() {
        p1.incrementTurnCount();
        p1.incrementTurnCount(); // t = 2
        Minion m = spawn(p1, "A", 4, 4);
        run(m, "i = Int");
        double expected = 5 * Math.log10(10000) * Math.log(2); // = 13.86
        assertThat(local(m, "i")).isEqualTo((long) expected);
    }

    // ---------------- move ----------------

    @Test
    void moveCostsOneEvenWhenBlocked() {
        Minion m = spawn(p1, "A", 0, 0);
        run(m, "move up"); // ออกนอกกระดาน => no-op แต่ยังเสีย 1
        assertThat(m.getRow()).isEqualTo(0);
        assertThat(p1.getBudget()).isEqualTo(9999);

        spawn(p1, "A", 1, 0);
        run(m, "move down"); // มีคนขวาง
        assertThat(m.getRow()).isEqualTo(0);
        assertThat(p1.getBudget()).isEqualTo(9998);

        run(m, "move downright"); // (0,0) -> (1,1)
        assertThat(m.getRow()).isEqualTo(1);
        assertThat(m.getCol()).isEqualTo(1);
        assertThat(p1.getBudget()).isEqualTo(9997);
    }

    @Test
    void moveWithoutBudgetEndsEvaluation() {
        Minion m = spawn(p1, "A", 4, 4);
        p1.spendBudget(p1.getBudget() - 0.5); // เหลือ 0.5
        run(m, "a = 1  move up  a = 2");
        assertThat(local(m, "a")).isEqualTo(1);
        assertThat(m.getRow()).isEqualTo(4);
    }

    // ---------------- shoot ----------------

    @Test
    void shootDamageUsesDefenseFactor() {
        Minion shooter = spawn(p1, "A", 4, 4);
        Minion target = spawn(p2, "D5", 3, 4); // อยู่ทิศ up
        run(shooter, "shoot up 30");
        assertThat(target.getHP()).isEqualTo(100 - (30 - 5));
        assertThat(p1.getBudget()).isEqualTo(10000 - 31);

        run(shooter, "shoot up 2"); // x - d ติดลบ => โดนอย่างน้อย 1
        assertThat(target.getHP()).isEqualTo(74);
    }

    @Test
    void shootKillsAndRemovesMinionImmediately() {
        Minion shooter = spawn(p1, "A", 4, 4);
        Minion target = spawn(p2, "A", 5, 4); // ทิศ down
        run(shooter, "shoot down 1000  o = opponent");
        assertThat(target.isDead()).isTrue();
        assertThat(target.getHP()).isEqualTo(0);
        assertThat(gs.getBoard().isEmpty(5, 4)).isTrue();
        assertThat(p2.getMinions()).isEmpty();
        assertThat(local(shooter, "o")).isEqualTo(0);
    }

    @Test
    void shootEmptyHexStillPays() {
        Minion shooter = spawn(p1, "A", 4, 4);
        run(shooter, "shoot up 10");
        assertThat(p1.getBudget()).isEqualTo(10000 - 11);
    }

    @Test
    void shootWithoutEnoughBudgetIsNoOpAndEvaluationContinues() {
        Minion shooter = spawn(p1, "A", 4, 4);
        Minion target = spawn(p2, "A", 3, 4);
        run(shooter, "shoot up 10000  after = 1"); // ต้องการ 10001 แต่มี 10000
        assertThat(target.getHP()).isEqualTo(100);
        assertThat(p1.getBudget()).isEqualTo(10000);
        assertThat(local(shooter, "after")).isEqualTo(1);
    }

    @Test
    void shootingOwnMinionWorksTheSame() {
        Minion shooter = spawn(p1, "A", 4, 4);
        Minion friend = spawn(p1, "A", 3, 4);
        run(shooter, "shoot up 40");
        assertThat(friend.getHP()).isEqualTo(60);
    }

    // ---------------- info expressions ----------------

    @Test
    void opponentReturnsDistanceTimesTenPlusDirection() {
        Minion m = spawn(p1, "A", 4, 4);
        run(m, "o = opponent");
        assertThat(local(m, "o")).isEqualTo(0); // ไม่มีศัตรู

        spawn(p2, "A", 2, 4); // up 2 ช่อง
        run(m, "o = opponent");
        assertThat(local(m, "o")).isEqualTo(21);

        spawn(p2, "A", 4, 5); // (4,4) col คู่ (ไม่ยก) => downright = (5,5), upright = (4,5)
        run(m, "o = opponent");
        assertThat(local(m, "o")).isEqualTo(12);
    }

    @Test
    void opponentTieBreaksBySmallestValueAndIgnoresHexesOffTheSixLines() {
        Minion m = spawn(p1, "A", 4, 4);
        spawn(p2, "A", 5, 4);  // down 1 => 14
        spawn(p2, "A", 4, 3);  // upleft 1 => 16
        spawn(p2, "A", 2, 5);  // ไม่อยู่บน 6 แนว => ไม่ถูกรายงาน
        run(m, "o = opponent");
        assertThat(local(m, "o")).isEqualTo(14);
    }

    @Test
    void allyIgnoresSelfAndOpponents() {
        Minion m = spawn(p1, "A", 4, 4);
        spawn(p2, "A", 3, 4);       // ศัตรูทิศ up
        spawn(p1, "A", 7, 4);       // พวกเดียวกัน down 3
        run(m, "a = ally  o = opponent");
        assertThat(local(m, "a")).isEqualTo(34);
        assertThat(local(m, "o")).isEqualTo(11);
    }

    @Test
    void nearbyEncodesHpDigitsDefenseDigitsAndDistance() {
        Minion m = spawn(p1, "A", 4, 4);
        spawn(p2, "D5", 2, 4);  // up 2: HP 100 (3 หลัก), def 5 (1 หลัก)
        spawn(p1, "A", 6, 4);   // down 2: ally
        run(m, "u = nearby up  d = nearby down  n = nearby upleft");
        assertThat(local(m, "u")).isEqualTo(312);
        assertThat(local(m, "d")).isEqualTo(-312);
        assertThat(local(m, "n")).isEqualTo(0);
    }

    // ---------------- engine helpers ----------------

    @Test
    void spawnUsesInitHpAndCountsTowardMaxSpawns() {
        Minion m = spawn(p1, "A", 4, 4);
        assertThat(m.getHP()).isEqualTo(100);
        assertThat(gs.spawnsLeft(p1)).isEqualTo(46);
    }

    @Test
    void configParsesSpecKeys() throws IOException {
        GameConfig c = GameConfig.parse(new StringReader("""
                max_spawns=3
                spawn_cost = 7
                unknown=5
                init_hp=abc
                """));
        assertThat(c.getMaxSpawns()).isEqualTo(3);
        assertThat(c.getSpawnCost()).isEqualTo(7);
        assertThat(c.getInitHp()).isEqualTo(100); // ค่าผิด => ใช้ค่าเริ่มต้น
    }

    // ---------------- กันเซิร์ฟเวอร์ค้าง / stack ล้น ----------------

    @Test
    void nestedWhileLoopsShareOneTotalIterationLimit() {
        Minion m = spawn(p1, "A", 3, 3);
        long start = System.nanoTime();
        // ไม่มีเพดานรวม จะวน 10000^3 รอบ (ค้างหลายชั่วโมง)
        run(m, "while (1) while (1) while (1) x = x + 1");
        assertThat(System.nanoTime() - start).isLessThan(5_000_000_000L);
        assertThat(local(m, "x")).isLessThanOrEqualTo(Evaluator.MAX_TOTAL_LOOP_ITERATIONS);
    }

    @Test
    void singleWhileLoopStillRunsTenThousandTimes() {
        Minion m = spawn(p1, "A", 3, 3);
        run(m, "while (1) x = x + 1");
        assertThat(local(m, "x")).isEqualTo(Evaluator.MAX_LOOP_ITERATIONS);
    }

    @Test
    void deeplyNestedStrategyIsASyntaxErrorNotACrash() {
        String deepParens = "x = " + "(".repeat(20000) + "1" + ")".repeat(20000);
        assertThatThrownBy(() -> new Parser(deepParens).parseStrategy())
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("nested too deeply");
        String deepBlocks = "{".repeat(20000) + "done" + "}".repeat(20000);
        assertThatThrownBy(() -> new Parser(deepBlocks).parseStrategy())
                .hasMessageContaining("nested too deeply");
        String deepPower = "x = 1" + " ^ 1".repeat(20000);
        assertThatThrownBy(() -> new Parser(deepPower).parseStrategy())
                .hasMessageContaining("nested too deeply");
        // ซ้อนพอประมาณยังใช้ได้
        new Parser("x = " + "(".repeat(50) + "1" + ")".repeat(50)).parseStrategy();
    }

    @Test
    void veryLongFlatExpressionEndsTheTurnInsteadOfCrashing() {
        Minion m = spawn(p1, "A", 3, 3);
        // parse ได้ (ไม่ซ้อน) แต่ตอนรันลึกมาก: ต้องจบเทิร์นของตัวนี้ ไม่ใช่ทำเซิร์ฟเวอร์พัง
        run(m, "y = 7 x = 1" + " + 1".repeat(200_000));
        assertThat(local(m, "y")).isEqualTo(7);
    }

    // ---------------- strat1.txt (Sample minion strategy ของสเปค ที่แก้แล้ว) ----------------

    private static String strat1() throws IOException {
        return Files.readString(Path.of("strat1.txt"));
    }

    @Test
    void strat1KillsAnAdjacentOpponentWithOneShot() throws IOException {
        Minion me = spawn(p1, "A", 4, 4);
        Minion enemy = spawn(p2, "D5", 3, 4); // up ระยะ 1, HP 100 (3 หลัก), defense 5 (1 หลัก)
        run(me, strat1());
        // cost = 10^3 + 10^1 = 1010 => ดาเมจ 1010 - 5 >= 100 ตายในนัดเดียว (เสีย 1010 + 1)
        // action ที่เหลืออีก 2 ครั้ง: ไม่เห็นศัตรูแล้ว เดินสุ่ม ครั้งละ 1 (ถ้าทุกทางถูกขวาง จะไม่เดิน)
        assertThat(enemy.isDead()).isTrue();
        assertThat(p1.getBudget()).isBetween(10000.0 - 1011 - 2, 10000.0 - 1011);
        assertThat(local(me, "t")).isEqualTo(1);
    }

    @Test
    void strat1WalksTowardsAFarOpponentThenShoots() throws IOException {
        Minion me = spawn(p1, "A", 4, 4);
        Minion enemy = spawn(p2, "A", 1, 4); // up ระยะ 3
        run(me, strat1());
        // action 1, 2: เดินขึ้น (เดิมเดินผิดทิศ) / action 3: ติดกันแล้ว ยิงตาย
        assertThat(me.getRow()).isEqualTo(2);
        assertThat(me.getCol()).isEqualTo(4);
        assertThat(enemy.isDead()).isTrue();
    }

    @Test
    void strat1DoesAtMostThreeActionsWhenBlocked() throws IOException {
        Minion me = spawn(p1, "A", 4, 4);
        spawn(p1, "A", 3, 4);               // พวกเดียวกันขวางทางขึ้น
        spawn(p2, "A", 0, 4);               // ศัตรูอยู่ไกลทางขึ้น
        run(me, strat1());
        // เดินชนพวกเดียวกัน 3 ครั้ง (ครั้งละ 1) แล้วหยุด ไม่ผลาญงบจนเหลือ 100
        assertThat(me.getRow()).isEqualTo(4);
        assertThat(p1.getBudget()).isEqualTo(10000 - 3);
    }
}
