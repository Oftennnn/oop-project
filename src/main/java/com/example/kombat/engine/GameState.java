package com.example.kombat.engine;

import com.example.kombat.language.ast.Node;
import com.example.kombat.language.evaluator.Evaluator;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * สถานะเกมทั้งหมด และเป็นผู้ตัดสินกติกาเพียงคนเดียว (หน้าเว็บแค่ส่งคำขอมา)
 *
 * ลำดับตามสเปค:
 * SETUP   : ผู้เล่น 1 แล้วผู้เล่น 2 วางมินเนี่ยนฟรีคนละ 1 ตัวในพื้นที่ของตัวเอง
 * PLAYING : แต่ละเทิร์นของผู้เล่น
 *           1) ได้ turn_budget แล้วคิดดอกเบี้ย แล้วตัดส่วนเกิน max_budget
 *           2) ซื้อ hex ได้ 1 ช่อง (ต้องก่อน spawn และติดกับพื้นที่ spawn เดิม)
 *           3) spawn ได้ 1 ตัว
 *           4) จบเทิร์น: มินเนี่ยนของผู้เล่นคนนั้นรันกลยุทธ์ จากเก่าสุด -> ใหม่สุด
 * OVER    : มีผู้ชนะ/เสมอแล้ว
 */
public class GameState {

    public enum Phase { SETUP, PLAYING, OVER }

    private final Board board;
    private final Player player1;
    private final Player player2;
    private final GameConfig config;
    // เรียงตามลำดับที่ตกลงกันตอน setup
    private final Map<String, MinionType> minionTypes = new LinkedHashMap<>();

    // เจ้าของพื้นที่ spawn ของแต่ละช่อง (null = ยังไม่มีใครเป็นเจ้าของ)
    private final Player[][] spawnableOwner;

    private Phase phase = Phase.SETUP;
    private Player currentPlayer;
    private int round = 0;                   // 0 = setup, 1.. = รอบที่เล่น (P1 แล้ว P2)

    private boolean boughtHexThisTurn = false;
    private boolean spawnedThisTurn = false;

    private Player winner = null;            // ใช้เมื่อ phase == OVER (null = เสมอ)
    private String endReason = null;

    public GameState(GameConfig config){
        this.config = config;
        board = new Board(config.getBoardSize());
        player1 = new Player("Player1", config.getInitBudget());
        player2 = new Player("Player2", config.getInitBudget());
        currentPlayer = player1;

        int n = config.getBoardSize();
        spawnableOwner = new Player[n][n];
        // พื้นที่เริ่มต้นตามรูปในสเปค (0-based): มุมซ้ายบน 5 ช่อง / มุมขวาล่าง 5 ช่อง
        int[][] p1Zone = {{0, 0}, {0, 1}, {0, 2}, {1, 0}, {1, 1}};
        int[][] p2Zone = {{n - 1, n - 3}, {n - 2, n - 2}, {n - 1, n - 2}, {n - 2, n - 1}, {n - 1, n - 1}};
        for (int[] h : p1Zone) spawnableOwner[h[0]][h[1]] = player1;
        for (int[] h : p2Zone) spawnableOwner[h[0]][h[1]] = player2;
    }

    public void registerMinionType(MinionType type){
        minionTypes.put(type.getName(), type);
    }

    public Map<String, MinionType> getMinionTypes() {
        return minionTypes;
    }

    // ===================== คำสั่งของผู้เล่น (เช็กกติกาทั้งหมด) =====================

    /** ซื้อ hex ให้เป็นพื้นที่ spawn ของตัวเอง */
    public void buyHex(Player p, int r, int c){
        requireTurnOf(p);
        if (phase != Phase.PLAYING) throw new GameRuleException("Buying hexes is not allowed during setup.");
        if (boughtHexThisTurn) throw new GameRuleException("You can buy only one hex per turn.");
        if (spawnedThisTurn) throw new GameRuleException("Buy a hex before spawning, not after.");
        if (!board.isInside(r, c)) throw new GameRuleException("That hex is outside the territory.");
        if (spawnableOwner[r][c] != null) throw new GameRuleException("That hex is already a spawn hex.");
        if (!isAdjacentToOwnSpawnable(p, r, c)) throw new GameRuleException("The hex must be adjacent to your spawn hexes.");
        if (p.getBudget() < config.getHexPurchaseCost()) throw new GameRuleException("Not enough budget to buy a hex.");

        p.spendBudget(config.getHexPurchaseCost());
        spawnableOwner[r][c] = p;
        boughtHexThisTurn = true;
    }

    /**
     * spawn มินเนี่ยน: ฟรีตอน SETUP, ระหว่างเกมเสีย spawn_cost
     * มินเนี่ยนใช้กลยุทธ์และ defense ของชนิด (ตกลงกันตอน setup)
     */
    public Minion spawn(Player p, String typeName, int r, int c){
        requireTurnOf(p);
        if (spawnedThisTurn) throw new GameRuleException("You can spawn only one minion per turn.");
        MinionType type = minionTypes.get(typeName);
        if (type == null) throw new GameRuleException("Unknown minion kind: " + typeName);
        if (p.getSpawnCount() >= config.getMaxSpawns())
            throw new GameRuleException("You reached the maximum of " + config.getMaxSpawns() + " spawns.");
        if (!board.isInside(r, c) || spawnableOwner[r][c] != p)
            throw new GameRuleException("You can only spawn on your own spawn hexes.");
        if (!board.isEmpty(r, c)) throw new GameRuleException("That hex is occupied.");

        boolean free = (phase == Phase.SETUP);
        if (!free && p.getBudget() < config.getSpawnCost())
            throw new GameRuleException("Not enough budget to spawn.");

        if (!free) p.spendBudget(config.getSpawnCost());
        Minion m = placeMinion(p, typeName, r, c);
        spawnedThisTurn = true;
        return m;
    }

    /** จบเทิร์นของผู้เล่น p แล้วเริ่มเทิร์นของอีกคน */
    public void endTurn(Player p){
        requireTurnOf(p);

        if (phase == Phase.SETUP) {
            if (!spawnedThisTurn) throw new GameRuleException("Place your free minion before ending your setup turn.");
            if (p == player1) {
                switchTo(player2);
            } else {
                // ทั้งสองคนวางฟรีครบแล้ว เริ่มเกมจริง
                phase = Phase.PLAYING;
                round = 1;
                switchTo(player1);
                startTurn(player1);
            }
            return;
        }

        // 4) มินเนี่ยนของผู้เล่นคนนี้รันกลยุทธ์
        executePlayerMinions(p);

        if (checkEndgame()) return;

        Player next = other(p);
        if (next == player1) round++;
        switchTo(next);
        startTurn(next);
    }

    // ===================== การเริ่มเทิร์น / จบเกม =====================

    /** ต้นเทิร์น: + turn_budget, + ดอกเบี้ย, ตัดส่วนเกิน max_budget */
    private void startTurn(Player p){
        p.incrementTurnCount();
        p.addBudget(config.getTurnBudget());

        double m = p.getBudget();
        double ratePct = config.interestRatePct(m, p.getTurnCount()); // 0 ถ้า m < 1
        p.addBudget(m * ratePct / 100);

        if (p.getBudget() > config.getMaxBudget()) {
            p.spendBudget(p.getBudget() - config.getMaxBudget());
        }
    }

    private void switchTo(Player p){
        currentPlayer = p;
        boughtHexThisTurn = false;
        spawnedThisTurn = false;
    }

    /** @return true ถ้าเกมจบแล้ว */
    private boolean checkEndgame(){
        boolean p1Empty = player1.getMinions().isEmpty();
        boolean p2Empty = player2.getMinions().isEmpty();
        if (p1Empty || p2Empty) {
            if (p1Empty && p2Empty) finish(null, "Both players have no minions left.");
            else if (p1Empty) finish(player2, "Player 1 has no minions left.");
            else finish(player1, "Player 2 has no minions left.");
            return true;
        }

        if (player1.getTurnCount() >= config.getMaxTurns() && player2.getTurnCount() >= config.getMaxTurns()) {
            int c1 = player1.getMinions().size(), c2 = player2.getMinions().size();
            long hp1 = totalHp(player1), hp2 = totalHp(player2);
            double b1 = player1.getBudget(), b2 = player2.getBudget();
            if (c1 != c2) finish(c1 > c2 ? player1 : player2, "Turn limit reached. More minions left.");
            else if (hp1 != hp2) finish(hp1 > hp2 ? player1 : player2, "Turn limit reached. Greater total HP.");
            else if (b1 != b2) finish(b1 > b2 ? player1 : player2, "Turn limit reached. More budget left.");
            else finish(null, "Turn limit reached. It's a tie.");
            return true;
        }
        return false;
    }

    private void finish(Player winner, String reason){
        phase = Phase.OVER;
        this.winner = winner;
        this.endReason = reason;
    }

    public long totalHp(Player p){
        long sum = 0;
        for (Minion m : p.getMinions()) sum += m.getHP();
        return sum;
    }

    // ===================== ตัวช่วยกติกา =====================

    private void requireTurnOf(Player p){
        if (phase == Phase.OVER) throw new GameRuleException("The game is over.");
        if (p != currentPlayer) throw new GameRuleException("It's not your turn.");
    }

    /** ช่อง spawn ของผู้เล่นที่ยังว่างอยู่ {row, col} */
    public List<int[]> freeSpawnHexes(Player p){
        List<int[]> result = new ArrayList<>();
        int n = board.getSize();
        for (int r = 0; r < n; r++)
            for (int c = 0; c < n; c++)
                if (spawnableOwner[r][c] == p && board.isEmpty(r, c)) result.add(new int[]{r, c});
        return result;
    }

    /** ช่องที่ผู้เล่นซื้อได้ตามกติกา (ยังไม่มีเจ้าของ และติดกับพื้นที่ spawn ของตัวเอง) {row, col} */
    public List<int[]> purchasableHexes(Player p){
        List<int[]> result = new ArrayList<>();
        int n = board.getSize();
        for (int r = 0; r < n; r++)
            for (int c = 0; c < n; c++)
                if (spawnableOwner[r][c] == null && isAdjacentToOwnSpawnable(p, r, c)) result.add(new int[]{r, c});
        return result;
    }

    private boolean isAdjacentToOwnSpawnable(Player p, int r, int c){
        for (Direction d : Direction.values()) {
            int[] n = d.step(r, c);
            if (board.isInside(n[0], n[1]) && spawnableOwner[n[0]][n[1]] == p) return true;
        }
        return false;
    }

    public Player other(Player p){
        return (p == player1) ? player2 : player1;
    }

    /** 1 หรือ 2 */
    public int numberOf(Player p){
        return (p == player1) ? 1 : 2;
    }

    public Player playerByNumber(int n){
        if (n == 1) return player1;
        if (n == 2) return player2;
        throw new GameRuleException("Unknown player " + n);
    }

    /** เจ้าของพื้นที่ spawn ของช่อง (null = ไม่มี) */
    public Player getSpawnableOwner(int r, int c){
        return spawnableOwner[r][c];
    }

    /**
     * วางมินเนี่ยนลงกระดานตรงๆ โดยไม่เช็กกติกาเทิร์น/เงิน/พื้นที่
     * ใช้ภายในและในเทส (ผู้เล่นต้องใช้ spawn())
     */
    public Minion placeMinion(Player p, String typeName, int r, int c){
        MinionType type = minionTypes.get(typeName);
        if (type == null) throw new IllegalArgumentException("Unknown minion kind: " + typeName);
        if (!board.isInside(r, c) || !board.isEmpty(r, c))
            throw new IllegalArgumentException("Cannot place at (" + r + "," + c + ")");

        Minion m = new Minion(type, p, config.getInitHp(), r, c);
        p.addMinion(m);
        p.incrementSpawnCount();
        board.place(m);
        return m;
    }

    // ===================== คำสั่ง action ของกลยุทธ์ =====================

    /**
     * move: เสีย 1 เสมอ (แม้เดินไม่ได้ เพราะมีคนขวางหรือออกนอกกระดาน = no-op)
     * @return false ถ้างบไม่พอ (ผู้เรียกต้องจบการประเมินของเทิร์นนี้)
     */
    public boolean move(Minion m, Direction d){
        Player owner = m.getOwner();
        if (owner.getBudget() < 1) return false;
        owner.spendBudget(1);

        int[] to = d.step(m.getRow(), m.getCol());
        if (board.isInside(to[0], to[1]) && board.isEmpty(to[0], to[1])) {
            board.move(m, to[0], to[1]);
        }
        return true;
    }

    /**
     * shoot: ค่าใช้จ่ายรวม x + 1 (x = expenditure)
     * - งบไม่พอ => no-op (การประเมินทำต่อได้)
     * - ช่องว่าง => จ่ายเงินแต่ไม่มีผล
     * - มีมินเนี่ยน (ของใครก็ได้ รวมของตัวเอง) => HP = max(0, h - max(1, x - d)); HP < 1 ตายทันที
     * expenditure ติดลบถือว่าใช้ไม่ได้ => no-op
     */
    public void shoot(Minion attacker, Direction d, long x){
        if (x < 0) return;
        Player owner = attacker.getOwner();
        double totalCost = (double) x + 1;
        if (owner.getBudget() < totalCost) return;
        owner.spendBudget(totalCost);

        int[] at = d.step(attacker.getRow(), attacker.getCol());
        if (!board.isInside(at[0], at[1]) || board.isEmpty(at[0], at[1])) return;

        Minion target = board.get(at[0], at[1]);
        long damage = Math.max(1, x - target.getDefense());
        long newHp = Math.max(0, target.getHP() - damage);
        target.setHP(newHp);

        if (target.isDead()) {
            board.remove(target);
            target.getOwner().removeMinion(target);
        }
    }

    // ===================== Information expressions =====================

    /** opponent: ศัตรูที่ใกล้ที่สุดบน 6 แนวตรง => ระยะ*10 + ทิศ, เสมอกันเลือกค่าน้อยสุด, ไม่เจอ = 0 */
    public long opponent(Minion m){
        return closestOnLines(m, false);
    }

    /** ally: เหมือน opponent แต่หาพวกเดียวกัน (ไม่นับตัวเอง) */
    public long ally(Minion m){
        return closestOnLines(m, true);
    }

    private long closestOnLines(Minion m, boolean wantAlly){
        long best = 0;
        for (Direction d : Direction.values()) {
            int r = m.getRow(), c = m.getCol();
            for (int dist = 1; ; dist++) {
                int[] next = d.step(r, c);
                r = next[0];
                c = next[1];
                if (!board.isInside(r, c)) break;
                if (board.isEmpty(r, c)) continue;
                Minion other = board.get(r, c);
                boolean isAlly = other.getOwner() == m.getOwner();
                if (isAlly == wantAlly) {
                    long value = dist * 10L + d.number;
                    if (best == 0 || value < best) best = value;
                    break; // ตัวที่ใกล้ที่สุดในแนวนี้แล้ว
                }
            }
        }
        return best;
    }

    /**
     * nearby <dir>: มินเนี่ยนตัวแรกในทิศนั้น
     * ศัตรู => 100x + 10y + z (x = จำนวนหลัก HP, y = จำนวนหลัก defense, z = ระยะ)
     * พวกเดียวกัน => ค่าติดลบของสูตรเดียวกัน, ไม่เจอ => 0
     */
    public long nearby(Minion m, Direction d){
        int r = m.getRow(), c = m.getCol();
        for (int dist = 1; ; dist++) {
            int[] next = d.step(r, c);
            r = next[0];
            c = next[1];
            if (!board.isInside(r, c)) return 0;
            if (board.isEmpty(r, c)) continue;

            Minion other = board.get(r, c);
            long value = 100L * digits(other.getHP()) + 10L * digits(other.getDefense()) + dist;
            return (other.getOwner() == m.getOwner()) ? -value : value;
        }
    }

    private static int digits(long v){
        return Long.toString(Math.abs(v)).length();
    }

    // ===================== ค่าที่สคริปต์อ่านได้ =====================

    /** อัตราดอกเบี้ย % ของผู้เล่น ณ ตอนนี้ (ตัวแปร Int) */
    public double interestRatePct(Player p){
        return config.interestRatePct(p.getBudget(), p.getTurnCount());
    }

    /** จำนวนที่ยัง spawn ได้ (ตัวแปร SpawnsLeft) */
    public long spawnsLeft(Player p){
        return Math.max(0, config.getMaxSpawns() - p.getSpawnCount());
    }

    // ===================== การรันกลยุทธ์ =====================

    /** รันกลยุทธ์ของมินเนี่ยนทุกตัวของผู้เล่น จากเก่าสุด -> ใหม่สุด */
    public void executePlayerMinions(Player p) {
        // ก๊อปปี้รายชื่อก่อนรัน กัน ConcurrentModificationException เวลามีตัวตายกลางคัน
        List<Minion> queue = new ArrayList<>(p.getMinions());

        for (Minion m : queue) {
            // ตัวนี้โดนตัวก่อนหน้ายิงตายไปแล้ว ข้าม
            if (m.isDead() || !p.getMinions().contains(m)) continue;

            Node program;
            try {
                program = m.getProgram();
            } catch (RuntimeException e) {
                continue; // กลยุทธ์เสีย (ไม่ควรเกิด เพราะเช็กตอน spawn แล้ว)
            }
            if (program == null) continue;

            new Evaluator(this, m).run(program);
        }
    }

    // ===================== getters =====================

    public GameConfig getConfig(){ return config; }
    public Player getPlayer1(){ return player1; }
    public Player getPlayer2(){ return player2; }
    public Player getCurrentPlayer(){ return currentPlayer; }
    public Board getBoard(){ return board; }
    public Phase getPhase(){ return phase; }
    public int getRound(){ return round; }
    public boolean hasBoughtHexThisTurn(){ return boughtHexThisTurn; }
    public boolean hasSpawnedThisTurn(){ return spawnedThisTurn; }
    public boolean isOver(){ return phase == Phase.OVER; }
    /** ผู้ชนะ (null = เสมอ หรือเกมยังไม่จบ) */
    public Player getWinner(){ return winner; }
    public String getEndReason(){ return endReason; }
}
