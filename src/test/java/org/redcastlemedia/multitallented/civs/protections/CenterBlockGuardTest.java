package org.redcastlemedia.multitallented.civs.protections;

import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class CenterBlockGuardTest {

    @Test
    public void survivalNonSneakingRequiresShift() {
        Player player = mock(Player.class);
        when(player.getGameMode()).thenReturn(GameMode.SURVIVAL);
        when(player.isSneaking()).thenReturn(false);
        assertTrue(ProtectionHandler.requiresShiftForCenterBreak(player));
    }

    @Test
    public void survivalSneakingAllowsBreak() {
        Player player = mock(Player.class);
        when(player.getGameMode()).thenReturn(GameMode.SURVIVAL);
        when(player.isSneaking()).thenReturn(true);
        assertFalse(ProtectionHandler.requiresShiftForCenterBreak(player));
    }

    @Test
    public void creativeAllowsBreakWithoutShift() {
        Player player = mock(Player.class);
        when(player.getGameMode()).thenReturn(GameMode.CREATIVE);
        when(player.isSneaking()).thenReturn(false);
        assertFalse(ProtectionHandler.requiresShiftForCenterBreak(player));
    }

    @Test
    public void nullPlayerDoesNotRequireShift() {
        assertFalse(ProtectionHandler.requiresShiftForCenterBreak(null));
    }
}
