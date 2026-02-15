package language.ast;

import language.evaluator.Evaluator;

public class InfoNode implements Node{

    String type;
    String dir;

    public InfoNode(String t,String d){
        type=t;
        dir=d;
    }

    public int eval(Evaluator e){

        switch(type){

            case "budget":
                return e.state.budget;

            case "opponent":
                return e.state.opponentDist;

            case "nearby":
                return e.state.nearby(dir);

            case "ally":
                return 0; // mock

            case "random":
                return (int)(Math.random()*6);
        }

        return 0;
    }
}
