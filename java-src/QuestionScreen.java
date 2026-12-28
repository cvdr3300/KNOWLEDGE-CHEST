import java.awt.BasicStroke;   // Line thickness
import java.awt.Color;         // Colours
import java.awt.Font;          // Fonts
import java.awt.FontMetrics;   // Measures text width
import java.awt.Graphics2D;    // Drawing
import java.util.ArrayList;    // List of text lines
import java.util.List;         // List interface

/**
 * Week 4: the chest question screen.
 *
 * It remembers which question is shown, WHICH PLAYER opened the chest (that player answers
 * with their own keys), which option is selected, and whether the answer was correct.
 *   Player 1: ↑ ↓ choose, → answer / continue
 *   Player 2: W S choose, D answer / continue
 */
public class QuestionScreen {

    private final Question question;   // The question being asked
    private final Player player;       // The player who opened the chest and answers
    private final Chest chest;         // The chest that will open on a correct answer
    private int selected;              // Selected option (0 = A ... 3 = D)
    private boolean answered;          // Has the player answered yet?
    private boolean correct;           // Was the answer correct?

    // Constructor: a new question screen for this question, player and chest
    public QuestionScreen(Question question, Player player, Chest chest) {
        this.question = question;
        this.player = player;
        this.chest = chest;
    }

    // Moves the selection one option up (from A it jumps to D)
    public void moveUp() {
        int count = question.getOptions().length;
        selected = (selected + count - 1) % count;
    }

    // Moves the selection one option down (from D it jumps to A)
    public void moveDown() {
        selected = (selected + 1) % question.getOptions().length;
    }

    // Answers with the selected option; returns true if it was correct
    public boolean answer() {
        answered = true;                               // No more changes after this
        correct = question.isCorrect(selected);        // Check the answer
        return correct;
    }

    public boolean isAnswered() { return answered; }  // Answered yet?
    public boolean isCorrect() { return correct; }    // Correct answer?
    public Player getPlayer() { return player; }      // Who answers
    public Chest getChest() { return chest; }         // Which chest

    // Draws the dark overlay, the question box, the options and the hints
    public void draw(Graphics2D g, int screenWidth, int screenHeight) {
        g.setColor(new Color(0, 0, 0, 160));                       // Darken the game behind the box
        g.fillRect(0, 0, screenWidth, screenHeight);

        Font questionFont = new Font("SansSerif", Font.BOLD, 21);  // Font of the question
        g.setFont(questionFont);
        int boxWidth = 740;                                        // Box width
        List<String> lines = wrap(question.getText(), g.getFontMetrics(), boxWidth - 60); // Long questions on several lines
        int optionCount = question.getOptions().length;
        int boxHeight = 104 + lines.size() * 28 + optionCount * 52 + 70; // Box grows with the question
        int boxX = (screenWidth - boxWidth) / 2;                   // Centred horizontally
        int boxY = (screenHeight - boxHeight) / 2;                 // Centred vertically

        g.setColor(new Color(250, 246, 236));                      // Light paper colour
        g.fillRoundRect(boxX, boxY, boxWidth, boxHeight, 24, 24);
        g.setColor(new Color(150, 105, 50));                       // Brown border
        g.setStroke(new BasicStroke(4));
        g.drawRoundRect(boxX, boxY, boxWidth, boxHeight, 24, 24);
        g.setStroke(new BasicStroke(1));

        g.setFont(new Font("SansSerif", Font.BOLD, 17));           // Title
        g.setColor(new Color(150, 90, 40));
        drawCentered(g, "CHEST QUESTION", screenWidth, boxY + 32);
        g.setFont(new Font("SansSerif", Font.BOLD, 14));           // Who answers, in the player's colour
        g.setColor(player.getColor().darker());
        drawCentered(g, (player.getName().equals("P1") ? "Player 1" : "Player 2") + " opened the chest and answers", screenWidth, boxY + 54);

        g.setFont(questionFont);                                   // The question
        g.setColor(new Color(30, 30, 40));
        int y = boxY + 88;
        for (String line : lines) {
            drawCentered(g, line, screenWidth, y);
            y += 28;
        }
        y += 4;

        String[] options = question.getOptions();
        for (int i = 0; i < options.length; i++) {               // Every option
            int optionX = boxX + 40;
            int optionWidth = boxWidth - 80;
            int optionHeight = 42;
            Color fill = new Color(238, 236, 230);                 // Normal option
            if (!answered && i == selected) {
                fill = new Color(255, 222, 120);                   // Selected: yellow
            } else if (answered && question.isCorrect(i)) {
                fill = new Color(140, 215, 140);                   // After answering: correct option green
            } else if (answered && i == selected) {
                fill = new Color(235, 130, 130);                   // After answering: wrong choice red
            }
            g.setColor(fill);
            g.fillRoundRect(optionX, y, optionWidth, optionHeight, 12, 12);
            boolean isSelected = (i == selected);
            g.setColor(isSelected ? new Color(60, 60, 60) : new Color(180, 175, 165)); // Selected = dark thick border
            g.setStroke(new BasicStroke(isSelected ? 3 : 1));
            g.drawRoundRect(optionX, y, optionWidth, optionHeight, 12, 12);
            g.setStroke(new BasicStroke(1));
            g.setColor(new Color(30, 30, 40));
            g.setFont(new Font("SansSerif", Font.BOLD, 17));
            g.drawString((char) ('A' + i) + ")  " + options[i], optionX + 18, y + 27); // "A)  text"
            y += optionHeight + 10;
        }

        String up = InputHandler.keyName(player.getJumpKey());     // ↑ or W
        String down = InputHandler.keyName(player.getActionKey()); // ↓ or S
        String confirm = InputHandler.keyName(player.getRightKey()); // → or D
        int bottom = boxY + boxHeight;
        if (!answered) {                                           // Still choosing
            g.setFont(new Font("SansSerif", Font.BOLD, 14));
            g.setColor(new Color(90, 90, 100));
            drawCentered(g, up + " " + down + " : choose          " + confirm + " : answer", screenWidth, bottom - 26);
        } else {                                                   // Answered: show the result
            g.setFont(new Font("SansSerif", Font.BOLD, 17));
            if (correct) {
                g.setColor(new Color(30, 140, 50));
                drawCentered(g, "CORRECT! The chest is open: +1 key", screenWidth, bottom - 46);
            } else {
                g.setColor(new Color(190, 40, 40));
                drawCentered(g, "WRONG! -1 life.  Correct answer: " + question.getCorrectAnswer(), screenWidth, bottom - 46);
            }
            g.setFont(new Font("SansSerif", Font.BOLD, 14));
            g.setColor(new Color(90, 90, 100));
            drawCentered(g, confirm + " : continue", screenWidth, bottom - 20);
        }
    }

    // Writes text in the middle of the screen
    private static void drawCentered(Graphics2D g, String text, int screenWidth, int y) {
        int width = g.getFontMetrics().stringWidth(text);
        g.drawString(text, (screenWidth - width) / 2, y);
    }

    // Splits a long text into lines that fit into maxWidth pixels
    private static List<String> wrap(String text, FontMetrics metrics, int maxWidth) {
        List<String> lines = new ArrayList<>();
        String line = "";
        for (String word : text.split(" ")) {                      // Word by word
            String tryLine = line.isEmpty() ? word : line + " " + word;
            if (metrics.stringWidth(tryLine) > maxWidth && !line.isEmpty()) { // Too long: start a new line
                lines.add(line);
                line = word;
            } else {
                line = tryLine;
            }
        }
        if (!line.isEmpty()) {
            lines.add(line);
        }
        return lines;
    }
}
