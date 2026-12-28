import java.awt.BasicStroke;  // Line thickness
import java.awt.Color;        // Colours
import java.awt.Graphics2D;   // Drawing
import java.awt.Rectangle;    // Area of the rock

/**
 * A heavy rock that the players can push (letter 'R' in the map), like the boxes in Fireboy & Watergirl.
 *   - walking into a rock pushes it; it stops at walls, closed gates, other rocks and the other player
 *   - it falls down when there is nothing under it (it can even fill a poison pool!)
 *   - players can stand on it
 *   - it presses pressure plates, so a gate can stay open without a player standing there
 *   - on a seesaw it counts as weight, just like a player
 */
public class Rock {

    public static final int SIZE = 30;                // The rock is a 30x30 square (fits through 1-tile gaps)
    private static final double GRAVITY = 0.5;        // Same gravity as the players
    private static final double MAX_FALL_SPEED = 12;  // Fastest falling speed
    private static final double STEP_UP = 10;         // A rock can be pushed up a small step (onto a seesaw end)

    private double x, y;                              // Top-left corner
    private double velocityY;                         // Falling speed
    private Seesaw standingOn;                        // The seesaw the rock lies on (or null)

    // tileX, tileY = top-left corner of the map tile where the rock starts
    public Rock(int tileX, int tileY) {
        x = tileX + 1;                                // Centred in the tile
        y = tileY + Level.TILE - SIZE;                // Lying on the floor of the tile
    }

    public double getX() { return x; }                // Left edge
    public double getY() { return y; }                // Top edge
    public double getCenterX() { return x + SIZE / 2.0; } // Middle (decides the side of a seesaw)
    public Seesaw getStandingOn() { return standingOn; }  // Which seesaw it lies on
    public Rectangle getBounds() { return new Rectangle((int) x, (int) y, SIZE, SIZE); }

    // Do two rectangles overlap? (uses doubles, so it is exact)
    public static boolean overlaps(double ax, double ay, double aw, double ah,
                                   double bx, double by, double bw, double bh) {
        return ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by;
    }

    // A player pushes the rock dx pixels (positive = right). Returns how far it really moved.
    // The other player is a "blocker": a rock can not be pushed into him.
    public double push(double dx, Level level, Rectangle blocker) {
        double oldX = x;                                              // Remember where it was
        x += dx;                                                      // Try to move
        int topRow = (int) Math.floor(y / Level.TILE);                // Rows the rock covers
        int bottomRow = (int) Math.floor((y + SIZE - 0.01) / Level.TILE);
        if (dx > 0) {                                                 // Pushed to the right
            int col = (int) Math.floor((x + SIZE - 0.01) / Level.TILE);
            for (int row = topRow; row <= bottomRow; row++) {
                if (level.isSolid(col, row)) {                        // Wall or closed gate
                    x = col * Level.TILE - SIZE;                      // Stop right in front of it
                    break;
                }
            }
        } else if (dx < 0) {                                          // Pushed to the left
            int col = (int) Math.floor(x / Level.TILE);
            for (int row = topRow; row <= bottomRow; row++) {
                if (level.isSolid(col, row)) {
                    x = (col + 1) * Level.TILE;
                    break;
                }
            }
        }
        for (Rock other : level.getRocks()) {                         // Other rocks block it
            if (other != this && overlaps(x, y, SIZE, SIZE, other.x, other.y, SIZE, SIZE)) {
                x = (dx > 0) ? other.x - SIZE : other.x + SIZE;
            }
        }
        if (blocker != null && overlaps(x, y, SIZE, SIZE,             // The other player blocks it
                blocker.x, blocker.y, blocker.width, blocker.height)) {
            x = (dx > 0) ? blocker.x - SIZE : blocker.x + blocker.width;
        }
        for (Seesaw seesaw : level.getSeesaws()) {                    // A rock can not go under a plank either
            if (seesaw.blocksMove(oldX, x, y, SIZE, SIZE)) {
                x = oldX;
            }
        }
        if ((dx > 0 && x < oldX) || (dx < 0 && x > oldX)) {           // Never move backwards
            x = oldX;
        }
        return x - oldX;                                              // How far it moved
    }

    // Called every frame: gravity, then land on a floor, another rock or a seesaw
    public void update(Level level) {
        Seesaw wasOn = standingOn;                                    // Seesaw of the last frame
        standingOn = null;
        velocityY = Math.min(velocityY + GRAVITY, MAX_FALL_SPEED);    // Gravity
        y += velocityY;                                               // Fall

        int leftCol = (int) Math.floor(x / Level.TILE);               // Columns under the rock
        int rightCol = (int) Math.floor((x + SIZE - 0.01) / Level.TILE);
        int bottomRow = (int) Math.floor((y + SIZE - 0.01) / Level.TILE);
        for (int col = leftCol; col <= rightCol; col++) {             // Floor under the rock?
            if (level.isSolid(col, bottomRow)) {
                y = bottomRow * Level.TILE - SIZE;                    // Lie on the floor
                velocityY = 0;
                break;
            }
        }
        for (Rock other : level.getRocks()) {                         // On top of another rock?
            if (other != this && other.y > y && overlaps(x, y, SIZE, SIZE, other.x, other.y, SIZE, SIZE)) {
                y = other.y - SIZE;
                velocityY = 0;
            }
        }
        for (Seesaw seesaw : level.getSeesaws()) {                    // On a seesaw?
            double surface = seesaw.surfaceY(getCenterX());          // Height of the plank under the rock
            if (Double.isNaN(surface)) {
                continue;                                             // Not above this plank
            }
            double bottom = y + SIZE;
            double above = (seesaw == wasOn) ? 12 : 0.5;              // Stay glued if it was already lying on it
            if (bottom >= surface - above && bottom <= surface + STEP_UP) {
                y = surface - SIZE;                                   // Lie on the plank
                velocityY = 0;
                standingOn = seesaw;
            }
        }
    }

    // Draws a grey boulder with a few cracks
    public void draw(Graphics2D g) {
        int rx = (int) Math.round(x);
        int ry = (int) Math.round(y);
        g.setColor(new Color(118, 110, 100));                         // Stone
        g.fillRoundRect(rx, ry, SIZE, SIZE, 12, 12);
        g.setColor(new Color(150, 142, 130));                         // Light top
        g.fillRoundRect(rx + 3, ry + 2, SIZE - 8, 8, 8, 8);
        g.setColor(new Color(70, 64, 58));                            // Dark outline and cracks
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(rx, ry, SIZE, SIZE, 12, 12);
        g.drawLine(rx + 8, ry + 12, rx + 14, ry + 18);
        g.drawLine(rx + 14, ry + 18, rx + 12, ry + 25);
        g.drawLine(rx + 20, ry + 8, rx + 24, ry + 14);
        g.setStroke(new BasicStroke(1));
    }
}
