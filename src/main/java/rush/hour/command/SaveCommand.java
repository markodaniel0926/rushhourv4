package rush.hour.command;

import java.nio.file.Path;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import rush.hour.event.GameEvent;
import rush.hour.event.GameEventPublisher;
import rush.hour.event.GameEventType;
import rush.hour.persistence.GameRepository;
import rush.hour.persistence.GameSaveException;
import rush.hour.service.GameManager;

public class SaveCommand implements Command {

    private static final Pattern SAVE_PATTERN =
            Pattern.compile("^save(?:\\s+(\\S+))?$", Pattern.CASE_INSENSITIVE);

    private final GameManager gameManager;
    private final GameRepository gameRepository;
    private final GameEventPublisher eventPublisher;

    public SaveCommand(
            GameManager gameManager,
            GameRepository gameRepository,
            GameEventPublisher eventPublisher) {
        this.gameManager = Objects.requireNonNull(
                gameManager, "gameManager must not be null");
        this.gameRepository = Objects.requireNonNull(
                gameRepository, "gameRepository must not be null");
        this.eventPublisher = Objects.requireNonNull(
                eventPublisher, "eventPublisher must not be null");
    }

    @Override
    public boolean canProcess(String input) {
        return input != null && SAVE_PATTERN.matcher(input.trim()).matches();
    }

    @Override
    public void process(String input) {
        if (input == null) {
            return;
        }
        Matcher matcher = SAVE_PATTERN.matcher(input.trim());
        if (!matcher.matches()) {
            return;
        }
        String explicitFile = matcher.group(1);
        String targetFile = (explicitFile != null)
                ? explicitFile
                : gameManager.buildSaveFileName();
        Path targetPath = Path.of(targetFile);
        try {
            gameRepository.save(gameManager.serializeState(), targetPath);
            gameManager.log("Mentes sikeres | Fajl: " + targetFile);
            eventPublisher.publish(new GameEvent(
                    GameEventType.GAME_SAVED,
                    "Jatek mentve: " + targetFile));
        } catch (GameSaveException e) {
            gameManager.log("Mentesi hiba (" + targetFile + "): " + e.getMessage());
            eventPublisher.publish(new GameEvent(
                    GameEventType.ERROR,
                    e.getMessage()));
        }
    }
}