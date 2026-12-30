package org.redcastlemedia.multitallented.civs.regions.effects;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.PluginManager;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.redcastlemedia.multitallented.civs.TestUtil;
import org.redcastlemedia.multitallented.civs.events.PlayerExitTownEvent;
import org.redcastlemedia.multitallented.civs.events.PlayerInRegionEvent;
import org.redcastlemedia.multitallented.civs.regions.Region;
import org.redcastlemedia.multitallented.civs.regions.RegionType;

public class FlyEffectTest extends TestUtil {

    private final UUID uuid = UUID.randomUUID();
    private final Player player = mock(Player.class);

    private void visitShrineAndLeaveTown() {
        HashMap<String, String> effects = new HashMap<>();
        effects.put("fly", null);
        HashMap<UUID, String> people = new HashMap<>();
        people.put(uuid, "member");
        RegionType shrine = mock(RegionType.class);
        when(shrine.getEffects()).thenReturn(effects);
        Region region = mock(Region.class);
        when(region.getPeople()).thenReturn(people);
        FlyEffect effect = new FlyEffect();
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(uuid)).thenReturn(player);
            effect.playerInRegion(new PlayerInRegionEvent(uuid, region, shrine));
            effect.onPlayerLeaveTown(new PlayerExitTownEvent(uuid, null, null));
        }
    }

    @Test
    public void registersItsOwnListenerAndNotTheIntruderOne() {
        PluginManager manager = mock(PluginManager.class);
        ArgumentCaptor<Listener> listener = ArgumentCaptor.forClass(Listener.class);
        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getPluginManager).thenReturn(manager);
            FlyEffect.getInstance();
        }
        verify(manager).registerEvents(listener.capture(), any());
        assertEquals(FlyEffect.class, listener.getValue().getClass());
    }

    @Test
    public void shrineMemberMayFlyUntilLeavingTheTown() {
        when(player.getGameMode()).thenReturn(GameMode.SURVIVAL);
        visitShrineAndLeaveTown();
        verify(player).setAllowFlight(true);
        verify(player).setAllowFlight(false);
    }

    @Test
    public void whoCouldAlreadyFlyKeepsIt() {
        when(player.getAllowFlight()).thenReturn(true);
        visitShrineAndLeaveTown();
        verify(player, never()).setAllowFlight(anyBoolean());
    }
}
