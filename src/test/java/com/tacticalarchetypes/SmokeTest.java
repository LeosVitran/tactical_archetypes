package com.tacticalarchetypes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.neoforged.fml.common.Mod;
import org.junit.jupiter.api.Test;

/**
 * Minimal skeleton test: mod identity constants and the {@link Mod} annotation agree.
 * Does not start a game client or server.
 */
class SmokeTest {

    @Test
    void modIdentityConstantsAreStable() {
        assertEquals("tactical_archetypes", TacticalArchetypes.MODID);
        assertEquals("Tactical Archetypes", TacticalArchetypes.MOD_NAME);
        assertEquals("0.2.1", TacticalArchetypes.MOD_VERSION);
        assertTrue(TacticalArchetypes.MODID.matches("[a-z][a-z0-9_]*"),
                "mod id must be a valid NeoForge mod id");
    }

    @Test
    void modAnnotationUsesSameId() {
        Mod annotation = TacticalArchetypes.class.getAnnotation(Mod.class);
        assertNotNull(annotation, "@Mod must be present on the entry point");
        assertEquals(TacticalArchetypes.MODID, annotation.value());
    }
}
