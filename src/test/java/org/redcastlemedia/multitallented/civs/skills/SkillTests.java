package org.redcastlemedia.multitallented.civs.skills;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.bukkit.Material;
import org.junit.Before;
import org.junit.Test;
import org.redcastlemedia.multitallented.civs.TestUtil;
import org.redcastlemedia.multitallented.civs.civilians.Civilian;
import org.redcastlemedia.multitallented.civs.civilians.CivilianManager;
import org.redcastlemedia.multitallented.civs.items.ItemManager;
import org.redcastlemedia.multitallented.civs.regions.RegionType;
import org.redcastlemedia.multitallented.civs.skills.CivSkills;
import org.redcastlemedia.multitallented.civs.skills.Skill;
import org.redcastlemedia.multitallented.civs.skills.SkillManager;
import org.redcastlemedia.multitallented.civs.spells.SpellManager;

public class SkillTests extends TestUtil {

    private Skill skill;
    private Civilian civilian;

    @Before
    public void setup() {
        // Other test classes empty the manager, and then every getCivilian returns a new one.
        CivilianManager.getInstance().createDefaultCivilian(TestUtil.player);
        civilian = CivilianManager.getInstance().getCivilian(TestUtil.player.getUniqueId());
        String skillName = CivSkills.CRAFTING.name().toLowerCase();
        skill = new Skill(skillName);
        civilian.getSkills().clear();
        civilian.getSkills().put(skillName, skill);
    }



    @Test
    public void expShouldCalcProperly() {
        skill.getAccomplishments().put(Material.OAK_PLANKS.name(), 9);
        skill.getAccomplishments().put(Material.CHEST.name(), 2);
        assertEquals(48, skill.getTotalExp(), 0.1);
    }

    @Test
    public void priceShouldGetDiscounted() {
        RegionType regionType = (RegionType) ItemManager.getInstance().getItemType("arrow_factory");
        assertNotNull(regionType);
        skill.getAccomplishments().put(Material.OAK_PLANKS.name(), 9);
        skill.getAccomplishments().put(Material.CHEST.name(), 9);
        skill.getAccomplishments().put(Material.STICK.name(), 9);
        double expectedDiscount = (1.0 - (90.0 / 3000.0 * 0.3)) * regionType.getRawPrice();
        assertEquals(90.0, skill.getTotalExp(), 0.1);
        Civilian civilian = CivilianManager.getInstance().getCivilian(player.getUniqueId());
        assertEquals(expectedDiscount, regionType.getPrice(civilian), 0.001);
    }

    @Test
    public void maxedSkillsNeverMakeABuildingFree() {
        RegionType church = (RegionType) ItemManager.getInstance().getItemType("church");
        for (String name : SkillManager.getInstance().getSkills().keySet()) {
            Skill maxed = new Skill(name);
            maxed.setBonusExp(SkillManager.getInstance().getSkillType(name).getMaxExp());
            civilian.getSkills().put(name, maxed);
        }
        assertEquals(church.getRawPrice() * 0.25, church.getPrice(civilian), 0.001);
    }

    @Test
    public void killsCountForTheWeaponThatDealtThem() {
        assertEquals(CivSkills.SWORD, SkillListener.killSkill(Material.IRON_SWORD));
        assertEquals(CivSkills.AXE, SkillListener.killSkill(Material.NETHERITE_AXE));
        assertEquals(CivSkills.BOW, SkillListener.killSkill(Material.BOW));
        assertEquals(CivSkills.CROSSBOW, SkillListener.killSkill(Material.CROSSBOW));
        assertEquals(CivSkills.TRIDENT, SkillListener.killSkill(Material.TRIDENT));
        assertNull(SkillListener.killSkill(Material.DIAMOND_PICKAXE));
    }

    @Test
    public void everySpellSlotOpensWithinTheHighestClassLevel() {
        assertEquals(0, SpellManager.slotLevel(1, 8));
        assertEquals(6, SpellManager.slotLevel(2, 8));
        assertEquals(8, SpellManager.slotLevel(3, 8));
        assertEquals(12, SpellManager.slotLevel(3, 30));
    }

    @Test
    public void skillBarShouldBeCorrectLength() {
        skill.getAccomplishments().put(Material.OAK_PLANKS.name(), 9);
        skill.getAccomplishments().put(Material.CHEST.name(), 9);
        skill.getAccomplishments().put(Material.BREAD.name(), 9);
        skill.getAccomplishments().put(Material.FURNACE.name(), 9);
        skill.getAccomplishments().put(Material.STONE_PICKAXE.name(), 9);
        skill.getAccomplishments().put(Material.OAK_PLANKS.name(), 9);
        skill.getAccomplishments().put(Material.STONE_AXE.name(), 9);
        skill.getAccomplishments().put(Material.OAK_BOAT.name(), 9);
        assertEquals(56, skill.getCurrentExpAsBar("en").length());
        assertEquals(24, skill.getExpToNextLevelAsBar("en").length());
    }

    @Test
    public void levelShouldCalcCorrectly() {
        skill.getAccomplishments().put(Material.OAK_PLANKS.name(), 9);
        skill.getAccomplishments().put(Material.CHEST.name(), 9);
        skill.getAccomplishments().put(Material.BREAD.name(), 9);
        skill.getAccomplishments().put(Material.FURNACE.name(), 9);
        skill.getAccomplishments().put(Material.STONE_PICKAXE.name(), 9);
        skill.getAccomplishments().put(Material.OAK_PLANKS.name(), 9);
        skill.getAccomplishments().put(Material.STONE_AXE.name(), 9);
        skill.getAccomplishments().put(Material.OAK_BOAT.name(), 9);
        skill.getAccomplishments().put(Material.CRAFTING_TABLE.name(), 9);
        skill.getAccomplishments().put(Material.RED_BED.name(), 9);
        skill.getAccomplishments().put(Material.STICK.name(), 9);
        skill.getAccomplishments().put(Material.OAK_STAIRS.name(), 9);
        skill.getAccomplishments().put(Material.OAK_TRAPDOOR.name(), 9);
        skill.getAccomplishments().put(Material.OAK_BUTTON.name(), 9);
        skill.getAccomplishments().put(Material.OAK_PRESSURE_PLATE.name(), 9);
        skill.getAccomplishments().put(Material.OAK_DOOR.name(), 9);
        skill.getAccomplishments().put(Material.OAK_FENCE.name(), 9);
        skill.getAccomplishments().put(Material.OAK_FENCE_GATE.name(), 9);
        skill.getAccomplishments().put(Material.OAK_SLAB.name(), 9);
        assertEquals(1, skill.getLevel());
    }

    @Test
    public void maxLevelSkillShouldDisplayCorrectly() {
        Skill skill = new Skill("sword");
        skill.getAccomplishments().put("COW", 10);
        skill.getAccomplishments().put("ZOMBIE", 10);
        skill.getAccomplishments().put("CHICKEN", 3);
        skill.getAccomplishments().put("PIG", 10);
        skill.getAccomplishments().put("SHEEP", 10);
        skill.getAccomplishments().put("SALMON", 5);
        skill.getAccomplishments().put("CREEPER", 10);
        skill.getAccomplishments().put("SKELETON", 10);
        skill.getAccomplishments().put("SPIDER", 9);
        skill.getAccomplishments().put("SQUID", 10);
        skill.getAccomplishments().put("ENDERMAN", 2);
        skill.getAccomplishments().put("PHANTOM", 10);
        skill.getAccomplishments().put("BEE", 10);
        civilian.getSkills().put("sword", skill);
        assertEquals(0, skill.getExpToNextLevel(), 0.01);
        assertEquals(300, skill.getCurrentLevelExp(), 0.01);
    }
}
