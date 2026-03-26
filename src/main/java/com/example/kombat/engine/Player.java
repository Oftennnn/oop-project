package com.example.kombat.engine;

import java.util.ArrayList;
import java.util.List;

public class Player {

    private String name;
    private int budget;

    private List<Minion> minions;

    public Player(String name,int budget){

        this.name = name;
        this.budget = budget;

        minions = new ArrayList<>();
    }

    public String getName(){
        return name;
    }

    public int getBudget(){
        return budget;
    }

    public void addBudget(int amount){
        budget += amount;
    }

    public void spendBudget(int amount){
        budget -= amount;
    }

    public List<Minion> getMinions(){
        return minions;
    }

    public void addMinion(Minion m){
        minions.add(m);
    }

    public void removeMinion(Minion m){
        minions.remove(m);
    }
}