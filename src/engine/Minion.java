package engine;

public class Minion {

    private MinionType type;
    private int hp;

    private Player owner;

    private int row;
    private int col;

    public Minion(MinionType type, Player owner, int r, int c){

        this.type = type;
        this.owner = owner;

        this.hp = type.getHp();

        row = r;
        col = c;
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