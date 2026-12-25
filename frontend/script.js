const API_URL = "http://localhost:8080/api";
const TOTAL_PARTS = 10;

const el = (id) => document.getElementById(id);

const keyboardEl = el("keyboard");
const resultModal = el("result-modal");
const errorBanner = el("error-banner");

let busy = false;
let gameOver = false;
let guessed = new Set();

document.addEventListener("DOMContentLoaded", () => {
    buildKeyboard();
    el("new-game-btn").addEventListener("click", startNewGame);
    el("retry-btn").addEventListener("click", startNewGame);
    el("play-again-btn").addEventListener("click", startNewGame);
    el("view-board-btn").addEventListener("click", () => resultModal.classList.add("hidden"));

    document.addEventListener("keydown", (event) => {
        if (event.ctrlKey || event.metaKey || event.altKey) return;
        const letter = event.key.toLowerCase();
        if (letter.length === 1 && letter >= "a" && letter <= "z") {
            sendGuess(letter);
        }
    });

    startNewGame();
});

function buildKeyboard() {
    for (const letter of "ABCDEFGHIJKLMNOPQRSTUVWXYZ") {
        const btn = document.createElement("button");
        btn.type = "button";
        btn.className = "key";
        btn.textContent = letter;
        btn.dataset.letter = letter.toLowerCase();
        btn.addEventListener("click", () => sendGuess(btn.dataset.letter));
        keyboardEl.appendChild(btn);
    }
}

async function startNewGame() {
    if (busy) return;
    setBusy(true);
    errorBanner.classList.add("hidden");
    resultModal.classList.add("hidden");

    try {
        const res = await fetch(API_URL + "/new-game", { method: "POST" });
        const data = await readJson(res);
        renderGame(data);
    } catch (err) {
        showError("Could not connect to the Java backend. Make sure Main.java is running on port 8080.");
    } finally {
        setBusy(false);
    }
}

async function sendGuess(letter) {
    if (busy || gameOver || guessed.has(letter)) return;
    setBusy(true);
    errorBanner.classList.add("hidden");

    try {
        const res = await fetch(API_URL + "/guess", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ letter })
        });
        const data = await readJson(res);
        renderGame(data);
    } catch (err) {
        showError("Failed to reach the Java backend. Check if the server is still running.");
    } finally {
        setBusy(false);
    }
}

async function readJson(response) {
    const data = await response.json();
    if (!response.ok) throw new Error(data.error || "Request failed");
    return data;
}

function renderGame(state) {
    gameOver = state.gameOver;
    guessed = new Set(state.guessedLetters || []);

    el("status-message").textContent = state.message;
    const badge = el("status-badge");
    badge.className = "status-tag" + (state.gameOver ? (state.won ? " won" : " lost") : "");
    badge.textContent = !state.gameOver ? "In progress" : state.won ? "You won" : "Game over";

    el("hint-text").textContent = state.hint;
    el("word-length-badge").textContent = state.wordLength + " letters";

    const slots = el("word-slots");
    slots.innerHTML = "";
    for (let i = 0; i < state.maskedWord.length; i++) {
        const box = document.createElement("span");
        const ch = state.maskedWord[i];
        if (ch !== "_") {
            box.className = "slot";
            box.textContent = ch.toUpperCase();
        } else if (state.gameOver && state.answer) {
            box.className = "slot missed";
            box.textContent = state.answer[i].toUpperCase();
        } else {
            box.className = "slot empty";
            box.textContent = "_";
        }
        slots.appendChild(box);
    }

    const left = Math.max(0, state.maxWrongGuesses - state.wrongGuesses);
    const percent = state.maxWrongGuesses > 0 ? (left / state.maxWrongGuesses) * 100 : 0;
    el("wrong-counter").textContent = state.wrongGuesses + " / " + state.maxWrongGuesses;
    el("remaining-attempts").textContent = left;
    const bar = el("attempts-bar");
    bar.style.width = percent + "%";
    bar.classList.toggle("low", percent <= 35);

    // Scale wrong guesses to the 10 SVG parts for any word length
    let show = 0;
    if (state.wrongGuesses > 0) {
        show = state.wrongGuesses >= state.maxWrongGuesses
            ? TOTAL_PARTS
            : Math.ceil((state.wrongGuesses / state.maxWrongGuesses) * TOTAL_PARTS);
    }
    el("stage-indicator").textContent = show + " / " + TOTAL_PARTS;
    for (let i = 1; i <= TOTAL_PARTS; i++) {
        el("part-" + i).classList.toggle("visible", i <= show);
    }
    el("lost-face").classList.toggle("visible", state.gameOver && !state.won);

    for (const btn of keyboardEl.children) {
        const letter = btn.dataset.letter;
        const used = guessed.has(letter);
        btn.classList.toggle("correct", used && state.maskedWord.includes(letter));
        btn.classList.toggle("wrong", used && !state.maskedWord.includes(letter));
        btn.disabled = used || gameOver;
    }

    if (state.gameOver) {
        el("result-title").textContent = state.won ? "You won!" : "Game over";
        el("result-subtitle").textContent = state.won
            ? "Nice work guessing the word."
            : "Better luck next round.";
        el("answer-word").textContent = state.answer.toUpperCase();
        resultModal.classList.remove("hidden");
    } else {
        resultModal.classList.add("hidden");
    }
}

function setBusy(state) {
    busy = state;
    el("new-game-btn").disabled = state;
    el("loading-indicator").classList.toggle("hidden", !state);
}

function showError(message) {
    el("error-message").textContent = message;
    errorBanner.classList.remove("hidden");
}
