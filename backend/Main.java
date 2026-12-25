import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class Main {

    private static final int PORT = 8080;

    public static void main(String[] args) {
        try {
            Game game = new Game();
            HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

            server.createContext("/api/new-game", new NewGameHandler(game));
            server.createContext("/api/guess", new GuessHandler(game));
            server.createContext("/api/status", new StatusHandler(game));
            server.createContext("/", new NotFoundHandler());

            server.setExecutor(null);
            server.start();

            System.out.println("=========================================");
            System.out.println("  Hangman Java Backend Server Started!");
            System.out.println("  Listening on: http://localhost:" + PORT);
            System.out.println("  Endpoints:");
            System.out.println("    POST /api/new-game");
            System.out.println("    POST /api/guess");
            System.out.println("    GET  /api/status");
            System.out.println("=========================================");
        } catch (IOException e) {
            System.err.println("Failed to start the Hangman server: " + e.getMessage());
            e.printStackTrace();
        }
    }

    static class NewGameHandler implements HttpHandler {
        private final Game game;

        NewGameHandler(Game game) {
            this.game = game;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);

            if (isPreflightRequest(exchange)) {
                return;
            }

            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonError(exchange, 405, "Method not allowed. Use POST for /api/new-game.");
                return;
            }

            String jsonResponse;
            synchronized (game) {
                game.startNewGame();
                jsonResponse = buildGameJson(game);
            }

            sendJsonResponse(exchange, 200, jsonResponse);
        }
    }

    static class GuessHandler implements HttpHandler {
        private final Game game;

        GuessHandler(Game game) {
            this.game = game;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);

            if (isPreflightRequest(exchange)) {
                return;
            }

            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonError(exchange, 405, "Method not allowed. Use POST for /api/guess.");
                return;
            }

            String requestBody = readRequestBody(exchange.getRequestBody());
            Character letter = extractLetterFromJson(requestBody);

            if (letter == null) {
                sendJsonError(exchange, 400, "Invalid request. Send JSON with a single letter, e.g. {\"letter\": \"a\"}.");
                return;
            }

            String jsonResponse;
            synchronized (game) {
                game.guessLetter(letter);
                jsonResponse = buildGameJson(game);
            }

            sendJsonResponse(exchange, 200, jsonResponse);
        }
    }

    static class StatusHandler implements HttpHandler {
        private final Game game;

        StatusHandler(Game game) {
            this.game = game;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);

            if (isPreflightRequest(exchange)) {
                return;
            }

            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonError(exchange, 405, "Method not allowed. Use GET for /api/status.");
                return;
            }

            String jsonResponse;
            synchronized (game) {
                jsonResponse = buildGameJson(game);
            }

            sendJsonResponse(exchange, 200, jsonResponse);
        }
    }

    static class NotFoundHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            addCorsHeaders(exchange);

            if (isPreflightRequest(exchange)) {
                return;
            }

            sendJsonError(exchange, 404, "Endpoint not found. Try /api/new-game, /api/guess, or /api/status.");
        }
    }

    // Allow cross-origin requests from the frontend during development
    private static void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
    }

    private static boolean isPreflightRequest(HttpExchange exchange) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return true;
        }
        return false;
    }

    private static String readRequestBody(InputStream inputStream) throws IOException {
        byte[] bytes = inputStream.readAllBytes();
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static Character extractLetterFromJson(String body) {
        if (body == null || body.trim().isEmpty()) {
            return null;
        }

        int keyIndex = body.indexOf("\"letter\"");
        if (keyIndex == -1) {
            return null;
        }

        int colonIndex = body.indexOf(':', keyIndex + 8);
        if (colonIndex == -1) {
            return null;
        }

        int firstQuote = body.indexOf('"', colonIndex + 1);
        if (firstQuote == -1) {
            return null;
        }

        int secondQuote = body.indexOf('"', firstQuote + 1);
        if (secondQuote == -1) {
            return null;
        }

        String value = body.substring(firstQuote + 1, secondQuote).trim();
        if (value.length() != 1) {
            return null;
        }

        char ch = Character.toLowerCase(value.charAt(0));
        if (ch < 'a' || ch > 'z') {
            return null;
        }

        return ch;
    }

    private static String buildGameJson(Game game) {
        StringBuilder json = new StringBuilder();
        json.append("{");
        json.append("\"maskedWord\": \"").append(escapeJson(game.getMaskedWord())).append("\",");
        json.append("\"hint\": \"").append(escapeJson(game.getHint())).append("\",");
        json.append("\"wordLength\": ").append(game.getWordLength()).append(",");
        json.append("\"wrongGuesses\": ").append(game.getWrongGuesses()).append(",");
        json.append("\"maxWrongGuesses\": ").append(game.getMaxWrongGuesses()).append(",");

        json.append("\"guessedLetters\": [");
        List<Character> guessed = game.getGuessedLetters();
        for (int i = 0; i < guessed.size(); i++) {
            if (i > 0) {
                json.append(", ");
            }
            json.append("\"").append(guessed.get(i)).append("\"");
        }
        json.append("],");

        json.append("\"gameOver\": ").append(game.isGameOver()).append(",");
        json.append("\"won\": ").append(game.isWon()).append(",");
        json.append("\"status\": \"").append(escapeJson(game.getGameStatus())).append("\",");
        json.append("\"message\": \"").append(escapeJson(game.getMessage())).append("\",");

        // Only reveal the answer after the game ends
        String answer = game.getAnswer();
        if (answer == null) {
            json.append("\"answer\": null");
        } else {
            json.append("\"answer\": \"").append(escapeJson(answer)).append("\"");
        }

        json.append("}");
        return json.toString();
    }

    private static String escapeJson(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder escaped = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            switch (ch) {
                case '\\':
                    escaped.append("\\\\");
                    break;
                case '"':
                    escaped.append("\\\"");
                    break;
                case '\n':
                    escaped.append("\\n");
                    break;
                case '\r':
                    escaped.append("\\r");
                    break;
                case '\t':
                    escaped.append("\\t");
                    break;
                default:
                    escaped.append(ch);
            }
        }
        return escaped.toString();
    }

    private static void sendJsonError(HttpExchange exchange, int statusCode, String errorMessage) throws IOException {
        String json = "{\"error\": \"" + escapeJson(errorMessage) + "\"}";
        sendJsonResponse(exchange, statusCode, json);
    }

    private static void sendJsonResponse(HttpExchange exchange, int statusCode, String json) throws IOException {
        byte[] responseBytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, responseBytes.length);
        try (OutputStream outputStream = exchange.getResponseBody()) {
            outputStream.write(responseBytes);
        }
    }
}
