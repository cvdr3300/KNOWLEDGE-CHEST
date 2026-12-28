import java.awt.BasicStroke;   // Line thickness
import java.awt.Color;         // Colours
import java.awt.Graphics2D;    // Drawing
import java.awt.Rectangle;     // Area of one gate tile
import java.util.ArrayList;    // List of tiles
import java.util.List;         // List interface

/**
 * A gate made of iron bars. While it is closed nobody can walk through it.
 *
 * In the map a gate is written with a CAPITAL letter (A, B, X, Y).
 * It is opened by the pressure plates or levers with the SAME small letter (a, b, x, y)
 * and has the same colour as them, so players can see what belongs together.
 *
 * The bars slide up into the ceiling when the gate opens.
 * After its plate is released the gate waits a moment before it closes,
 * and it never closes while a player or a rock is inside it.
 */
public class Gate {

    private static final double SPEED = 1.0 / 20;  // How much the gate opens/closes per frame (20 frames ≈ 1/3 second)
    private static final int CLOSE_DELAY = 45;     // Frames to wait before closing (≈ 0.75 seconds)

    private final char letter;                     // 'A', 'B', 'X' or 'Y'
    private final Color color;                     // Colour shared with its plates/levers
    private final List<Rectangle> tiles = new ArrayList<>(); // The map tiles this gate fills
    private double openAmount;                     // 0 = fully closed ... 1 = fully open
    private boolean shouldBeOpen;                  // Is a plate pressed / a lever on right now?
    private int closeTimer;                        // Counts down before the gate starts closing

    // Constructor: an empty gate; tiles are added while the map is read
    public Gate(char letter, Color color) {
        this.letter = letter;
        this.color = color;
    }

    // Adds one 32x32 tile to this gate
    public void addTile(Rectangle tile) {
        tiles.add(tile);
    }

    public char getLetter() { return letter; }     // Which letter controls this gate

    // A gate blocks the way while it is less than half open
    public boolean isBlocking() {
        return openAmount < 0.5;
    }

    // Is the gate (almost) fully open? Used for messages
    public boolean isOpen() {
        return openAmount > 0.99;
    }

    // Set every frame by the level: should the gate be open now?
    public void setShouldBeOpen(boolean open) {
        shouldBeOpen = open;
    }

    // Moves the bars one step up or down. "bodies" = players and rocks (the gate never closes on them)
    public void update(List<Rectangle> bodies) {
        if (shouldBeOpen) {                                     // A plate is pressed or a lever is on
            closeTimer = CLOSE_DELAY;                           // Reset the waiting time
            openAmount = Math.min(1, openAmount + SPEED);       // Open a bit more
        } else if (closeTimer > 0) {                            // Released, but still waiting
            closeTimer--;
        } else {                                                // Time to close
            double next = Math.max(0, openAmount - SPEED);      // Close a bit more
            boolean wouldBlock = next < 0.5 && openAmount >= 0.5; // This step would make the gate solid
            if (wouldBlock) {
                for (Rectangle body : bodies) {
                    if (touches(body)) {
                        return;                                 // Someone/something is inside: do not close on it
                    }
                }
            }
            openAmount = next;
        }
    }

    // Does the rectangle overlap any tile of this gate?
    private boolean touches(Rectangle r) {
        for (Rectangle tile : tiles) {
            if (tile.intersects(r)) {
                return true;
            }
        }
        return false;
    }

    // Draws the frame and the iron bars (shorter when the gate is open)
    public void draw(Graphics2D g) {
        for (Rectangle t : tiles) {
            g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 60)); // Coloured glow behind the bars
            g.fillRect(t.x + 2, t.y, t.width - 4, t.height);
            int barLength = (int) Math.round(t.height * (1 - openAmount)); // Bars get shorter as the gate opens
            if (barLength > 0) {
                g.setColor(new Color(55, 55, 65));                 // Dark iron
                g.setStroke(new BasicStroke(3));
                for (int bx = t.x + 6; bx < t.x + t.width - 2; bx += 7) {
                    g.drawLine(bx, t.y, bx, t.y + barLength);      // Vertical bars
                }
                g.setColor(color);                                 // Coloured band at the bottom of the bars
                g.fillRect(t.x + 3, t.y + barLength - 4, t.width - 6, 4);
                g.setStroke(new BasicStroke(1));
            }
            g.setColor(color.darker());                            // Thin coloured side posts
            g.fillRect(t.x, t.y, 2, t.height);
            g.fillRect(t.x + t.width - 2, t.y, 2, t.height);
        }
    }
}
