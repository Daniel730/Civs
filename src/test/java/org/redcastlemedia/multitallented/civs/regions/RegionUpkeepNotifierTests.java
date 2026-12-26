package org.redcastlemedia.multitallented.civs.regions;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.Test;

public class RegionUpkeepNotifierTests {

    @Test
    public void unknownNamesStayAsTheyAre() {
        assertEquals("[Civs] Mina parou: coloque ? aqui", PlainTextComponentSerializer.plainText().serialize(
                RegionUpkeepNotifier.withItemNames("[Civs] Mina parou: coloque $2 aqui", List.of("?"))));
    }

    @Test
    public void itemsAreNamedByThePlayersOwnGame() {
        Component message = RegionUpkeepNotifier.withItemNames("Coloque $2", List.of("STONE_AXE", "WHEAT"));
        assertEquals(List.of("item.minecraft.stone_axe", "item.minecraft.wheat"), translated(message));
    }

    @Test
    public void aFarmThatWorksWithOneOfItsToolsIsNotStuck() {
        assertFalse(RegionUpkeepNotifier.isStuck(3, 4));
        assertTrue(RegionUpkeepNotifier.isStuck(4, 4));
        assertFalse(RegionUpkeepNotifier.isStuck(0, 0));
    }

    private static List<String> translated(Component component) {
        List<String> keys = new java.util.ArrayList<>();
        if (component instanceof TranslatableComponent translatable) {
            keys.add(translatable.key());
        }
        component.children().forEach(child -> keys.addAll(translated(child)));
        return keys;
    }
}
