package com.oak.wayfinder;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.ScreenViewport;

import java.util.*;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class Main extends ApplicationAdapter {

    private Map map;
    private Dijkstra dijkstra;
    private List<Integer> path;

    private int startKey = -1, endKey = -1;

    private ShapeRenderer shapeRenderer;
    private SpriteBatch batch;
    private BitmapFont font;
    private OrthographicCamera camera;
    private ScreenViewport viewport;

    private byte[] visualState;
    private static final byte VS_normal = 0;
    private static final byte VS_visited = 1;
    private static final byte VS_path = 2;
    private static final byte VS_start = 3;
    private static final byte VS_end = 4;

    //necessary colors
    private static final Color C_WALL     = new Color(0.10f, 0.10f, 0.10f, 1f);
    private static final Color C_TELEPORT = new Color(0.94f, 0.11f, 0.89f, 1f); 
    private static final Color C_VISITED  = new Color(0.10f, 0.35f, 0.60f, 1f); 
    private static final Color C_PATH     = new Color(0.00f, 1.00f, 0.45f, 1f); 
    private static final Color C_START    = new Color(1.00f, 0.85f, 0.00f, 1f); 
    private static final Color C_END      = new Color(1.00f, 0.27f, 0.00f, 1f); 
    private static final Color C_TILE_BG  = new Color(0.25f, 0.28f, 0.32f, 1f); 


    private boolean movingCam;
    private float CamStartX, CamStartY, moveCamStartX, moveCamStartY;

    private float TILESIZE;
    private static final float camSpeed = 600f;
    private static final int STEPS_PER_FRAME = 500;
    private static final float ZOOM_STEP = 0.4f;

    @Override
    public void create(){
        System.out.println("Looking for map in: " + new java.io.File("map1.txt").getAbsolutePath());
        try{
            map = new Map("map1.txt");
        } catch (Exception e){
            throw new RuntimeException("Error loading map", e);
        }
        TILESIZE = Math.min(
            (float) Gdx.graphics.getWidth()  / map.cols,
            (float) Gdx.graphics.getHeight() / map.rows
        );

        visualState = new byte[map.rows * map.cols];
        shapeRenderer = new ShapeRenderer();
        batch = new SpriteBatch();
        font = new BitmapFont();

        camera = new OrthographicCamera();
        viewport = new ScreenViewport(camera);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), false);
        camera.position.set(map.cols * TILESIZE * 0.5f, map.rows * TILESIZE * 0.5f, 0);
        camera.position.set(map.cols * TILESIZE * 0.5f, map.rows * TILESIZE * 0.5f, 0);
        camera.zoom = 1f;
        //camera.zoom = Math.max((map.cols* TILESIZE) / Gdx.graphics.getWidth(), (map.rows * TILESIZE)/ Gdx.graphics.getHeight());
        camera.update();

        Gdx.input.setInputProcessor(new InputAdapter(){
            @Override
            public boolean touchDown(int sx, int sy, int ptr, int btn){
                if(btn == Input.Buttons.LEFT){
                    Vector3 w = camera.unproject(new Vector3(sx, sy, 0));
                    onTileClicked((int)((map.rows*TILESIZE - w.y) / TILESIZE), (int) (w.x/ TILESIZE));
                }
                if(btn == Input.Buttons.RIGHT){
                    movingCam = true;
                    moveCamStartX = sx; moveCamStartY = sy;
                    CamStartX = camera.position.x; CamStartY = camera.position.y;
                }
                return true;
            }
            @Override
            public boolean touchDragged(int sx, int sy, int ptr){
                if(movingCam){
                    camera.position.x = CamStartX - (sx - moveCamStartX) * camera.zoom;
                    camera.position.y = CamStartY + (sy - moveCamStartY) * camera.zoom;
                    lockCamera();
                }
                return true;
            }
            @Override public boolean touchUp(int sx, int sy, int ptr, int btn){
                movingCam = false; return true;
            }
            @Override public boolean keyDown(int key){
                if(key == Input.Keys.R) reset();
                if (key == Input.Keys.PLUS  || key == Input.Keys.EQUALS) {
                    camera.zoom = Math.max(0.1f, camera.zoom - ZOOM_STEP);
                    lockCamera();
                }
                if (key == Input.Keys.MINUS) {
                    camera.zoom = Math.min(10f, camera.zoom + ZOOM_STEP);
                    lockCamera();
                }
                return true;
            }
        });
    }

    public void onTileClicked(int row, int col){
        if (!map.inMap(row, col)) return;
        int key = map.key(row, col);
        if(!Tile.passable(key)) return;

        if( startKey == -1){
            startKey = key;
            visualState[startKey] = VS_start;
        } else if(endKey == -1 && key != startKey){
            endKey = key;
            visualState[endKey] = VS_end;
            dijkstra = new Dijkstra(map, map.rowOf(startKey), map.colOf(startKey), map.rowOf(endKey), map.colOf(endKey));
        }else{
            reset();
            startKey = key;
            visualState[startKey] = VS_start;
        }
    }

    private void reset() {
        startKey = -1; endKey = -1;
        dijkstra = null; path = null;
        Arrays.fill(visualState, VS_normal);
    }

    @Override
    public void render(){
        float speed = camSpeed * camera.zoom * Gdx.graphics.getDeltaTime();
        if ( Gdx.input.isKeyPressed(Input.Keys.LEFT))  camera.position.x -= speed;
        if ( Gdx.input.isKeyPressed(Input.Keys.RIGHT)) camera.position.x += speed;
        if ( Gdx.input.isKeyPressed(Input.Keys.UP))    camera.position.y += speed;
        if ( Gdx.input.isKeyPressed(Input.Keys.DOWN))  camera.position.y -= speed;
        lockCamera();

        if (dijkstra != null && dijkstra.status == Dijkstra.Status.RUNNING) {
            for (int i = 0; i < STEPS_PER_FRAME; i++) {
                dijkstra.step();
                int s = dijkstra.lastSettled;
                if (s >= 0 && s != startKey && s != endKey) visualState[s] = VS_visited;
                if (dijkstra.status != Dijkstra.Status.RUNNING) break;
            }
        }

        if (dijkstra != null && dijkstra.status == Dijkstra.Status.FOUND && path == null) {
            path = dijkstra.getPath();
            for (int idx : path)
                if (idx != startKey && idx != endKey) visualState[idx] = VS_path;
        }

        Gdx.gl.glClearColor(0.08f, 0.08f, 0.1f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        camera.update();
        shapeRenderer.setProjectionMatrix(camera.combined);
        batch.setProjectionMatrix(camera.combined);

        drawMap();
        drawHUD();

    }
    private void drawMap(){
        float camLeft = camera.position.x - camera.viewportWidth * camera.zoom * 0.5f;
        float camRight  = camera.position.x + camera.viewportWidth  * camera.zoom * 0.5f;
        float camBottom = camera.position.y - camera.viewportHeight * camera.zoom * 0.5f;
        float camTop    = camera.position.y + camera.viewportHeight * camera.zoom * 0.5f;

        int c0 = Math.max(0,        (int)(camLeft  / TILESIZE) - 1);
        int c1 = Math.min(map.cols, (int)(camRight  / TILESIZE) + 2);
        int r0 = Math.max(0,        (int)((map.rows * TILESIZE - camTop)    / TILESIZE) - 1);
        int r1 = Math.min(map.rows, (int)((map.rows * TILESIZE - camBottom) / TILESIZE) + 2);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        for (int r = r0; r < r1; r++) {
            for (int c = c0; c < c1; c++) {
                int key = map.key(r, c);
                shapeRenderer.setColor(cellColor(key));
                shapeRenderer.rect(
                    c * TILESIZE + 0.5f,
                    (map.rows - r - 1) * TILESIZE + 0.5f,
                    TILESIZE - 1f, TILESIZE - 1f
                );
            }
        }
        shapeRenderer.end();

        if (TILESIZE >= 12f) {
            batch.setProjectionMatrix(camera.combined);
            batch.begin();
            for (int r = r0; r < r1; r++) {
                for (int c = c0; c < c1; c++) {
                    int key = map.key(r, c);
                    if (visualState[key] != VS_normal)   continue;
                    if (Tile.type[key] == Tile.WALL)     continue;

                    String label = Tile.type[key] == Tile.TELEPORT
                        ? "T"
                        : String.valueOf(Tile.getWeight(key));

                    float px = c * TILESIZE + 2f;
                    float py = (map.rows - r - 1) * TILESIZE + TILESIZE - 2f;
                    font.draw(batch, label, px, py);
                }
            }
            batch.end();
        }
    }
    private void drawHUD() {
        batch.setProjectionMatrix(batch.getProjectionMatrix()
            .setToOrtho2D(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight()));
        batch.begin();

        String status;
        if      (startKey == -1)  status = "Click START tile";
        else if (endKey == -1)   status = "Click END tile";
        else if (dijkstra.status == Dijkstra.Status.RUNNING) status = "Searching...";
        else if (dijkstra.status == Dijkstra.Status.FOUND) status = "Path found! Cost: " + dijkstra.getDist(endKey) + " — click to reset";
        else   status = "No path found — click to reset";

        font.draw(batch, status, 10, Gdx.graphics.getHeight() - 10);
        font.draw(batch, "Arrows: pan   R: reset   Right-drag: pan", 10, Gdx.graphics.getHeight() - 30);
        batch.end();
    }


    private Color cellColor(int key){
        switch(visualState[key]){
            
            case VS_start:   return C_START;
            case VS_end:  return C_END;
            case VS_path:  return C_PATH;
            case VS_visited: return C_VISITED;
            default:
                if (Tile.type[key] == Tile.WALL)     return C_WALL;
                if (Tile.type[key] == Tile.TELEPORT) return C_TELEPORT;
                return C_TILE_BG; 
        }
    }

    private void lockCamera() {
    float halfW = camera.viewportWidth  * camera.zoom * 0.5f;
    float halfH = camera.viewportHeight * camera.zoom * 0.5f;
    camera.position.x = Math.max(halfW, Math.min(map.cols * TILESIZE - halfW, camera.position.x));
    camera.position.y = Math.max(halfH, Math.min(map.rows * TILESIZE - halfH, camera.position.y));
    camera.update();
    }

    @Override
    public void resize(int w, int h){
        viewport.update(w, h, false);
        camera.update();
    }

    @Override
    public void dispose(){
        shapeRenderer.dispose();
        batch.dispose();
        font.dispose();
    }


}