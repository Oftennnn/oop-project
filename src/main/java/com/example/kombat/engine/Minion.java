package com.example.kombat.engine;

public class Minion {

    private MinionType type;
    private int hp;

    private Player owner;

    private int row;
    private int col;

    private String strategy;

    public Minion(MinionType type, Player owner, int r, int c){

        this.type = type;
        this.owner = owner;

        this.hp = type.getHp();
        this.row = r;
        this.col = c;

    }

    public void setStrategy(String script) {
        this.strategy = script;
    }

    public String getStrategy() {
        return strategy;
    }


    public MinionType getType(){
        return type;
    }

    public int getHP(){
        return hp;
    }

    public int getDamage(){
        return type.getDamage();
    }

    public Player getOwner(){
        return owner;
    }

    public int getRow(){
        return row;
    }

    public int getCol(){
        return col;
    }

    public void setPosition(int r,int c){
        row = r;
        col = c;
    }

    public void takeDamage(int d){
        hp -= d;
    }

    public boolean isDead(){
        return hp <= 0;
    }
}