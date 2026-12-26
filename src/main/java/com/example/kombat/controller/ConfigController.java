package com.example.kombat.controller;

import com.example.kombat.engine.GameConfig;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** ส่งค่า config ให้หน้าเว็บใช้แสดงผล (หน้าเว็บห้าม hard-code ค่ากติกาเอง) */
@RestController
public class ConfigController {

    private final GameConfig config;

    public ConfigController(GameConfig config) {
        this.config = config;
    }

    @GetMapping("/api/config")
    public Map<String, Object> getConfig() {
        return Map.of(
                "spawnCost", config.getSpawnCost(),
                "hexPurchaseCost", config.getHexPurchaseCost(),
                "initBudget", config.getInitBudget(),
                "initHp", config.getInitHp(),
                "turnBudget", config.getTurnBudget(),
                "maxBudget", config.getMaxBudget(),
                "interestPct", config.getInterestPct(),
                "maxTurns", config.getMaxTurns(),
                "maxSpawns", config.getMaxSpawns(),
                "boardSize", config.getBoardSize()
        );
    }
}
