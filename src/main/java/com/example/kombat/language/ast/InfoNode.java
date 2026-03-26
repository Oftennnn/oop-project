package com.example.kombat.language.ast;

import com.example.kombat.language.evaluator.Evaluator;

public class InfoNode implements Node {

    String type;
    String dir;

    public InfoNode(String t,String d){
        type=t;
        dir=d;
    }

    public int eval(Evaluator e){

        switch(type){

            case "budget":
                return e.state.getBudget();

            case "opponent":
                return e.state.getOpponentDist();

            case "nearby":
                return e.state.nearby(dir);

            case "ally":
                return e.state.getAllyDist(); // mock

            case "random":
                return (int)(Math.random()*6);
        }

        return 0;
    }
}
