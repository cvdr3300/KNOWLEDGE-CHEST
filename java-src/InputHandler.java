import java.awt.event.KeyAdapter;  // Base class for listening to the keyboard
import java.awt.event.KeyEvent;    // Information about a key press (which key, when...)
import java.util.HashSet;          // A set implementation (no duplicates, fast lookup)
import java.util.Set;              // The Set interface

/**
 * Keeps track of the keyboard.
 *
 * Week 2: remembers which keys are HELD DOWN (for walking and jumping).
 *         Two players press keys at the same time, so instead of moving the character
 *         inside keyPressed(), the game loop asks "is this key held right now?" 60 times a second.
 * Week 4: also remembers which keys were JUST PRESSED in this frame
 *         (for one-time actions: opening a chest, choosing an answer, pressing ENTER).
 *         Holding a key down counts as only ONE press.
 */
public class InputHandler extends KeyAdapter {

    private final Set<Integer> pressedKeys = new HashSet<>();      // Keys held down right now
    private final Set<Integer> justPressedKeys = new HashSet<>();  // Keys that went down since the last frame

    @Override
    public void keyPressed(KeyEvent e) {
        int code = e.getKeyCode();                 // Which key?
        if (pressedKeys.add(code)) {               // add() returns false if the key was already held (auto-repeat)
            justPressedKeys.add(code);             // A real new press: remember it for this frame
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        pressedKeys.remove(e.getKeyCode());        // A key went up: forget it
    }

    // Returns true if the given key (e.g. KeyEvent.VK_LEFT) is held down right now
    public boolean isPressed(int keyCode) {
        return pressedKeys.contains(keyCode);      // Look the key up in the set
    }

    // Returns true only in the frame right after the key went down
    public boolean wasJustPressed(int keyCode) {
        return justPressedKeys.contains(keyCode);
    }

    // Called by the game loop at the end of every frame: "just pressed" only lasts one frame
    public void endFrame() {
        justPressedKeys.clear();
    }

    // Forgets every key. Called when the window loses focus, otherwise a key could get "stuck"
    // (if a key is released while another window is active, we never receive keyReleased)
    public void releaseAll() {
        pressedKeys.clear();
        justPressedKeys.clear();
    }

    // Short name of a key for the screen: arrows become ←↑→↓, letters stay letters (e.g. "W")
    public static String keyName(int keyCode) {
        switch (keyCode) {
            case KeyEvent.VK_LEFT:  return "←";
            case KeyEvent.VK_RIGHT: return "→";
            case KeyEvent.VK_UP:    return "↑";
            case KeyEvent.VK_DOWN:  return "↓";
            default:                return KeyEvent.getKeyText(keyCode); // "W", "A", "S", "D", ...
        }
    }
}
