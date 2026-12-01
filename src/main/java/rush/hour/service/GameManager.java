package rush.hour.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import rush.hour.model.Board;
import rush.hour.model.Orientation;
import rush.hour.model.Vehicle;

/**
 * Jatekallapot, palyabetoltes es logolas kezelese.
 */
public class GameManager {

    private static final String LOG_FILE = "log.txt";
    private static final DateTimeFormatter TS_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private Board board;
    private final MovementValidator validator;
    private boolean twoPlayerMode;
    private int currentPlayer;
    private String player1Name;
    private String player2Name;
    private int moveCount;

    /**
     * Alapertelmezett konstruktor.
     */
    public GameManager() {
        this.board = new Board();
        this.validator = new MovementValidator();
        this.twoPlayerMode = false;
        this.currentPlayer = 1;
        this.player1Name = "Player1";
        this.player2Name = "Player2";
        this.moveCount = 0;
    }

    public Board getBoard() {
        return board;
    }

    public boolean isTwoPlayerMode() {
        return twoPlayerMode;
    }

    /**
     * Ketjatekos mod beallitasa.
     *
     * @param twoPlayerMode igaz, ha 2 jatekos mod aktiv
     */
    public void setTwoPlayerMode(final boolean twoPlayerMode) {
        this.twoPlayerMode = twoPlayerMode;
        if (!twoPlayerMode) {
            this.currentPlayer = 1;
        }
        log("Mod beallitva: " + (twoPlayerMode ? "2 jatekos" : "1 jatekos"));
    }

    public int getCurrentPlayer() {
        return currentPlayer;
    }

    public void setCurrentPlayer(final int currentPlayer) {
        this.currentPlayer = currentPlayer;
    }

    public String getPlayer1Name() {
        return player1Name;
    }

    public String getPlayer2Name() {
        return player2Name;
    }

    public int getMoveCount() {
        return moveCount;
    }

    /**
     * Jatekosnevek beallitasa az aktualis modhoz.
     *
     * @param twoPlayers igaz, ha 2 jatekos mod
     * @param p1 elso jatekos neve
     * @param p2 masodik jatekos neve
     */
    public void configurePlayers(final boolean twoPlayers, final String p1, final String p2) {
        this.twoPlayerMode = twoPlayers;
        this.currentPlayer = 1;
        this.player1Name = sanitizeLabel(p1, "Jatekos1");
        if (twoPlayers) {
            this.player2Name = sanitizeLabel(p2, "Jatekos2");
            log("2 jatekos mod inditva | P1: " + player1Name + " | P2: " + player2Name);
        } else {
            this.player2Name = "";
            log("1 jatekos mod inditva | Jatekos: " + player1Name);
        }
    }

    /**
     * Aktualis jatekos kijelzett neve.
     *
     * @return az aktiv jatekos neve
     */
    public String getCurrentPlayerName() {
        if (!twoPlayerMode || currentPlayer == 1) {
            return player1Name;
        }
        return player2Name;
    }

    /**
     * Modhoz es jatekosnev(ek)hez kotott mentesi fajlnev.
     *
     * @return a generalt mentesi fajlnev
     */
    public String buildSaveFileName() {
        String n1 = sanitizeFilePart(player1Name, "jatekos1");
        if (twoPlayerMode) {
            String n2 = sanitizeFilePart(player2Name, "jatekos2");
            return "save_2p_" + n1 + "_" + n2 + ".txt";
        }
        return "save_1p_" + n1 + ".txt";
    }

    /**
     * Palya betoltese classpath resource-bol.
     *
     * @param resourcePath az eroforras utvonala
     */
    public void loadInitialBoardFromResource(final String resourcePath) {
        InputStream in = GameManager.class.getResourceAsStream(resourcePath);
        if (in == null) {
            throw new IllegalArgumentException("Nem talalhato eroforras: " + resourcePath);
        }
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
                    lines.add(trimmed);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Hiba a palya olvasasa kozben: " + resourcePath, e);
        }
        parseBoardLines(lines);
        this.moveCount = 0;
        this.currentPlayer = 1;
        log("Palya betoltve: " + resourcePath + " (jarmuvek: " + board.getVehicles().size() + ")");
    }

    private void parseBoardLines(final List<String> lines) {
        Board newBoard = new Board();
        for (String line : lines) {
            String[] parts = line.split(";");
            if (parts.length != 5) {
                continue;
            }
            String id = parts[0].trim();
            Orientation orientation = Orientation.valueOf(parts[1].trim().toUpperCase(Locale.ROOT));
            int row = Integer.parseInt(parts[2].trim());
            int col = Integer.parseInt(parts[3].trim());
            int rawLength = Integer.parseInt(parts[4].trim());

            int length = Math.max(1, rawLength);
            if (orientation == Orientation.HORIZONTAL) {
                length = Math.min(length, Board.SIZE - col);
            } else {
                length = Math.min(length, Board.SIZE - row);
            }
            if (row >= 0 && row < Board.SIZE && col >= 0 && col < Board.SIZE && length >= 1) {
                newBoard.addVehicle(new Vehicle(id, row, col, length, orientation));
            }
        }
        this.board = newBoard;
    }

    /**
     * Lepes ellenorzese es vegrehajtasa.
     *
     * @param vehicle a mozgatando jarmu
     * @param delta a lepes merteke es iranya
     * @return igaz, ha a lepes ervenyes volt
     */
    public boolean applyMove(final Vehicle vehicle, final int delta) {
        if (vehicle == null || !validator.isValidMove(board, vehicle, delta)) {
            log("Ervenytelen lepes | Jatekos: " + getCurrentPlayerName()
                    + " | Jarmu: " + (vehicle != null ? vehicle.getId() : "?")
                    + " | Lepes: " + delta);
            return false;
        }
        if (vehicle.getOrientation() == Orientation.HORIZONTAL) {
            vehicle.setCol(vehicle.getCol() + delta);
        } else {
            vehicle.setRow(vehicle.getRow() + delta);
        }
        moveCount++;
        log("Lepes | Mod: " + (twoPlayerMode ? "2P" : "1P")
                + " | Jatekos: " + getCurrentPlayerName()
                + " | Jarmu: " + vehicle.getId()
                + " | Delta: " + delta
                + " | Ossz lepes: " + moveCount);

        if (twoPlayerMode && !board.isSolved()) {
            currentPlayer = (currentPlayer == 1) ? 2 : 1;
        }
        return true;
    }

    /**
     * Aktualis jatekallas szoveges szerializalasa a perzisztencia reteghez.
     *
     * @return a szerializalt jatekallas
     */
    public String serializeState() {
        List<String> out = new ArrayList<>();
        out.add("MODE=" + (twoPlayerMode ? "2P" : "1P"));
        out.add("CURRENT_PLAYER=" + currentPlayer);
        out.add("PLAYER1=" + player1Name);
        out.add("PLAYER2=" + player2Name);
        out.add("MOVES=" + moveCount);
        for (Vehicle v : board.getVehicles()) {
            out.add("V;" + v.getId() + ";" + v.getOrientation().name()
                    + ";" + v.getRow() + ";" + v.getCol() + ";" + v.getLength());
        }
        return String.join(System.lineSeparator(), out) + System.lineSeparator();
    }

    /**
     * Szoveges mentesi tartalom visszatoltese a jatekallapotba.
     *
     * @param rawContent a beolvasott mentesi fajl tartalma
     */
    public void deserializeState(final String rawContent) {
        if (rawContent == null || rawContent.isBlank()) {
            throw new IllegalArgumentException("Ures mentesi tartalom.");
        }
        List<String> lines = Arrays.asList(rawContent.split("\\R"));
        String fileMode = null;
        int loadedCurrentPlayer = 1;
        String loadedP1 = "";
        String loadedP2 = "";
        int loadedMoves = 0;
        Board loadedBoard = new Board();

        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty()) {
                continue;
            }
            if (line.startsWith("MODE=")) {
                fileMode = line.substring("MODE=".length()).trim();
            } else if (line.startsWith("CURRENT_PLAYER=")) {
                loadedCurrentPlayer = Integer.parseInt(
                        line.substring("CURRENT_PLAYER=".length()).trim());
            } else if (line.startsWith("PLAYER1=")) {
                loadedP1 = line.substring("PLAYER1=".length()).trim();
            } else if (line.startsWith("PLAYER2=")) {
                loadedP2 = line.substring("PLAYER2=".length()).trim();
            } else if (line.startsWith("MOVES=")) {
                loadedMoves = Integer.parseInt(line.substring("MOVES=".length()).trim());
            } else if (line.startsWith("V;")) {
                String[] parts = line.split(";");
                if (parts.length != 6) {
                    throw new IllegalArgumentException(
                            "Ervenytelen jarmusor a mentesben: " + line);
                }
                loadedBoard.addVehicle(new Vehicle(
                        parts[1].trim(),
                        Integer.parseInt(parts[3].trim()),
                        Integer.parseInt(parts[4].trim()),
                        Integer.parseInt(parts[5].trim()),
                        Orientation.valueOf(parts[2].trim().toUpperCase(Locale.ROOT))));
            }
        }

        if ("2P".equals(fileMode) && !twoPlayerMode) {
            throw new IllegalStateException(
                    "Ez egy 2 jatekos mentes, 1 jatekos modban nem toltheto be!");
        }
        if ("1P".equals(fileMode) && twoPlayerMode) {
            throw new IllegalStateException(
                    "Ez egy 1 jatekos mentes, 2 jatekos modban nem toltheto be!");
        }

        this.board = loadedBoard;
        this.moveCount = loadedMoves;
        this.currentPlayer = loadedCurrentPlayer;
        if (!loadedP1.isEmpty()) {
            this.player1Name = loadedP1;
        }
        if ("2P".equals(fileMode) && !loadedP2.isEmpty()) {
            this.player2Name = loadedP2;
        }
        log("Betoltes sikeres | Mod: " + (twoPlayerMode ? "2P" : "1P")
                + " | Aktualis jatekos: " + getCurrentPlayerName());
    }

    /**
     * Esemeny kiirasa a log.txt fajlba.
     *
     * @param message a naplozando uzenet
     */
    public void log(final String message) {
        String entry = "[" + LocalDateTime.now().format(TS_FORMAT) + "] " + message
                + System.lineSeparator();
        try {
            Files.writeString(
                    Paths.get(LOG_FILE),
                    entry,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } catch (IOException ignored) {
            // Logolasi hiba ne akassza meg a jatekot
        }
    }

    private String sanitizeLabel(final String raw, final String fallback) {
        if (raw == null) {
            return fallback;
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? fallback : trimmed;
    }

    private String sanitizeFilePart(final String raw, final String fallback) {
        if (raw == null) {
            return fallback;
        }
        String cleaned = raw.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "_");
        return cleaned.isEmpty() ? fallback : cleaned;
    }
}