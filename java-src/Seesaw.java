import java.awt.BasicStroke;  // Line thickness
import java.awt.Color;        // Colours
import java.awt.Graphics2D;   // Drawing
import java.util.List;        // List of rocks

/**
 * A seesaw (letter 'S' in the map marks the middle of it): a long wooden plank on a stone pivot.
 *
 * Rule (easy to remember):
 *   - the side with MORE weight goes down (a player = 1 weight, a rock = 1 weight)
 *   - if both sides have the SAME weight, the seesaw stays where it is
 *   - if nobody is on it, it goes back to flat
 *
 * Nobody can walk under the plank (or through the pivot): you have to jump on it or walk up the low end.
 *
 * How it is used: one player (or a rock) holds one side down, so the other end is high up.
 * The other player walks up the plank and jumps from the high end to a ledge
 * that is too high to reach from the floor.
 */
public class Seesaw {

    public static final int HALF_LENGTH = 96;                      // Half of the plank: 3 tiles
    private static final int PIVOT_HEIGHT = 40;                    // Height of the middle of the plank above the floor
    private static final double MAX_ANGLE = Math.asin((double) PIVOT_HEIGHT / HALF_LENGTH); // Tilt where the low end touches the floor
    private static final double SPEED = 0.05;                      // How fast it tilts (radians per frame)
    private static final int STEP_UP = 10;                         // A body this little below the plank can still walk onto it

    private final double pivotX;                                   // Middle of the plank (x)
    private final double pivotY;                                   // Top of the plank in the middle (y)
    private final double floorY;                                   // Floor under the seesaw
    private double angle;                                          // 0 = flat, negative = left end down, positive = right end down

    // tileX, tileY = top-left corner of the map tile that holds the 'S'
    public Seesaw(int tileX, int tileY) {
        pivotX = tileX + Level.TILE / 2.0;                         // Middle of the tile
        floorY = tileY + Level.TILE;                               // The floor is under this tile
        pivotY = floorY - PIVOT_HEIGHT;                            // The plank is 40 px above the floor
    }

    // Height of the top of the plank at position xPos, or NaN if xPos is not above the plank
    public double surfaceY(double xPos) {
        double halfWidth = HALF_LENGTH * Math.cos(angle);          // A tilted plank covers a little less width
        if (Math.abs(xPos - pivotX) > halfWidth) {
            return Double.NaN;                                     // Not above the plank
        }
        return pivotY + (xPos - pivotX) * Math.tan(angle);         // Straight line through the pivot
    }

    // Is a body (a player or a rock) in the space UNDER the plank? Nobody may walk in there,
    // so players can not walk through the stone pivot: they have to go over the plank.
    // We look at the point of the body that is closest to the pivot.
    public boolean isUnder(double bodyX, double bodyY, double width, double height) {
        double nearest = Math.max(bodyX, Math.min(pivotX, bodyX + width)); // Point of the body closest to the middle
        double surface = surfaceY(nearest);                        // Plank height there
        if (Double.isNaN(surface)) {
            return false;                                          // The body is not below the plank at all
        }
        return bodyY + height > surface + STEP_UP;                 // Feet clearly below the plank = under it
    }

    // A move from oldX to newX is not allowed if it goes (deeper) under the plank
    public boolean blocksMove(double oldX, double newX, double bodyY, double width, double height) {
        if (!isUnder(newX, bodyY, width, height)) {
            return false;                                          // Not under the plank after the move: fine
        }
        boolean wasUnder = isUnder(oldX, bodyY, width, height);
        boolean towardsMiddle = Math.abs(newX + width / 2 - pivotX) < Math.abs(oldX + width / 2 - pivotX);
        return !wasUnder || towardsMiddle;                         // Walking in, or walking deeper in: blocked
    }

    // Called every frame: count the weight on each side and tilt the plank
    public void update(Player player1, Player player2, List<Rock> rocks) {
        int left = 0;                                              // Weight on the left half
        int right = 0;                                             // Weight on the right half
        for (Player player : new Player[]{player1, player2}) {
            if (player.getStandingOn() == this) {                  // This player stands on this seesaw
                if (player.getCenterX() < pivotX) {
                    left++;
                } else {
                    right++;
                }
            }
        }
        for (Rock rock : rocks) {
            if (rock.getStandingOn() == this) {                    // This rock lies on this seesaw
                if (rock.getCenterX() < pivotX) {
                    left++;
                } else {
                    right++;
                }
            }
        }
        double target;                                             // The angle the plank wants to reach
        if (left == 0 && right == 0) {
            target = 0;                                            // Nobody on it: back to flat
        } else if (left > right) {
            target = -MAX_ANGLE;                                   // Left is heavier: left end down
        } else if (right > left) {
            target = MAX_ANGLE;                                    // Right is heavier: right end down
        } else {
            target = angle;                                        // Same weight: stay where it is
        }
        if (angle < target) {                                      // Turn a little towards the target
            angle = Math.min(target, angle + SPEED);
        } else if (angle > target) {
            angle = Math.max(target, angle - SPEED);
        }
    }

    // Draws the stone pivot and the tilted wooden plank
    public void draw(Graphics2D g) {
        g.setColor(new Color(130, 122, 110));                      // Stone pivot (triangle)
        g.fillPolygon(new int[]{(int) pivotX - 16, (int) pivotX + 16, (int) pivotX},
                new int[]{(int) floorY, (int) floorY, (int) pivotY + 6}, 3);
        g.setColor(new Color(80, 74, 66));
        g.drawPolygon(new int[]{(int) pivotX - 16, (int) pivotX + 16, (int) pivotX},
                new int[]{(int) floorY, (int) floorY, (int) pivotY + 6}, 3);

        Graphics2D plank = (Graphics2D) g.create();                // Separate drawing object for rotating
        plank.translate(pivotX, pivotY);                           // Turn around the middle of the plank
        plank.rotate(angle);
        plank.setColor(new Color(150, 95, 45));                    // Wood
        plank.fillRect(-HALF_LENGTH, 0, 2 * HALF_LENGTH, 9);
        plank.setColor(new Color(95, 58, 25));                     // Dark wood lines between the boards
        for (int bx = -HALF_LENGTH + 24; bx < HALF_LENGTH; bx += 24) {
            plank.drawLine(bx, 1, bx, 8);
        }
        plank.setStroke(new BasicStroke(2));
        plank.drawRect(-HALF_LENGTH, 0, 2 * HALF_LENGTH, 9);       // Outline
        plank.setColor(new Color(200, 200, 210));                  // Metal ends
        plank.fillRect(-HALF_LENGTH, 0, 5, 9);
        plank.fillRect(HALF_LENGTH - 5, 0, 5, 9);
        plank.setColor(new Color(60, 55, 50));                     // Bolt in the middle
        plank.fillOval(-4, 1, 8, 8);
        plank.dispose();
    }
}
