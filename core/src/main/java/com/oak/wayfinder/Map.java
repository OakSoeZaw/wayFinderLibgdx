package com.oak.wayfinder;

import java.util.*;
import java.io.*;

public class Map {
    public int rows;
    public int cols;

    public Map(String filePath) throws IOException {
        load(filePath);
    }

    private void load(String filePath) throws IOException {
        rows = 0;
        cols = 0;
        try (BufferedReader br = openFile(filePath)) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty())
                    continue;
                rows++;
                if (cols == 0) {
                    cols = line.split("\\s+").length;
                }
            }
        }
        Tile.init(rows, cols);

        HashMap<String, Integer> seenTeleports = new HashMap<>();

        try (BufferedReader br = openFile(filePath)) {
            int r = 0;
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty())
                    continue;

                String[] tokens = line.split("\\s+");
                for (int c = 0; c < cols; c++) {
                    String cellValue = (c < tokens.length) ? tokens[c].toUpperCase() : "F";

                    int keyValue = r * cols + c;
                    if (cellValue.equals("F")) {
                        Tile.type[keyValue] = Tile.WALL;
                        Tile.weight[keyValue] = 0;
                    } else if (cellValue.startsWith("T") && cellValue.length() > 1) {
                        Tile.type[keyValue] = Tile.TELEPORT;
                        Tile.weight[keyValue] = 1;

                        if (seenTeleports.containsKey(cellValue)) {
                            int telePartner = seenTeleports.get(cellValue);
                            Tile.teleportLink[keyValue] = telePartner;
                            Tile.teleportLink[telePartner] = keyValue;
                        } else {
                            seenTeleports.put(cellValue, keyValue);
                        }
                    } else {
                        Tile.type[keyValue] = Tile.canPass;
                        try {
                            int wei = Integer.parseInt(cellValue);
                            Tile.weight[keyValue] = (byte) Math.max(1, Math.min(9, wei));
                        } catch (NumberFormatException e) {
                            Tile.weight[keyValue] = 1; // defaul value for any problems
                        }
                    }
                }
                r++;
            }
        }
    }

    private BufferedReader openFile(String fileName) throws IOException {
        InputStream is = Map.class.getClassLoader().getResourceAsStream(fileName);
        if (is != null) {
            return new BufferedReader(new InputStreamReader(is), 1 << 16);
        }
        // fallback: look on the filesystem (useful during development)
        return new BufferedReader(new FileReader(fileName), 1 << 16);
    }

    public int key(int row, int col) {
        return row * cols + col;
    }

    public int rowOf(int key) {
        return key / cols;
    }
 
    // this need to be review
    public int colOf(int key) {
        return key % cols;
    }

    public boolean inMap(int row, int col) {
        return row >= 0 && row < rows && col >= 0 && col < cols;
    }
}