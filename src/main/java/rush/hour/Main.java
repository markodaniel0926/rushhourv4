package rush.hour;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.atomic.AtomicBoolean;
import rush.hour.command.CleanCommand;
import rush.hour.command.Command;
import rush.hour.command.DefaultCommand;
import rush.hour.command.ExitCommand;
import rush.hour.command.InputHandler;
import rush.hour.command.LoadCommand;
import rush.hour.command.MoveCommand;
import rush.hour.command.SaveCommand;
import rush.hour.event.ConsoleEventListener;
import rush.hour.event.GameEvent;
import rush.hour.event.GameEventPublisher;
import rush.hour.event.GameEventType;
import rush.hour.persistence.FileGameRepository;
import rush.hour.persistence.GameRepository;
import rush.hour.persistence.SaveCleaner;
import rush.hour.service.GameManager;

/**
 * Alkalmazas belepesi pontja.
 */
public final class Main {

    private Main() {
    }

    /**
     * Program inditasa.
     *
     * @param args parancssori argumentumok
     */
    public static void main(final String[] args) {
        GameManager gameManager = new GameManager();
        GameRepository repository = new FileGameRepository();
        SaveCleaner saveCleaner = new SaveCleaner();
        GameEventPublisher publisher = new GameEventPublisher();
        publisher.subscribe(new ConsoleEventListener());

        Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);
        System.out.println("Valassz modot (1 = 1 jatekos, 2 = 2 jatekos):");
        String modeInput = readLineSafe(scanner, "1").trim();
        boolean twoPlayers = "2".equals(modeInput);

        System.out.print("1. jatekos neve: ");
        String p1 = readLineSafe(scanner, "Jatekos1");
        String p2 = "";
        if (twoPlayers) {
            System.out.print("2. jatekos neve: ");
            p2 = readLineSafe(scanner, "Jatekos2");
        }
        gameManager.configurePlayers(twoPlayers, p1, p2);

        gameManager.loadInitialBoardFromResource("/map.txt");
        publisher.publish(new GameEvent(
                GameEventType.MAP_LOADED,
                "Palya betoltve (/map.txt)."));

        AtomicBoolean running = new AtomicBoolean(true);
        List<Command> commands = List.of(
                new MoveCommand(gameManager, publisher, () -> running.set(false)),
                new SaveCommand(gameManager, repository, publisher),
                new LoadCommand(gameManager, repository, publisher),
                new CleanCommand(gameManager, saveCleaner, publisher),
                new ExitCommand(() -> running.set(false)),
                new DefaultCommand(publisher)
        );
        InputHandler inputHandler = new InputHandler(commands);

        Game game = new Game(
                inputHandler,
                publisher,
                running::get,
                () -> System.out.println(gameManager.getBoard().render()));
        game.start();
    }

    private static String readLineSafe(final Scanner scanner, final String fallback) {
        if (!scanner.hasNextLine()) {
            return fallback;
        }
        return scanner.nextLine();
    }
}