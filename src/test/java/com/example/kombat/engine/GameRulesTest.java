package com.example.kombat.engine;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.StringReader;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

/** กติกาเกมตามสเปค: setup, ลำดับเทิร์น, งบ/ดอกเบี้ย, ซื้อ hex, spawn, จบเกม */
class GameRulesTest {

    private GameState gs;
    private Player p1, p2;

    private static GameConfig config(String text) {
        try {
            return GameConfig.parse(new StringReader(text));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private void newGame(GameConfig c) {
        gs = new GameState(c);
        gs.registerMinionType(new MinionType("A", 0));
        p1 = gs.getPlayer1();
        p2 = gs.getPlayer2();
    }

    @BeforeEach
    void setUp() {
        newGame(new GameConfig()); // sample config ของสเปค
    }

    /** ทั้งสองคนวางฟรีในพื้นที่เริ่มต้น แล้วเริ่มเทิร์นแรกของ P1 */
    private void finishSetup() {
        gs.spawn(p1, "A", "done", 0, 0);
        gs.endTurn(p1);
        gs.spawn(p2, "A", "done", 7, 7);
        gs.endTurn(p2);
    }

    // ---------------- setup ----------------

    @Test
    void initialSpawnZonesMatchSpecFigure() {
        int[][] p1Zone = {{0, 0}, {0, 1}, {0, 2}, {1, 0}, {1, 1}};
        int[][] p2Zone = {{7, 5}, {6, 6}, {7, 6}, {6, 7}, {7, 7}};
        int count1 = 0, count2 = 0;
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                if (gs.getSpawnableOwner(r, c) == p1) count1++;
                if (gs.getSpawnableOwner(r, c) == p2) count2++;
            }
        }
        assertThat(count1).isEqualTo(5);
        assertThat(count2).isEqualTo(5);
        for (int[] h : p1Zone) assertThat(gs.getSpawnableOwner(h[0], h[1])).isSameAs(p1);
        for (int[] h : p2Zone) assertThat(gs.getSpawnableOwner(h[0], h[1])).isSameAs(p2);
    }

    @Test
    void setupSpawnIsFreeAndRequired() {
        assertThat(gs.getPhase()).isEqualTo(GameState.Phase.SETUP);
        assertThatThrownBy(() -> gs.endTurn(p1)).hasMessageContaining("free minion");
        assertThatThrownBy(() -> gs.buyHex(p1, 2, 0)).hasMessageContaining("setup");

        gs.spawn(p1, "A", null, 0, 0);
        assertThat(p1.getBudget()).isEqualTo(10000);
        assertThat(p1.getSpawnCount()).isEqualTo(1); // นับรวมใน max_spawns
        gs.endTurn(p1);
        assertThat(gs.getCurrentPlayer()).isSameAs(p2);

        gs.spawn(p2, "A", null, 7, 7);
        gs.endTurn(p2);
        assertThat(gs.getPhase()).isEqualTo(GameState.Phase.PLAYING);
        assertThat(gs.getCurrentPlayer()).isSameAs(p1);
        assertThat(gs.getRound()).isEqualTo(1);
    }

    @Test
    void cannotActOutOfTurn() {
        assertThatThrownBy(() -> gs.spawn(p2, "A", null, 7, 7)).hasMessageContaining("not your turn");
        assertThatThrownBy(() -> gs.endTurn(p2)).hasMessageContaining("not your turn");
    }

    // ---------------- budget ----------------

    @Test
    void turnStartAddsTurnBudgetThenInterestThenCaps() {
        finishSetup();
        // P1 เทิร์น 1: +90 แล้วดอกเบี้ย ln(1) = 0
        assertThat(p1.getTurnCount()).isEqualTo(1);
        assertThat(p1.getBudget()).isEqualTo(10090);
        assertThat(p2.getBudget()).isEqualTo(10000); // P2 ยังไม่ถึงเทิร์น

        gs.endTurn(p1);
        assertThat(p2.getBudget()).isEqualTo(10090);
        gs.endTurn(p2);

        // P1 เทิร์น 2: m = 10090 + 90 = 10180, r = 5 * log10(m) * ln 2
        double m = 10180;
        double expected = m + m * (5 * Math.log10(m) * Math.log(2)) / 100;
        assertThat(p1.getBudget()).isCloseTo(expected, within(1e-6));
        assertThat(p1.getBudget() % 1).isNotZero(); // เก็บทศนิยม (double)
    }

    @Test
    void budgetIsCappedAtMaxBudget() {
        newGame(config("init_budget=23400\nmax_budget=23456\nturn_budget=90"));
        finishSetup();
        assertThat(p1.getBudget()).isEqualTo(23456);
    }

    @Test
    void noInterestWhenBudgetBelowOne() {
        newGame(config("init_budget=0\nturn_budget=0"));
        finishSetup();
        gs.endTurn(p1);
        gs.endTurn(p2);
        assertThat(p1.getBudget()).isEqualTo(0);
    }

    // ---------------- buy hex ----------------

    @Test
    void buyHexMustBeAdjacentAffordableOncePerTurnAndBeforeSpawn() {
        finishSetup();
        assertThatThrownBy(() -> gs.buyHex(p1, 4, 4)).hasMessageContaining("adjacent");
        assertThatThrownBy(() -> gs.buyHex(p1, 0, 1)).hasMessageContaining("already");

        gs.buyHex(p1, 2, 0); // ติดกับ (1,0)
        assertThat(gs.getSpawnableOwner(2, 0)).isSameAs(p1);
        assertThat(p1.getBudget()).isEqualTo(10090 - 1000);
        assertThatThrownBy(() -> gs.buyHex(p1, 2, 1)).hasMessageContaining("one hex");

        gs.endTurn(p1);
        gs.spawn(p2, "A", null, 6, 7);
        assertThatThrownBy(() -> gs.buyHex(p2, 5, 7)).hasMessageContaining("before spawning");
    }

    @Test
    void buyHexNeedsEnoughBudget() {
        newGame(config("init_budget=500\nhex_purchase_cost=1000"));
        finishSetup();
        assertThatThrownBy(() -> gs.buyHex(p1, 2, 0)).hasMessageContaining("budget");
    }

    // ---------------- spawn ----------------

    @Test
    void spawnRules() {
        finishSetup();
        assertThatThrownBy(() -> gs.spawn(p1, "A", null, 4, 4)).hasMessageContaining("own spawn hexes");
        assertThatThrownBy(() -> gs.spawn(p1, "A", null, 7, 6)).hasMessageContaining("own spawn hexes");
        assertThatThrownBy(() -> gs.spawn(p1, "A", null, 0, 0)).hasMessageContaining("occupied");
        assertThatThrownBy(() -> gs.spawn(p1, "Nope", null, 0, 1)).hasMessageContaining("Unknown");
        assertThatThrownBy(() -> gs.spawn(p1, "A", "move left", 0, 1)).hasMessageContaining("Invalid strategy");
        assertThat(p1.getBudget()).isEqualTo(10090); // ไม่โดนหักเงินเมื่อถูกปฏิเสธ

        Minion m = gs.spawn(p1, "A", "done", 0, 1);
        assertThat(m.getHP()).isEqualTo(100);
        assertThat(p1.getBudget()).isEqualTo(10090 - 100);
        assertThatThrownBy(() -> gs.spawn(p1, "A", null, 0, 2)).hasMessageContaining("one minion");
    }

    @Test
    void spawnNeedsBudgetAndRespectsMaxSpawns() {
        newGame(config("max_spawns=2\ninit_budget=150\nturn_budget=0\nspawn_cost=100"));
        finishSetup();
        gs.spawn(p1, "A", null, 0, 1);   // spawn ที่ 2 (รวม free)
        gs.endTurn(p1);
        gs.endTurn(p2);
        assertThatThrownBy(() -> gs.spawn(p1, "A", null, 0, 2)).hasMessageContaining("maximum");

        newGame(config("init_budget=50\nspawn_cost=100\nturn_budget=0"));
        finishSetup();
        assertThatThrownBy(() -> gs.spawn(p1, "A", null, 0, 1)).hasMessageContaining("budget");
    }

    // ---------------- turn order / strategies ----------------

    @Test
    void onlyTheCurrentPlayersMinionsRunAtTheEndOfTheirTurn() {
        gs.spawn(p1, "A", "Ran = Ran + 1", 0, 0);
        gs.endTurn(p1);
        gs.spawn(p2, "A", "Ran = Ran + 1", 7, 7);
        gs.endTurn(p2);                    // setup ไม่รันกลยุทธ์
        assertThat(p1.getGlobals()).isEmpty();

        gs.endTurn(p1);
        assertThat(p1.getGlobals().get("Ran")).isEqualTo(1);
        assertThat(p2.getGlobals()).isEmpty();

        gs.endTurn(p2);
        assertThat(p2.getGlobals().get("Ran")).isEqualTo(1);
        assertThat(gs.getRound()).isEqualTo(2);
    }

    @Test
    void minionsRunOldestFirst() {
        gs.spawn(p1, "A", "Order = Order * 10 + 1", 0, 0);
        gs.endTurn(p1);
        gs.spawn(p2, "A", null, 7, 7);
        gs.endTurn(p2);
        gs.spawn(p1, "A", "Order = Order * 10 + 2", 0, 1);
        gs.endTurn(p1);
        assertThat(p1.getGlobals().get("Order")).isEqualTo(12);
    }

    // ---------------- endgame ----------------

    @Test
    void gameEndsWhenAPlayerHasNoMinions() {
        // P1 ยิงตัวเองทิ้ง (self destruction) ตอนจบเทิร์น
        gs.spawn(p1, "A", "done", 0, 0);
        gs.endTurn(p1);
        gs.spawn(p2, "A", "done", 7, 7);
        gs.endTurn(p2);
        gs.spawn(p1, "A", "shoot up 1000", 1, 0); // ยิงขึ้นไปโดน (0,0) ของตัวเอง
        gs.endTurn(p1);
        // (1,0) ยิง (0,0) ตาย, แต่ (1,0) ยังอยู่ => เกมยังไม่จบ
        assertThat(gs.isOver()).isFalse();

        // ให้ P2 ยิงตัวเองจนหมด
        newGame(new GameConfig());
        gs.spawn(p1, "A", "done", 0, 0);
        gs.endTurn(p1);
        gs.spawn(p2, "A", "done", 7, 7);
        gs.endTurn(p2);
        gs.endTurn(p1);
        gs.spawn(p2, "A", "shoot down 1000", 6, 7); // (6,7) ยิงลงไปโดน (7,7)
        gs.endTurn(p2);
        assertThat(gs.isOver()).isFalse();
        assertThat(p2.getMinions()).hasSize(1);
    }

    @Test
    void lastMinionKilledEndsTheGame() {
        gs.spawn(p1, "A", "done", 1, 1);
        gs.endTurn(p1);
        gs.spawn(p2, "A", "done", 7, 7);
        gs.endTurn(p2);
        // ย้ายมินเนี่ยนของ P2 ไปติดกับของ P1 แล้วให้ P1 ยิง
        Minion enemy = p2.getMinions().get(0);
        gs.getBoard().move(enemy, 2, 1);           // ใต้ (1,1)
        gs.placeMinion(p1, "A", 4, 4).setStrategy("done");
        p1.getMinions().get(0).setStrategy("shoot down 500");
        gs.endTurn(p1);
        assertThat(gs.isOver()).isTrue();
        assertThat(gs.getWinner()).isSameAs(p1);
        assertThat(gs.getEndReason()).contains("Player 2 has no minions");
        assertThatThrownBy(() -> gs.endTurn(p2)).hasMessageContaining("over");
    }

    @Test
    void turnLimitDecidedByMinionCountThenHpThenBudget() {
        newGame(config("max_turns=1\nturn_budget=0"));
        gs.spawn(p1, "A", "done", 0, 0);
        gs.endTurn(p1);
        gs.spawn(p2, "A", "done", 7, 7);
        gs.endTurn(p2);
        gs.spawn(p1, "A", "done", 0, 1);          // P1 มี 2 ตัว
        gs.endTurn(p1);
        assertThat(gs.isOver()).isFalse();       // P2 ยังไม่ครบ 1 เทิร์น
        gs.endTurn(p2);
        assertThat(gs.isOver()).isTrue();
        assertThat(gs.getWinner()).isSameAs(p1);
        assertThat(gs.getEndReason()).contains("More minions");

        // จำนวนเท่ากัน => ตัดสินด้วย HP รวม
        newGame(config("max_turns=1\nturn_budget=0"));
        gs.spawn(p1, "A", "done", 0, 0);
        gs.endTurn(p1);
        gs.spawn(p2, "A", "done", 7, 7);
        gs.endTurn(p2);
        p1.getMinions().get(0).setHP(50);
        gs.endTurn(p1);
        gs.endTurn(p2);
        assertThat(gs.getWinner()).isSameAs(p2);
        assertThat(gs.getEndReason()).contains("HP");

        // จำนวนและ HP เท่ากัน => ตัดสินด้วยงบ
        newGame(config("max_turns=1\nturn_budget=0"));
        gs.spawn(p1, "A", "done", 0, 0);
        gs.endTurn(p1);
        gs.spawn(p2, "A", "done", 7, 7);
        gs.endTurn(p2);
        p1.spendBudget(1);
        gs.endTurn(p1);
        gs.endTurn(p2);
        assertThat(gs.getWinner()).isSameAs(p2);
        assertThat(gs.getEndReason()).contains("budget");

        // เท่ากันหมด => เสมอ
        newGame(config("max_turns=1\nturn_budget=0"));
        finishSetup();
        gs.endTurn(p1);
        gs.endTurn(p2);
        assertThat(gs.isOver()).isTrue();
        assertThat(gs.getWinner()).isNull();
        assertThat(gs.getEndReason()).contains("tie");
    }
}
