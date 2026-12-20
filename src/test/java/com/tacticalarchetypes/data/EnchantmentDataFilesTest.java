package com.tacticalarchetypes.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tacticalarchetypes.Archetype;
import com.tacticalarchetypes.TestResources;
import com.tacticalarchetypes.enchant.TaDamageTypes;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Static validation of the 1.19.2 resource and datapack tag files (no game/server started).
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
    void allNineArchetypesAndFourDamageSourcesExist() {
        assertEquals(9, Archetype.values().length);
        assertEquals(4, TaDamageTypes.all().size());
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
    void packMcmetaUsesMinecraft1192PackFormats() throws Exception {
        JsonObject meta = json("pack.mcmeta");
        JsonObject pack = meta.getAsJsonObject("pack");
        assertEquals(9, pack.get("pack_format").getAsInt());
        assertEquals(9, pack.get("forge:resource_pack_format").getAsInt());
        assertEquals(10, pack.get("forge:data_pack_format").getAsInt());
    }

    @Test
    void customVfxTexturesExistInResources() {
        for (String name : List.of("magic_circle", "slash_arc", "shockwave_ring", "beam_glow", "flare_orb", "shield_hex")) {
            String path = "/assets/" + NS + "/textures/vfx/" + name + ".png";
            assertTrue(EnchantmentDataFilesTest.class.getResourceAsStream(path) != null, "Missing VFX texture: " + path);
        }
    }
}
