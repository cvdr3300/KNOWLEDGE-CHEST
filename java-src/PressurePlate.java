import java.awt.Color;       // Colours
import java.awt.Graphics2D;  // Drawing
import java.awt.Rectangle;   // Area of the plate
import java.util.List;       // List of things that can press the plate

/**
 * A pressure plate on the floor (small letter a or b in the map).
 * While ANY player OR A ROCK is on it, the gate with the same capital letter (A or B) is open.
 * When nothing is on it any more, that gate closes again (after a short delay).
 * Tip: push a rock onto a plate and its gate stays open for good.
 */
public class PressurePlate {

    private final Rectangle bounds;   // The thin plate at the bottom of its tile
    private final char letter;        // Capital letter of the gate it opens ('A' or 'B')
    private final Color color;        // Same colour as its gate
    private boolean pressed;          // Is someone standing on it right now?

    // tileX, tileY = top-left corner of the map tile the plate lies in
    public PressurePlate(int tileX, int tileY, char letter, Color color) {
        bounds = new Rectangle(tileX + 3, tileY + Level.TILE - 7, Level.TILE - 6, 7); // Flat plate on the floor
        this.letter = letter;
        this.color = color;
    }

    // Checked every frame: the plate is pressed if a player or a rock touches it
    public void update(List<Rectangle> bodies) {
        pressed = false;
        for (Rectangle body : bodies) {
            if (bounds.intersects(body)) {
                pressed = true;
            }
        }
    }

    public boolean isPressed() { return pressed; }   // Someone on it?
    public char getLetter() { return letter; }       // Which gate it opens

    // Draws the plate: it sinks down and glows when pressed
    public void draw(Graphics2D g) {
        int x = bounds.x;
        int y = bounds.y;
        int w = bounds.width;
        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), pressed ? 110 : 45));
        g.fillOval(x - 8, y - 8, w + 16, 18);            // Coloured glow (stronger when pressed)
        g.setColor(new Color(40, 38, 40));               // Dark base in the floor
        g.fillRect(x - 2, y + 4, w + 4, 3);
        if (pressed) {                                   // Pressed: low and bright
            g.setColor(color.brighter());
            g.fillRect(x + 1, y + 2, w - 2, 3);
        } else {                                         // Not pressed: higher, normal colour
            g.setColor(color);
            g.fillRect(x + 1, y - 1, w - 2, 6);
            g.setColor(Color.BLACK);
            g.drawRect(x + 1, y - 1, w - 2, 6);
        }
    }
}
