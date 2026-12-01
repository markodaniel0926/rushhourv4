import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import rush.hour.persistence.FileGameRepository;
import rush.hour.persistence.SaveCleaner;

class FileGameRepositoryTest {

    @Test
    void testRepositoryInstantiation() {
        FileGameRepository repository = new FileGameRepository();
        assertNotNull(repository);
    }

    @Test
    void testCleanupLogsAndSaves() throws Exception {
        Path log = Path.of("log.txt");
        Path save = Path.of("save_cleanup_test.txt");
        Files.writeString(log, "log");
        Files.writeString(save, "save");

        SaveCleaner.cleanupLogsAndSaves();

        assertFalse(Files.exists(log));
        assertFalse(Files.exists(save));
    }
}