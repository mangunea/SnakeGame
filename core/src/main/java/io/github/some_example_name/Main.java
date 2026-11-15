package io.github.some_example_name;

import java.util.Random;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class Main extends ApplicationAdapter {
    SpriteBatch spriteBatch;
    FitViewport viewport;
    OrthographicCamera hudCamera;
    BitmapFont font;

    //new sprite variable for head
    Sprite headSprite;

    //load in textures
    private Texture apple;
    private Texture body;
    private Texture head;
    private Texture background;

    //multiple apples array
    Array<Sprite> appleSprites;
    Array<Sprite> snakeBody;

    //grid settings
    int offsetX = 1;
    int offsetY = 1;
    private static final int gridHeight = 17; //17 grid
    private static final int gridWidth = 17;

    private static final int worldWidth = gridWidth + 2; //increase unplayable area
    private static final int worldHeight = gridHeight + 4;

    //constant movement
    float moveTimer = 0f;
    float moveDelay = 0.2f;
    int dirX = 0;
    int dirY = -1; //starts by moving downwards
    int nextDirX = 0; //next direction for the snake
    int nextDirY = -1;

    //scoring
    int score = 0;

    //gameover
    boolean gameOver = false;

    //randome reused for apple generation
    private final Random random = new Random();


    /**
     * CREATE Method
     * Draw the elements as graphics here
     */
    @Override
    public void create() {
        spriteBatch = new SpriteBatch();

        font = new BitmapFont();
        font.getData().setScale(2f);
        font.setColor(Color.WHITE);

        hudCamera = new OrthographicCamera();
        hudCamera.setToOrtho(false, Math.max(1, Gdx.graphics.getWidth()), Math.max(1, Gdx.graphics.getHeight()));
        hudCamera.update();

        //grid units
        viewport = new FitViewport(worldWidth, worldHeight);

        apple = new Texture("apple.png");
        body = new Texture("body.png");
        head = new Texture("head.png");
        background = new Texture("background.png");

        appleSprites = new Array<>();
        snakeBody = new Array<>();

        headSprite = new Sprite(head);
        headSprite.setSize(1, 1); //1 grid tile
        headSprite.setPosition(offsetX + gridWidth / 2f, offsetY + gridHeight / 2f); //center
        headSprite.setOrigin(headSprite.getWidth() / 2, headSprite.getHeight() / 2); //set the origin of the head

        createApple();
    }

    /**
     * RESIZE Method
     * Update so that screen resized based on qindow
     */
    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true); // true centers the camera
        if (hudCamera != null) {
            hudCamera.setToOrtho(false, Math.max(1, width), Math.max(1, height));
            hudCamera.update();
        }
    }

    /**
     * RENDER Method
     * Contains the input, logic and draw methods
     */
    @Override
    public void render() {
        // organize code into three methods
        input();
        logic();
        draw();
    }

    /**
     * INPUT Method
     * User input to control the objects
     */
    private void input() {
        //after the game is over the only key that you can do is SPACE (aka restart)
        if(gameOver) {
            if(Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) restart();
            return;
        }

        //make key blocked when moving in opposite direction otherwise the head can turn straight into its own head
        if(Gdx.input.isKeyJustPressed(Input.Keys.RIGHT) && dirX != -1) {
            nextDirX = 1;
            nextDirY = 0;
        }
        else if(Gdx.input.isKeyJustPressed(Input.Keys.LEFT) && dirX != 1) {
            nextDirX = -1;
            nextDirY = 0;
        }
        else if(Gdx.input.isKeyJustPressed(Input.Keys.UP) && dirY != -1) {
            nextDirX = 0;
            nextDirY = 1;
        }
        else if(Gdx.input.isKeyJustPressed(Input.Keys.DOWN) && dirY != 1) {
            nextDirX = 0;
            nextDirY = -1;
        }
    }

    /**
     * LOGIC Method
     * Collision detections, movement and positions here
     */
    private void logic() {

        if(gameOver) return;

        //only count time when the user starts moving
        moveTimer += Gdx.graphics.getDeltaTime();
        if(moveTimer < moveDelay) return;
        moveTimer -= moveDelay; //keep leftover time to make sure the snake moves at a constant speed

        //update the direction
        dirX = nextDirX;
        dirY = nextDirY;

        //rotate the head 
        if(dirX == 1) headSprite.setRotation(90);
        else if(dirX == -1) headSprite.setRotation(-90);
        else if(dirY == 1) headSprite.setRotation(180);
        else headSprite.setRotation(0);

        //remember where the head is and move it one tile
        float prevX = headSprite.getX();
        float prevY = headSprite.getY();
        headSprite.setPosition(Math.round(prevX) + dirX, Math.round(prevY) + dirY);

        //body follows the head
        for (Sprite segment : snakeBody) {
            float tx = segment.getX();
            float ty = segment.getY();
            segment.setPosition(prevX, prevY);
            prevX = tx;
            prevY = ty;
        }

        //head position as whole numbers
        int hx = (int)headSprite.getX();
        int hy = (int)headSprite.getY();

        //check the head collision with the walls
        if(hx < offsetX || hx >= offsetX + gridWidth || hy < offsetY || hy >= offsetY + gridHeight) {
            gameOver = true; //if it its true then they lose
            return;
        }

        //check head collision with the body
        for (Sprite segment : snakeBody) {
            if (hx == (int)segment.getX() && hy == (int)segment.getY()) {
                gameOver = true; //if its true then they lose
                return;
            }
        }

        //apple collision, remove the apple, add score and speed up the snake, spawn a new apple
        for (int i = appleSprites.size - 1; i >= 0; i--) {
            Sprite a = appleSprites.get(i); //named "a" 
            if(hx == (int)a.getX() && hy == (int)a.getY()) {
                appleSprites.removeIndex(i); //remove eaten apple
                score++; //add a point
                moveDelay = Math.max(0.08f, 0.2f - score * 0.03f); //faster  with each apple eaten, but not too fast
                addBodySegment(); // grow snake
                createApple(); //create new
                break;
            }
        }
    }

    /**
     * DRAW Method
     * Draw the elemnt sprites here and set origins
     */
    private void draw() {
        ScreenUtils.clear(Color.BLACK);
        viewport.apply();
            
        //world drawing using the grid units
        spriteBatch.setProjectionMatrix(viewport.getCamera().combined);
        spriteBatch.begin();


        spriteBatch.draw(background, offsetX, offsetY, gridWidth, gridHeight);
        for (Sprite segment : snakeBody) {
            segment.draw(spriteBatch);
        }

        for (Sprite apple : appleSprites) {
            apple.draw(spriteBatch);
        }

        headSprite.draw(spriteBatch); //draw the head last so that it is on top of the body
        spriteBatch.end();

        //HUD drawing using pixels
        spriteBatch.setProjectionMatrix(hudCamera.combined);
        spriteBatch.begin();
        font.draw(spriteBatch, "Score: " + score, 20f, Gdx.graphics.getHeight() - 20f);
        if(gameOver) {
            font.draw(spriteBatch, "Game Over! Press SPACE to restart.", 20f, Gdx.graphics.getHeight() / 2f);
        }
        spriteBatch.end();
    }

    /**
     * RESTART Method
     * Reset the game to the starting state
     */
    private void restart() {

        //restart everything to the starting state
        snakeBody.clear();
        appleSprites.clear();
        score = 0;
        moveDelay = 0.2f;
        moveTimer = 0f;

        //start moving down again
        dirX = nextDirX = 0;
        dirY = nextDirY = -1;

        //put the head back in the center
        headSprite.setRotation(0);
        headSprite.setPosition(offsetX + gridWidth / 2f, offsetY + gridHeight / 2f);

        gameOver = false;
        createApple(); //create a new apple

    }


    /**
     * CREATEAPPLE Method
     * Apple size, position and logic here
     */
    private void createApple() {
        int randomY = 0;
        int randomX = 0;
        boolean validPosition = false;

        //before adding to the list make sure the coords are valid
        while (!validPosition) {
            randomX = random.nextInt(gridWidth) + offsetX;
            randomY = random.nextInt(gridHeight) + offsetY;

            validPosition = true;

            //check the head position
            if (randomX == (int)headSprite.getX() && randomY == (int)headSprite.getY()) {
                validPosition = false;
            }

            //check the body of snake positions
            for(Sprite segment : snakeBody) {
                //check if the random position is the same as any of the snake body segments
               if((int)segment.getX() == randomX && (int)segment.getY() == randomY) {
                    validPosition = false;
                    break;
                } //end of if
            } //end of for
        } //end of while

        //create apple
        Sprite appleSprite = new Sprite(apple);
        appleSprite.setSize(1, 1);

        appleSprite.setPosition(randomX, randomY);

        appleSprites.add(appleSprite);
    }

    /**
     * ADDBODYSEGMENT Method
     * Snake body size and logic here
     */
    private void addBodySegment() {

        Sprite segment = new Sprite(body);
        segment.setSize(1, 1);

        if (snakeBody.size == 0) {
            segment.setPosition(headSprite.getX(), headSprite.getY());
        }
        else {
            Sprite last = snakeBody.peek();
            segment.setPosition(last.getX(), last.getY());
        }
        snakeBody.add(segment);
    }

    /**
     * DISPOSE Method
     */
    @Override
    public void dispose() {
        spriteBatch.dispose();
        apple.dispose();
        body.dispose();
        head.dispose();
        background.dispose();
        font.dispose();
    }
}
