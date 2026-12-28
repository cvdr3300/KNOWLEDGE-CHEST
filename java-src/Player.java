import java.awt.AlphaComposite; // Transparency (fading into the door)
import java.awt.BasicStroke;  // Line thickness
import java.awt.Composite;    // Saves/restores the drawing transparency
import java.awt.Color;        // Colours
import java.awt.Font;         // Font for the "P1"/"P2" label
import java.awt.Graphics2D;   // Drawing
import java.awt.Rectangle;    // Hitbox

/**
 * A stick-figure character controlled by one player.
 *
 * Week 2: walking, jumping and gravity physics.
 * Week 3: collision with the walls, floors and ceilings of the tile map
 *         (this replaces the temporary flat ground and screen edges of week 2).
 * Week 4: every player also has an ACTION key (open a chest / move down in the question list).
 *         Player 1: ← → walk, ↑ jump, ↓ action      Player 2: A D walk, W jump, S action
 *         At the end of a level the player walks into the dark doorway and fades away.
 * New:    the player PUSHES rocks by walking into them, can STAND on rocks,
 *         and can walk on a SEESAW (the plank can be tilted, so its height changes with x).
 *
 * Every frame (about 60 times per second):
 *   1. read the keys and set the horizontal speed
 *   2. if the jump key is pressed and we are on the ground, give an upward speed
 *   3. move horizontally, then push the player out of any wall it walked into
 *   4. apply gravity, move vertically, then push the player out of any floor/ceiling it hit
 *
 * Why move X and Y separately? If we moved both at once and hit the corner of a tile,
 * we could not tell whether we hit a wall (stop sideways) or a floor (stop falling).
 */
public class Player {

    // ---- Colours of the two players (also used for their doors) ----
    public static final Color COLOR_1 = new Color(100, 175, 255);  // Player 1: light blue
    public static final Color COLOR_2 = new Color(255, 125, 75);   // Player 2: orange

    // ---- Size of the character's hitbox (pixels) ----
    public static final int WIDTH = 20;               // Hitbox width
    public static final int HEIGHT = 30;              // Hitbox height

    // ---- Physics constants (all values are "per frame") ----
    private static final double WALK_SPEED = 3.5;     // Pixels moved per frame while walking
    private static final double GRAVITY = 0.5;        // Added to the vertical speed every frame
    private static final double JUMP_SPEED = -11;     // Vertical speed at the start of a jump (negative = up)
    private static final double MAX_FALL_SPEED = 12;  // The character never falls faster than this
    private static final double STEP_UP = 10;         // How high a step the player can walk up (onto a seesaw end)
    // With these numbers the character can jump about 3 tiles (≈ 110 pixels) high.

    // ---- Who this player is ----
    private final String name;          // "P1" or "P2", drawn above the head
    private final Color color;          // Colour of the stick figure
    private final int leftKey;          // Key code for walking left
    private final int rightKey;         // Key code for walking right
    private final int jumpKey;          // Key code for jumping
    private final int actionKey;        // Key code for opening a chest (week 4)
    private final double startX;        // Where the player starts (and returns to after a pool)
    private final double startY;

    // ---- Current state ----
    private double x, y;                // Top-left corner of the hitbox
    private double velocityX;           // Horizontal speed (pixels per frame, positive = right)
    private double velocityY;           // Vertical speed (pixels per frame, positive = down)
    private boolean onGround;           // True while standing on a floor
    private boolean facingRight = true; // Which way the character is looking
    private int walkFrame;              // Counter used to swing the legs while walking
    private float alpha = 1f;           // 1 = fully visible ... 0 = disappeared (used when entering the door)
    private Seesaw standingOn;          // The seesaw the player is standing on (or null)

    // Constructor: creates a player with a name, colour, control keys and start position
    public Player(String name, Color color, int leftKey, int rightKey, int jumpKey, int actionKey,
                  double startX, double startY) {
        this.name = name;               // Save the name
        this.color = color;             // Save the colour
        this.leftKey = leftKey;         // Save the "left" key
        this.rightKey = rightKey;       // Save the "right" key
        this.jumpKey = jumpKey;         // Save the "jump" key
        this.actionKey = actionKey;     // Save the "action" key
        this.startX = startX;           // Remember the start position
        this.startY = startY;
        respawn();                      // Put the player on the start position
    }

    // Puts the player back on its start position (used at the beginning and after touching a pool)
    public void respawn() {
        x = startX;                     // Back to the start (x)
        y = startY;                     // Back to the start (y)
        velocityX = 0;                  // Not moving
        velocityY = 0;
        onGround = false;               // Will land on the floor in the next frame
        alpha = 1f;                     // Fully visible again
        standingOn = null;              // Not on a seesaw
    }

    // One step of the "walk into the door" animation (Fireboy & Watergirl style):
    // the player walks to the middle of the doorway and slowly fades into the darkness
    public void enterDoor(Rectangle door) {
        velocityX = 0;                                         // Keys do nothing now
        double targetX = door.x + door.width / 2.0 - WIDTH / 2.0; // Middle of the doorway
        double distance = targetX - x;
        if (Math.abs(distance) > 1) {                          // Not in the middle yet
            x += Math.signum(distance) * 1.5;                  // take a small step towards it
            facingRight = distance > 0;
            walkFrame++;                                       // and move the legs
        } else {
            x = targetX;                                       // In the middle: stand still
            walkFrame = 0;
        }
        alpha = Math.max(0f, alpha - 0.025f);                  // Fade out (about 40 frames)
    }

    // Has the player completely disappeared into the door?
    public boolean hasDisappeared() {
        return alpha <= 0f;
    }

    // Called once per frame by the game loop.
    // "other" is the other player: rocks can not be pushed into him.
    public void update(InputHandler input, Level level, Player other) {
        boolean left = input.isPressed(leftKey);    // Is this player's "left" key held down?
        boolean right = input.isPressed(rightKey);  // Is this player's "right" key held down?
        boolean jump = input.isPressed(jumpKey);    // Is this player's "jump" key held down?

        // 1) Walking
        velocityX = 0;                              // Stand still unless a key says otherwise
        if (left && !right) {                       // Only "left" is pressed
            velocityX = -WALK_SPEED;                // move left
            facingRight = false;                    // and look left
        }
        if (right && !left) {                       // Only "right" is pressed
            velocityX = WALK_SPEED;                 // move right
            facingRight = true;                     // and look right
        }

        // 2) Jumping (only possible while standing on something)
        if (jump && onGround) {
            velocityY = JUMP_SPEED;                 // Launch upwards
            onGround = false;                       // We are in the air now
        }

        // 3) + 4) Move and collide with the map
        moveHorizontally(level, other);
        moveVertically(level);

        // 5) Walking animation
        if (onGround && velocityX != 0) {           // Walking on the ground
            walkFrame++;                            // move the legs
        } else if (onGround) {                      // Standing still
            walkFrame = 0;                          // legs straight
        }
    }

    // Moves left/right, stops at walls and pushes rocks
    private void moveHorizontally(Level level, Player other) {
        double oldX = x;                                                    // Where we were before this step
        x += velocityX;                                                     // Move sideways
        int topRow = (int) Math.floor(y / Level.TILE);                      // Tile row of the head
        int bottomRow = (int) Math.floor((y + HEIGHT - 0.01) / Level.TILE); // Tile row of the feet
        if (velocityX > 0) {                                                // Moving right
            int rightCol = (int) Math.floor((x + WIDTH - 0.01) / Level.TILE); // Tile column of the right edge
            for (int row = topRow; row <= bottomRow; row++) {               // Check from head to feet
                if (level.isSolid(rightCol, row)) {                         // A wall on the right?
                    x = rightCol * Level.TILE - WIDTH;                      // Stand right next to it
                    break;
                }
            }
        } else if (velocityX < 0) {                                         // Moving left
            int leftCol = (int) Math.floor(x / Level.TILE);                 // Tile column of the left edge
            for (int row = topRow; row <= bottomRow; row++) {               // Check from head to feet
                if (level.isSolid(leftCol, row)) {                          // A wall on the left?
                    x = (leftCol + 1) * Level.TILE;                         // Stand right next to it
                    break;
                }
            }
        }

        // Rocks: walking into a rock pushes it (the rock moves as far as it can)
        for (Rock rock : level.getRocks()) {
            if (!Rock.overlaps(x, y, WIDTH, HEIGHT, rock.getX(), rock.getY(), Rock.SIZE, Rock.SIZE)) {
                continue;                                                   // Not touching this rock
            }
            if (velocityX > 0) {                                            // Walking right into it
                rock.push(x + WIDTH - rock.getX(), level, other.getBounds()); // Push it right by the overlap
                x = Math.min(x, rock.getX() - WIDTH);                       // Stand right next to it
            } else if (velocityX < 0) {                                     // Walking left into it
                rock.push(-(rock.getX() + Rock.SIZE - x), level, other.getBounds()); // Push it left
                x = Math.max(x, rock.getX() + Rock.SIZE);
            }
        }

        // Seesaws: nobody can walk under the plank (go over it instead)
        for (Seesaw seesaw : level.getSeesaws()) {
            if (seesaw.blocksMove(oldX, x, y, WIDTH, HEIGHT)) {
                x = oldX;                                                   // Stay where we were
            }
        }
    }

    // Applies gravity, moves up/down and stops at floors, ceilings, rocks and seesaws
    private void moveVertically(Level level) {
        Seesaw wasOn = standingOn;                                          // Seesaw of the last frame
        standingOn = null;                                                  // Found again below (or not)
        velocityY += GRAVITY;                                               // Gravity pulls down a bit more every frame
        if (velocityY > MAX_FALL_SPEED) {                                   // Do not fall faster than the limit
            velocityY = MAX_FALL_SPEED;
        }
        y += velocityY;                                                     // Move up or down
        onGround = false;                                                   // In the air until we touch a floor

        int leftCol = (int) Math.floor(x / Level.TILE);                     // Tile column of the left edge
        int rightCol = (int) Math.floor((x + WIDTH - 0.01) / Level.TILE);   // Tile column of the right edge
        if (velocityY > 0) {                                                // Falling
            int bottomRow = (int) Math.floor((y + HEIGHT - 0.01) / Level.TILE); // Tile row of the feet
            for (int col = leftCol; col <= rightCol; col++) {               // Check under both feet
                if (level.isSolid(col, bottomRow)) {                        // A floor under us?
                    y = bottomRow * Level.TILE - HEIGHT;                    // Stand exactly on top of it
                    velocityY = 0;                                          // Stop falling
                    onGround = true;                                        // We are standing
                    break;
                }
            }
        } else if (velocityY < 0) {                                         // Going up
            int topRow = (int) Math.floor(y / Level.TILE);                  // Tile row of the head
            for (int col = leftCol; col <= rightCol; col++) {               // Check above the head
                if (level.isSolid(col, topRow)) {                           // A ceiling above us?
                    y = (topRow + 1) * Level.TILE;                          // Head right under the ceiling
                    velocityY = 0;                                          // Stop going up
                    break;
                }
            }
        }

        // Rocks: stand on top of them, or bump the head on them
        for (Rock rock : level.getRocks()) {
            if (!Rock.overlaps(x, y, WIDTH, HEIGHT, rock.getX(), rock.getY(), Rock.SIZE, Rock.SIZE)) {
                continue;
            }
            if (velocityY >= 0) {                                           // Falling onto the rock
                y = rock.getY() - HEIGHT;                                   // Stand on it
                velocityY = 0;
                onGround = true;
            } else {                                                        // Jumping into it from below
                y = rock.getY() + Rock.SIZE;
                velocityY = 0;
            }
        }

        // Seesaws: the plank can be tilted, so we ask it how high it is under the player's middle
        if (velocityY >= 0) {                                               // Not while jumping up (you can jump through it)
            for (Seesaw seesaw : level.getSeesaws()) {
                double surface = seesaw.surfaceY(getCenterX());            // Height of the plank here (NaN = not above it)
                if (Double.isNaN(surface)) {
                    continue;
                }
                double feet = y + HEIGHT;
                double above = (seesaw == wasOn) ? 12 : 0.5;                // Stay glued while the plank moves down
                if (feet >= surface - above && feet <= surface + STEP_UP) { // Feet close to the plank?
                    y = surface - HEIGHT;                                   // Stand on the plank
                    velocityY = 0;
                    onGround = true;
                    standingOn = seesaw;                                    // Remember it (the seesaw counts our weight)
                }
            }
        }
    }

    // Draws the stick figure
    public void draw(Graphics2D g) {
        if (alpha <= 0f) {                                     // Disappeared: draw nothing
            return;
        }
        Composite oldComposite = g.getComposite();             // Remember the normal drawing mode
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha)); // Draw see-through
        int centerX = (int) Math.round(x + WIDTH / 2.0);       // Horizontal middle of the character
        int topY = (int) Math.round(y);                        // Top of the head
        double swing;                                          // How far the legs/arms swing
        if (onGround) {
            swing = Math.sin(walkFrame * 0.35) * 6;            // Swing back and forth while walking
        } else {
            swing = 6;                                         // Legs spread while in the air
        }

        g.setColor(color);                                     // Use this player's colour
        g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); // Thick, round lines
        g.fillOval(centerX - 6, topY, 12, 12);                 // Head
        g.drawLine(centerX, topY + 12, centerX, topY + 21);    // Body
        int handY = onGround ? topY + 19 : topY + 11;          // Hands go up while jumping
        g.drawLine(centerX, topY + 14, centerX - 7, handY + (int) (swing / 3)); // Left arm
        g.drawLine(centerX, topY + 14, centerX + 7, handY - (int) (swing / 3)); // Right arm
        g.drawLine(centerX, topY + 21, centerX - (int) swing, topY + HEIGHT - 1); // Left leg
        g.drawLine(centerX, topY + 21, centerX + (int) swing, topY + HEIGHT - 1); // Right leg

        g.setColor(Color.BLACK);                               // Eye colour (dark, the head is bright)
        int eyeX = facingRight ? centerX + 1 : centerX - 4;    // The eye moves to the side we are facing
        g.fillOval(eyeX, topY + 3, 3, 3);                      // Eye

        g.setColor(color);                                     // Label in the player's colour
        g.setFont(new Font("SansSerif", Font.BOLD, 11));       // Small bold font
        g.drawString(name, centerX - 7, topY - 4);             // "P1" / "P2" above the head
        g.setStroke(new BasicStroke(1));                       // Reset line thickness
        g.setComposite(oldComposite);                          // Back to normal (not see-through)
    }

    // ---- Getters ----
    public String getName() { return name; }                  // "P1" or "P2"
    public Color getColor() { return color; }                  // Colour of the player
    public int getRightKey() { return rightKey; }              // Also used to confirm an answer
    public int getJumpKey() { return jumpKey; }                // Also used to move up in the answer list
    public int getActionKey() { return actionKey; }            // Opens chests, moves down in the answer list
    public double getX() { return x; }                         // Current x position
    public double getY() { return y; }                         // Current y position
    public boolean isOnGround() { return onGround; }           // Standing or in the air?
    public double getVelocityX() { return velocityX; }         // Walking direction (used to push levers)
    public double getCenterX() { return x + WIDTH / 2.0; }     // Middle of the player (decides the side of a seesaw)
    public Seesaw getStandingOn() { return standingOn; }       // The seesaw under the player (or null)
    public Rectangle getBounds() {                             // Hitbox as a rectangle
        return new Rectangle((int) x, (int) y, WIDTH, HEIGHT);
    }
}
