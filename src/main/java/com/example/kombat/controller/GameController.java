package com.example.kombat.controller;

import com.example.kombat.dto.*;
import com.example.kombat.engine.Bot;
import com.example.kombat.engine.GameConfig;
import com.example.kombat.engine.GameRuleException;
import com.example.kombat.engine.GameState;
import com.example.kombat.model.GameResponse;
import com.example.kombat.model.GameRoom;
import com.example.kombat.model.RoomRequest;
import com.example.kombat.service.RoomRegistry;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * รับคำขอจากหน้าเว็บผ่าน STOMP แล้วส่งให้ GameState ตัดสิน
 * ทุกข้อความตอบกลับส่งไปที่ /topic/room/{roomId}
 *
 * ลำดับ duel: create-room (P1) -> join-room (P2) -> START_SETUP
 *   -> setup-kinds (P1) -> KINDS_PROPOSED -> confirm-setup (P2) -> START_MATCH
 * solitaire / auto: create-room -> setup-kinds -> START_MATCH ทันที
 */
@Controller
public class GameController {

    private final SimpMessagingTemplate messagingTemplate;
    private final GameConfig config;
    private final RoomRegistry rooms;

    // เทิร์นของบอทรันบน thread แยก โดยหน่วงเวลาให้ผู้เล่นดูทัน
    private final long botDelayMs;
    private final ScheduledExecutorService botExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "kombat-bot");
        t.setDaemon(true);
        return t;
    });

    public GameController(SimpMessagingTemplate messagingTemplate, GameConfig config, RoomRegistry rooms,
                          @Value("${kombat.bot-delay-ms:800}") long botDelayMs) {
        this.messagingTemplate = messagingTemplate;
        this.config = config;
        this.rooms = rooms;
        this.botDelayMs = botDelayMs;
    }

    @PreDestroy
    void shutdownBots() {
        botExecutor.shutdownNow();
    }

    // ===================== ห้อง / setup =====================

    @MessageMapping("/create-room")
    public void createRoom(RoomRequest req) {
        try {
            if (req.getRoomId() == null || req.getRoomId().isBlank())
                throw new GameRuleException("Room code is empty.");
            GameRoom room = new GameRoom(req.getRoomId(), GameRoom.parseMode(req.getMode()));
            // รหัสห้องซ้ำ: ห้ามทับห้องเดิม (อาจกำลังเล่นอยู่) ให้หน้าเว็บที่กำลังสร้างห้องสุ่มรหัสใหม่
            if (!rooms.putIfAbsent(req.getRoomId(), room)) {
                send(req.getRoomId(), new GameResponse("ROOM_TAKEN"));
                return;
            }
            send(req.getRoomId(), new GameResponse("ROOM_CREATED"));
        } catch (GameRuleException e) {
            sendError(req.getRoomId(), 1, e.getMessage());
        }
    }

    @MessageMapping("/join-room")
    public void joinRoom(RoomRequest req) {
        String id = req.getRoomId();
        GameRoom room = rooms.get(id);
        if (room == null) {
            send(id, new GameResponse("INVALID_CODE"));
            return;
        }
        synchronized (room) {
            if (room.getMode() != GameRoom.Mode.DUEL || room.isGuestJoined()) {
                send(id, new GameResponse("ROOM_FULL"));
                return;
            }
            room.setGuestJoined(true);
        }
        send(id, new GameResponse("START_SETUP"));
    }

    /** ผู้เล่น 1 ส่งชนิดมินเนี่ยน (ชื่อ, defense, กลยุทธ์) */
    @MessageMapping("/setup-kinds")
    public void setupKinds(SetupRequest req) {
        GameRoom room = rooms.get(req.roomId());
        if (room == null) return;
        synchronized (room) {
            try {
                if (room.getGame() != null) throw new GameRuleException("The match has already started.");
                if (req.player() != 1) throw new GameRuleException("Only Player 1 sets up the minion kinds.");
                List<KindDTO> kinds = GameRoom.validateKinds(req.kinds());

                if (room.getMode() == GameRoom.Mode.DUEL) {
                    if (!room.isGuestJoined()) throw new GameRuleException("Wait for Player 2 to join.");
                    room.setProposedKinds(kinds);
                    send(room.getId(), KindsProposedResponse.of(kinds));
                } else {
                    startMatch(room, kinds);
                }
            } catch (GameRuleException e) {
                sendError(room.getId(), req.player(), e.getMessage());
            }
        }
    }

    /** duel: ผู้เล่น 2 ยืนยันชนิดที่ผู้เล่น 1 เสนอ แล้วเริ่มเกม */
    @MessageMapping("/confirm-setup")
    public void confirmSetup(ActionRequest req) {
        GameRoom room = rooms.get(req.roomId());
        if (room == null) return;
        synchronized (room) {
            try {
                if (room.getGame() != null) throw new GameRuleException("The match has already started.");
                if (req.player() != 2) throw new GameRuleException("Only Player 2 confirms the setup.");
                if (room.getProposedKinds() == null) throw new GameRuleException("Player 1 has not sent the minion kinds yet.");
                startMatch(room, room.getProposedKinds());
            } catch (GameRuleException e) {
                sendError(room.getId(), req.player(), e.getMessage());
            }
        }
    }

    private void startMatch(GameRoom room, List<KindDTO> kinds) {
        GameState gs = room.startGame(config, kinds);
        send(room.getId(), GameStateResponse.of(gs, "START_MATCH",
                "Match started! Setup: each player places one free minion."));
        scheduleBotIfNeeded(room);
    }

    // ===================== บอท (solitaire / auto) =====================

    /** ถ้าตอนนี้เป็นเทิร์นของบอท ให้ตั้งเวลาเล่น 1 เทิร์น (เรียกภายใต้ lock ของห้อง) */
    private void scheduleBotIfNeeded(GameRoom room) {
        GameState gs = room.getGame();
        if (gs == null || gs.isOver() || room.isBotTurnScheduled()) return;
        if (!room.isBot(gs.numberOf(gs.getCurrentPlayer()))) return;
        room.setBotTurnScheduled(true);
        botExecutor.schedule(() -> runBotTurn(room), botDelayMs, TimeUnit.MILLISECONDS);
    }

    private void runBotTurn(GameRoom room) {
        synchronized (room) {
            room.setBotTurnScheduled(false);
            GameState gs = room.getGame();
            if (gs == null || gs.isOver() || !room.isBot(gs.numberOf(gs.getCurrentPlayer()))) return;
            try {
                String message = Bot.playTurn(gs, gs.getCurrentPlayer(), room.getRandom());
                send(room.getId(), GameStateResponse.of(gs, "UPDATE_STATE", message));
            } catch (RuntimeException e) {
                // ไม่ควรเกิด (บอทเช็กกติกาก่อนทำ) ถ้าเกิดให้หยุดบอทของห้องนี้ ไม่ให้วนซ้ำ
                // และแจ้งหน้าเว็บ ไม่ให้ผู้เล่นเห็นเกมค้างเฉยๆ
                int botNum = gs.numberOf(gs.getCurrentPlayer());
                System.out.println("⚠️ Bot turn failed in room " + room.getId() + ": " + e.getMessage());
                sendError(room.getId(), botNum, "The bot (Player " + botNum + ") could not play its turn: "
                        + e.getMessage() + " The bot has stopped.");
                return;
            }
            scheduleBotIfNeeded(room);
        }
    }

    // ===================== ระหว่างเกม =====================

    @MessageMapping("/spawn-minion")
    public void handleSpawn(ActionRequest req) {
        act(req, gs -> {
            gs.spawn(gs.playerByNumber(req.player()), req.typeName(), requireInt(req.r()), requireInt(req.c()));
            return "Player " + req.player() + " spawned " + req.typeName()
                    + " at (" + (req.r() + 1) + ", " + (req.c() + 1) + ")";
        });
    }

    @MessageMapping("/buy-hex")
    public void handleBuyHex(ActionRequest req) {
        act(req, gs -> {
            gs.buyHex(gs.playerByNumber(req.player()), requireInt(req.r()), requireInt(req.c()));
            return "Player " + req.player() + " bought hex (" + (req.r() + 1) + ", " + (req.c() + 1) + ")";
        });
    }

    @MessageMapping("/end-turn")
    public void handleEndTurn(ActionRequest req) {
        act(req, gs -> {
            gs.endTurn(gs.playerByNumber(req.player()));
            if (gs.isOver()) return "Game over: " + gs.getEndReason();
            return "Player " + req.player() + " ended the turn. Player "
                    + gs.numberOf(gs.getCurrentPlayer()) + "'s turn.";
        });
    }

    /** รันคำสั่งของผู้เล่นกับ GameState ของห้อง แล้วส่งสถานะใหม่ (หรือ ERROR) */
    private void act(ActionRequest req, java.util.function.Function<GameState, String> action) {
        GameRoom room = rooms.get(req.roomId());
        if (room == null) return;
        synchronized (room) {
            GameState gs = room.getGame();
            try {
                if (gs == null) throw new GameRuleException("The match has not started yet.");
                if (room.isBot(req.player())) throw new GameRuleException("Player " + req.player() + " is controlled by the bot.");
                String message = action.apply(gs);
                send(room.getId(), GameStateResponse.of(gs, "UPDATE_STATE", message));
                scheduleBotIfNeeded(room);
            } catch (GameRuleException e) {
                sendError(room.getId(), req.player(), e.getMessage());
            }
        }
    }

    // ===================== ตัวช่วย =====================

    private void send(String roomId, Object payload) {
        messagingTemplate.convertAndSend("/topic/room/" + roomId, payload);
    }

    /** แจ้งว่าผู้เล่นคนนี้ทำผิดกติกา (หน้าเว็บแสดงเฉพาะคนที่ทำ) */
    private void sendError(String roomId, int playerNum, String message) {
        send(roomId, ErrorResponse.of(playerNum, message));
    }

    private static int requireInt(Integer v) {
        if (v == null) throw new GameRuleException("Choose a hex first.");
        return v;
    }
}
