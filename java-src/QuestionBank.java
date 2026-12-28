import java.util.ArrayList;    // Lists of questions
import java.util.Collections;  // shuffle()
import java.util.List;         // List interface
import java.util.Random;       // Random numbers

/**
 * Week 4: all religious-knowledge questions of the game (37 questions).
 *
 * TO ADD A QUESTION: copy one of the add(...) lines.
 * The FIRST answer is always the CORRECT one; the game shuffles the options itself.
 * No question is asked twice until all questions have been asked.
 */
public class QuestionBank {

    private final List<Question> allQuestions = new ArrayList<>();   // Every question
    private final List<Question> remaining = new ArrayList<>();      // Questions not asked yet in this round
    private final Random random = new Random();                      // For random order

    // Constructor: fills the bank.        Question                                                         CORRECT                    wrong 1                    wrong 2                     wrong 3
    public QuestionBank() {
        add("How many surahs are there in the Qur'an?",                                                    "114",                      "110",                     "120",                      "99");
        add("Into how many juz (parts) is the Qur'an divided?",                                            "30",                       "20",                      "40",                       "114");
        add("How many pillars of faith (iman) are there?",                                                 "6",                        "5",                       "4",                        "7");
        add("How many pillars of Islam are there?",                                                        "5",                        "6",                       "4",                        "3");
        add("How many daily prayers do Muslims perform?",                                                  "5",                        "3",                       "4",                        "6");
        add("What is the first surah of the Qur'an?",                                                      "Al-Fatiha",                "Al-Baqarah",              "Al-Ikhlas",                "An-Nas");
        add("What is the longest surah of the Qur'an?",                                                    "Al-Baqarah",               "Al-Fatiha",               "Ya-Sin",                   "Al-Mulk");
        add("What is the last surah of the Qur'an?",                                                       "An-Nas",                   "Al-Falaq",                "Al-Ikhlas",                "Al-Fatiha");
        add("What is the shortest surah of the Qur'an?",                                                   "Al-Kawthar",               "Al-Ikhlas",               "Al-Fatiha",                "An-Nas");
        add("In which language was the Qur'an revealed?",                                                  "Arabic",                   "Persian",                 "Turkish",                  "Hebrew");
        add("In which city was Prophet Muhammad (pbuh) born?",                                             "Mecca",                    "Medina",                  "Jerusalem",                "Taif");
        add("What is the Prophet's migration from Mecca to Medina called?",                                "Hijrah",                   "Mi'raj",                  "Conquest",                 "Revelation");
        add("In which year did the Hijrah take place?",                                                    "622",                      "610",                     "632",                      "571");
        add("In which cave did the first revelation come?",                                                "Hira",                     "Thawr",                   "Kahf",                     "Uhud");
        add("The first revealed verses begin with the command \"Read!\". Which surah are they in?",        "Al-Alaq",                  "Al-Fatiha",               "Al-Baqarah",               "Al-Kawthar");
        add("Which angel brought the revelation to the prophets?",                                         "Jibril (Gabriel)",         "Mikail",                  "Israfil",                  "Azrail");
        add("Which angel will blow the trumpet (Sur) on the Day of Judgment?",                            "Israfil",                  "Jibril",                  "Mikail",                   "Azrail");
        add("Which obligatory act of worship is performed during Ramadan?",                                "Fasting",                  "Hajj",                    "Sacrifice (Qurban)",       "Zakat");
        add("In which city is the Kaaba?",                                                                 "Mecca",                    "Medina",                  "Jerusalem",                "Damascus");
        add("In which city is Masjid al-Aqsa?",                                                            "Jerusalem",                "Mecca",                   "Medina",                   "Damascus");
        add("What was the first qibla (prayer direction) of the Muslims?",                                "Masjid al-Aqsa",           "The Kaaba",               "Masjid an-Nabawi",         "Quba Mosque");
        add("In which city is the grave of the Prophet?",                                                  "Medina",                   "Mecca",                   "Jerusalem",                "Taif");
        add("What was the name of the Prophet's mother?",                                                  "Amina",                    "Khadijah",                "Halimah",                  "Fatimah");
        add("What was the name of the Prophet's father?",                                                  "Abdullah",                 "Abd al-Muttalib",         "Abu Talib",                "Hamza");
        add("What was the name of the Prophet's grandfather?",                                             "Abd al-Muttalib",          "Abu Talib",               "Abdullah",                 "Hamza");
        add("Who was the Prophet's wet nurse?",                                                            "Halimah",                  "Amina",                   "Khadijah",                 "Aisha");
        add("Who was the first woman to believe in the Prophet?",                                          "Khadijah",                 "Aisha",                   "Fatimah",                  "Zaynab");
        add("Which of these is one of the pillars of Islam?",                                              "Giving zakat",             "Believing in angels",     "Believing in holy books",  "Believing in the Hereafter");
        add("Which of these is one of the pillars of faith?",                                              "Believing in angels",      "Praying",                 "Fasting",                  "Going on Hajj");
        add("Which holy book was revealed to Prophet Musa (Moses)?",                                       "Torah (Tawrat)",           "Psalms (Zabur)",          "Gospel (Injil)",           "Qur'an");
        add("Which holy book was revealed to Prophet Dawud (David)?",                                      "Psalms (Zabur)",           "Torah (Tawrat)",          "Gospel (Injil)",           "Qur'an");
        add("Which holy book was revealed to Prophet Isa (Jesus)?",                                        "Gospel (Injil)",           "Torah (Tawrat)",          "Psalms (Zabur)",           "Qur'an");
        add("Which cleansing is done instead of wudu when there is no water?",                             "Tayammum",                 "Ghusl",                   "Masah",                    "Istinja");
        add("What do we call a person who has memorized the whole Qur'an?",                                "Hafiz",                    "Imam",                    "Muezzin",                  "Khatib");
        add("What do we call the person who recites the adhan (call to prayer)?",                         "Muezzin",                  "Imam",                    "Hafiz",                    "Preacher");
        add("What is the charity given to the needy before Eid al-Fitr called?",                          "Fitrah (Zakat al-Fitr)",   "Zakat",                   "Qurban",                   "Ushr");
        add("Which surah begins with \"Qul huwa Allahu ahad\" and tells about the oneness of Allah?",      "Al-Ikhlas",                "Al-Falaq",                "An-Nas",                   "Al-Kafirun");
    }

    // Adds a question. The first answer is the correct one.
    private void add(String text, String correct, String wrong1, String wrong2, String wrong3) {
        String[] options = {correct, wrong1, wrong2, wrong3};   // Correct answer at position 0
        allQuestions.add(new Question(text, options, 0));
    }

    // Gives a random question that was not asked yet (with shuffled options)
    public Question next() {
        if (remaining.isEmpty()) {                     // Every question was asked
            remaining.addAll(allQuestions);            // Start a new round with all questions
            Collections.shuffle(remaining, random);    // in a random order
        }
        Question question = remaining.remove(remaining.size() - 1); // Take the last one
        return question.shuffledCopy(random);          // Shuffle its options
    }

    // How many questions are in the bank
    public int size() {
        return allQuestions.size();
    }
}
