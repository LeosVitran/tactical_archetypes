package com.tacticalarchetypes.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tacticalarchetypes.TestResources;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Static validation of the data files (no game/server is started). Mirrors PLAN §4 and §13.
 */
class EnchantmentDataFilesTest {

    private static final String NS = "tactical_archetypes";
    private static final String CHEST = "#minecraft:enchantable/chest_armor";
    private static final String CHEST_EXCLUSIVE = "#tactical_archetypes:exclusive_set/chest_archetype";
    private static final String RANGED_EXCLUSIVE = "#tactical_archetypes:exclusive_set/ranged_caster";

    private record Expected(int weight, int anvilCost, String supportedItems, List<String> slots, String exclusiveSet) {
    }

    private static final Map<String, Expected> ENCHANTMENTS = new LinkedHashMap<>();
    private static final List<String> ALL_IDS = List.of(
            "musha", "liberator", "mystic", "phalanx", "swordmaster", "reaper", "chain", "incantation", "guardian");

    static {
        ENCHANTMENTS.put("musha", new Expected(4, 4, CHEST, List.of("chest"), CHEST_EXCLUSIVE));
        ENCHANTMENTS.put("liberator", new Expected(2, 8, CHEST, List.of("chest"), CHEST_EXCLUSIVE));
        ENCHANTMENTS.put("mystic", new Expected(6, 4, "#minecraft:enchantable/bow", List.of("mainhand"), RANGED_EXCLUSIVE));
        ENCHANTMENTS.put("phalanx", new Expected(3, 6, CHEST, List.of("chest"), CHEST_EXCLUSIVE));
        ENCHANTMENTS.put("swordmaster", new Expected(10, 4, "#minecraft:enchantable/sword", List.of("mainhand"), null));
        ENCHANTMENTS.put("reaper", new Expected(3, 8, CHEST, List.of("chest"), CHEST_EXCLUSIVE));
        ENCHANTMENTS.put("chain", new Expected(2, 4, "#tactical_archetypes:enchantable/chain", List.of("hand"), RANGED_EXCLUSIVE));
        ENCHANTMENTS.put("incantation", new Expected(4, 4, CHEST, List.of("chest"), CHEST_EXCLUSIVE));
        ENCHANTMENTS.put("guardian", new Expected(4, 6, "#tactical_archetypes:shield_enchantable", List.of("hand"), null));
    }

    private static JsonObject json(String relativePath) throws Exception {
        return JsonParser.parseString(TestResources.load(relativePath)).getAsJsonObject();
    }

    private static List<String> strings(JsonObject object, String member) {
        List<String> out = new ArrayList<>();
        for (JsonElement element : object.getAsJsonArray(member)) {
            out.add(element.getAsString());
        }
        return out;
    }

    @Test
    void allNineEnchantmentFilesFollowTheSchemaAndBalanceTable() throws Exception {
        assertEquals(9, ENCHANTMENTS.size());
        assertEquals(new LinkedHashSet<>(ALL_IDS), new LinkedHashSet<>(ENCHANTMENTS.keySet()));
        for (Map.Entry<String, Expected> entry : ENCHANTMENTS.entrySet()) {
            String id = entry.getKey();
            Expected expected = entry.getValue();
            String path = "data/" + NS + "/enchantment/" + id + ".json";
            JsonObject o = json(path);

            // description is a translate component pointing at the lang key
            JsonObject description = o.getAsJsonObject("description");
            assertEquals("enchantment." + NS + "." + id, description.get("translate").getAsString(), path);
            assertEquals(1, description.size(), path + " description should only carry translate");

            assertEquals(1, o.get("max_level").getAsInt(), path + " max_level");
            assertEquals(expected.weight(), o.get("weight").getAsInt(), path + " weight");
            assertEquals(expected.anvilCost(), o.get("anvil_cost").getAsInt(), path + " anvil_cost");

            JsonObject minCost = o.getAsJsonObject("min_cost");
            assertEquals(1, minCost.get("base").getAsInt(), path + " min_cost.base");
            assertEquals(0, minCost.get("per_level_above_first").getAsInt(), path + " min_cost.per_level_above_first");
            assertEquals(2, minCost.size(), path + " min_cost keys");
            JsonObject maxCost = o.getAsJsonObject("max_cost");
            assertEquals(50, maxCost.get("base").getAsInt(), path + " max_cost.base");
            assertEquals(0, maxCost.get("per_level_above_first").getAsInt(), path + " max_cost.per_level_above_first");
            assertEquals(2, maxCost.size(), path + " max_cost keys");

            assertEquals(expected.supportedItems(), o.get("supported_items").getAsString(), path + " supported_items");
            assertEquals(expected.supportedItems(), o.get("primary_items").getAsString(), path + " primary_items");
            assertEquals(expected.slots(), strings(o, "slots"), path + " slots");

            if (expected.exclusiveSet() == null) {
                assertFalse(o.has("exclusive_set"), path + " must not declare an exclusive set");
            } else {
                assertEquals(expected.exclusiveSet(), o.get("exclusive_set").getAsString(), path + " exclusive_set");
            }

            assertFalse(o.has("effects"), path + " must not declare effects (logic is event driven)");
            Set<String> expectedKeys = new LinkedHashSet<>(List.of(
                    "anvil_cost", "description", "max_cost", "max_level", "min_cost", "primary_items", "slots",
                    "supported_items", "weight"));
            if (expected.exclusiveSet() != null) {
                expectedKeys.add("exclusive_set");
            }
            assertEquals(expectedKeys, o.keySet(), path + " keys");
        }
    }

    @Test
    void chestEnchantmentsShareOneFiveWayExclusiveSet() throws Exception {
        JsonObject chest = json("data/" + NS + "/tags/enchantment/exclusive_set/chest_archetype.json");
        assertEquals(List.of(
                "tactical_archetypes:musha",
                "tactical_archetypes:liberator",
                "tactical_archetypes:phalanx",
                "tactical_archetypes:reaper",
                "tactical_archetypes:incantation"), strings(chest, "values"));
        assertEquals(1, chest.size(), "an unconditional tag only needs values");

        JsonObject ranged = json("data/" + NS + "/tags/enchantment/exclusive_set/ranged_caster.json");
        assertEquals(List.of("tactical_archetypes:mystic", "tactical_archetypes:chain"), strings(ranged, "values"));
        assertEquals(1, ranged.size());

        // Every member of the chest tag references that same tag in its JSON, and nobody else does.
        Set<String> chestMembers = new LinkedHashSet<>();
        for (String id : ALL_IDS) {
            JsonObject o = json("data/" + NS + "/enchantment/" + id + ".json");
            if (o.has("exclusive_set") && CHEST_EXCLUSIVE.equals(o.get("exclusive_set").getAsString())) {
                chestMembers.add(NS + ":" + id);
            }
        }
        assertEquals(new LinkedHashSet<>(strings(chest, "values")), chestMembers);
    }

    @Test
    void itemTagsSupportShieldsAndBothBowAndCrossbowForChain() throws Exception {
        JsonObject shield = json("data/" + NS + "/tags/item/shield_enchantable.json");
        assertEquals(List.of("minecraft:shield"), strings(shield, "values"));
        assertEquals(1, shield.size());

        JsonObject chain = json("data/" + NS + "/tags/item/enchantable/chain.json");
        assertEquals(List.of("#minecraft:enchantable/bow", "#minecraft:enchantable/crossbow"), strings(chain, "values"));
        assertEquals(1, chain.size());
    }

    @Test
    void alliesEntityTagExistsAndIsEmptyForModpacksToExtend() throws Exception {
        JsonObject allies = json("data/" + NS + "/tags/entity_type/allies.json");
        assertEquals(List.of(), strings(allies, "values"));
        assertEquals(1, allies.size());
    }

    @Test
    void nonTreasureTagAppendsAllNineWithReplaceFalse() throws Exception {
        JsonObject o = json("data/minecraft/tags/enchantment/non_treasure.json");
        assertTrue(o.has("replace"), "replace must be explicit false so vanilla entries are merged");
        assertFalse(o.get("replace").getAsBoolean());
        assertEquals(2, o.size());
        List<String> values = strings(o, "values");
        assertEquals(9, values.size(), "only our nine entries are appended");
        assertEquals(new ArrayList<>(ALL_IDS.stream().map(id -> NS + ":" + id).toList()), values);
        // no treasure tag override is shipped (must not become treasure-only)
        assertFalse(EnchantmentDataFilesTest.class.getResourceAsStream(
                "/data/minecraft/tags/enchantment/treasure.json") != null
                && TestResources.load("data/minecraft/tags/enchantment/treasure.json").contains(NS),
                "the mod must not inject itself into the treasure tag");
    }

    @Test
    void fourCustomDamageTypesFollowTheDamageTypeSchema() throws Exception {
        for (String name : List.of("secondary_slash", "phalanx_burst", "reaper_splash", "chain_bounce")) {
            String path = "data/" + NS + "/damage_type/" + name + ".json";
            JsonObject o = json(path);
            assertEquals(0.0, o.get("exhaustion").getAsDouble(), 0.0, path + " exhaustion");
            assertEquals(NS + "." + name, o.get("message_id").getAsString(), path + " message_id");
            assertEquals("never", o.get("scaling").getAsString(), path + " scaling");
            assertEquals(Set.of("exhaustion", "message_id", "scaling"), o.keySet(), path + " keys");
            assertFalse(o.has("effects"), "effects is optional and omitted");
        }
    }

    @Test
    void sixDamageTypeTagsBypassAndContainAllFourTypes() throws Exception {
        List<String> expectedTypes = List.of(
                "tactical_archetypes:secondary_slash",
                "tactical_archetypes:phalanx_burst",
                "tactical_archetypes:reaper_splash",
                "tactical_archetypes:chain_bounce");
        for (String tag : List.of("bypasses_armor", "bypasses_cooldown", "bypasses_enchantments",
                "bypasses_resistance", "bypasses_shield", "no_knockback")) {
            String path = "data/minecraft/tags/damage_type/" + tag + ".json";
            JsonObject o = json(path);
            assertTrue(o.has("replace"), path + " must declare replace");
            assertFalse(o.get("replace").getAsBoolean(), path + " replace must be false");
            assertEquals(2, o.size(), path + " only replace and values");
            assertEquals(expectedTypes, strings(o, "values"), path + " values");
        }
        // bypasses_invulnerability must never be touched (creative/spectator stay immune)
        assertFalse(EnchantmentDataFilesTest.class.getResourceAsStream(
                "/data/minecraft/tags/damage_type/bypasses_invulnerability.json") != null
                && TestResources.load("data/minecraft/tags/damage_type/bypasses_invulnerability.json").contains(NS));
    }
}
