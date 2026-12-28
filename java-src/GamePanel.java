import javax.imageio.ImageIO;        // Reads image files (jpg, png)
import javax.swing.JPanel;           // The panel we draw the game on
import javax.swing.Timer;            // Swing timer used as the game loop
import java.awt.BasicStroke;         // Line thickness
import java.awt.Color;               // Colours
import java.awt.Cursor;              // Mouse cursor (hand over the PLAY button)
import java.awt.Dimension;           // Panel size
import java.awt.Font;                // Fonts
import java.awt.FontMetrics;         // Measures text width (for the tip box)
import java.awt.GradientPaint;       // Colour that changes from top to bottom (title, button)
import java.awt.Graphics;            // Drawing object given by Swing
import java.awt.Graphics2D;          // More powerful drawing object
import java.awt.Point;               // Start positions
import java.awt.Rectangle;           // Rectangles (PLAY button, chests, door)
import java.awt.RenderingHints;      // Smooth (anti-aliased) drawing
import java.awt.Shape;               // Outline of the title letters
import java.awt.event.FocusAdapter;  // Listens for the window losing focus
import java.awt.event.FocusEvent;    // Focus event
import java.awt.event.KeyEvent;      // Key codes (VK_LEFT, VK_A, ...)
import java.awt.event.MouseAdapter;  // Listens for mouse clicks and movement
import java.awt.event.MouseEvent;    // Mouse event (where the mouse is)
import java.awt.font.TextAttribute;  // Letter spacing of the title
import java.awt.font.TextLayout;     // Turns the title text into a shape
import java.awt.geom.AffineTransform; // Moves a shape
import java.awt.geom.Ellipse2D;      // Small round lights on the menu
import java.awt.geom.Path2D;         // Eight-pointed star shape
import java.awt.image.BufferedImage; // An image in memory
import java.io.IOException;          // Error while reading a file
import java.net.URL;                 // Location of the image file
import java.util.ArrayList;          // List of text lines
import java.util.List;               // List interface
import java.util.Map;                // Font settings

/**
 * The main game panel: game loop, screens, rules and drawing.
 *
 * Week 2: JPanel setup, game loop (Timer), keyboard input for TWO players.
 * Week 3: map-based level, wall/floor collision, poison pools, background picture, main menu.
 * Week 4: chests and questions, keys, shared lives and the locked doors:
 *   - a player next to a closed chest presses the action key (P1: ↓, P2: S) -> a question appears
 *   - the player who opened the chest answers with their own keys
 *   - correct answer: the chest opens = +1 key       wrong answer: -1 life
 *   - falling into poison: -1 life and back to the start
 *   - both players SHARE 3 lives; when they are gone, the level starts again
 *   - every player has an OWN door (P1 blue, P2 orange); the doors open when all keys are collected;
 *     the level is complete when each player stands in their own door
 *   - mechanisms: pressure plates open a gate while someone stands on them,
 *     levers are pushed by walking through them (right = gate open, left = gate closed)
 *   - end of the level (like Fireboy & Watergirl): both players walk into the dark doorways,
 *     disappear, and the doors close behind them
 * New: 9 levels (ENTER after a level goes to the next one), rocks and seesaws,
 *      a tip at the start of every level, R restarts the level, keys 1-9 on the menu choose a level.
 * New: full screen. The game is always drawn in 960 x 576 "game units" and stretched to fit the window
 *      or the whole screen (black bars fill the rest). F11 = full screen / window, ESC = menu / quit.
 *      The menu has its own picture (menu.jpg); the controls are taught on a board in Level 1.
 *
 * Still to do (weeks 5-6): level timer, full top bar, end screens.
 */
public class GamePanel extends JPanel {

    private static final long serialVersionUID = 1L;   // JPanel is Serializable; this avoids a compiler warning

    private static final int FRAME_DELAY_MS = 16;      // 16 ms between frames ≈ 60 frames per second
    public static final int GAME_WIDTH = 960;          // Width of the game in game units (30 tiles x 32)
    public static final int GAME_HEIGHT = 576;         // Height of the game in game units (18 tiles x 32)
    private static final String BACKGROUND_FILE = "/background.jpg"; // Picture file (must be next to the .java files)
    private static final String MENU_FILE = "/menu.jpg";             // Picture of the main menu
    private static final int MAX_LIVES = 3;            // Lives at the start of a level (shared by both players)
    private static final long MESSAGE_TIME_MS = 2500;  // How long a message stays on the screen
    private static final long TIP_TIME_MS = 7000;      // How long the level tip stays at the start of a level

    // The screens the game can show
    private enum State { MENU, PLAYING, QUESTION, EXITING, LEVEL_COMPLETE }

    private State state = State.MENU;                  // The game starts on the main menu
    private final InputHandler input = new InputHandler();      // Keyboard
    private final QuestionBank questionBank = new QuestionBank(); // All questions
    private final Timer gameLoop;                      // Calls update() and repaint() every frame
    private final BufferedImage background;            // Background picture of the levels
    private final BufferedImage menuPicture;           // Picture of the main menu
    private BufferedImage menuPictureScaled;           // The menu picture in the size it is shown (made once, for speed)

    private double scale = 1;                          // 1 game unit = this many pixels on the screen
    private int offsetX, offsetY;                      // Where the game area starts in the window (black bars)
    private double pixelScale = 1;                     // Real screen pixels per game unit (Windows display scaling included)

    private int levelIndex = 0;                        // Which level is played (0 = Level 1 ... 8 = Level 9)
    private long levelStartTime;                       // When the current level started (for the tip box)
    private Level level;                               // The current level (map)
    private Player player1;                            // First player (arrow keys)
    private Player player2;                            // Second player (W A S D)
    private int lives;                                 // Shared lives left
    private QuestionScreen questionScreen;             // The open question (only in the QUESTION state)

    private String message;                            // Short message at the top of the screen
    private long messageTime;                          // When the message appeared
    private long lastDoorMessageTime;                  // So the door message is not repeated every frame
    private int animationFrame;                        // Counts frames, used for animations
    private int exitPause;                             // Short wait after the doors have closed

    private final Rectangle playButton = new Rectangle(380, 466, 200, 48); // Where the PLAY button is on the menu (game units)
    private boolean playButtonHovered;                 // Is the mouse over the PLAY button?

    // Constructor: prepares the level, the players, the mouse/keyboard and the game loop
    public GamePanel() {
        background = loadImage(BACKGROUND_FILE);       // Load the pictures once
        menuPicture = loadImage(MENU_FILE);
        loadLevel();                                   // Build the level and the players

        setPreferredSize(new Dimension(GAME_WIDTH, GAME_HEIGHT)); // Normal size; Main makes it bigger (full screen)
        setBackground(Color.BLACK);                    // Black behind everything
        setFocusable(true);                            // The panel must be focusable to receive key events
        addKeyListener(input);                         // Send every key press/release to the InputHandler
        addFocusListener(new FocusAdapter() {          // When the window loses focus...
            @Override
            public void focusLost(FocusEvent e) {
                input.releaseAll();                    // ...release all keys so none get stuck
            }
        });

        MouseAdapter mouse = new MouseAdapter() {      // One object listens to clicks AND movement
            @Override
            public void mousePressed(MouseEvent e) {   // A mouse button was pressed
                if (state == State.MENU && playButton.contains(toGame(e.getPoint()))) { // On the menu, on the PLAY button?
                    startGame(0);                      // Start playing from level 1
                }
            }

            @Override
            public void mouseMoved(MouseEvent e) {     // The mouse moved
                playButtonHovered = state == State.MENU && playButton.contains(toGame(e.getPoint())); // Over the button?
                setCursor(Cursor.getPredefinedCursor(playButtonHovered ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
        };
        addMouseListener(mouse);                       // Listen to clicks
        addMouseMotionListener(mouse);                 // Listen to movement

        gameLoop = new Timer(FRAME_DELAY_MS, e -> {    // Every 16 ms:
            update();                                  //   1) move everything one step
            repaint();                                 //   2) ask Swing to redraw the panel (calls paintComponent)
        });
    }

    // Loads a picture that lies next to the .java files (in NetBeans: inside the "src" folder).
    // Returns null if the file is missing, so the game still runs with a plain background.
    private static BufferedImage loadImage(String fileName) {
        URL location = GamePanel.class.getResource(fileName);       // Find the file next to our classes
        if (location == null) {                                      // Not found
            System.out.println("Warning: " + fileName + " not found. Put it next to the .java files (NetBeans: src folder).");
            return null;
        }
        try {
            return ImageIO.read(location);                           // Read the picture
        } catch (IOException e) {                                    // File exists but could not be read
            System.out.println("Warning: could not read " + fileName + ": " + e.getMessage());
            return null;
        }
    }

    // Starts the game loop (called from Main after the window is visible)
    public void start() {
        gameLoop.start();
    }

    // ===================== LEVEL SET-UP =====================

    // Builds a fresh level: closed chests, players on their starts, full lives
    private void loadLevel() {
        level = Levels.create(levelIndex);             // Read the text map again (all chests closed)
        level.buildStaticLayer(background, pixelScale); // Background + walls, as sharp as the screen allows
        Point start1 = level.getStart(1);              // Where '1' is on the map
        Point start2 = level.getStart(2);              // Where '2' is on the map
        player1 = new Player("P1", Player.COLOR_1,                    // Light blue player
                KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_UP, KeyEvent.VK_DOWN, // ← → ↑ ↓
                start1.x, start1.y);
        player2 = new Player("P2", Player.COLOR_2,                    // Orange player
                KeyEvent.VK_A, KeyEvent.VK_D, KeyEvent.VK_W, KeyEvent.VK_S,         // A D W S
                start2.x, start2.y);
        lives = MAX_LIVES;                             // 3 shared lives
        questionScreen = null;                         // No open question
        message = null;                                // No message
        levelStartTime = System.currentTimeMillis();   // The tip box is shown from now on
    }

    // Starts the given level (PLAY / ENTER = level 1, keys 1-9 on the menu, ENTER after a finished level)
    private void startGame(int index) {
        levelIndex = index;                            // Which level
        loadLevel();                                   // Fresh level
        state = State.PLAYING;                         // Switch to the game screen
        playButtonHovered = false;                     // The button is not visible any more
        setCursor(Cursor.getDefaultCursor());          // Normal mouse cursor
        requestFocusInWindow();                        // Make sure the keyboard goes to the game
    }

    // ===================== GAME LOOP =====================

    // One step of the game; what happens depends on the current screen
    private void update() {
        animationFrame++;                              // Next animation frame
        if (input.wasJustPressed(KeyEvent.VK_F11)) {   // F11 = switch between full screen and a window
            input.endFrame();
            Main.toggleFullScreen();
            return;
        }
        if (input.wasJustPressed(KeyEvent.VK_ESCAPE)) { // ESC = back to the menu (on the menu: quit the game)
            if (state == State.MENU) {
                System.exit(0);
            }
            goToMenu();
            input.endFrame();
            return;
        }
        switch (state) {
            case MENU:                                 // Main menu: ENTER = level 1, keys 1-9 = choose a level
                if (input.wasJustPressed(KeyEvent.VK_ENTER)) {
                    startGame(0);
                }
                for (int i = 0; i < Levels.COUNT; i++) {
                    if (input.wasJustPressed(KeyEvent.VK_1 + i)) { // VK_1, VK_2, ... VK_9 follow each other
                        startGame(i);
                    }
                }
                break;
            case PLAYING:                              // Normal play
                if (input.wasJustPressed(KeyEvent.VK_R)) { // R = restart this level (if you got stuck)
                    loadLevel();
                    showMessage("Level restarted.");
                    break;
                }
                updatePlaying();
                break;
            case QUESTION:                             // A question is open: the game is paused
                updateQuestion();
                break;
            case EXITING:                              // Players walk into their doors
                updateExit();
                break;
            case LEVEL_COMPLETE:                       // Level finished: ENTER = next level (or menu after the last one)
                if (input.wasJustPressed(KeyEvent.VK_ENTER)) {
                    if (levelIndex < Levels.COUNT - 1) {
                        startGame(levelIndex + 1);     // Next level
                    } else {
                        state = State.MENU;            // All levels done
                    }
                }
                break;
        }
        input.endFrame();                              // "Just pressed" keys only last one frame
    }

    // Leaves the level and shows the main menu
    private void goToMenu() {
        state = State.MENU;
        questionScreen = null;                         // Close an open question
        message = null;
    }

    // Normal play: move the players, update the mechanisms, then check pools, actions and the doors
    private void updatePlaying() {
        player1.update(input, level, player2);         // Move player 1 (walls, gates, rocks, seesaws)
        player2.update(input, level, player1);         // Move player 2
        Lever pushedLever = level.updateMechanisms(player1, player2); // Levers, plates, gates
        if (pushedLever != null) {                     // Someone pushed a lever in this frame
            String gateName = Level.mechanismColorName(pushedLever.getLetter()); // e.g. "gold"
            showMessage("The " + gateName + " gate " + (pushedLever.isOn() ? "opens!" : "closes."));
        }
        level.updateDoors(false);                      // Door panels slide up once all keys are collected

        checkPool(player1);                            // Did someone fall into poison?
        checkPool(player2);
        if (state != State.PLAYING) {                  // The level may have restarted (no lives left)
            return;
        }

        tryAction(player1);                            // Did someone press the action key next to a chest?
        if (state == State.PLAYING) {                  // (only one question at a time)
            tryAction(player2);
        }
        if (state == State.PLAYING) {
            checkDoors();                              // Are the players at their doors?
        }
    }

    // Poison: the player goes back to the start and the team loses a life
    private void checkPool(Player player) {
        if (level.touchesPool(player.getBounds())) {
            player.respawn();
            loseLife(playerTitle(player) + " fell into the poison!");
        }
    }

    // Action key next to a closed chest -> question screen
    private void tryAction(Player player) {
        if (!input.wasJustPressed(player.getActionKey())) {          // Action key not pressed this frame
            return;
        }
        for (Chest chest : level.getChests()) {                       // Look for a closed chest next to the player
            if (!chest.isOpen() && chest.isPlayerNear(player.getBounds())) {
                questionScreen = new QuestionScreen(questionBank.next(), player, chest); // New question
                state = State.QUESTION;                               // Pause the game and show it
                return;
            }
        }
    }

    // Question screen: only the player who opened the chest can choose and answer
    private void updateQuestion() {
        Player player = questionScreen.getPlayer();                   // Who is answering
        if (!questionScreen.isAnswered()) {                           // Still choosing
            if (input.wasJustPressed(player.getJumpKey())) {          // ↑ / W
                questionScreen.moveUp();
            }
            if (input.wasJustPressed(player.getActionKey())) {        // ↓ / S
                questionScreen.moveDown();
            }
            if (input.wasJustPressed(player.getRightKey())) {         // → / D : answer
                if (questionScreen.answer()) {                        // Correct?
                    questionScreen.getChest().open();                 // Chest opens = +1 key
                } else {
                    lives--;                                          // Wrong: -1 life
                }
            }
        } else if (input.wasJustPressed(player.getRightKey())) {      // After answering: → / D continues
            closeQuestion();
        }
    }

    // Closes the question screen and shows what happened
    private void closeQuestion() {
        boolean wasCorrect = questionScreen.isCorrect();
        questionScreen = null;
        state = State.PLAYING;                                        // Back to the game
        if (lives <= 0) {                                             // No lives left after a wrong answer
            restartLevel();
        } else if (wasCorrect && level.isDoorOpen()) {                // That was the last key
            showMessage("All keys collected! The doors are open - go to your own door!");
        } else if (wasCorrect) {                                      // A key, but more are needed
            showMessage("You got a key! (" + level.getKeyCount() + " / " + level.getChestCount() + ")");
        } else {                                                      // Wrong answer, lives left
            showMessage("Wrong answer: -1 life. You can try the chest again.");
        }
    }

    // The team loses one life; with no lives left the level starts again
    private void loseLife(String reason) {
        lives--;
        if (lives <= 0) {
            restartLevel();
        } else {
            showMessage(reason + " -1 life");
        }
    }

    // Out of lives: the whole level starts again (closed chests, 3 lives)
    private void restartLevel() {
        loadLevel();
        state = State.PLAYING;
        showMessage("Out of lives! The level starts again.");
    }

    // Doors: locked until all keys are collected; the level is complete when
    // player 1 stands in the BLUE door and player 2 stands in the ORANGE door
    private void checkDoors() {
        Rectangle door1 = level.getDoor(1);                           // Blue door
        Rectangle door2 = level.getDoor(2);                           // Orange door
        boolean p1Home = door1.intersects(player1.getBounds());       // Player 1 in his own door
        boolean p2Home = door2.intersects(player2.getBounds());       // Player 2 in his own door
        boolean p1Wrong = door2.intersects(player1.getBounds());      // Player 1 in the orange door
        boolean p2Wrong = door1.intersects(player2.getBounds());      // Player 2 in the blue door

        if (level.isDoorOpen() && p1Home && p2Home) {                 // Doors unlocked and both players home
            if (level.areDoorsFullyOpen()) {                          // Wait until the panels are completely up
                state = State.EXITING;                                // Start the "walk into the door" animation
                exitPause = 0;
            }
            return;
        }
        if (!p1Home && !p2Home && !p1Wrong && !p2Wrong) {             // Nobody at a door
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastDoorMessageTime < MESSAGE_TIME_MS) {            // Do not repeat the message every frame
            return;
        }
        lastDoorMessageTime = now;
        if (p1Wrong) {
            showMessage("Player 1, your door is the BLUE one!");
        } else if (p2Wrong) {
            showMessage("Player 2, your door is the ORANGE one!");
        } else if (!level.isDoorOpen()) {                             // Still locked
            int missing = level.getChestCount() - level.getKeyCount();
            showMessage("The doors are locked! " + missing + " more key" + (missing == 1 ? "" : "s") + " needed.");
        } else {                                                      // Open, but one player is missing
            showMessage("Both players must stand in their own doors!");
        }
    }

    // End-of-level animation: players walk into the darkness and fade away, then the doors close
    private void updateExit() {
        player1.enterDoor(level.getDoor(1));                          // Player 1 into the blue door
        player2.enterDoor(level.getDoor(2));                          // Player 2 into the orange door
        if (player1.hasDisappeared() && player2.hasDisappeared()) {   // Both gone?
            level.updateDoors(true);                                  // Door panels slide down behind them
            if (level.areDoorsFullyClosed()) {                        // Doors shut
                exitPause++;
                if (exitPause > 30) {                                 // Wait half a second
                    state = State.LEVEL_COMPLETE;                     // Then show "Level complete"
                }
            }
        }
    }

    // Shows a short message at the top of the screen
    private void showMessage(String text) {
        message = text;
        messageTime = System.currentTimeMillis();
    }

    // "Player 1" or "Player 2"
    private static String playerTitle(Player player) {
        return player.getName().equals("P1") ? "Player 1" : "Player 2";
    }

    // ===================== DRAWING =====================

    // Swing calls this whenever the panel needs to be drawn
    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);                // Clear the panel (black: these become the bars around the game)
        Graphics2D g = (Graphics2D) graphics.create(); // Make a copy of the drawing object we can change
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);           // Smooth shapes
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); // Smooth text
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR); // Smooth picture scaling
        updateScale(g);                                // How big the game is drawn in this window
        g.translate(offsetX, offsetY);                 // Go to the top-left corner of the game area
        g.scale(scale, scale);                         // From now on everything is drawn in game units (960 x 576)
        g.clipRect(0, 0, GAME_WIDTH, GAME_HEIGHT);     // Never draw into the black bars
        int width = GAME_WIDTH;                        // 960
        int height = GAME_HEIGHT;                      // 576

        if (state == State.MENU) {                     // Menu screen
            drawMenu(g);
        } else {                                       // Game screen (also behind the question / level complete box)
            boolean playersInsideDoors = state == State.EXITING || state == State.LEVEL_COMPLETE;
            level.draw(g, animationFrame);             // Background, walls, pools, gates, plates, levers, chests, dark doorways
            if (levelIndex == 0) {
                drawTutorial(g);                       // Level 1 teaches the controls on the wall
            }
            if (!playersInsideDoors) {
                level.drawDoorFronts(g);               // Normally the doors are BEHIND the players
            }
            if (state == State.PLAYING) {
                drawActionHints(g);                    // "↓ OPEN" / "S OPEN" above chests
            }
            player1.draw(g);
            player2.draw(g);
            if (playersInsideDoors) {
                level.drawDoorFronts(g);               // Players walk INTO the doors: frame and panel are drawn over them
            }
            drawStatus(g);                             // Level, lives and keys
            if (state == State.PLAYING) {
                drawTip(g);                            // Tip of the level (first seconds only)
                drawMessage(g);                        // Short message, if any
            } else if (state == State.QUESTION) {
                questionScreen.draw(g, width, height); // Question box
            } else if (state == State.LEVEL_COMPLETE) {
                drawLevelComplete(g, width, height);   // "Level complete" box
            }
        }
        g.dispose();                                   // Free the copy of the drawing object
    }

    // The game is always 960 x 576 game units. Here we find how much it must be stretched to fill the
    // window (or the whole screen) without changing its shape. What is left over becomes black bars.
    private void updateScale(Graphics2D g) {
        if (getWidth() <= 0 || getHeight() <= 0) {
            return;                                    // Not on the screen yet
        }
        scale = Math.min(getWidth() / (double) GAME_WIDTH, getHeight() / (double) GAME_HEIGHT);
        offsetX = (int) Math.round((getWidth() - GAME_WIDTH * scale) / 2);   // Bars left and right
        offsetY = (int) Math.round((getHeight() - GAME_HEIGHT * scale) / 2); // Bars at the top and bottom
        double newPixelScale = scale * g.getTransform().getScaleX();         // Windows display scaling (e.g. 150 %) counts too
        if (Math.abs(newPixelScale - pixelScale) > 0.01) {                   // The size changed:
            pixelScale = newPixelScale;
            level.buildStaticLayer(background, pixelScale);                  // redraw the walls sharp in the new size
            menuPictureScaled = null;                                        // and the menu picture (made again when needed)
        }
    }

    // Turns a mouse position in the window into game units (so the PLAY button works at any size)
    private Point toGame(Point windowPoint) {
        return new Point((int) Math.floor((windowPoint.x - offsetX) / scale), (int) Math.floor((windowPoint.y - offsetY) / scale));
    }

    // Hints above closed chests that a player stands next to: "↓ OPEN" (P1) / "S OPEN" (P2)
    private void drawActionHints(Graphics2D g) {
        for (Chest chest : level.getChests()) {
            if (!chest.isOpen()) {                     // Open chests need no hint
                drawHints(g, chest.getBounds(), "OPEN", chest.isPlayerNear(player1.getBounds()),
                        chest.isPlayerNear(player2.getBounds()));
            }
        }
    }

    // Draws one small hint box per player that is near the object
    private void drawHints(Graphics2D g, Rectangle object, String word, boolean p1Near, boolean p2Near) {
        g.setFont(new Font("SansSerif", Font.BOLD, 13));
        int hintY = object.y + object.height - 70;     // First hint above the object (above the player's label)
        for (Player player : new Player[]{player1, player2}) {
            boolean near = (player == player1) ? p1Near : p2Near;
            if (near) {
                String text = InputHandler.keyName(player.getActionKey()) + " " + word; // e.g. "↓ OPEN"
                int textWidth = g.getFontMetrics().stringWidth(text);
                int boxX = object.x + object.width / 2 - (textWidth + 16) / 2;
                g.setColor(new Color(0, 0, 0, 170));                // Dark box
                g.fillRoundRect(boxX, hintY, textWidth + 16, 20, 8, 8);
                g.setColor(player.getColor());                      // Border and text in the player's colour
                g.drawRoundRect(boxX, hintY, textWidth + 16, 20, 8, 8);
                g.drawString(text, boxX + 8, hintY + 15);
                hintY -= 24;                                        // Second hint (other player) goes higher
            }
        }
    }

    // Level number, lives (hearts) and keys in a small box on the top wall
    private void drawStatus(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 170));           // Dark box
        g.fillRoundRect(8, 3, 472, 26, 10, 10);
        g.setFont(new Font("SansSerif", Font.BOLD, 14));
        g.setColor(new Color(255, 215, 100));          // Gold
        g.drawString("Level " + (levelIndex + 1) + " / " + Levels.COUNT, 18, 21);
        g.setColor(Color.WHITE);
        g.drawString("Lives", 118, 21);
        for (int i = 0; i < MAX_LIVES; i++) {          // 3 hearts: red = left, grey = lost
            drawHeart(g, 162 + i * 22, 8, i < lives);
        }
        drawKeyIcon(g, 240, 16);                       // Key symbol
        g.setColor(Color.WHITE);
        g.drawString(level.getKeyCount() + " / " + level.getChestCount(), 274, 21); // e.g. "1 / 2"
        g.setColor(new Color(170, 165, 150));
        g.drawString("R: restart   ESC: menu", 312, 21);
    }

    // Is the tip box still on the screen?
    private boolean tipVisible() {
        return System.currentTimeMillis() - levelStartTime < TIP_TIME_MS;
    }

    // At the start of a level: the level name and a tip about what is new in this level
    private void drawTip(Graphics2D g) {
        if (!tipVisible()) {
            return;
        }
        int boxWidth = 760;
        int boxX = GAME_WIDTH / 2 - boxWidth / 2;
        g.setFont(new Font("SansSerif", Font.PLAIN, 15));
        List<String> lines = wrap(Levels.tip(levelIndex), g.getFontMetrics(), boxWidth - 40); // Tip on 1-2 lines
        int boxHeight = 44 + lines.size() * 20;
        g.setColor(new Color(0, 0, 0, 200));           // Dark box
        g.fillRoundRect(boxX, 40, boxWidth, boxHeight, 16, 16);
        g.setColor(new Color(200, 165, 90));           // Gold-brown border
        g.drawRoundRect(boxX, 40, boxWidth, boxHeight, 16, 16);
        g.setFont(new Font("SansSerif", Font.BOLD, 18));
        g.setColor(new Color(255, 215, 100));
        drawCentered(g, level.getName(), 64);          // e.g. "Level 3 - Rocks"
        g.setFont(new Font("SansSerif", Font.PLAIN, 15));
        g.setColor(Color.WHITE);
        int y = 86;
        for (String line : lines) {
            drawCentered(g, line, y);
            y += 20;
        }
    }

    // Splits a long text into lines that fit into maxWidth pixels
    private static List<String> wrap(String text, FontMetrics metrics, int maxWidth) {
        List<String> lines = new ArrayList<>();
        String line = "";
        for (String word : text.split(" ")) {
            String tryLine = line.isEmpty() ? word : line + " " + word;
            if (metrics.stringWidth(tryLine) > maxWidth && !line.isEmpty()) {
                lines.add(line);                           // Too long: start a new line
                line = word;
            } else {
                line = tryLine;
            }
        }
        if (!line.isEmpty()) {
            lines.add(line);
        }
        return lines;
    }

    // A simple heart: two circles and a triangle
    private void drawHeart(Graphics2D g, int x, int y, boolean full) {
        g.setColor(full ? new Color(230, 50, 60) : new Color(90, 90, 100));
        g.fillOval(x, y, 9, 9);
        g.fillOval(x + 7, y, 9, 9);
        g.fillPolygon(new int[]{x + 1, x + 15, x + 8}, new int[]{y + 6, y + 6, y + 15}, 3);
    }

    // A simple key: ring + shaft + two teeth
    private void drawKeyIcon(Graphics2D g, int x, int y) {
        g.setColor(new Color(245, 205, 60));
        g.setStroke(new BasicStroke(3));
        g.drawOval(x, y - 5, 10, 10);
        g.drawLine(x + 10, y, x + 24, y);
        g.drawLine(x + 19, y, x + 19, y + 5);
        g.drawLine(x + 24, y, x + 24, y + 5);
        g.setStroke(new BasicStroke(1));
    }

    // The current message (if it is not too old), in a dark box under the top wall
    private void drawMessage(Graphics2D g) {
        if (message == null || System.currentTimeMillis() - messageTime > MESSAGE_TIME_MS) {
            return;
        }
        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        int textWidth = g.getFontMetrics().stringWidth(message);
        int boxX = GAME_WIDTH / 2 - (textWidth + 40) / 2;
        int boxY = tipVisible() ? 140 : 40;            // Under the tip box while the tip is shown
        g.setColor(new Color(0, 0, 0, 185));
        g.fillRoundRect(boxX, boxY, textWidth + 40, 34, 14, 14);
        g.setColor(Color.WHITE);
        drawCentered(g, message, boxY + 23);
    }

    // "Level complete" box (after the last level: "all levels complete")
    private void drawLevelComplete(Graphics2D g, int width, int height) {
        g.setColor(new Color(0, 0, 0, 160));           // Darken the game
        g.fillRect(0, 0, width, height);
        g.setColor(new Color(250, 246, 236));          // Light box
        g.fillRoundRect(230, 190, 500, 190, 24, 24);
        g.setColor(new Color(150, 105, 50));
        g.setStroke(new BasicStroke(4));
        g.drawRoundRect(230, 190, 500, 190, 24, 24);
        g.setStroke(new BasicStroke(1));
        boolean lastLevel = levelIndex == Levels.COUNT - 1;
        g.setFont(new Font("SansSerif", Font.BOLD, 30));
        g.setColor(new Color(30, 140, 50));
        drawCentered(g, lastLevel ? "ALL LEVELS COMPLETE!" : "LEVEL " + (levelIndex + 1) + " COMPLETE!", 250);
        g.setFont(new Font("SansSerif", Font.PLAIN, 17));
        g.setColor(new Color(30, 30, 40));
        drawCentered(g, lastLevel ? "You finished all " + Levels.COUNT + " levels. Well done!"
                                  : "Both players reached their own doors. Well done!", 292);
        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        g.setColor(new Color(200, 110, 0));
        drawCentered(g, lastLevel ? "Press ENTER to return to the menu" : "Press ENTER for the next level", 345);
    }

    // ===================== MAIN MENU =====================

    // Draws the main menu: the menu picture, small rising lights, the title and the PLAY button
    private void drawMenu(Graphics2D g) {
        if (menuPicture != null) {                     // The menu picture (made once in the size it is shown)
            if (menuPictureScaled == null) {
                menuPictureScaled = scaledCopy(menuPicture, pixelScale);
            }
            g.drawImage(menuPictureScaled, 0, 0, GAME_WIDTH, GAME_HEIGHT, null);
        } else if (background != null) {              // No menu picture: use the level background, darker
            g.drawImage(background, 0, 0, GAME_WIDTH, GAME_HEIGHT, null);
            g.setColor(new Color(0, 0, 0, 150));
            g.fillRect(0, 0, GAME_WIDTH, GAME_HEIGHT);
        }
        drawMenuLights(g);                             // Golden lights rising from the chest in the picture

        drawTitle(g, "KNOWLEDGE CHESTS", 98);          // Big golden title
        g.setFont(new Font("Serif", Font.ITALIC, 19)); // Subtitle
        g.setColor(new Color(0, 0, 0, 170));
        drawCentered(g, "A two-player educational game about religious knowledge", 128);
        g.setColor(new Color(236, 222, 190));
        drawCentered(g, "A two-player educational game about religious knowledge", 127);

        // ---- PLAY button ----
        Color top = playButtonHovered ? new Color(46, 140, 110) : new Color(24, 96, 78);      // Lighter when the mouse is over it
        Color bottom = playButtonHovered ? new Color(20, 90, 70) : new Color(10, 52, 44);
        g.setPaint(new GradientPaint(0, playButton.y, top, 0, playButton.y + playButton.height, bottom));
        g.fillRoundRect(playButton.x, playButton.y, playButton.width, playButton.height, 16, 16);
        g.setColor(new Color(222, 178, 96));           // Gold border
        g.setStroke(new BasicStroke(2.5f));
        g.drawRoundRect(playButton.x, playButton.y, playButton.width, playButton.height, 16, 16);
        g.setStroke(new BasicStroke(1));
        int middleY = playButton.y + playButton.height / 2;
        g.fill(star8(playButton.x + 28, middleY, 7));                   // Small stars left and right of the text
        g.fill(star8(playButton.x + playButton.width - 28, middleY, 7));
        g.setFont(new Font("Serif", Font.BOLD, 28));
        g.setColor(new Color(255, 240, 205));
        drawCentered(g, "PLAY", playButton.y + 34);

        g.setFont(new Font("SansSerif", Font.PLAIN, 14)); // Small hints under the button
        g.setColor(new Color(205, 195, 172));
        drawCentered(g, "Click PLAY or press ENTER   ·   Keys 1-9: choose a level", playButton.y + playButton.height + 26);
        g.setColor(new Color(160, 152, 136));
        drawCentered(g, "F11: full screen / window   ·   ESC: quit", playButton.y + playButton.height + 46);
    }

    // The title: golden letters with a soft glow and a dark shadow
    private void drawTitle(Graphics2D g, String text, int baseline) {
        Font font = new Font("Serif", Font.BOLD, 62).deriveFont(Map.of(TextAttribute.TRACKING, 0.06)); // A little space between letters
        TextLayout layout = new TextLayout(text, font, g.getFontRenderContext());
        double x = GAME_WIDTH / 2.0 - layout.getAdvance() / 2;          // Centred
        Shape letters = layout.getOutline(AffineTransform.getTranslateInstance(x, baseline)); // The letters as one shape
        g.setColor(new Color(255, 190, 90, 38));       // Glow: a thick, very transparent line around the letters
        g.setStroke(new BasicStroke(12, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(letters);
        g.setColor(new Color(0, 0, 0, 190));           // Shadow
        g.fill(AffineTransform.getTranslateInstance(3, 4).createTransformedShape(letters));
        g.setPaint(new GradientPaint(0, baseline - 46, new Color(255, 246, 205), 0, baseline, new Color(212, 146, 48))); // Gold
        g.fill(letters);
        g.setColor(new Color(92, 56, 16));             // Thin dark edge
        g.setStroke(new BasicStroke(1.4f));
        g.draw(letters);
        g.setStroke(new BasicStroke(1));
    }

    // Small golden lights that slowly rise from the chest in the menu picture and fade away
    private void drawMenuLights(Graphics2D g) {
        for (int i = 0; i < 28; i++) {
            double speed = 0.35 + (i % 5) * 0.09;                          // Every light has its own speed...
            double life = ((animationFrame * speed + i * 41) % 240) / 240.0; // ...and its own moment (0 = start, 1 = gone)
            double side = ((i * 37) % 21 - 10) / 10.0;                     // -1 = goes left ... 1 = goes right
            double x = 480 + side * life * 130 + Math.sin(animationFrame * 0.03 + i) * 5;
            double y = 392 - life * 240;
            double fade = Math.min(1, life * 8) * (1 - life);              // Appears quickly, fades out slowly
            double size = 1.2 + (i % 3) * 0.7;
            g.setColor(new Color(255, 200, 110, (int) (60 * fade)));        // Soft halo
            g.fill(new Ellipse2D.Double(x - size * 3, y - size * 3, size * 6, size * 6));
            g.setColor(new Color(255, 236, 170, (int) (230 * fade)));       // Bright centre
            g.fill(new Ellipse2D.Double(x - size, y - size, size * 2, size * 2));
        }
    }

    // An eight-pointed star (two squares on top of each other), a common shape in Islamic art
    private static Shape star8(double centerX, double centerY, double radius) {
        Path2D star = new Path2D.Double();
        for (int i = 0; i < 16; i++) {                 // 16 corners: 8 outer points and 8 inner corners
            double r = (i % 2 == 0) ? radius : radius * 0.765;
            double angle = Math.PI / 8 + i * Math.PI / 8;
            double px = centerX + r * Math.cos(angle);
            double py = centerY + r * Math.sin(angle);
            if (i == 0) {
                star.moveTo(px, py);
            } else {
                star.lineTo(px, py);
            }
        }
        star.closePath();
        return star;
    }

    // Makes a copy of a picture in the size it will be shown on the screen (smooth and fast to draw)
    private static BufferedImage scaledCopy(BufferedImage picture, double pixelsPerUnit) {
        int width = Math.max(1, (int) Math.ceil(GAME_WIDTH * pixelsPerUnit));
        int height = Math.max(1, (int) Math.ceil(GAME_HEIGHT * pixelsPerUnit));
        BufferedImage copy = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = copy.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(picture, 0, 0, width, height, null);
        g.dispose();
        return copy;
    }

    // ===================== TUTORIAL (LEVEL 1) =====================

    // Level 1 teaches the game: a board on the wall near the start shows the keys of both players,
    // and a small sign near the doors explains how to finish a level.
    private void drawTutorial(Graphics2D g) {
        int x = 36, y = 146, w = 600, h = 248;        // The board (in an empty part of the level)
        drawBoard(g, x, y, w, h);
        g.setFont(new Font("SansSerif", Font.BOLD, 18));
        g.setColor(new Color(255, 215, 100));
        drawCenteredAt(g, "HOW TO PLAY", x + w / 2, y + 28);
        g.fill(star8(x + w / 2 - 82, y + 22, 6));      // Small stars beside the heading
        g.fill(star8(x + w / 2 + 82, y + 22, 6));
        drawPlayerControls(g, x + 165, y + 34, "PLAYER 1", Player.COLOR_1, "←", "→", "↑", "↓"); // Left column
        drawPlayerControls(g, x + 445, y + 34, "PLAYER 2", Player.COLOR_2, "A", "D", "W", "S"); // Right column
        g.setFont(new Font("SansSerif", Font.PLAIN, 14));
        g.setColor(new Color(220, 212, 192));
        drawCenteredAt(g, "Questions: choose with ↑ ↓ (W S), answer with → (D)", x + w / 2, y + h - 34);
        drawCenteredAt(g, "A wrong answer costs one of your 3 shared lives.", x + w / 2, y + h - 14);

        int sx = 700, sy = 398, sw = 216, sh = 52;    // Small sign above the doors
        drawBoard(g, sx, sy, sw, sh);
        g.setFont(new Font("SansSerif", Font.PLAIN, 13));
        g.setColor(new Color(235, 228, 210));
        drawCenteredAt(g, "All keys open the doors.", sx + sw / 2, sy + 21);
        drawCenteredAt(g, "Go into YOUR OWN door!", sx + sw / 2, sy + 39);
    }

    // A dark, see-through board with a golden frame (looks like a sign on the wall)
    private void drawBoard(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(new Color(12, 9, 6, 175));
        g.fillRoundRect(x, y, w, h, 14, 14);
        g.setColor(new Color(200, 160, 88));
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(x, y, w, h, 14, 14);
        g.setColor(new Color(200, 160, 88, 90));
        g.setStroke(new BasicStroke(1));
        g.drawRoundRect(x + 5, y + 5, w - 10, h - 10, 10, 10);
    }

    // Draws one player's controls: a coloured title, then walk / jump / open chest
    private void drawPlayerControls(Graphics2D g, int centerX, int topY, String title, Color color,
                                    String leftKey, String rightKey, String jumpKey, String actionKey) {
        g.setFont(new Font("SansSerif", Font.BOLD, 17));
        g.setColor(color);
        int titleWidth = g.getFontMetrics().stringWidth(title);
        g.drawString(title, centerX - titleWidth / 2, topY + 18); // "PLAYER 1" / "PLAYER 2", centred

        int left = centerX - 85;                       // Left edge of this column's keys
        drawKey(g, left, topY + 30, leftKey);          // [←] or [A]
        drawKey(g, left + 42, topY + 30, rightKey);    // [→] or [D]
        drawLabel(g, "Walk", left + 98, topY + 53);

        drawKey(g, left + 21, topY + 74, jumpKey);     // [↑] or [W]
        drawLabel(g, "Jump", left + 98, topY + 97);

        drawKey(g, left + 21, topY + 118, actionKey);  // [↓] or [S]
        drawLabel(g, "Open chest", left + 98, topY + 141);
    }

    // Draws a small keyboard key with a letter or arrow on it
    private void drawKey(Graphics2D g, int x, int y, String text) {
        g.setColor(new Color(120, 115, 105));          // Darker bottom = 3D effect
        g.fillRoundRect(x, y + 3, 36, 34, 8, 8);
        g.setColor(new Color(238, 232, 220));          // Light key top
        g.fillRoundRect(x, y, 36, 34, 8, 8);
        g.setFont(new Font("SansSerif", Font.BOLD, 17));
        g.setColor(new Color(40, 40, 45));
        int textWidth = g.getFontMetrics().stringWidth(text);
        g.drawString(text, x + 18 - textWidth / 2, y + 23); // Text in the middle of the key
    }

    // Draws a light label such as "Walk"
    private void drawLabel(Graphics2D g, String text, int x, int y) {
        g.setFont(new Font("SansSerif", Font.PLAIN, 17));
        g.setColor(new Color(235, 230, 215));
        g.drawString(text, x, y);
    }

    // Writes text centred around the given x
    private void drawCenteredAt(Graphics2D g, String text, int centerX, int y) {
        int textWidth = g.getFontMetrics().stringWidth(text);
        g.drawString(text, centerX - textWidth / 2, y);
    }

    // Writes text in the horizontal middle of the game area
    private void drawCentered(Graphics2D g, String text, int y) {
        int textWidth = g.getFontMetrics().stringWidth(text);
        g.drawString(text, GAME_WIDTH / 2 - textWidth / 2, y);
    }
}
