package com.example.kombat;

import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class GameController {

    private int turn = 1;
    private int budget = 1000;

    @GetMapping("/state")
    public Map<String, Object> getState() {
        Map<String, Object> state = new HashMap<>();
        state.put("turn", turn);
        state.put("budget", budget);
        return state;
    }

    @PostMapping("/end-turn")
    public Map<String, Object> endTurn() {
        turn++;
        budget += 200;

        Map<String, Object> state = new HashMap<>();
        state.put("turn", turn);
        state.put("budget", budget);
        return state;
    }
}