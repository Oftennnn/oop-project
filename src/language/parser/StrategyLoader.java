package language.parser;

import java.nio.file.*;

public class StrategyLoader {
    public static String load(String path){
        try{
            return Files.readString(Path.of(path));
        }catch(Exception e){
            throw new RuntimeException("Cannot read "+path);
        }
    }
}
