# Modern Hangman Game (Java + HTML/CSS/JavaScript)

A full-stack Hangman word-guessing game built with a **Java HTTP backend** (`com.sun.net.httpserver.HttpServer`) and a **dark-themed HTML, CSS, and Vanilla JavaScript frontend**. All core game rules—word selection, letter checking, duplicate prevention, and win/loss detection—run on the Java backend, while the browser handles the visual interface and communicates using the Fetch API.

---

## Features

- **1000 Words & Hints Database**: Uses `words.txt` with 300 words across animals, science, technology, food, sports, and everyday objects.
- **Pure Java Backend Server**: Built using Java's standard `HttpServer` (no Spring Boot or external libraries required).
- **Secure API Design**: The secret word (`answer`) stays `null` in API responses until the round ends.
- **Original Game Rules Preserved**:
  - Maximum wrong guesses equal the length of the chosen word.
  - Duplicate letter guesses are tracked with a `HashSet` and never penalize your remaining attempts.
- **Modern Dark Gaming UI**:
  - Progressive 10-stage SVG Hangman illustration with smooth animations.
  - Hint card, letter slots, wrong-guess counter, and remaining-attempts progress bar.
  - Interactive A–Z on-screen keyboard (green for correct, red for wrong, disabled after guessing).
  - Physical keyboard support (`A–Z` keys).
  - Win/Loss result modal with word reveal and instant **Play Again** without page refresh.
  - Responsive layout for desktop, tablet, and mobile.

---

## Technologies Used

### Backend
- **Java** (tested with JDK 26)
- **`com.sun.net.httpserver.HttpServer`** (built into the JDK)
- **JSON over HTTP** (REST API endpoints with CORS enabled)

### Frontend
- **HTML5**
- **CSS3** (Custom dark theme, Flexbox, CSS Grid, keyframe animations)
- **Vanilla JavaScript** (DOM manipulation + `fetch()` API)

---

## Project Folder Structure

```text
Hangman/
├── backend/
│   ├── Game.java       # Core Hangman logic (words, guesses, win/loss)
│   ├── Main.java       # HTTP server on port 8080 and API endpoints
│   └── words.txt       # 300 words and hints database
│
├── frontend/
│   ├── index.html      # Main game webpage structure
│   ├── style.css       # Dark gaming theme and responsive styles
│   ├── script.js       # Fetch API calls and UI updates
│   └── assets/
│       └── hangman-icon.svg
│
└── README.md           # Project documentation
```

---

## How to Run on Windows

### 1. Compile the Java Backend

Open Command Prompt (`cmd`) or PowerShell in the project folder (`Hangman`) and run:

```powershell
cd backend
javac Game.java Main.java
```

### 2. Start the Java Backend Server

From inside the `backend` folder, run:

```powershell
java Main
```

You should see:

```text
=========================================
  Hangman Java Backend Server Started!
  Listening on: http://localhost:8080
  Endpoints:
    POST /api/new-game
    POST /api/guess
    GET  /api/status
=========================================
```

Leave this terminal window open so the server keeps running.

### 3. Open the Frontend

You have two easy ways to open the game in your browser:

- **Option A (Simplest):** Double-click `frontend\index.html` in File Explorer to open it directly in Chrome/Edge.
- **Option B (Local Web Server):** Open a second terminal in the `frontend` folder and run:
  ```powershell
  cd frontend
  python -m http.server 5500
  ```
  Then open [http://localhost:5500](http://localhost:5500) in your browser.

---

## How the Frontend Communicates with the Backend

1. When `index.html` loads, `script.js` sends a `POST` request to `http://localhost:8080/api/new-game` using `fetch()`.
2. `Main.java` receives the request, calls `game.startNewGame()` in `Game.java`, and sends back a JSON response containing the `hint`, `maskedWord` (like `"_____"`), `wordLength`, and `maxWrongGuesses`.
3. When you click a letter button (or press a key `A–Z`), `script.js` sends a `POST` request to `http://localhost:8080/api/guess` with `{"letter": "a"}`.
4. `Game.java` checks if the letter is in the secret word, updates `maskedWord` or increments `wrongGuesses`, checks win/loss conditions, and returns the updated JSON state.
5. `script.js` reads the JSON response and updates the letter tiles, SVG stickman drawing, attempt counter, and keyboard colors.
6. CORS headers (`Access-Control-Allow-Origin: *`) in `Main.java` allow the browser to talk to `localhost:8080` smoothly during development.

---

## Example API Requests & Responses

### 1. Start a New Game (`POST /api/new-game`)

**PowerShell example:**
```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/new-game"
```

**Sample Response:**
```json
{
  "maskedWord": "_____",
  "hint": "A fruit that keeps the doctor away",
  "wordLength": 5,
  "wrongGuesses": 0,
  "maxWrongGuesses": 5,
  "guessedLetters": [],
  "gameOver": false,
  "won": false,
  "status": "IN_PROGRESS",
  "message": "New game started! Pick a letter to begin.",
  "answer": null
}
```

### 2. Guess a Letter (`POST /api/guess`)

**PowerShell example:**
```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/guess" -ContentType "application/json" -Body '{"letter": "a"}'
```

**Sample Response:**
```json
{
  "maskedWord": "a____",
  "hint": "A fruit that keeps the doctor away",
  "wordLength": 5,
  "wrongGuesses": 0,
  "maxWrongGuesses": 5,
  "guessedLetters": ["a"],
  "gameOver": false,
  "won": false,
  "status": "IN_PROGRESS",
  "message": "Nice! 'A' is in the word.",
  "answer": null
}
```

### 3. Get Current Game Status (`GET /api/status`)

**PowerShell example:**
```powershell
Invoke-RestMethod -Method Get -Uri "http://localhost:8080/api/status"
```

---

## Screenshots

> Add screenshots of your running game here!

- **Gameplay Screen (Dark Theme):** `<!-- ![Gameplay Screenshot](frontend/assets/gameplay-placeholder.png) -->`
- **Victory Screen:** `<!-- ![Win Screenshot](frontend/assets/win-placeholder.png) -->`
- **Game Over Screen:** `<!-- ![Loss Screenshot](frontend/assets/loss-placeholder.png) -->`
