package com.example.kombat.language.evaluator;

import com.example.kombat.engine.GameState;

import java.util.HashMap;
import java.util.Map;

public class Evaluator{

    public Map<String,Integer> vars = new HashMap<>();

    public boolean stop=false;

    public GameState state;

    public Evaluator(GameState s){
        state=s;
    }
}
