package com.example.kombat.controller;

import com.example.kombat.dto.MoveDTO;
import com.example.kombat.engine.*;
import com.example.kombat.model.GameResponse;
import com.example.kombat.model.RoomRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RestController
public class GameController {

    private final SimpMessagingTemplate messagingTemplate;

    // ค่าตั้งค่าเกมจากไฟล์ config (โหลดครั้งเดียวตอนเริ่มเซิร์ฟเวอร์)
    private final GameConfig config;

    // เก็บสถานะเกม (Engine)
    private final Map<String, GameState> gameRooms = new ConcurrentHashMap<>();

    // เก็บสถานะห้อง (Host=1, Guest=2)
    private final Map<String, Integer> rooms = new ConcurrentHashMap<>();

    @Autowired
    public GameController(SimpMessagingTemplate messagingTemplate, GameConfig config) {
        this.messagingTemplate = messagingTemplate;
        this.config = config;
    }

    // ฟังก์ชันสำหรับส่งสถานะเกมอัปเดตไปให้ผู้เล่นทุกคนในห้อง
    private void broadcastGameState(String roomId, GameState gs, String actionMessage) {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "UPDATE_STATE");
        response.put("message", actionMessage);

        // งบเก็บเป็น double ภายใน แต่แสดงผลเป็นจำนวนเต็ม (ปัดลง)
        response.put("p1Budget", (long) Math.floor(gs.getPlayer1().getBudget()));
        response.put("p2Budget", (long) Math.floor(gs.getPlayer2().getBudget()));

        int current = gs.numberOf(gs.getCurrentPlayer());
        response.put("currentPlayer", current);
        response.put("phase", gs.getPhase().name());
        response.put("round", gs.getRound());
        // TODO phase 6: หน้าเว็บยังคำนวณรอบจาก turn (ceil(turn/2)) จึงส่งเลขเทิร์นแบบนับรายผู้เล่นไว้ก่อน
        response.put("turn", Math.max(0, gs.getRound() - 1) * 2 + current);
        response.put("p1Turns", gs.getPlayer1().getTurnCount());
        response.put("p2Turns", gs.getPlayer2().getTurnCount());
        response.put("p1SpawnsLeft", gs.spawnsLeft(gs.getPlayer1()));
        response.put("p2SpawnsLeft", gs.spawnsLeft(gs.getPlayer2()));
        response.put("hasBoughtHex", gs.hasBoughtHexThisTurn());
        response.put("hasSpawned", gs.hasSpawnedThisTurn());

        // มินเนี่ยนทุกตัว ให้หน้าเว็บวาดใหม่
        List<Map<String, Object>> minionList = new ArrayList<>();
        for (Player p : List.of(gs.getPlayer1(), gs.getPlayer2())) {
            for (Minion m : p.getMinions()) {
                minionList.add(Map.of("owner", gs.numberOf(p), "type", m.getType().getName(),
                        "hp", m.getHP(), "def", m.getDefense(), "r", m.getRow(), "c", m.getCol()));
            }
        }
        response.put("minions", minionList);

        // พื้นที่ spawn ของแต่ละคน (รวมช่องที่ซื้อเพิ่ม)
        List<Map<String, Object>> spawnable = new ArrayList<>();
        int n = gs.getBoard().getSize();
        for (int r = 0; r < n; r++) {
            for (int c = 0; c < n; c++) {
                Player owner = gs.getSpawnableOwner(r, c);
                if (owner != null) spawnable.add(Map.of("r", r, "c", c, "owner", gs.numberOf(owner)));
            }
        }
        response.put("spawnable", spawnable);

        response.put("gameOver", gs.isOver());
        if (gs.isOver()) {
            response.put("winner", gs.getWinner() == null ? 0 : gs.numberOf(gs.getWinner()));
            response.put("reason", gs.getEndReason());
        }

        messagingTemplate.convertAndSend("/topic/room/" + roomId, (Object) response);
    }

    /** แจ้งว่าผู้เล่นคนนี้ทำผิดกติกา (หน้าเว็บแสดงเฉพาะคนที่ทำ) */
    private void sendError(String roomId, int playerNum, String message) {
        messagingTemplate.convertAndSend("/topic/room/" + roomId,
                (Object) Map.of("status", "ERROR", "player", playerNum, "message", message));
    }

    @MessageMapping("/create-room")
    public void createRoom(RoomRequest req) {
        String roomId = req.getRoomId();
        rooms.put(roomId, 1);

        // 🔥 สำคัญ: สร้าง GameState ทันทีที่มีการสร้างห้อง
        GameState gs = new GameState(config);

        // ลงทะเบียนชนิดพื้นฐานไว้ล่วงหน้า (ชื่อ, defense factor จำนวนเต็ม)
        // TODO phase 6: รับชนิด/defense/กลยุทธ์จากหน้า setup แทนค่าตายตัว
        gs.registerMinionType(new MinionType("ธีรเดช", 3));
        gs.registerMinionType(new MinionType("คฑาวุธ", 2));
        gs.registerMinionType(new MinionType("ทศพล", 1));
        gs.registerMinionType(new MinionType("วัชราภรณ์", 1));
        gs.registerMinionType(new MinionType("กมลเนตร", 2));

        gameRooms.put(roomId, gs);
    }

    @MessageMapping("/join-room")
    public void joinRoom(RoomRequest req) {
        String id = req.getRoomId();
        if (rooms.containsKey(id)) {
            rooms.put(id, 2);
            messagingTemplate.convertAndSend("/topic/room/" + id, new GameResponse("START_SETUP"));
        } else {
            messagingTemplate.convertAndSend("/topic/room/" + id, new GameResponse("INVALID_CODE"));
        }
    }

    @MessageMapping("/setup-step")
    public void handleSetupStep(Map<String, Object> payload) {
        String roomId = String.valueOf(payload.get("roomId"));
        messagingTemplate.convertAndSend("/topic/room/" + roomId, (Object) payload);
    }

    @MessageMapping("/end-turn")
    public void handleEndTurn(Map<String, Object> payload) {
        String roomId = String.valueOf(payload.get("roomId"));
        int playerNum = intOf(payload.get("player"));
        GameState gs = gameRooms.get(roomId);
        if (gs == null) return;

        synchronized (gs) {
            try {
                gs.endTurn(gs.playerByNumber(playerNum));
                String msg = gs.isOver() ? "Game over: " + gs.getEndReason()
                        : "Player " + playerNum + " ended the turn. Player " + gs.numberOf(gs.getCurrentPlayer()) + "'s turn.";
                broadcastGameState(roomId, gs, msg);
            } catch (GameRuleException e) {
                sendError(roomId, playerNum, e.getMessage());
            }
        }
    }

    @MessageMapping("/spawn-minion")
    public void handleSpawn(Map<String, Object> payload) {
        String roomId = String.valueOf(payload.get("roomId"));
        int playerNum = intOf(payload.get("player"));
        String typeName = (String) payload.get("typeName");
        String strategy = (String) payload.get("strategy");
        int r = intOf(payload.get("r"));
        int c = intOf(payload.get("c"));

        GameState gs = gameRooms.get(roomId);
        if (gs == null) return;

        synchronized (gs) {
            try {
                // Server คิดค่าใช้จ่ายและเช็กกติกาเอง (ไม่เชื่อ cost/hp จากหน้าเว็บ)
                gs.spawn(gs.playerByNumber(playerNum), typeName, strategy, r, c);
                broadcastGameState(roomId, gs, "Player " + playerNum + " spawned " + typeName
                        + " at (" + (r + 1) + ", " + (c + 1) + ")");
            } catch (GameRuleException e) {
                sendError(roomId, playerNum, e.getMessage());
            }
        }
    }

    @MessageMapping("/buy-hex")
    public void handleBuyHex(Map<String, Object> payload) {
        String roomId = String.valueOf(payload.get("roomId"));
        int playerNum = intOf(payload.get("player"));
        int r = intOf(payload.get("r"));
        int c = intOf(payload.get("c"));

        GameState gs = gameRooms.get(roomId);
        if (gs == null) return;

        synchronized (gs) {
            try {
                gs.buyHex(gs.playerByNumber(playerNum), r, c);
                broadcastGameState(roomId, gs, "Player " + playerNum + " bought hex (" + (r + 1) + ", " + (c + 1) + ")");
            } catch (GameRuleException e) {
                sendError(roomId, playerNum, e.getMessage());
            }
        }
    }

    @MessageMapping("/move-player")
    public void handleMove(MoveDTO move) {
        messagingTemplate.convertAndSend("/topic/room/" + move.getRoomId(), move);
    }

    /** ตัวเลขจาก JSON อาจมาเป็น Integer / Long / Double */
    private static int intOf(Object o) {
        if (o instanceof Number n) return n.intValue();
        throw new GameRuleException("Missing number in request");
    }
}
