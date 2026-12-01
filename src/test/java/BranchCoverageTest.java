import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import rush.hour.command.DefaultCommand;
import rush.hour.command.ExitCommand;
import rush.hour.command.LoadCommand;
import rush.hour.command.MoveCommand;
import rush.hour.command.SaveCommand;
import rush.hour.event.GameEventPublisher;
import rush.hour.model.Orientation;
import rush.hour.model.Vehicle;
import rush.hour.persistence.FileGameRepository;
import rush.hour.service.GameManager;

class BranchCoverageTest {

    @Test
    void testCommandNullAndDirectionalBranches() {
        GameEventPublisher publisher = new GameEventPublisher();
        GameManager manager = new GameManager();
        manager.getBoard().addVehicle(new Vehicle("X", 2, 3, 2, Orientation.HORIZONTAL));
        manager.getBoard().addVehicle(new Vehicle("V", 1, 0, 2, Orientation.VERTICAL));

        AtomicBoolean won = new AtomicBoolean(false);
        MoveCommand moveCommand = new MoveCommand(manager, publisher, () -> won.set(true));

        assertFalse(moveCommand.canProcess(null));
        moveCommand.process("invalid");

        moveCommand.process("move V down 1");
        assertEquals(2, manager.getBoard().findVehicleById("V").getRow());

        moveCommand.process("move V up 1");
        assertEquals(1, manager.getBoard().findVehicleById("V").getRow());

        moveCommand.process("move X left 1");
        assertEquals(2, manager.getBoard().findVehicleById("X").getCol());

        moveCommand.process("move X right 2");
        assertTrue(manager.getBoard().isSolved());
        assertTrue(won.get());

        ExitCommand nullActionExit = new ExitCommand(null);
        assertFalse(nullActionExit.canProcess(null));
        nullActionExit.process("exit");

        DefaultCommand nullPublisherDefault = new DefaultCommand(null);
        nullPublisherDefault.process("anything");

        SaveCommand saveCommand = new SaveCommand(manager, new FileGameRepository(), publisher);
        LoadCommand loadCommand = new LoadCommand(manager, new FileGameRepository(), publisher);
        assertFalse(saveCommand.canProcess(null));
        assertFalse(loadCommand.canProcess(null));
        saveCommand.process("not a save");
        loadCommand.process("not a load");
    }

    @Test
    void testGameManagerExtraBranches() {
        GameManager manager = new GameManager();
        manager.configurePlayers(true, "   ", "   ");
        manager.setCurrentPlayer(2);
        assertEquals(2, manager.getCurrentPlayer());
        assertEquals("Jatekos2", manager.getCurrentPlayerName());

        manager.deserializeState(
                "MODE=2P\n"
                        + "\n"
                        + "CURRENT_PLAYER=1\n"
                        + "PLAYER1=\n"
                        + "PLAYER2=\n"
                        + "MOVES=3\n"
                        + "V;X;HORIZONTAL;2;3;2\n");
        assertEquals(3, manager.getMoveCount());

        Vehicle x = manager.getBoard().findVehicleById("X");
        assertTrue(manager.applyMove(x, 1));
        assertTrue(manager.getBoard().isSolved());
        assertEquals(1, manager.getCurrentPlayer());
    }
}