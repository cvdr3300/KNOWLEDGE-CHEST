import java.awt.BasicStroke;           // Line thickness
import java.awt.Color;                 // Colours
import java.awt.Font;                  // Font for the door labels
import java.awt.Graphics2D;            // Drawing
import java.awt.Image;                 // Background picture
import java.awt.Point;                 // A simple (x, y) pair for start positions
import java.awt.Rectangle;             // Rectangles for pools, doors, gate tiles
import java.awt.RenderingHints;        // Smooth image scaling
import java.awt.Shape;                 // Any shape (used for the arched doorway)
import java.awt.geom.Area;             // Combines shapes (half circle + rectangle = doorway)
import java.awt.geom.Ellipse2D;        // Circle for the round top of the doorway
import java.awt.image.BufferedImage;   // An image we can draw into
import java.util.ArrayList;            // Resizable list
import java.util.LinkedHashMap;        // Map that keeps the order things were added
import java.util.List;                 // List interface
import java.util.Map;                  // Map interface

/**
 * A map-based level.
 *
 * A level is written as text. Every character is one 32x32 tile:
 *   '#' = wall / floor (solid)          '.' = empty space
 *   '~' = green poison pool             'C' = chest
 *   '1' = start of player 1             '2' = start of player 2
 *   'D' = door of player 1 (blue)       'E' = door of player 2 (orange)   (2 tiles high)
 *   'A', 'B' = gate tiles opened by the pressure plates 'a', 'b'
 *   'X', 'Y' = gate tiles opened by the levers 'x', 'y' (a lever is pushed by walking through it)
 *   'R' = a rock that can be pushed      'S' = the middle of a seesaw (the plank is 6 tiles long)
 *
 * This class reads the text, remembers where everything is, answers collision
 * questions ("is this tile solid?", "does this player touch a pool?"), updates the
 * mechanisms (plates, levers, gates), counts the keys, animates the doors and draws the level.
 */
public class Level {

    public static final int TILE = 32;                        // Size of one tile in pixels
    private static final double DOOR_SPEED = 1.0 / 25;        // How fast a door panel slides (25 frames ≈ 0.4 s)

    private final String name;                                // Name of the level, e.g. "Level 1"
    private final int columns;                                // Width of the map in tiles
    private final int rows;                                   // Height of the map in tiles
    private final boolean[][] solid;                          // solid[row][column] is true for walls
    private final Gate[][] gateAt;                            // gateAt[row][column] = gate on this tile (or null)
    private final List<Rectangle> pools = new ArrayList<>();  // Areas of the poison pools
    private final List<Chest> chests = new ArrayList<>();     // Chests on this level
    private final Map<Character, Gate> gates = new LinkedHashMap<>(); // Gates by letter
    private final List<PressurePlate> plates = new ArrayList<>(); // Pressure plates
    private final List<Lever> levers = new ArrayList<>();     // Levers
    private final List<Rock> rocks = new ArrayList<>();       // Rocks that can be pushed
    private final List<Seesaw> seesaws = new ArrayList<>();   // Seesaws
    private final Point[] starts = new Point[2];              // starts[0] = player 1, starts[1] = player 2
    private final Rectangle[] doors = new Rectangle[2];       // doors[0] = player 1 (blue), doors[1] = player 2 (orange)
    private final double[] doorOpenAmount = new double[2];    // 0 = door panel down (closed) ... 1 = panel up (open)
    private BufferedImage staticLayer;                        // Background + walls, drawn only once for speed

    // Constructor: reads the text map and builds the level
    public Level(String name, String[] map) {
        this.name = name;                                     // Save the name
        rows = map.length;                                    // Number of text lines = number of rows
        columns = map[0].length();                            // Length of a line = number of columns
        solid = new boolean[rows][columns];                   // All tiles start as "not solid"
        gateAt = new Gate[rows][columns];                     // No gates yet

        for (int row = 0; row < rows; row++) {                // Go through every row...
            if (map[row].length() != columns) {               // Every row must be equally long
                throw new IllegalArgumentException(name + ": row " + row + " has "
                        + map[row].length() + " characters, expected " + columns);
            }
            for (int col = 0; col < columns; col++) {         // ...and every column
                char tile = map[row].charAt(col);             // The character of this tile
                int x = col * TILE;                           // Left edge of the tile in pixels
                int y = row * TILE;                           // Top edge of the tile in pixels
                switch (tile) {
                    case '#':                                 // Wall
                        solid[row][col] = true;
                        break;
                    case '~':                                 // Poison pool: the liquid starts 8 px below the tile top
                        pools.add(new Rectangle(x, y + 8, TILE, TILE - 8));
                        break;
                    case 'C':                                 // Chest
                        chests.add(new Chest(x, y));
                        break;
                    case 'D':                                 // Door of player 1: this tile and the tile above it
                        doors[0] = new Rectangle(x + 2, y - TILE + 4, TILE - 4, 2 * TILE - 4);
                        break;
                    case 'E':                                 // Door of player 2
                        doors[1] = new Rectangle(x + 2, y - TILE + 4, TILE - 4, 2 * TILE - 4);
                        break;
                    case '1':                                 // Player 1 start, centred in the tile, feet on the floor
                        starts[0] = new Point(x + (TILE - Player.WIDTH) / 2, y + TILE - Player.HEIGHT);
                        break;
                    case '2':                                 // Player 2 start
                        starts[1] = new Point(x + (TILE - Player.WIDTH) / 2, y + TILE - Player.HEIGHT);
                        break;
                    case 'A': case 'B': case 'X': case 'Y':   // A gate tile
                        Gate gate = gates.computeIfAbsent(tile, letter -> new Gate(letter, mechanismColor(letter))); // Same letter = same gate
                        gate.addTile(new Rectangle(x, y, TILE, TILE));
                        gateAt[row][col] = gate;
                        break;
                    case 'a': case 'b':                       // Pressure plate (opens gate 'A' or 'B')
                        char plateGate = Character.toUpperCase(tile);
                        plates.add(new PressurePlate(x, y, plateGate, mechanismColor(plateGate)));
                        break;
                    case 'x': case 'y':                       // Lever (opens gate 'X' or 'Y')
                        char leverGate = Character.toUpperCase(tile);
                        levers.add(new Lever(x, y, leverGate, mechanismColor(leverGate)));
                        break;
                    case 'R':                                 // Rock
                        rocks.add(new Rock(x, y));
                        break;
                    case 'S':                                 // Middle of a seesaw
                        seesaws.add(new Seesaw(x, y));
                        break;
                    default:                                  // '.' or anything else = empty
                        break;
                }
            }
        }
        if (starts[0] == null || starts[1] == null) {         // A two-player level needs both starts
            throw new IllegalArgumentException(name + ": the map needs a '1' and a '2'");
        }
        if (doors[0] == null || doors[1] == null) {           // ...and both doors
            throw new IllegalArgumentException(name + ": the map needs a 'D' and an 'E' door");
        }
    }

    // Colour of a mechanism letter: a plate/lever and its gate share the same colour
    public static Color mechanismColor(char letter) {
        switch (Character.toUpperCase(letter)) {
            case 'A': return new Color(185, 120, 255);        // Purple
            case 'B': return new Color(70, 215, 200);         // Turquoise
            case 'X': return new Color(250, 200, 60);         // Gold
            case 'Y': return new Color(255, 120, 190);        // Pink
            default:  return Color.GRAY;
        }
    }

    // Name of that colour, used in messages ("the gold gate is open")
    public static String mechanismColorName(char letter) {
        switch (Character.toUpperCase(letter)) {
            case 'A': return "purple";
            case 'B': return "turquoise";
            case 'X': return "gold";
            case 'Y': return "pink";
            default:  return "grey";
        }
    }

    // ===================== COLLISION HELPERS =====================

    // Is the tile at (col, row) solid? Walls and closed gates are solid.
    // Tiles outside the map count as solid, so nobody can leave the map.
    public boolean isSolid(int col, int row) {
        if (col < 0 || row < 0 || col >= columns || row >= rows) {
            return true;                                      // Outside the map = wall
        }
        if (solid[row][col]) {                                // A wall
            return true;
        }
        Gate gate = gateAt[row][col];                         // A gate on this tile?
        return gate != null && gate.isBlocking();             // Solid only while the gate is closed
    }

    // Does the given rectangle (a player) touch any poison pool?
    public boolean touchesPool(Rectangle playerBounds) {
        for (Rectangle pool : pools) {                        // Check every pool
            if (pool.intersects(playerBounds)) {              // Rectangles overlap?
                return true;                                  // Yes: touching
            }
        }
        return false;                                         // No pool touched
    }

    // ===================== MECHANISMS =====================

    // Called every frame, after the players have moved:
    //   1) rocks fall   2) seesaws tilt   3) levers check if they were pushed
    //   4) plates check if a player or a rock is on them   5) gates open or close
    // Returns the lever that was switched in this frame (or null).
    public Lever updateMechanisms(Player player1, Player player2) {
        for (Rock rock : rocks) {
            rock.update(this);                                // Gravity for rocks
        }
        for (Seesaw seesaw : seesaws) {
            seesaw.update(player1, player2, rocks);           // The heavier side goes down
        }
        Lever switchedLever = null;
        for (Lever lever : levers) {
            if (lever.update(player1, player2)) {             // Pushed by a player?
                switchedLever = lever;
            }
        }
        List<Rectangle> bodies = new ArrayList<>();           // Everything that can press a plate or block a gate
        bodies.add(player1.getBounds());
        bodies.add(player2.getBounds());
        for (Rock rock : rocks) {
            bodies.add(rock.getBounds());
        }
        for (PressurePlate plate : plates) {
            plate.update(bodies);                             // Is a player or a rock on it?
        }
        for (Gate gate : gates.values()) {
            boolean open = false;
            for (PressurePlate plate : plates) {              // Any pressed plate with this gate's letter?
                if (plate.getLetter() == gate.getLetter() && plate.isPressed()) {
                    open = true;
                }
            }
            for (Lever lever : levers) {                      // Any lever with this letter switched on?
                if (lever.getLetter() == gate.getLetter() && lever.isOn()) {
                    open = true;
                }
            }
            gate.setShouldBeOpen(open);
            gate.update(bodies);                              // Move the bars (never onto a player or rock)
        }
        return switchedLever;
    }

    // ===================== KEYS AND DOORS =====================

    // Number of collected keys = number of opened chests
    public int getKeyCount() {
        int keys = 0;
        for (Chest chest : chests) {
            if (chest.isOpen()) {
                keys++;
            }
        }
        return keys;
    }

    // Number of chests (= number of keys needed)
    public int getChestCount() {
        return chests.size();
    }

    // The doors are unlocked when every key has been collected
    public boolean isDoorOpen() {
        return getKeyCount() == getChestCount();
    }

    // Moves the door panels one step. While unlocked they slide UP (open);
    // with closeBehindPlayers = true they slide DOWN again (end-of-level animation).
    public void updateDoors(boolean closeBehindPlayers) {
        double target = (isDoorOpen() && !closeBehindPlayers) ? 1 : 0;   // Where the panels should go
        for (int i = 0; i < 2; i++) {
            if (doorOpenAmount[i] < target) {
                doorOpenAmount[i] = Math.min(target, doorOpenAmount[i] + DOOR_SPEED); // Slide up
            } else if (doorOpenAmount[i] > target) {
                doorOpenAmount[i] = Math.max(target, doorOpenAmount[i] - DOOR_SPEED); // Slide down
            }
        }
    }

    // Both door panels completely up?
    public boolean areDoorsFullyOpen() {
        return doorOpenAmount[0] >= 1 && doorOpenAmount[1] >= 1;
    }

    // Both door panels completely down?
    public boolean areDoorsFullyClosed() {
        return doorOpenAmount[0] <= 0 && doorOpenAmount[1] <= 0;
    }

    // ===================== GETTERS =====================

    public String getName() { return name; }                  // Level name
    public List<Chest> getChests() { return chests; }         // Chests
    public List<Rock> getRocks() { return rocks; }            // Rocks
    public List<Seesaw> getSeesaws() { return seesaws; }      // Seesaws
    public int getPixelWidth() { return columns * TILE; }     // Map width in pixels
    public int getPixelHeight() { return rows * TILE; }       // Map height in pixels

    // Start position of player 1 or player 2
    public Point getStart(int playerNumber) {
        return starts[playerNumber - 1];                      // Player 1 -> index 0, player 2 -> index 1
    }

    // Door of player 1 (blue) or player 2 (orange)
    public Rectangle getDoor(int playerNumber) {
        return doors[playerNumber - 1];
    }

    // ===================== DRAWING =====================

    // Draws the background picture and all walls ONCE into an image.
    // They never change, so drawing this one image every frame is much faster than drawing 500 tiles.
    // scale = screen pixels per game unit: in full screen the image is made bigger, so the walls stay sharp
    public void buildStaticLayer(Image background, double scale) {
        int width = Math.max(1, (int) Math.ceil(getPixelWidth() * scale));   // Image size in screen pixels
        int height = Math.max(1, (int) Math.ceil(getPixelHeight() * scale));
        staticLayer = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = staticLayer.createGraphics();          // Drawing object for the image
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC); // Smooth scaling
        g.scale(scale, scale);                                // Draw in game units, like everything else

        if (background != null) {                             // If the picture was found...
            g.drawImage(background, 0, 0, getPixelWidth(), getPixelHeight(), null); // ...stretch it over the whole map
        } else {                                              // If not...
            g.setColor(new Color(40, 38, 45));                // ...use a plain dark colour instead
            g.fillRect(0, 0, getPixelWidth(), getPixelHeight());
        }
        g.setColor(new Color(0, 0, 0, 90));                   // Transparent black
        g.fillRect(0, 0, getPixelWidth(), getPixelHeight());  // Darken the background so players and walls stand out

        for (int row = 0; row < rows; row++) {                // Every tile...
            for (int col = 0; col < columns; col++) {
                if (solid[row][col]) {                        // ...that is a wall
                    drawStoneTile(g, col, row);               // gets a stone brick texture
                }
            }
        }
        g.dispose();                                          // Done drawing into the image
    }

    // Draws one wall tile as stone bricks: two rows of bricks, every second row shifted by half a brick
    private void drawStoneTile(Graphics2D g, int col, int row) {
        int x = col * TILE;                                   // Tile left edge
        int y = row * TILE;                                   // Tile top edge
        for (int half = 0; half < 2; half++) {                // Upper and lower brick row of this tile
            int brickY = y + half * 16;                       // Top of this brick row
            int brickRow = row * 2 + half;                    // Brick row number in the whole map
            if (brickRow % 2 == 0) {                          // Even rows: one full brick in this tile
                drawBrick(g, x, brickY, 32, x, brickRow, true);
            } else {                                          // Odd rows: shifted, so two half bricks
                drawBrick(g, x, brickY, 16, x - 16, brickRow, false);      // right half of a brick that started in the tile on the left
                drawBrick(g, x + 16, brickY, 16, x + 16, brickRow, true);  // left half of a brick that continues in the next tile
            }
        }
        // Edges: make the outline of every platform easy to see
        if (!isWall(col, row - 1)) {                           // Nothing above: this is a floor you can stand on
            g.setColor(new Color(175, 160, 135));             // Light stone
            g.fillRect(x, y, TILE, 3);                        // Bright top edge
        }
        g.setColor(new Color(25, 22, 20));                    // Almost black
        if (!isWall(col, row + 1)) {                           // Nothing below
            g.fillRect(x, y + TILE - 2, TILE, 2);             // Dark bottom edge (shadow)
        }
        if (!isWall(col - 1, row)) {                           // Nothing on the left
            g.fillRect(x, y, 2, TILE);                        // Dark left edge
        }
        if (!isWall(col + 1, row)) {                           // Nothing on the right
            g.fillRect(x + TILE - 2, y, 2, TILE);             // Dark right edge
        }
    }

    // Is this tile a WALL (not a gate)? Outside the map counts as wall. Only used for drawing.
    private boolean isWall(int col, int row) {
        if (col < 0 || row < 0 || col >= columns || row >= rows) {
            return true;
        }
        return solid[row][col];
    }

    // Draws one (part of a) brick. brickStartX identifies the brick so both halves get the same colour.
    private void drawBrick(Graphics2D g, int x, int y, int width, int brickStartX, int brickRow, boolean mortarOnLeft) {
        int seed = Math.floorMod(brickStartX * 7349 + brickRow * 9151, 23); // A "random" but fixed number 0..22 for this brick
        int shade = seed - 11;                                // -11 .. +11: every brick is slightly lighter or darker
        g.setColor(new Color(96 + shade, 88 + shade, 78 + shade)); // Warm grey stone, like the background picture
        g.fillRect(x, y, width, 16);                          // The brick itself
        g.setColor(new Color(120 + shade, 112 + shade, 100 + shade)); // A bit lighter
        g.fillRect(x, y + 1, width, 2);                       // Thin highlight on top of the brick
        g.setColor(new Color(45, 41, 37));                    // Mortar (the dark lines between bricks)
        g.drawLine(x, y, x + width - 1, y);                   // Horizontal mortar line
        if (mortarOnLeft) {
            g.drawLine(x, y, x, y + 15);                      // Vertical mortar line where a brick begins
        }
    }

    // Draws the level every frame: the static layer, then everything that moves or changes.
    // The FRONT of the doors (panel + frame) is drawn separately by drawDoorFronts(),
    // so that at the end of a level it can be drawn OVER the players walking into the doors.
    public void draw(Graphics2D g, int animationFrame) {
        g.drawImage(staticLayer, 0, 0, getPixelWidth(), getPixelHeight(), null); // Background + walls (fits 960 x 576 game units)

        for (Rectangle pool : pools) {                        // Poison pools
            g.setColor(new Color(60, 175, 60));               // Poison green
            g.fillRect(pool.x, pool.y, pool.width, pool.height); // Liquid
            g.setColor(new Color(150, 240, 120));             // Light green
            g.fillRect(pool.x, pool.y, pool.width, 3);        // Shiny surface
            for (int i = 0; i < 3; i++) {                     // Three bubbles per tile
                int bubbleX = pool.x + ((animationFrame / 2 + i * 11) % (pool.width - 4)); // Bubbles slide sideways
                g.fillOval(bubbleX, pool.y + 5 + (i % 2) * 6, 4, 4); // Small circle
            }
        }

        for (Gate gate : gates.values()) {                    // Gates
            gate.draw(g);
        }
        for (PressurePlate plate : plates) {                  // Pressure plates
            plate.draw(g);
        }
        for (Lever lever : levers) {                          // Levers
            lever.draw(g);
        }
        for (Seesaw seesaw : seesaws) {                       // Seesaws
            seesaw.draw(g);
        }
        for (Rock rock : rocks) {                             // Rocks
            rock.draw(g);
        }
        drawDoorBack(g, 0, Player.COLOR_1);                   // Darkness behind the blue door
        drawDoorBack(g, 1, Player.COLOR_2);                   // Darkness behind the orange door
        for (Chest chest : chests) {                          // Chests
            chest.draw(g);
        }
    }

    // Draws the front of both doors: the sliding wooden panel, the coloured frame and the label
    public void drawDoorFronts(Graphics2D g) {
        drawDoorFront(g, 0, Player.COLOR_1, "P1");            // Blue door of player 1
        drawDoorFront(g, 1, Player.COLOR_2, "P2");            // Orange door of player 2
    }

    // Shape of a doorway: half circle on top + rectangle below
    private static Shape doorShape(Rectangle door) {
        Area shape = new Area(new Ellipse2D.Double(door.x, door.y, door.width, door.width)); // Round top
        shape.add(new Area(new Rectangle(door.x, door.y + door.width / 2,
                door.width, door.height - door.width / 2)));  // Lower part
        return shape;
    }

    // Back of a door: a coloured glow (when open) and the dark inside
    private void drawDoorBack(Graphics2D g, int index, Color color) {
        Rectangle door = doors[index];
        int glow = (int) (70 * doorOpenAmount[index]);        // Glow grows while the door opens
        if (glow > 0) {
            g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), glow));
            g.fillOval(door.x - 14, door.y - 10, door.width + 28, door.height + 16);
        }
        g.setColor(new Color(10, 8, 6));                      // Almost black darkness inside
        g.fill(doorShape(door));
    }

    // Front of a door: wooden panel that slides up/down, coloured frame, "P1"/"P2" label
    private void drawDoorFront(Graphics2D g, int index, Color color, String label) {
        Rectangle door = doors[index];
        int x = door.x;
        int y = door.y;
        int w = door.width;
        int h = door.height;
        int panelHeight = (int) Math.round(h * (1 - doorOpenAmount[index])); // Panel hangs down from the top
        if (panelHeight > 0) {
            Graphics2D panel = (Graphics2D) g.create();       // Separate drawing object for clipping
            panel.clip(doorShape(door));                      // Only draw inside the doorway shape
            panel.setColor(new Color(120, 72, 32));           // Wood
            panel.fillRect(x, y, w, panelHeight);
            panel.setColor(new Color(85, 50, 20));            // Darker wood: horizontal planks
            for (int py = y + 8; py < y + panelHeight; py += 9) {
                panel.drawLine(x, py, x + w, py);
            }
            panel.setColor(new Color(50, 30, 12));            // Bottom edge of the panel
            panel.fillRect(x, y + panelHeight - 3, w, 3);
            if (!isDoorOpen() && panelHeight == h) {          // Locked and fully closed: gold lock
                panel.setColor(new Color(245, 205, 60));
                panel.fillOval(x + w / 2 - 5, y + h / 2 - 2, 10, 10);
            }
            panel.dispose();
        }
        g.setColor(color);                                    // Frame in the player's colour
        g.setStroke(new BasicStroke(3));
        g.drawArc(x, y, w, w, 0, 180);
        g.drawLine(x, y + w / 2, x, y + h);
        g.drawLine(x + w, y + w / 2, x + w, y + h);
        g.setStroke(new BasicStroke(1));
        g.setFont(new Font("SansSerif", Font.BOLD, 11));      // "P1" / "P2" above the door
        int labelWidth = g.getFontMetrics().stringWidth(label);
        g.drawString(label, x + w / 2 - labelWidth / 2, y - 5);
    }
}
