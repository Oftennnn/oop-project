package engine;

public class GameState {

    public int budget = 500;

    // ระยะศัตรู (mock)
    public int opponentDist = 4;

    // ช่องรอบตัว (mock map)
    public int nearby(String dir){

        switch(dir){
            case "up": return 2;
            case "down": return 5;
            case "upleft": return 1;
            case "upright": return 0;
            case "downleft": return 3;
            case "downright": return 6;
        }
        return 0;
    }
}
