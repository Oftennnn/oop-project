package engine;

import java.util.*;

public class GameState {

    private Board board;

    private Player player1;
    private Player player2;

    private Player currentPlayer;

    private int turn;

    private int turnIncome;

    private Map<String,MinionType> minionTypes;

    public GameState(GameConfig config){

        board = new Board(config.getBoardSize());

        player1 = new Player("Player1",config.getInitialBudget());
        player2 = new Player("Player2",config.getInitialBudget());

        currentPlayer = player1;

        turnIncome = config.getTurnIncome();

        turn = 1;

        minionTypes = new HashMap<>();
    }

    public void registerMinionType(MinionType type){

        minionTypes.put(type.getName(),type);
    }

    public Minion spawnMinion(Player p,String typeName,int r,int c){

        MinionType type = minionTypes.get(typeName);

        if(type == null) return null;

        if(!board.isInside(r,c)) return null;

        if(!board.isEmpty(r,c)) return null;

        Minion m = new Minion(type,p,r,c);

        p.addMinion(m);

        board.place(m);

        return m;
    }

    public void moveMinion(Minion m,Direction d){

        int nr = m.getRow() + d.dr;
        int nc = m.getCol() + d.dc;

        if(board.isInside(nr,nc) && board.isEmpty(nr,nc))
            board.move(m,nr,nc);
    }

    public void attack(Minion attacker, Minion target){

        target.takeDamage(attacker.getDamage());

        if(target.isDead()){

            board.remove(target);

            target.getOwner().removeMinion(target);
        }
    }

    public int getOpponentDist(Minion m){

        Player opponent =
                (m.getOwner()==player1)?player2:player1;

        int best = Integer.MAX_VALUE;

        for(Minion o : opponent.getMinions()){

            int d =
                    Math.abs(m.getRow()-o.getRow())
                            + Math.abs(m.getCol()-o.getCol());

            best = Math.min(best,d);
        }

        if(best==Integer.MAX_VALUE)
            return -1;

        return best;
    }

    public int nearby(Minion m,Direction d){

        int r = m.getRow()+d.dr;
        int c = m.getCol()+d.dc;

        if(!board.isInside(r,c)) return -1;

        if(board.isEmpty(r,c)) return 0;

        Minion other = board.get(r,c);

        if(other.getOwner()==m.getOwner())
            return 1;

        return 2;
    }

    public void nextTurn(){

        if(currentPlayer==player1)
            currentPlayer = player2;
        else
            currentPlayer = player1;

        currentPlayer.addBudget(turnIncome);

        turn++;
    }

    public Player getPlayer1(){
        return player1;
    }

    public Player getPlayer2(){
        return player2;
    }

    public Board getBoard(){
        return board;
    }
    public Minion getCurrentMinion(){

        if(currentPlayer.getMinions().isEmpty())
            return null;

        return currentPlayer.getMinions().get(0);
    }
    // DSL helper functions

    public int getBudget(){

        return currentPlayer.getBudget();
    }

    public int getOpponentDist(){

        if(currentPlayer.getMinions().isEmpty())
            return -1;

        Minion m = currentPlayer.getMinions().get(0);

        return getOpponentDist(m);
    }

    public int nearby(String dir){

        if(currentPlayer.getMinions().isEmpty())
            return -1;

        Minion m = currentPlayer.getMinions().get(0);

        Direction d = Direction.valueOf(dir.toUpperCase());

        return nearby(m,d);
    }
}