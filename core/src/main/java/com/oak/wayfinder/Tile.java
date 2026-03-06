package com.oak.wayfinder;

import java.util.*;

public class Tile{
    public static final byte canPass = 0;
    public static final byte WALL = 1;
    public static final byte TELEPORT = 2;

    public static byte[] type;
    public static byte[] weight;
    public static int[] teleportLink; 

    public static void init(int rows, int cols){
        int total = rows * cols;
        type = new byte[total];
        weight = new byte[total];
        teleportLink = new int[total];
        // to show they have no partner right now
        Arrays.fill(teleportLink, -1);

    }

    public static boolean passable(int key){
        return type[key] != WALL;
    }
    public static boolean isTeleport(int key){
        return type[key] == TELEPORT;
    }
    public static int getWeight(int key){
        return weight[key] & 0xFF;
    }
    public static int getLinked(int key){
        return teleportLink[key];
    }


}


