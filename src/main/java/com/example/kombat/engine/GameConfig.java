package com.example.kombat.engine;

import java.io.BufferedReader;
import java.io.FileReader;

public class GameConfig {

    public static  int INITIAL_BUDGET = 1000;
    public static final int SPAWN_COST = 100;
    public static final int HEX_COST = 50;
    public static final int MAX_TURNS = 15;
    public static final int MAX_SPAWNS = 32;
    public static  int TURN_INCOME = 90;
    public static  int INTEREST_PCT = 5;
    public static final int MAX_BUDGET = 23456;

    private int boardSize = 8;

    public GameConfig(String path){

        try{

            BufferedReader br = new BufferedReader(new FileReader(path));

            String line;

            while((line = br.readLine()) != null){

                String[] parts = line.split("=");

                if(parts.length != 2) continue;

                String key = parts[0].trim();
                int value = Integer.parseInt(parts[1].trim());

                switch(key){

                    case "boardSize":
                        boardSize = value;
                        break;

                    case "initialBudget":
                        INITIAL_BUDGET = value;
                        break;

                    case "turnIncome":
                        TURN_INCOME = value;
                        break;
                }
            }

            br.close();

        }catch(Exception e){

            System.out.println("Using default config");
        }

    }
    public static int calculateInterest(int currentBudget) {
        return (currentBudget * INTEREST_PCT) / 100;
    }
    // ใน GameConfig.java หรือสร้างเมธอดใหม่ใน GameState.java
    public static int calculateAdvancedInterest(int currentBudget, int turnCount) {
        if (turnCount <= 1 || currentBudget < 1) return 0;

        double baseInterestPct = 5.0; // ตั้งค่าตามใจชอบ
        // ใช้สูตรเดิมของคุณ: r = basePct * log10(m) * log(turn)
        double r = baseInterestPct * Math.log10(currentBudget) * Math.log(turnCount);
        double interest = (currentBudget * r) / 100;

        return (int) Math.floor(interest);
    }

    public int getBoardSize(){
        return boardSize;
    }

    public int getInitialBudget(){
        return INITIAL_BUDGET;
    }

    public int getTurnIncome(){
        return TURN_INCOME;
    }
}