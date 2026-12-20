package com.tacticalarchetypes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;
import net.minecraftforge.common.ForgeConfigSpec;
import org.junit.jupiter.api.Test;

/**
 * Builds the common config spec in a plain unit test (no game loaded) and checks that every key of PLAN §5
 * is defined with the agreed default. Values are read from the spec's own default map, so no config file is
 * loaded and no game is started.
 */
class ConfigSpecTest {

    private static final List<String> KEYS = List.of(
            "enabled",
            "musha.enabled", "musha.damageBonusCap", "musha.movementSpeedCap", "musha.knockbackResistanceCap",
            "musha.healRatio", "musha.healCap",
            "musha.externalHealingMultiplier",
            "liberator.enabled", "liberator.bonusPerStack", "liberator.maxStacks", "liberator.secondsPerStack",
            "liberator.liberationSeconds",
            "mystic.enabled", "mystic.secondsPerStack", "mystic.maxStacks", "mystic.extraArrowDamageRatio",
            "mystic.extraArrowSpreadDegrees",
            "phalanx.enabled", "phalanx.sneakDamageReduction", "phalanx.burstDamage", "phalanx.burstRadius",
            "phalanx.burstCooldownSeconds",
            "swordmaster.enabled", "swordmaster.secondStrikeRatio",
            "reaper.enabled", "reaper.splashRadius", "reaper.splashRatio", "reaper.healPerEnemy",
            "reaper.maxTargetsHealed", "reaper.externalHealingMultiplier",
            "chain.enabled", "chain.maxBounces", "chain.searchRadius", "chain.hopRatio", "chain.slowTicks",
            "chain.cooldownSeconds",
            "incantation.enabled", "incantation.healRatio", "incantation.healCap", "incantation.cooldownSeconds",
            "guardian.enabled", "guardian.absorption", "guardian.durationSeconds", "guardian.cooldownSeconds",
            "allies.policy", "allies.healPets", "allies.radius");

    private static Object value(String path) {
        Object raw = TaConfig.SPEC.getValues().get(path);
        assertTrue(raw instanceof ForgeConfigSpec.ConfigValue<?>, "not a config value: " + path);
        return ((ForgeConfigSpec.ConfigValue<?>) raw).getDefault();
    }

    private static double number(String path) {
        return ((Number) value(path)).doubleValue();
    }

    @Test
    void specIsBuiltAndEveryPlannedKeyExists() {
        assertNotNull(TaConfig.SPEC);
        assertEquals(48, KEYS.size());
        for (String key : KEYS) {
            assertTrue(TaConfig.SPEC.getValues().contains(key), "missing config key: " + key);
        }
    }

    @Test
    void defaultsFollowTheTaskSheetAndOwnerRulings() {
        assertEquals(Boolean.TRUE, value("enabled"));
        for (Archetype archetype : Archetype.values()) {
            assertEquals(Boolean.TRUE, value(archetype.id() + ".enabled"), archetype.id() + ".enabled");
        }
        // owner ruling: ally radius 8.0 with range 1.0..8.0; mystic 1.0 second per stack
        assertEquals(8.0, number("allies.radius"), 1.0e-9);
        assertEquals(1.0, number("mystic.secondsPerStack"), 1.0e-9);
        assertEquals("SMART", String.valueOf(value("allies.policy")));
        assertEquals(Boolean.TRUE, value("allies.healPets"));

        assertEquals(0.50, number("musha.damageBonusCap"), 1.0e-9);
        assertEquals(0.25, number("musha.movementSpeedCap"), 1.0e-9);
        assertEquals(0.50, number("musha.knockbackResistanceCap"), 1.0e-9);
        assertEquals(0.30, number("musha.healRatio"), 1.0e-9);
        assertEquals(6.0, number("musha.healCap"), 1.0e-9);
        assertEquals(0.0, number("musha.externalHealingMultiplier"), 1.0e-9);

        assertEquals(0.10, number("liberator.bonusPerStack"), 1.0e-9);
        assertEquals(20, number("liberator.maxStacks"), 0.0);
        assertEquals(1.0, number("liberator.secondsPerStack"), 1.0e-9);
        assertEquals(3.0, number("liberator.liberationSeconds"), 1.0e-9);

        assertEquals(3, number("mystic.maxStacks"), 0.0);
        assertEquals(0.50, number("mystic.extraArrowDamageRatio"), 1.0e-9);
        assertEquals(2.5, number("mystic.extraArrowSpreadDegrees"), 1.0e-9);

        assertEquals(0.40, number("phalanx.sneakDamageReduction"), 1.0e-9);
        assertEquals(4.0, number("phalanx.burstDamage"), 1.0e-9);
        assertEquals(3.5, number("phalanx.burstRadius"), 1.0e-9);
        assertEquals(3.0, number("phalanx.burstCooldownSeconds"), 1.0e-9);

        assertEquals(0.50, number("swordmaster.secondStrikeRatio"), 1.0e-9);

        assertEquals(2.5, number("reaper.splashRadius"), 1.0e-9);
        assertEquals(0.50, number("reaper.splashRatio"), 1.0e-9);
        assertEquals(1.0, number("reaper.healPerEnemy"), 1.0e-9);
        assertEquals(3, number("reaper.maxTargetsHealed"), 0.0);
        assertEquals(0.0, number("reaper.externalHealingMultiplier"), 1.0e-9);

        assertEquals(2, number("chain.maxBounces"), 0.0);
        assertEquals(8.0, number("chain.searchRadius"), 1.0e-9);
        assertEquals(0.85, number("chain.hopRatio"), 1.0e-9);
        assertEquals(10, number("chain.slowTicks"), 0.0);
        assertEquals(0.5, number("chain.cooldownSeconds"), 1.0e-9);

        assertEquals(0.15, number("incantation.healRatio"), 1.0e-9);
        assertEquals(4.0, number("incantation.healCap"), 1.0e-9);
        assertEquals(0.3, number("incantation.cooldownSeconds"), 1.0e-9);

        assertEquals(4.0, number("guardian.absorption"), 1.0e-9);
        assertEquals(6.0, number("guardian.durationSeconds"), 1.0e-9);
        assertEquals(10.0, number("guardian.cooldownSeconds"), 1.0e-9);
    }

}
