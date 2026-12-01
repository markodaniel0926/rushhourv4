import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import rush.hour.model.Vehicle;
import rush.hour.service.GameManager;
import rush.hour.service.MovementValidator;

class MovementValidatorTest {

    @Test
    void testNullInputs() {
        MovementValidator validator = new MovementValidator();
        assertFalse(validator.isValidMove(null, null, 1));
    }

    @Test
    void testLoadBoardAndApplyMove() {
        GameManager manager = new GameManager();
        manager.loadInitialBoardFromResource("/map.txt");
        assertFalse(manager.getBoard().getVehicles().isEmpty());

        Vehicle first = manager.getBoard().getVehicles().get(0);
        boolean moved = manager.applyMove(first, 1) || manager.applyMove(first, -1);
        assertTrue(moved);
        assertEquals(1, manager.getMoveCount());
    }

    @Test
    void testSerializeAndDeserializePreservesTwoPlayerTurn() {
        GameManager manager = new GameManager();
        manager.loadInitialBoardFromResource("/map.txt");
        manager.setTwoPlayerMode(true);

        Vehicle target = manager.getBoard().findVehicleById("X");
        if (target != null) {
            manager.applyMove(target, 1);
        }
        manager.setCurrentPlayer(2);

        String serialized = manager.serializeState();

        GameManager loadedManager = new GameManager();
        loadedManager.setTwoPlayerMode(true);
        loadedManager.deserializeState(serialized);

        assertTrue(loadedManager.isTwoPlayerMode());
        assertEquals(2, loadedManager.getCurrentPlayer());
    }
}