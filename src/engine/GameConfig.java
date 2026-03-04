package engine;

import java.io.*;

public class GameConfig {

    private int boardSize = 8;
    private int initialBudget = 500;
    private int turnIncome = 10;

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
                        initialBudget = value;
                        break;

                    case "turnIncome":
                        turnIncome = value;
                        break;
                }
            }

            br.close();

        }catch(Exception e){

            System.out.println("Using default config");
        }
    }

    public int getBoardSize(){
        return boardSize;
    }

    public int getInitialBudget(){
        return initialBudget;
    }

    public int getTurnIncome(){
        return turnIncome;
    }
}