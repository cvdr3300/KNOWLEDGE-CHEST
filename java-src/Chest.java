import java.awt.Color;       // Colours
import java.awt.Graphics2D;  // Drawing
import java.awt.Rectangle;   // Position and size of the chest

/**
 * A treasure chest placed on the map with the letter 'C'.
 *
 * Week 3: position and drawing.
 * Week 4: a chest can be opened. A player standing next to it presses the action key,
 *         answers a question, and if the answer is correct the chest opens (= 1 key).
 */
public class Chest {

    private final Rectangle bounds;   // Where the chest is on the screen and how big it is
    private boolean open;             // Has this chest been opened? (open chest = its key was collected)

    // tileX, tileY = top-left corner of the map tile the chest stands on
    public Chest(int tileX, int tileY) {
        bounds = new Rectangle(tileX + 4, tileY + Level.TILE - 20, 24, 20); // 24x20 chest sitting on the bottom of its tile
    }

    // Returns the chest's rectangle
    public Rectangle getBounds() {
        return bounds;
    }

    // Is the chest open?
    public boolean isOpen() {
        return open;
    }

    // Opens the chest (called after a correct answer)
    public void open() {
        open = true;
    }

    // Is a player close enough to open this chest?
    public boolean isPlayerNear(Rectangle playerBounds) {
        Rectangle reach = new Rectangle(bounds.x - 12, bounds.y - 16,  // A slightly bigger area around the chest
                bounds.width + 24, bounds.height + 16);
        return reach.intersects(playerBounds);            // The player touches that area?
    }

    // Draws the chest, closed or open
    public void draw(Graphics2D g) {
        int x = bounds.x;                                 // Left edge
        int y = bounds.y;                                 // Top edge
        int w = bounds.width;                             // Width
        int h = bounds.height;                            // Height

        if (!open) {                                      // ---- CLOSED CHEST ----
            g.setColor(new Color(150, 90, 40));           // Wood colour
            g.fillRect(x, y, w, h);                       // Body of the chest
            g.setColor(new Color(110, 62, 25));           // Darker wood
            g.fillRect(x, y, w, 7);                       // Lid
            g.setColor(new Color(70, 40, 15));            // Very dark brown
            g.drawRect(x, y, w, h);                       // Outline
            g.drawLine(x, y + 7, x + w, y + 7);           // Line between lid and body
            g.setColor(new Color(200, 160, 60));          // Brass colour
            g.fillRect(x + 3, y, 3, h);                   // Left metal band
            g.fillRect(x + w - 5, y, 3, h);               // Right metal band
            g.setColor(new Color(245, 205, 60));          // Gold
            g.fillRect(x + w / 2 - 3, y + 4, 6, 8);       // Lock
        } else {                                          // ---- OPEN CHEST ----
            g.setColor(new Color(40, 22, 8));             // Dark inside of the chest
            g.fillRect(x, y + 2, w, 7);
            g.setColor(new Color(150, 90, 40));           // Wood colour
            g.fillRect(x, y + 8, w, h - 8);               // Front of the body
            g.setColor(new Color(110, 62, 25));           // Darker wood
            g.fillRect(x, y - 8, w, 9);                   // Lid, standing up behind the chest
            g.setColor(new Color(70, 40, 15));            // Very dark brown
            g.drawRect(x, y + 2, w, h - 2);               // Body outline
            g.drawRect(x, y - 8, w, 9);                   // Lid outline
        }
    }
}
