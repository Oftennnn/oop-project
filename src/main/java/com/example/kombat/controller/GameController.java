package com.example.kombat.controller;

import com.example.kombat.dto.GameStateResponse;
import com.example.kombat.dto.MoveDTO;
import com.example.kombat.engine.*;
import com.example.kombat.model.GameResponse;
import com.example.kombat.model.RoomRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RestController
public class GameController {

    private final SimpMessagingTemplate messagingTemplate;

    // เก็บสถานะเกม (Engine)
    private Map<String, GameState> gameRooms = new ConcurrentHashMap<>();

    // เก็บสถานะห้อง (Host=1, Guest=2)
    private Map<String, Integer> rooms = new ConcurrentHashMap<>();

    @Autowired
    public GameController(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    // ฟังก์ชันสำหรับส่งสถานะเกมอัปเดตไปให้ผู้เล่นทุกคนในห้อง
    private void broadcastGameState(String roomId, GameState gs, String actionMessage) {
        // เตรียมข้อมูลพื้นฐาน
        java.util.Map<String, Object> response = new java.util.HashMap<>();
        response.put("status", "UPDATE_STATE");
        response.put("p1Budget", gs.getPlayer1().getBudget());
        response.put("p2Budget", gs.getPlayer2().getBudget());
        response.put("turn", gs.getTurn());
        response.put("currentPlayer", (gs.getCurrentPlayer() == gs.getPlayer1()) ? 1 : 2);
        response.put("message", actionMessage);

        // 🚨 หัวใจหลัก: กวาดมินเนี่ยนทุกคนส่งกลับไปให้หน้าเว็บวาดใหม่
        java.util.List<java.util.Map<String, Object>> minionList = new java.util.ArrayList<>();
        for (Minion m : gs.getPlayer1().getMinions()) {
            minionList.add(java.util.Map.of("owner", 1, "type", m.getType().getName(), "hp", m.getHP(), "r", m.getRow(), "c", m.getCol()));
        }
        for (Minion m : gs.getPlayer2().getMinions()) {
            minionList.add(java.util.Map.of("owner", 2, "type", m.getType().getName(), "hp", m.getHP(), "r", m.getRow(), "c", m.getCol()));
        }
        response.put("minions", minionList); // <--- ต้องมีบรรทัดนี้!

        messagingTemplate.convertAndSend("/topic/room/" + roomId, (Object) response);
    }

    @MessageMapping("/create-room")
    public void createRoom(RoomRequest req) {
        String roomId = req.getRoomId();
        rooms.put(roomId, 1);

        // 🔥 สำคัญ: สร้าง GameState ทันทีที่มีการสร้างห้อง
        GameConfig config = new GameConfig("default");
        GameState gs = new GameState(config);

        // ลงทะเบียนตัวละครพื้นฐานไว้ล่วงหน้า
        gs.registerMinionType(new MinionType("ธีรเดช", 100, 20));
        gs.registerMinionType(new MinionType("คฑาวุธ", 100, 15));
        gs.registerMinionType(new MinionType("ทศพล", 100, 20));
        gs.registerMinionType(new MinionType("วัชราภรณ์", 100, 15));
        gs.registerMinionType(new MinionType("กมลเนตร", 100, 20));


        gameRooms.put(roomId, gs);
        System.out.println("Room Created and GameState Initialized: " + roomId);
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
        String roomId = (String) payload.get("roomId");
        int senderId = (int) payload.get("player");

        GameState gs = gameRooms.get(roomId);

        if (gs != null) {
            if (gs.getCurrentPlayer() == gs.getPlayer2()) {

                // 🚨 1. รันของ Player 1 ก่อน
                gs.executePlayerMinions(gs.getPlayer1());

                // 🚨 2. รันของ Player 2 ตาม
                gs.executePlayerMinions(gs.getPlayer2());

                // 3. สลับเทิร์น (จะวนกลับไป P1 และนับ Turn++)
                gs.nextTurn();

                broadcastGameState(roomId, gs, "Round Finished! Both sides moved.");
            } else {
                // ถ้า Player 1 กดจบ แค่สลับไปเทิร์น Player 2 (ยังไม่ต้องรัน Strategy)
                gs.nextTurn();
                broadcastGameState(roomId, gs, "Player 1 finished. Waiting for Player 2.");
            }
        }
    }

    @MessageMapping("/spawn-minion")
    public void handleSpawn(Map<String, Object> payload) {
        String roomId = (String) payload.get("roomId");
        int playerNum = (int) payload.get("player");
        String typeName = (String) payload.get("typeName");

        // ดึงค่า hp กับ damage ที่เว็บส่งมา (ถ้าไม่ได้ส่งมา ให้เลือด 100 ดาเมจ 15)
        int hp = payload.containsKey("hp") ? (int) payload.get("hp") : 100;
        int damage = payload.containsKey("damage") ? (int) payload.get("damage") : 15;
        int cost = payload.containsKey("cost") ? (int) payload.get("cost") : 0;

        int r = (int) payload.get("r");
        int c = (int) payload.get("c");

        GameState gs = gameRooms.get(roomId);
        if (gs != null) {
            Player player = (playerNum == 1) ? gs.getPlayer1() : gs.getPlayer2();
            player.addBudget(-cost);
            // เรียกใช้ spawnMinion ตัวใหม่ที่เราเพิ่งแก้ไป
            Minion minion = gs.spawnMinion(player, typeName, hp, damage, r, c);

            if (minion != null) {
                String strategy = (String) payload.get("strategy");
                if(strategy != null) {
                    minion.setStrategy(strategy);
                }
                // สั่งให้หน้าเว็บวาดรูปใหม่ทันที
                broadcastGameState(roomId, gs, "Player " + playerNum + " วาง " + typeName);
            }
        }
    }

    @MessageMapping("/buy-hex")
    public void handleBuyHex(Map<String, Object> payload) {
        // ... ดึง roomId, player, r, c ออกมา ...
        String roomId = (String) payload.get("roomId");
        int playerNum = (int) payload.get("player");
        int r = (int) payload.get("r");
        int c = (int) payload.get("c");
        GameState gs = gameRooms.get(roomId);
        // ต้องมีบรรทัดนี้เพื่อหักเงินจริงๆ ในระบบ
        if (gs != null) {
            Player player = (playerNum == 1) ? gs.getPlayer1() : gs.getPlayer2();
            player.addBudget(-50);
            // ... แล้วสั่งเซฟว่าช่องนี้เป็นของใคร ...
            broadcastGameState(roomId, gs, "อัปเดตของจริงแล้วเว้ย!");
        }
    }


    @MessageMapping("/move-player")
    public void handleMove(MoveDTO move) {
        messagingTemplate.convertAndSend("/topic/room/" + move.getRoomId(), move);
    }
}