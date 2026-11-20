package com.example.kombat.engine;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.StringReader;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;

/** บอทเล่นตามกติกาแบบง่าย และเล่นจนจบเกมได้โดยไม่ผิดกติกา */
class BotTest {

    private static final String CHASE = """
            target = opponent
            if (target) then {
                dist = target / 10  dir = target % 10
                if (dist - 1) then {
                    if (dir - 5) then move upleft else if (dir - 4) then move downleft else
                    if (dir - 3) then move down else if (dir - 2) then move downright else
                    if (dir - 1) then move upright else move up
                } else {
                    if (dir - 5) then shoot upleft 40 else if (dir - 4) then shoot downleft 40 else
                    if (dir - 3) then shoot down 40 else if (dir - 2) then shoot downright 40 else
                    if (dir - 1) then shoot upright 40 else shoot up 40
                }
            } else {
                d = random % 6
                if (d) then { if (d - 1) then { if (d - 2) then { if (d - 3) then { if (d - 4) then move upleft else move downleft } else move down } else move downright } else move upright } else move up
            }
            """;

    private static GameState game(String configText) throws IOException {
        GameState gs = new GameState(GameConfig.parse(new StringReader(configText)));
        gs.registerMinionType(new MinionType("Chaser", 2, CHASE));
        gs.registerMinionType(new MinionType("Idle", 5, "done"));
        return gs;
    }

    @Test
    void setupTurnPlacesAFreeMinionInOwnZone() throws IOException {
        GameState gs = game("");
        Random rnd = new Random(1);
        Bot.playTurn(gs, gs.getPlayer1(), rnd);
        Minion m = gs.getPlayer1().getMinions().get(0);
        assertThat(gs.getSpawnableOwner(m.getRow(), m.getCol())).isSameAs(gs.getPlayer1());
        assertThat(gs.getPlayer1().getBudget()).isEqualTo(10000);
        assertThat(gs.getCurrentPlayer()).isSameAs(gs.getPlayer2());
    }

    @Test
    void spawnsWhenAffordableAndBuysHexOnlyWhenZoneIsFull() throws IOException {
        GameState gs = game("spawn_cost=100\nhex_purchase_cost=1000\ninit_budget=100000\nmax_budget=1000000\nturn_budget=0");
        Random rnd = new Random(2);
        Player p1 = gs.getPlayer1();
        // setup ของทั้งสองฝั่ง
        Bot.playTurn(gs, p1, rnd);
        Bot.playTurn(gs, gs.getPlayer2(), rnd);

        // เทิร์นที่ 1-4 ของ P1: ช่องว่างยังเหลือ => spawn อย่างเดียว ไม่ซื้อ hex
        for (int i = 0; i < 4; i++) {
            int owned = countOwned(gs, p1);
            Bot.playTurn(gs, p1, rnd);
            assertThat(countOwned(gs, p1)).isEqualTo(owned);
            Bot.playTurn(gs, gs.getPlayer2(), rnd);
        }
        // spawn ไปแล้ว 5 ครั้ง (setup + 4) ช่องเริ่มต้นอาจว่างเพราะมินเนี่ยนเดินออกไป
        assertThat(p1.getSpawnCount()).isEqualTo(5);

        // บังคับให้พื้นที่ spawn เต็ม แล้วดูว่าบอทซื้อ hex เพิ่ม
        for (int[] h : gs.freeSpawnHexes(p1)) gs.placeMinion(p1, "Idle", h[0], h[1]);
        int owned = countOwned(gs, p1);
        Bot.playTurn(gs, p1, rnd);
        assertThat(countOwned(gs, p1)).isEqualTo(owned + 1);
    }

    @Test
    void doesNotSpawnWithoutBudget() throws IOException {
        GameState gs = game("init_budget=50\nspawn_cost=100\nturn_budget=0");
        Random rnd = new Random(3);
        Bot.playTurn(gs, gs.getPlayer1(), rnd);  // free
        Bot.playTurn(gs, gs.getPlayer2(), rnd);  // free
        Bot.playTurn(gs, gs.getPlayer1(), rnd);
        assertThat(gs.getPlayer1().getSpawnCount()).isEqualTo(1);
    }

    @Test
    void botVsBotGamesAlwaysFinishByTheRules() throws IOException {
        for (long seed = 0; seed < 30; seed++) {
            GameState gs = game("max_turns=40");
            Random rnd = new Random(seed);
            int safety = 0;
            while (!gs.isOver()) {
                Bot.playTurn(gs, gs.getCurrentPlayer(), rnd);
                assertThat(++safety).as("seed %d", seed).isLessThan(200);
            }
            assertThat(gs.getEndReason()).isNotBlank();
            assertThat(gs.getPlayer1().getTurnCount()).isLessThanOrEqualTo(40);
            assertThat(gs.getPlayer1().getSpawnCount()).isLessThanOrEqualTo(47);
            assertThat(gs.getPlayer1().getBudget()).isLessThanOrEqualTo(23456);
        }
    }

    private static int countOwned(GameState gs, Player p) {
        int n = 0;
        for (int r = 0; r < 8; r++)
            for (int c = 0; c < 8; c++)
                if (gs.getSpawnableOwner(r, c) == p) n++;
        return n;
    }
}
