package com.example.kombat.engine;

public class MinionType {

    private String name;
    private int hp;
    private int damage;

    public MinionType(String name,int hp,int damage){

        this.name = name;
        this.hp = hp;
        this.damage = damage;
    }

    public String getName(){
        return name;
    }

    public int getHp(){
        return hp;
    }

    public int getDamage(){
        return damage;
    }
}