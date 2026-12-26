package com.example.kombat.engine;

public class Board {

    private int size;
    private Minion[][] grid;

    public Board(int size){

        this.size = size;
        grid = new Minion[size][size];
    }

    public int getSize(){
        return size;
    }

    public boolean isInside(int r,int c){

        return r>=0 && r<size && c>=0 && c<size;
    }

    public boolean isEmpty(int r,int c){

        return grid[r][c] == null;
    }

    public Minion get(int r, int c){

        return grid[r][c];
    }

    public void place(Minion m){

        grid[m.getRow()][m.getCol()] = m;
    }

    public void move(Minion m, int r, int c){

        grid[m.getRow()][m.getCol()] = null;

        m.setPosition(r,c);

        grid[r][c] = m;
    }

    public void remove(Minion m){

        grid[m.getRow()][m.getCol()] = null;
    }
}