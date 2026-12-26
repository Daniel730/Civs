package org.redcastlemedia.multitallented.civs.commands;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.redcastlemedia.multitallented.civs.Civs;
import org.redcastlemedia.multitallented.civs.TestUtil;
import org.redcastlemedia.multitallented.civs.regions.RegionManager;
import org.redcastlemedia.multitallented.civs.towns.Town;
import org.redcastlemedia.multitallented.civs.towns.TownManager;
import org.redcastlemedia.multitallented.civs.towns.TownTests;
import org.redcastlemedia.multitallented.civs.util.Constants;

import net.milkbowl.vault.economy.Economy;

public class WithdrawBankCommandTests extends TestUtil {

    private Economy before;
    private Town town;

    @Before
    public void setup() {
        RegionManager.getInstance().reload();
        TownManager.getInstance().reload();
        before = Civs.econ;
        Civs.econ = mock(Economy.class);
        town = TownTests.loadTown("Summervale", "village", new Location(TestUtil.world, 0, 0, 0));
        town.getRawPeople().put(TestUtil.player.getUniqueId(), Constants.OWNER);
        town.setBankAccount(2059.5);
    }

    @After
    public void cleanup() {
        Civs.econ = before;
    }

    private void withdraw(String amount) {
        new WithdrawBankCommand().runCommand(TestUtil.player, null, "cv",
                new String[] {"withdraw", "Summervale", amount});
    }

    @Test
    public void withdrawShouldMoveMoney() {
        withdraw("59.5");
        assertEquals(2000, town.getBankAccount(), 0.001);
        verify(Civs.econ).depositPlayer(any(OfflinePlayer.class), eq(59.5));
    }

    @Test
    public void withdrawEverythingShouldEmptyTheBank() {
        withdraw("tudo");
        assertEquals(0, town.getBankAccount(), 0.001);
        verify(Civs.econ).depositPlayer(any(OfflinePlayer.class), eq(2059.5));
    }

    @Test
    public void withdrawTooMuchShouldTellTheBalance() {
        withdraw("5000");
        assertEquals(2059.5, town.getBankAccount(), 0.001);
        verify(TestUtil.player, atLeastOnce()).sendMessage(contains("2,059.5"));
    }

    @Test
    public void notANumberShouldNotTouchTheBank() {
        withdraw("NaN");
        assertEquals(2059.5, town.getBankAccount(), 0.001);
        verify(Civs.econ, never()).depositPlayer(any(OfflinePlayer.class), anyDouble());
    }

    @Test
    public void strangerShouldNotWithdraw() {
        town.getRawPeople().put(TestUtil.player.getUniqueId(), Constants.MEMBER);
        withdraw("tudo");
        assertEquals(2059.5, town.getBankAccount(), 0.001);
        verify(Civs.econ, never()).depositPlayer(any(OfflinePlayer.class), anyDouble());
    }
}
