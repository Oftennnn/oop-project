package language.ast;

import language.evaluator.Evaluator;

public interface Node{
    int eval(Evaluator e);
}
