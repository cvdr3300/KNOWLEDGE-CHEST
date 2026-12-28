import javax.swing.JFrame;          // The game window
import javax.swing.SwingUtilities;  // Runs Swing code on the correct thread (the Event Dispatch Thread)
import java.awt.Dimension;          // Window size
import java.awt.GraphicsDevice;     // The screen (monitor)
import java.awt.GraphicsEnvironment; // All screens of the computer
import java.awt.Rectangle;          // Screen area

/**
 * Entry point of the program.
 * Week 2 task: set up the JFrame (window) and put the GamePanel inside it.
 * New: the game starts in FULL SCREEN, so it fits any computer screen.
 *      The GamePanel stretches the game to the screen size; F11 switches to a normal window and back.
 */
public class Main {

    private static JFrame window;           // The game window
    private static GamePanel panel;         // The panel that draws and runs the game
    private static boolean fullScreen;      // Is the game in full screen right now?

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {                          // All Swing objects must be created on the EDT
            window = new JFrame("Knowledge Chests");                // Create the window with its title
            panel = new GamePanel();                                // Create the panel that draws and runs the game
            window.add(panel);                                      // Put the panel inside the window
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);  // Closing the window ends the program
            setFullScreen(true);                                    // Start in full screen
            panel.start();                                          // Start the game loop
        });
    }

    // F11 in the game: full screen -> window, window -> full screen
    public static void toggleFullScreen() {
        if (window != null) {
            setFullScreen(!fullScreen);
        }
    }

    // full = true : no title bar and no border, the window covers the whole screen
    // full = false: a normal window with a border that fits on the screen (it can be resized)
    private static void setFullScreen(boolean full) {
        fullScreen = full;
        GraphicsDevice screen = window.getGraphicsConfiguration().getDevice(); // The screen the window is on
        if (screen.getFullScreenWindow() == window) {
            screen.setFullScreenWindow(null);                       // Leave full screen mode first
        }
        window.dispose();                                           // The border can only be changed while the window is hidden
        window.setUndecorated(full);                                // Full screen = no title bar
        window.setResizable(!full);                                 // A normal window may be resized

        if (full) {
            Rectangle wholeScreen = screen.getDefaultConfiguration().getBounds();
            window.setBounds(wholeScreen);                          // As big as the screen
            window.setVisible(true);
            if (screen.isFullScreenSupported()) {
                screen.setFullScreenWindow(window);                 // Real full screen (also covers the taskbar)
            }
        } else {
            Rectangle usable = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds(); // Screen without the taskbar
            double scale = Math.min(usable.width * 0.85 / GamePanel.GAME_WIDTH,     // 85 % of the screen,
                                    usable.height * 0.85 / GamePanel.GAME_HEIGHT);  // same shape as the game
            panel.setPreferredSize(new Dimension((int) (GamePanel.GAME_WIDTH * scale), (int) (GamePanel.GAME_HEIGHT * scale)));
            window.pack();                                          // Window = panel + border
            window.setLocationRelativeTo(null);                     // In the middle of the screen
            window.setVisible(true);
        }
        window.toFront();
        panel.requestFocusInWindow();                               // Keyboard input goes to the game
    }
}
