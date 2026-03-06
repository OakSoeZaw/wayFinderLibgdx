package com.oak.wayfinder;

import java.util.*;

public class Dijkstra {
    
    public enum Status { RUNNING, FOUND, NOTFOUND}

    public Status status = Status.RUNNING;
    public int lastSettled = -1;
    public int destination;

    private final Map map;
    private final int[] dist;
    private final int[] prev;
    private final boolean[] settled;

    private final PriorityQueue<int[]> pq = new PriorityQueue<>(Comparator.comparingInt(a -> a[0]));

    private final int startKeyValue;
    private final int endKeyValue;

    public Dijkstra(Map map, int startRow, int startCol, int endRow, int endCol){
        this.map = map;
        this.startKeyValue = map.key(startRow, startCol);
        this.endKeyValue = map.key(endRow, endCol);
        this.destination = endKeyValue;

        int total = map.rows * map.cols;
        dist = new int[total];
        prev = new int[total];
        settled = new boolean[total];

        Arrays.fill(dist, Integer.MAX_VALUE);
        Arrays.fill(prev, -1);

        dist[startKeyValue] = 0;
        pq.offer(new int[]{ 0, startKeyValue});
    }

    public void step(){
        if(status != Status.RUNNING) return;
        if(pq.isEmpty()) { status = Status.NOTFOUND; return;}

        int[] top = pq.poll();
        int d = top[0], u = top[1];

        if(settled[u]) return;
        settled[u] = true;
        lastSettled = u;

        if (u == endKeyValue) { status = Status.FOUND; return; }

        int r = map.rowOf(u);
        int c = map.colOf(u);

        int[][] dirs = {{-1,0}, {1, 0}, {0, -1}, {0,1}};
        for(int[] dir: dirs){
            int nr = r + dir[0];
            int nc = c + dir[1];

            if (!map.inMap(nr, nc)) continue;

            int v = map.key(nr, nc);
            if(!Tile.passable(v)) continue;

            int newDist = d + Tile.getWeight(v);
            if(newDist < dist[v]){
                dist[v] = newDist;
                prev[v] = u;
                pq.offer(new int[]{ newDist, v});
            }
        }

        int partner = Tile.getLinked(u);
        if(partner != -1 && !settled[partner]){
            if(d <dist[partner]){
                dist[partner] = d;
                prev[partner]= u;
                pq.offer(new int[]{d, partner});
            }
        }
    }
    public List<Integer> getPath(){
        List<Integer> path = new ArrayList<>();
        if(status != Status.FOUND) return path;
        for(int current = endKeyValue; current != -1; current = prev[current]){
            path.add(current);
        }
        Collections.reverse(path);
        return path;
    }

    public boolean isSettled(int key) { return settled[key];}
    public int getDist(int key) { return dist[key];} 
}
