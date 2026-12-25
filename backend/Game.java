import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;

public class Game {

    private final List<String> wordEntries;
    private final Random random;

    private String secretWord;
    private String hint;
    private int wrongGuesses;
    private int maxWrongGuesses;
    private List<Character> revealedLetters;
    private HashSet<Character> guessedLetters;
    private List<Character> guessOrder;
    private boolean gameOver;
    private boolean won;
    private String message;

    public Game() throws IOException {
        this.wordEntries = new ArrayList<>();
        this.random = new Random();
        this.revealedLetters = new ArrayList<>();
        this.guessedLetters = new HashSet<>();
        this.guessOrder = new ArrayList<>();

        loadWordsFromFile();
        startNewGame();
    }

    // Works whether launched from backend/ or project root
    private File resolveWordsFile() throws IOException {
        File inCurrentDir = new File("words.txt");
        if (inCurrentDir.exists() && inCurrentDir.isFile()) {
            return inCurrentDir;
        }

        File inBackendDir = new File("backend", "words.txt");
        if (inBackendDir.exists() && inBackendDir.isFile()) {
            return inBackendDir;
        }

        throw new IOException("Could not find words.txt in the current folder or backend/ folder.");
    }

    private void loadWordsFromFile() throws IOException {
        File wordsFile = resolveWordsFile();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(wordsFile), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.trim().isEmpty() && line.contains("|")) {
                    wordEntries.add(line.trim());
                }
            }
        }

        if (wordEntries.isEmpty()) {
            throw new IOException("words.txt is empty or does not contain valid word|hint entries.");
        }
    }

    public synchronized void startNewGame() {
        int randomIndex = random.nextInt(wordEntries.size());
        String selectedLine = wordEntries.get(randomIndex);

        // Expected format in words.txt: "1. apple|A fruit that keeps the doctor away"
        String[] parts = selectedLine.split("\\|", 2);
        String rawWordPart = parts[0].trim();
        int dotIndex = rawWordPart.indexOf('.');

        if (dotIndex != -1) {
            this.secretWord = rawWordPart.substring(dotIndex + 1).trim().toLowerCase();
        } else {
            this.secretWord = rawWordPart.toLowerCase();
        }

        this.hint = (parts.length > 1) ? parts[1].trim() : "No hint available";

        // Max wrong guesses equals the length of the selected word
        this.wrongGuesses = 0;
        this.maxWrongGuesses = this.secretWord.length();

        this.revealedLetters = new ArrayList<>();
        for (int i = 0; i < this.secretWord.length(); i++) {
            this.revealedLetters.add('_');
        }

        this.guessedLetters = new HashSet<>();
        this.guessOrder = new ArrayList<>();
        this.gameOver = false;
        this.won = false;
        this.message = "New game started! Pick a letter to begin.";
    }

    public synchronized void guessLetter(char letter) {
        if (gameOver) {
            message = "This round is already over. Click New Game to play again!";
            return;
        }

        char guess = Character.toLowerCase(letter);

        if (guess < 'a' || guess > 'z') {
            message = "Please enter only alphabet letters (A-Z).";
            return;
        }

        if (guessedLetters.contains(guess)) {
            message = "You already guessed '" + Character.toUpperCase(guess) + "'. Try a different letter!";
            return;
        }

        guessedLetters.add(guess);
        guessOrder.add(guess);

        if (secretWord.indexOf(guess) >= 0) {
            for (int i = 0; i < secretWord.length(); i++) {
                if (secretWord.charAt(i) == guess) {
                    revealedLetters.set(i, guess);
                }
            }

            if (isWordComplete()) {
                won = true;
                gameOver = true;
                message = "Congratulations! You saved the stickman and guessed the word!";
            } else {
                message = "Nice! '" + Character.toUpperCase(guess) + "' is in the word.";
            }
        } else {
            wrongGuesses++;

            if (wrongGuesses >= maxWrongGuesses) {
                won = false;
                gameOver = true;
                message = "Game Over! You ran out of attempts.";
            } else {
                message = "Oops! '" + Character.toUpperCase(guess) + "' is not in the word.";
            }
        }
    }

    public synchronized String getMaskedWord() {
        StringBuilder builder = new StringBuilder();
        for (char ch : revealedLetters) {
            builder.append(ch);
        }
        return builder.toString();
    }

    public synchronized boolean isWordComplete() {
        return !revealedLetters.contains('_');
    }

    public synchronized String getGameStatus() {
        if (!gameOver) {
            return "IN_PROGRESS";
        }
        return won ? "WON" : "LOST";
    }

    public synchronized String getHint() {
        return hint;
    }

    public synchronized int getWordLength() {
        return secretWord.length();
    }

    public synchronized int getWrongGuesses() {
        return wrongGuesses;
    }

    public synchronized int getMaxWrongGuesses() {
        return maxWrongGuesses;
    }

    public synchronized List<Character> getGuessedLetters() {
        return new ArrayList<>(guessOrder);
    }

    public synchronized boolean isGameOver() {
        return gameOver;
    }

    public synchronized boolean isWon() {
        return won;
    }

    public synchronized String getMessage() {
        return message;
    }

    // Never expose the secret word before the game ends
    public synchronized String getAnswer() {
        if (!gameOver) {
            return null;
        }
        return secretWord;
    }
}
