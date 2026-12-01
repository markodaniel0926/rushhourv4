package rush.hour.persistence;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/**
 * Mentesi fajlok es a log.txt tisztitasa.
 */
public class SaveCleaner {

    private static final String DEFAULT_LOG_FILE = "log.txt";
    private final Path baseDir;

    /**
     * Alapertelmezett konstruktor az aktualis munkakonyvtarral.
     */
    public SaveCleaner() {
        this(Path.of("."));
    }

    /**
     * Konstruktor megadott alapkonyvtarral.
     *
     * @param baseDir a konyvtar, amelyben a mentesek es a log talalhatok
     */
    public SaveCleaner(final Path baseDir) {
        this.baseDir = Objects.requireNonNull(baseDir, "baseDir must not be null");
    }

    /**
     * Statikus tisztito az aktualis munkakonyvtarra (log.txt + save*.txt).
     *
     * @return a torolt fajlok osszes szama
     */
    public static int cleanupLogsAndSaves() {
        return cleanupLogsAndSaves(Path.of("."));
    }

    /**
     * Statikus tisztito megadott konyvtarra (log.txt + save*.txt).
     *
     * @param dir a tisztitando konyvtar
     * @return a torolt fajlok osszes szama
     */
    public static int cleanupLogsAndSaves(final Path dir) {
        return new SaveCleaner(dir).deleteAllSavesAndLog();
    }

    /**
     * Egy adott mentest torol (ha letezik).
     *
     * @param fileName a torlendo mentesi fajl neve vagy eleresi utja
     * @return torolt fajlok szama (0 vagy 1)
     */
    public int deleteSaveFile(final String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return 0;
        }
        Path candidate = Path.of(fileName.trim());
        Path target = candidate.isAbsolute() ? candidate : baseDir.resolve(candidate);
        try {
            return Files.deleteIfExists(target) ? 1 : 0;
        } catch (IOException e) {
            throw new GameSaveException("Nem sikerult torolni a mentest: " + fileName, e);
        }
    }

    /**
     * Az osszes save*.txt mentest torli a konyvtarbol.
     *
     * @return a torolt mentesi fajlok szama
     */
    public int deleteAllSaves() {
        int deleted = 0;
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(baseDir, "save*.txt")) {
            for (Path entry : stream) {
                if (Files.isRegularFile(entry) && Files.deleteIfExists(entry)) {
                    deleted++;
                }
            }
            return deleted;
        } catch (IOException e) {
            throw new GameSaveException("Nem sikerult torolni a menteseket.", e);
        }
    }

    /**
     * A log.txt fajlt torli (ha letezik).
     *
     * @return igaz, ha a fajl letezett es torlesre kerult
     */
    public boolean deleteLog() {
        Path logPath = baseDir.resolve(DEFAULT_LOG_FILE);
        try {
            return Files.deleteIfExists(logPath);
        } catch (IOException e) {
            throw new GameSaveException("Nem sikerult torolni a log fajlt.", e);
        }
    }

    /**
     * Minden mentes es a log.txt torlese.
     *
     * @return a torolt fajlok osszes szama
     */
    public int deleteAllSavesAndLog() {
        int savesDeleted = deleteAllSaves();
        int logDeleted = deleteLog() ? 1 : 0;
        return savesDeleted + logDeleted;
    }
}