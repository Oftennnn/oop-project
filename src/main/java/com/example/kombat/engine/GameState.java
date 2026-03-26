package com.example.kombat.engine;

import com.example.kombat.language.ast.Node;
import com.example.kombat.language.evaluator.Evaluator;
import com.example.kombat.language.parser.Parser;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GameState {

    private  Board board;

    private  Player player1;
    private  Player player2;

    private Player currentPlayer;

    private int turn;

    private int turnIncome;

    private String roomId;

    private  Map<String, MinionType> minionTypes;

    private Minion currentExecutingMinion;

    public GameState(GameConfig config){

        board = new Board(config.getBoardSize());

        player1 = new Player("Player1",config.getInitialBudget());
        player2 = new Player("Player2",config.getInitialBudget());

        this.currentPlayer = player1;

        turnIncome = config.getTurnIncome();

        this.turn = 1;

        minionTypes = new HashMap<>();
    }


    public void registerMinionType(MinionType type){

        minionTypes.put(type.getName(),type);
    }

    // 🚨 1. แก้ไข spawnMinion ให้รับค่า hp, damage และสร้างตัวละครใหม่ได้เลย
    public Minion spawnMinion(Player p, String typeName, int hp, int damage, int r, int c){

        // ลองหาดูก่อนว่ามีอาชีพนี้หรือยัง
        MinionType type = minionTypes.get(typeName);

        // ถ้ายังไม่มี (ส่งชื่อแปลกๆ มา) ให้สร้างขึ้นมาใหม่กลางเกมเลย!
        if (type == null) {
            type = new MinionType(typeName, hp, damage);
            registerMinionType(type);
            System.out.println("🌟 ระบบลงทะเบียนอาชีพใหม่: " + typeName + " (HP:" + hp + ", DMG:" + damage + ")");
        }

        if(!board.isInside(r,c)) return null;
        if(!board.isEmpty(r,c)) return null;

        Minion m = new Minion(type, p, r, c);
        p.addMinion(m);
        board.place(m);

        return m;
    }



    public void moveMinion(Minion m, Direction d){

        int nr = m.getRow() + d.dr;
        int nc = m.getCol() + d.dc;

        if(board.isInside(nr,nc) && board.isEmpty(nr,nc)) {
            // ย้ายในกระดาน
            board.move(m, nr, nc);
            // 🚨 ต้องมีบรรทัดนี้ เพื่อเปลี่ยนพิกัดในตัวมินเนี่ยนด้วย!
            m.setPosition(nr, nc);
        }
    }


    // 🚨 ฟังก์ชันยิง/ตี (ระยะประชิด - โดนแค่ช่องที่ติดกันเท่านั้น)
    public void executeShoot(String dir, int power) {
        Minion attacker = this.currentExecutingMinion;
        if (attacker == null) return;

        Direction d = Direction.valueOf(dir.toUpperCase());
        // เล็งไปที่ช่องข้างหน้า 1 ก้าว
        int r = attacker.getRow() + d.dr;
        int c = attacker.getCol() + d.dc;

        // เช็กแค่เป้าหมายช่องเดียวพอ ไม่ต้องวนลูปทะลุกระดาน
        if (board.isInside(r, c) && !board.isEmpty(r, c)) {
            Minion target = board.get(r, c);

            // สับหน้ามันเลย!
            this.shoot(attacker, target, power);
        } else {
            // ถ้าช่องนั้นว่างเปล่า ก็คือตีลม (ฟืดดด)
            System.out.println("💨 " + attacker.getType().getName() + " ตีลม (ไม่มีใครอยู่ในช่อง " + dir + ")");
        }
    }

    // 🚨 2. ฟังก์ชันยิงของจริง (เปลี่ยนให้รับ int power เข้ามาด้วย)
    public void shoot(Minion attacker, Minion target, int power) {

        // ใช้พลังจากสคริปต์ (power) โจมตีใส่เป้าหมายตรงๆ เลย!
        target.takeDamage(power);

        if (target.isDead()) {
            board.remove(target);
            target.getOwner().removeMinion(target);
            System.out.println("💀 " + target.getType().getName() + " ถูกยิงตายแล้ว!");
        }
    }
    private int calculateDirectionTo(Minion from, Minion to) {
        int fr = from.getRow();
        int fc = from.getCol();
        int tr = to.getRow();
        int tc = to.getCol();

        int dr = tr - fr;
        int dc = tc - fc;

        // 1. ทิศทางตรง (Vertical)
        if (dc == 0) {
            return (dr < 0) ? 1 : 4; // 1: Up, 4: Down
        }

        // 2. ทิศทางเฉียง (Diagonals)
        // ต้องเช็คว่าคอลัมน์ต้นทางเป็นเลขคี่ (Odd) หรือเลขคู่ (Even) เพราะการเลื่อนของ Row จะต่างกัน
        boolean isOddCol = (fc % 2 != 0);

        if (dc > 0) { // ไปทางขวา (Right)
            if (isOddCol) {
                // คอลัมน์คี่: Up-Right คือ dr=0, Down-Right คือ dr=+1
                return (dr <= 0) ? 2 : 3;
            } else {
                // คอลัมน์คู่: Up-Right คือ dr=-1, Down-Right คือ dr=0
                return (dr < 0) ? 2 : 3;
            }
        } else { // dc < 0 ไปทางซ้าย (Left)
            if (isOddCol) {
                // คอลัมน์คี่: Up-Left คือ dr=0, Down-Left คือ dr=+1
                return (dr <= 0) ? 6 : 5;
            } else {
                // คอลัมน์คู่: Up-Left คือ dr=-1, Down-Left คือ dr=0
                return (dr < 0) ? 6 : 5;
            }
        }
    }
    // ใน GameState.java เมธอดที่หาศัตรู
    public int getOpponentDist() {
        Minion m = this.currentExecutingMinion;
        if (m == null) return 0;

        Player enemy = (m.getOwner() == player1) ? player2 : player1;

        int bestDist = Integer.MAX_VALUE;
        Minion closestEnemy = null;

        // 1. หาศัตรูที่ใกล้ที่สุดก่อน
        for (Minion e : enemy.getMinions()) {
            if (e.isDead()) continue;
            int d = Math.abs(m.getRow() - e.getRow()) + Math.abs(m.getCol() - e.getCol());
            if (d < bestDist) {
                bestDist = d;
                closestEnemy = e;
            }
        }

        if (closestEnemy == null) return 0;

        // 2. คำนวณว่าศัตรูคนนั้นอยู่ทิศไหน (1=UP, 2=UPRIGHT, 3=DOWNRIGHT, 4=DOWN, 5=DOWNLEFT, 6=UPLEFT)
        int bestDir = calculateDirectionTo(m, closestEnemy);

        // 🚨 3. ตรงนี้แหละสำคัญ! รวมร่างระยะทางกับทิศทางเข้าด้วยกัน
        // เช่น ระยะ 1 ทิศ 5 -> (1 * 10) + 5 = 15
        return (bestDist * 10) + bestDir;
    }
    // 🚨 1. ฟังก์ชันคำนวณหาระยะเพื่อนที่ใกล้ที่สุด (ไม่นับตัวเอง)
    // 🚨 1. ฟังก์ชันหาเพื่อนที่ใกล้ที่สุด (อัปเกรดให้คืนค่า ระยะทาง + ทิศทาง)
    public int getAllyDist(Minion m) {
        Player allyPlayer = m.getOwner();

        int bestDist = Integer.MAX_VALUE;
        Minion closestAlly = null;

        for (Minion ally : allyPlayer.getMinions()) {
            // ข้ามตัวเอง (ไม่งั้นระยะจะเป็น 0)
            if (ally == m) continue;
            // ข้ามเพื่อนที่ตายไปแล้ว
            if (ally.isDead()) continue;

            // คำนวณระยะทาง
            int d = Math.abs(m.getRow() - ally.getRow()) + Math.abs(m.getCol() - ally.getCol());
            if (d < bestDist) {
                bestDist = d;
                closestAlly = ally; // จดจำว่าใครคือเพื่อนที่ใกล้ที่สุด
            }
        }

        // 🚨 ถ้าไม่มีเพื่อนเหลือเลย (ยืนโดดเดี่ยว) ให้คืนค่า 0
        // (เพื่อให้ในสคริปต์ if (ally) กลายเป็น false ไปเลย)
        if (closestAlly == null) {
            return 0;
        }

        // คำนวณทิศทางหันไปหาเพื่อน (ใช้ฟังก์ชันเดียวกับของศัตรู)
        int bestDir = calculateDirectionTo(m, closestAlly);

        // รวมร่าง: ระยะทางอยู่หลักสิบ ทิศทางอยู่หลักหน่วย (เช่น ระยะ 2 ทิศ 3 = 23)
        return (bestDist * 10) + bestDir;
    }

    // 🚨 2. ฟังก์ชัน Helper สำหรับ InfoNode เรียกใช้
    public int getAllyDist() {
        Minion m = this.currentExecutingMinion;
        if (m == null) return 0;
        return getAllyDist(m);
    }

    // 🚨 2. ฟังก์ชัน Helper สำหรับให้สคริปต์ (InfoNode) เรียกใช้


    public int nearby(Minion m, Direction d){

        int r = m.getRow()+d.dr;
        int c = m.getCol()+d.dc;

        if(!board.isInside(r,c)) return -1;

        if(board.isEmpty(r,c)) return 0;

        Minion other = board.get(r,c);

        if(other.getOwner()==m.getOwner())
            return 1;

        return 2;
    }

    public void nextTurn(){

            this.currentPlayer = (this.currentPlayer == player1) ? player2 : player1;
            if (this.currentPlayer == player1) {
                this.turn++;
                applyIncome(player1);
                applyIncome(player2);
            }
        System.out.println("🏁 === เริ่มรอบที่ " + this.turn + " ===");

        // 🚨 3. คิดดอกเบี้ยจาก "เงินที่เหลืออยู่" และแจกให้ทั้ง 2 คนพร้อมกัน!


    }
    // 🚨 เพิ่มฟังก์ชันผู้ช่วยตัวนี้เข้าไปใกล้ๆ กันครับ
    private void applyIncome(Player p) {
        // สมมติว่าดอกเบี้ยคือ 5% (เอาไปปรับแก้ตามสูตรใน GameConfig ของคุณได้เลย)
        // int interest = GameConfig.calculateInterest(p.getBudget());
        int interest = (p.getBudget() * 5) / 100; // ตัวอย่างดอกเบี้ย 5%

        // สมมติว่าเงินเดือนต่อรอบ (Turn Income) คือ 100
        int income = GameConfig.TURN_INCOME; // เปลี่ยนเป็น GameConfig.TURN_INCOME ได้ครับ

        int totalGive = income + interest;
        p.addBudget(totalGive);

        System.out.println("💰 " + p.getName() + " รับเงินเดือน: " + income + " + ดอกเบี้ย " + interest + " (เงินคงเหลือ: " + p.getBudget() + ")");
    }

    public  Player getPlayer1(){
        return player1;
    }

    public  Player getPlayer2(){
        return player2;
    }

    public Player getCurrentPlayer() {
        return currentPlayer;
    }
    public int getTurn() {return turn;}

    public Board getBoard(){
        return board;
    }
    public Minion getCurrentMinion(){

        return currentExecutingMinion;
    }
    // ใน GameState.java
    public void executePlayerMinions(Player p) {
        System.out.println("=== 🚀 เริ่มรัน Strategy ของ " + p.getName() + " (คิว: เก่า -> ใหม่) ===");

        // 🚨 ทริคสำคัญ: ก๊อปปี้รายชื่อมินเนี่ยนมาไว้ใน List ใหม่ก่อนรัน
        // เพื่อป้องกันบั๊ก ConcurrentModificationException เวลาตัวละครตีกันตายแล้วโดนลบออกกลางคัน
        List<Minion> queue = new ArrayList<>(p.getMinions());

        for (int i = 0; i < queue.size(); i++) {
            Minion m = queue.get(i);

            // ถ้าตัวนี้โดนตัวก่อนหน้าตีตายไปแล้ว ก็ข้ามไปเลยไม่ต้องรัน
            if (m.isDead()) {
                System.out.println("   💀 ตัวที่ " + (i+1) + " ตายไปแล้ว ข้ามคิว!");
                continue;
            }

            String script = m.getStrategy();
            System.out.println("📜 คิวที่ " + (i+1) + " (พิกัด " + m.getRow() + "," + m.getCol() + ") กำลังรัน...");

            if (script != null && !script.trim().isEmpty()) {
                try {
                    // เซตให้ระบบรู้ว่าใครกำลังทำงานอยู่
                    this.currentExecutingMinion = m;

                    // แปลงและรันสคริปต์
                    Parser parser = new Parser(script);
                    Node root = parser.parseStrategy();
                    Evaluator eval = new Evaluator(this);

                    root.eval(eval);

                    System.out.println("   ✅ รันจบ! พิกัดล่าสุด: (" + m.getRow() + "," + m.getCol() + ")");
                } catch (Exception e) {
                    System.out.println("   ❌ สคริปต์พัง! สาเหตุ: " + e.getMessage());
                }
            } else {
                System.out.println("   ⚠️ ไม่มีสคริปต์ ยืนเอ๋อต่อไป");
            }
        }

        // รันครบทุกตัวแล้วก็เคลียร์สถานะ
        this.currentExecutingMinion = null;
        System.out.println("=== จบคิวของ " + p.getName() + " ===\n");
    }

    public int getBudget(){

        return currentPlayer.getBudget();
    }


    public int nearby(String dir){

        if(currentPlayer.getMinions().isEmpty())
            return -1;

        Minion m = currentPlayer.getMinions().get(0);

        Direction d = Direction.valueOf(dir.toUpperCase());

        return nearby(m,d);
    }
}