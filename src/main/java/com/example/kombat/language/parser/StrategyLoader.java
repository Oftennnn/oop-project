package com.example.kombat.language.parser;

import java.nio.file.Files;
import java.nio.file.Path;

public class StrategyLoader {
    public static String load(String path){
        try{
            return Files.readString(Path.of(path));
        }catch(Exception e){
            throw new RuntimeException("Cannot read "+path);
        }
    }
}
