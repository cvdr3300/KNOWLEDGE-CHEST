import java.awt.BasicStroke;  // Line thickness
import java.awt.Color;        // Colours
import java.awt.Graphics2D;   // Drawing
import java.awt.Rectangle;    // Area of the lever

/**
 * A lever (small letter x or y in the map), like in Fireboy & Watergirl:
 * a player PUSHES it by walking through it.
 *   - walking RIGHT through it pushes the handle to the right -> ON  -> the gate with the same
 *     capital letter (X or Y) opens and stays open
 *   - walking LEFT through it pushes the handle back to the left -> OFF -> the gate closes
 */
public class Lever {

    private static final double HANDLE_SPEED = 0.2;  // How fast the handle swings (per frame)

    private final Rectangle bounds;   // Area of the lever (a player touching it pushes it)
    private final char letter;        // Capital letter of the gate it opens ('X' or 'Y')
    private final Color color;        // Same colour as its gate
    private boolean on;               // Pushed to the right (gate open) or not
    private double handle = -1;       // Handle position for the animation: -1 = left ... +1 = right

    // tileX, tileY = top-left corner of the map tile the lever stands in
    public Lever(int tileX, int tileY, char letter, Color color) {
        bounds = new Rectangle(tileX + 6, tileY + 8, 20, 24);
        this.letter = letter;
        this.color = color;
    }

    public boolean isOn() { return on; }             // Pushed to the right?
    public char getLetter() { return letter; }       // Which gate it opens

    // Called every frame. Returns true if a player switched the lever in this frame.
    public boolean update(Player player1, Player player2) {
        boolean switched = false;
        for (Player player : new Player[]{player1, player2}) {
            if (player.getBounds().intersects(bounds)) {        // The player touches the lever
                if (!on && player.getVelocityX() > 0) {        // Walking right while it points left
                    on = true;                                  // -> pushed to the right
                    switched = true;
                } else if (on && player.getVelocityX() < 0) {  // Walking left while it points right
                    on = false;                                 // -> pushed back to the left
                    switched = true;
                }
            }
        }
        double target = on ? 1 : -1;                            // Where the handle should end up
        if (handle < target) {                                  // Swing the handle smoothly
            handle = Math.min(target, handle + HANDLE_SPEED);
        } else if (handle > target) {
            handle = Math.max(target, handle - HANDLE_SPEED);
        }
        return switched;
    }

    // Draws the base and the handle (leaning left = off, leaning right = on)
    public void draw(Graphics2D g) {
        int baseY = bounds.y + bounds.height - 8;        // Top of the base (the base sits on the floor)
        int pivotX = bounds.x + bounds.width / 2;        // Point where the handle turns
        if (on) {                                        // Switched on: coloured glow
            g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 80));
            g.fillOval(bounds.x - 8, bounds.y - 6, bounds.width + 16, bounds.height + 12);
        }
        g.setColor(new Color(150, 140, 125));            // Light stone base
        g.fillRoundRect(bounds.x - 2, baseY, bounds.width + 4, 8, 4, 4);
        g.setColor(color);                               // Coloured stripe on the base
        g.fillRect(bounds.x, baseY + 3, bounds.width, 2);
        int knobX = pivotX + (int) Math.round(handle * 10); // Handle position follows the animation
        int knobY = bounds.y + (int) Math.round(Math.abs(handle) * 2); // Slightly lower when leaning
        g.setColor(new Color(200, 200, 210));            // Light metal handle
        g.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(pivotX, baseY + 2, knobX, knobY + 6);
        g.setStroke(new BasicStroke(1));
        g.setColor(color);                               // Coloured knob
        g.fillOval(knobX - 6, knobY, 12, 12);
        g.setColor(Color.BLACK);
        g.drawOval(knobX - 6, knobY, 12, 12);
    }
}
