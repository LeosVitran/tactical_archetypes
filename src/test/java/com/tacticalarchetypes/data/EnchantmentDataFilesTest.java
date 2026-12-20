package com.tacticalarchetypes.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tacticalarchetypes.Archetype;
import com.tacticalarchetypes.TestResources;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Static validation of the 1.20.1 resource and datapack files (no game/server started).
 */
class EnchantmentDataFilesTest {

    private static final String NS = "tactical_archetypes";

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
    void allNineArchetypesExist() {
        assertEquals(9, Archetype.values().length);
    }

    @Test
    void itemTagsSupportShieldsAndBothBowAndCrossbowForChain() throws Exception {
        JsonObject shield = json("data/" + NS + "/tags/items/shield_enchantable.json");
        assertEquals(List.of("minecraft:shield"), strings(shield, "values"));
        assertEquals(1, shield.size());

        JsonObject chain = json("data/" + NS + "/tags/items/enchantable/chain.json");
        assertEquals(List.of("minecraft:bow", "minecraft:crossbow"), strings(chain, "values"));
        assertEquals(1, chain.size());
    }

    @Test
    void alliesEntityTagExistsAndIsEmptyForModpacksToExtend() throws Exception {
        JsonObject allies = json("data/" + NS + "/tags/entity_types/allies.json");
        assertEquals(List.of(), strings(allies, "values"));
        assertEquals(1, allies.size());
    }

    @Test
    void fourCustomDamageTypesAndFiveBypassTagsExistFor1201() throws Exception {
        for (String name : List.of("secondary_slash", "phalanx_burst", "reaper_splash", "chain_bounce")) {
            String path = "data/" + NS + "/damage_type/" + name + ".json";
            JsonObject o = json(path);
            assertEquals(0.0, o.get("exhaustion").getAsDouble(), 0.0, path + " exhaustion");
            assertEquals(NS + "." + name, o.get("message_id").getAsString(), path + " message_id");
            assertEquals("never", o.get("scaling").getAsString(), path + " scaling");
            assertEquals(Set.of("exhaustion", "message_id", "scaling"), o.keySet(), path + " keys");
        }
        List<String> expectedTypes = List.of(
                "tactical_archetypes:secondary_slash",
                "tactical_archetypes:phalanx_burst",
                "tactical_archetypes:reaper_splash",
                "tactical_archetypes:chain_bounce");
        for (String tag : List.of("bypasses_armor", "bypasses_cooldown", "bypasses_enchantments",
                "bypasses_resistance", "bypasses_shield")) {
            String path = "data/minecraft/tags/damage_type/" + tag + ".json";
            JsonObject o = json(path);
            assertTrue(o.has("replace"), path + " must declare replace");
            assertFalse(o.get("replace").getAsBoolean(), path + " replace must be false");
            assertEquals(expectedTypes, strings(o, "values"), path + " values");
        }
    }

    @Test
    void packMcmetaUsesMinecraft1201PackFormats() throws Exception {
        JsonObject meta = json("pack.mcmeta");
        JsonObject pack = meta.getAsJsonObject("pack");
        assertEquals(15, pack.get("pack_format").getAsInt());
        assertEquals(12, pack.get("forge:server_data_pack_format").getAsInt());
    }

    @Test
    void customVfxTexturesExistInResources() {
        for (String name : List.of("magic_circle", "slash_arc", "shockwave_ring", "beam_glow", "flare_orb", "shield_hex")) {
            String path = "/assets/" + NS + "/textures/vfx/" + name + ".png";
            assertTrue(EnchantmentDataFilesTest.class.getResourceAsStream(path) != null, "Missing VFX texture: " + path);
        }
    }
}
