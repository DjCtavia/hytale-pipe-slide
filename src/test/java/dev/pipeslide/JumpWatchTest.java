package dev.pipeslide;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.hypixel.hytale.protocol.MovementStates;
import com.hypixel.hytale.server.core.modules.entity.player.PlayerInput.InputUpdate;
import com.hypixel.hytale.server.core.modules.entity.player.PlayerInput.SetMovementStates;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("Jump")
class JumpWatchTest {

    // Hytale only keeps the last update, so it forgets this jump.
    @Test
    void aJumpAlreadyOverIsStillSeen() {
        assertTrue(JumpWatchSystem.hasJump(List.of(jumping(false), jumping(true), jumping(false))));
    }

    @Test
    void nothingIsSeenWithoutAJump() {
        assertFalse(JumpWatchSystem.hasJump(List.of()));
        assertFalse(JumpWatchSystem.hasJump(List.of(jumping(false))));
    }

    private static InputUpdate jumping(boolean isJumping) {
        MovementStates states = new MovementStates();
        states.jumping = isJumping;
        return new SetMovementStates(states);
    }
}
