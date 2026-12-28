import java.util.ArrayList;    // List used to shuffle the options
import java.util.Collections;  // shuffle()
import java.util.List;         // List interface
import java.util.Random;       // Random numbers

/**
 * Week 4: one multiple-choice question with 4 options.
 */
public class Question {

    private final String text;          // The question itself
    private final String[] options;     // The answer options (A, B, C, D)
    private final int correctIndex;     // Position of the correct option (0 = A, 1 = B, 2 = C, 3 = D)

    // Constructor: saves the question, its options and which option is correct
    public Question(String text, String[] options, int correctIndex) {
        this.text = text;
        this.options = options;
        this.correctIndex = correctIndex;
    }

    public String getText() { return text; }                         // The question text
    public String[] getOptions() { return options; }                 // The options
    public String getCorrectAnswer() { return options[correctIndex]; } // Text of the correct option

    // Is the option at this position the correct one?
    public boolean isCorrect(int optionIndex) {
        return optionIndex == correctIndex;
    }

    // Returns a NEW question with the options in a random order,
    // so the correct answer is not always at the same letter
    public Question shuffledCopy(Random random) {
        List<Integer> order = new ArrayList<>();               // Old positions: [0, 1, 2, 3]
        for (int i = 0; i < options.length; i++) {
            order.add(i);
        }
        Collections.shuffle(order, random);                    // Mix them, e.g. [2, 0, 3, 1]
        String[] newOptions = new String[options.length];      // Options in the new order
        int newCorrectIndex = 0;                               // Where the correct answer ends up
        for (int newPos = 0; newPos < order.size(); newPos++) {
            int oldPos = order.get(newPos);                    // Which old option goes to this new place
            newOptions[newPos] = options[oldPos];              // Copy it
            if (oldPos == correctIndex) {                      // Was it the correct one?
                newCorrectIndex = newPos;                      // Remember its new place
            }
        }
        return new Question(text, newOptions, newCorrectIndex);
    }
}
