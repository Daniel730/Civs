package org.redcastlemedia.multitallented.civs.civclass;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;

import java.io.File;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Material;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.redcastlemedia.multitallented.civs.Civs;
import org.redcastlemedia.multitallented.civs.ConfigManager;
import org.redcastlemedia.multitallented.civs.TestUtil;
import org.redcastlemedia.multitallented.civs.civilians.Civilian;
import org.redcastlemedia.multitallented.civs.civilians.CivilianManager;
import org.redcastlemedia.multitallented.civs.menus.common.MainMenu;
import org.redcastlemedia.multitallented.civs.tutorials.TutorialManager;
import org.redcastlemedia.multitallented.civs.tutorials.TutorialPath;

public class ExternalClassTest extends TestUtil {

    private Civilian civilian;

    @Before
    public void setUp() throws Exception {
        setExternal(true);
        TutorialManager.getInstance().reload();
        civilian = CivilianManager.getInstance().getCivilian(player.getUniqueId());
        civilian.setTutorialPath("default");
        civilian.setTutorialIndex(0);
        ClassManager.getInstance().syncExternalClass(player, null);
    }

    @After
    public void tearDown() throws Exception {
        civilian.setTutorialPath("default");
        civilian.setTutorialIndex(0);
        setExternal(false);
    }

    private static void setExternal(boolean value) throws Exception {
        Field field = ConfigManager.class.getDeclaredField("externalClassManagement");
        field.setAccessible(true);
        field.set(ConfigManager.getInstance(), value);
    }

    private static CivClass civClass(String type, int level) {
        CivClass civClass = new CivClass(UUID.randomUUID(), player.getUniqueId(), type);
        civClass.setLevel(level);
        return civClass;
    }

    private void waitForPathChoice() {
        TutorialPath path = TutorialManager.getInstance().getPathByName("default");
        civilian.setTutorialPath("default");
        civilian.setTutorialIndex(path.getSteps().size() - 1);
        assertTrue(TutorialManager.getInstance().getPaths(civilian).contains("builder"));
    }

    @Test
    public void bestClassIsKeptAndTheOthersAreUnselected() {
        CivClass better = civClass("default", civilian.getCurrentClass().getLevel() + 5);
        better.setSelectedClass(true);
        civilian.getCivClasses().add(better);

        CivClass synced = ClassManager.getInstance().syncExternalClass(player, "builder");

        assertSame(better, synced);
        assertEquals("builder", civilian.getCurrentClass().getType());
        for (CivClass other : civilian.getCivClasses()) {
            assertEquals(other == better, other.isSelectedClass());
        }
    }

    @Test
    public void tiesPreferTheClassAlreadyOnThePathThenTheCurrentOne() {
        CivClass current = civClass("default", 8);
        CivClass builder = civClass("builder", 8);
        CivClass tied = civClass("default", 8);
        assertSame(builder, ClassManager.pickBest(current, List.of(tied, builder), "builder"));
        assertSame(current, ClassManager.pickBest(current, List.of(tied), "builder"));
    }

    @Test
    public void tutorialFollowsThePathInsteadOfAskingAgain() {
        waitForPathChoice();
        assertNull(new MainMenu().beforeOpenMenu(civilian));

        ClassManager.getInstance().syncExternalClass(player, "builder");
        assertEquals("builder", civilian.getTutorialPath());
        assertEquals(0, civilian.getTutorialIndex());

        ClassManager.getInstance().syncExternalClass(player, "warrior");
        assertEquals("warrior", civilian.getTutorialPath());
    }

    @Test
    public void tutorialKeepsItsPlaceBeforeThePathChoice() {
        civilian.setTutorialIndex(1);
        ClassManager.getInstance().syncExternalClass(player, "builder");
        assertEquals("default", civilian.getTutorialPath());
        assertEquals(1, civilian.getTutorialIndex());
    }

    @Test
    public void pathNeverLimitsGear() throws Exception {
        assertTrue(civilian.getCurrentClass().isItemAllowed(Material.NETHERITE_SWORD));
        setExternal(false);
        if (ConfigManager.getInstance().getUseClassesAndSpells()) {
            assertFalse(civilian.getCurrentClass().isItemAllowed(Material.NETHERITE_SWORD));
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    public void restartLoadsTheSameClassInsteadOfACopy() throws Exception {
        File oldData = Civs.dataLocation;
        Civs oldCivs = Civs.getInstance();
        Field civsField = staticField(Civs.class, "civs");
        Field useClasses = ConfigManager.class.getDeclaredField("useClassesAndSpells");
        useClasses.setAccessible(true);
        boolean oldUseClasses = ConfigManager.getInstance().getUseClassesAndSpells();
        Map<?, ?> classes = (Map<?, ?>) staticField(ClassManager.class, "classes").get(null);
        Map<Object, Object> oldClasses = new HashMap<>(classes);
        File data = Files.createTempDirectory("civs-classes").toFile();
        try {
            Civs.dataLocation = data;
            civsField.set(null, mock(Civs.class));
            useClasses.set(ConfigManager.getInstance(), true);
            classes.clear();
            CivClass saved = civClass("builder", 8);
            ClassManager.getInstance().saveClass(saved);

            ClassManager.getInstance().loadClasses();

            Set<?> loaded = (Set<?>) classes.get(player.getUniqueId());
            assertEquals(1, loaded.size());
            CivClass restored = (CivClass) loaded.iterator().next();
            assertEquals(saved.getId(), restored.getId());
            ClassManager.getInstance().saveClass(restored);
            assertEquals(1, new File(data, "class-data").list().length);

            ClassManager.getInstance().loadClasses();
            assertEquals("reload must not add a copy", 1, loaded.size());
        } finally {
            Civs.dataLocation = oldData;
            civsField.set(null, oldCivs);
            useClasses.set(ConfigManager.getInstance(), oldUseClasses);
            classes.clear();
            ((Map<Object, Object>) (Map<?, ?>) classes).putAll(oldClasses);
        }
    }

    private static Field staticField(Class<?> owner, String name) throws Exception {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }
}
