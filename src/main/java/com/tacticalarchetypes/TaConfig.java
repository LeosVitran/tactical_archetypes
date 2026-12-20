package com.tacticalarchetypes;

import com.tacticalarchetypes.ally.AllyPolicy;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.event.config.ModConfigEvent;

/**
 * Common config (Forge 1.19.2 {@link ForgeConfigSpec}, registered as {@code tactical_archetypes-common.toml}).
 */
public final class TaConfig {

    public static final int CURRENT_CONFIG_VERSION = 2;

    public static final ForgeConfigSpec SPEC;

    // --- internal schema version for one-time default migrations ---
    public static final ForgeConfigSpec.IntValue CONFIG_VERSION;

    // --- master and per-enchantment switches ---
    public static final ForgeConfigSpec.BooleanValue MASTER_ENABLED;
    public static final ForgeConfigSpec.BooleanValue MUSHA_ENABLED;
    public static final ForgeConfigSpec.BooleanValue LIBERATOR_ENABLED;
    public static final ForgeConfigSpec.BooleanValue MYSTIC_ENABLED;
    public static final ForgeConfigSpec.BooleanValue PHALANX_ENABLED;
    public static final ForgeConfigSpec.BooleanValue SWORDMASTER_ENABLED;
    public static final ForgeConfigSpec.BooleanValue REAPER_ENABLED;
    public static final ForgeConfigSpec.BooleanValue CHAIN_ENABLED;
    public static final ForgeConfigSpec.BooleanValue INCANTATION_ENABLED;
    public static final ForgeConfigSpec.BooleanValue GUARDIAN_ENABLED;

    // --- allies ---
    public static final ForgeConfigSpec.EnumValue<AllyPolicy> ALLY_POLICY;
    public static final ForgeConfigSpec.BooleanValue ALLY_HEAL_PETS;
    public static final ForgeConfigSpec.DoubleValue ALLY_RADIUS;

    // --- musha (Soloblade) ---
    public static final ForgeConfigSpec.DoubleValue MUSHA_DAMAGE_BONUS_CAP;
    public static final ForgeConfigSpec.DoubleValue MUSHA_MOVEMENT_SPEED_CAP;
    public static final ForgeConfigSpec.DoubleValue MUSHA_KNOCKBACK_RESISTANCE_CAP;
    public static final ForgeConfigSpec.DoubleValue MUSHA_HEAL_RATIO;
    public static final ForgeConfigSpec.DoubleValue MUSHA_HEAL_CAP;
    public static final ForgeConfigSpec.DoubleValue MUSHA_EXTERNAL_HEALING_MULTIPLIER;

    // --- liberator (Liberator) ---
    public static final ForgeConfigSpec.DoubleValue LIBERATOR_BONUS_PER_STACK;
    public static final ForgeConfigSpec.IntValue LIBERATOR_MAX_STACKS;
    public static final ForgeConfigSpec.DoubleValue LIBERATOR_SECONDS_PER_STACK;
    public static final ForgeConfigSpec.DoubleValue LIBERATOR_LIBERATION_SECONDS;

    // --- mystic (Mystic Caster) ---
    public static final ForgeConfigSpec.DoubleValue MYSTIC_SECONDS_PER_STACK;
    public static final ForgeConfigSpec.IntValue MYSTIC_MAX_STACKS;
    public static final ForgeConfigSpec.DoubleValue MYSTIC_EXTRA_ARROW_DAMAGE_RATIO;
    public static final ForgeConfigSpec.DoubleValue MYSTIC_EXTRA_ARROW_SPREAD_DEGREES;

    // --- phalanx (Phalanx Caster) ---
    public static final ForgeConfigSpec.DoubleValue PHALANX_SNEAK_DAMAGE_REDUCTION;
    public static final ForgeConfigSpec.DoubleValue PHALANX_BURST_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue PHALANX_BURST_RADIUS;
    public static final ForgeConfigSpec.DoubleValue PHALANX_BURST_COOLDOWN_SECONDS;

    // --- swordmaster (Swordmaster) ---
    public static final ForgeConfigSpec.DoubleValue SWORDMASTER_SECOND_STRIKE_RATIO;

    // --- reaper (Reaper) ---
    public static final ForgeConfigSpec.DoubleValue REAPER_SPLASH_RADIUS;
    public static final ForgeConfigSpec.DoubleValue REAPER_SPLASH_RATIO;
    public static final ForgeConfigSpec.DoubleValue REAPER_HEAL_PER_ENEMY;
    public static final ForgeConfigSpec.IntValue REAPER_MAX_TARGETS_HEALED;
    public static final ForgeConfigSpec.DoubleValue REAPER_EXTERNAL_HEALING_MULTIPLIER;

    // --- chain (Chain Caster) ---
    public static final ForgeConfigSpec.IntValue CHAIN_MAX_BOUNCES;
    public static final ForgeConfigSpec.DoubleValue CHAIN_SEARCH_RADIUS;
    public static final ForgeConfigSpec.DoubleValue CHAIN_HOP_RATIO;
    public static final ForgeConfigSpec.IntValue CHAIN_SLOW_TICKS;
    public static final ForgeConfigSpec.DoubleValue CHAIN_COOLDOWN_SECONDS;

    // --- incantation (Incantation Medic) ---
    public static final ForgeConfigSpec.DoubleValue INCANTATION_HEAL_RATIO;
    public static final ForgeConfigSpec.DoubleValue INCANTATION_HEAL_CAP;
    public static final ForgeConfigSpec.DoubleValue INCANTATION_COOLDOWN_SECONDS;

    // --- guardian (Guardian) ---
    public static final ForgeConfigSpec.DoubleValue GUARDIAN_ABSORPTION;
    public static final ForgeConfigSpec.DoubleValue GUARDIAN_DURATION_SECONDS;
    public static final ForgeConfigSpec.DoubleValue GUARDIAN_COOLDOWN_SECONDS;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        CONFIG_VERSION = b.comment("Internal config schema version used to migrate old default values automatically when updating the mod.")
                .defineInRange("configVersion", 0, 0, 1000);

        MASTER_ENABLED = b.comment("Master switch. When false every archetype enchantment keeps its definition and book but has no effect, and temporary states are cleared.")
                .define("enabled", true);

        b.push("musha");
        MUSHA_ENABLED = b.comment("Enable Soloblade (internal id musha).").define("enabled", true);
        MUSHA_DAMAGE_BONUS_CAP = b.comment("Maximum melee damage bonus ratio reached at 50% health or below (0.50 = +50%).")
                .defineInRange("damageBonusCap", 0.50, 0.0, 5.0);
        MUSHA_MOVEMENT_SPEED_CAP = b.comment("Maximum movement-speed bonus ratio reached at 50% health or below (0.25 = +25%).")
                .defineInRange("movementSpeedCap", 0.25, 0.0, 2.0);
        MUSHA_KNOCKBACK_RESISTANCE_CAP = b.comment("Maximum knockback-resistance bonus reached at 50% health or below (0.50 = +50%).")
                .defineInRange("knockbackResistanceCap", 0.50, 0.0, 1.0);
        MUSHA_HEAL_RATIO = b.comment("Fraction of actual melee damage restored as health.").defineInRange("healRatio", 0.30, 0.0, 1.0);
        MUSHA_HEAL_CAP = b.comment("Maximum health restored per melee hit (HP).").defineInRange("healCap", 6.0, 0.0, 100.0);
        MUSHA_EXTERNAL_HEALING_MULTIPLIER = b.comment("Multiplier for EXTERNAL healing received while wearing Soloblade. Food and natural regeneration are always zero and are not relaxed by this value.")
                .defineInRange("externalHealingMultiplier", 0.0, 0.0, 1.0);
        b.pop();

        b.push("liberator");
        LIBERATOR_ENABLED = b.comment("Enable Liberator (internal id liberator).").define("enabled", true);
        LIBERATOR_BONUS_PER_STACK = b.comment("Melee damage bonus ratio per stack consumed when Liberation starts.").defineInRange("bonusPerStack", 0.10, 0.0, 1.0);
        LIBERATOR_MAX_STACKS = b.comment("Maximum stored stacks.").defineInRange("maxStacks", 20, 1, 200);
        LIBERATOR_SECONDS_PER_STACK = b.comment("Seconds of online time needed per stack.").defineInRange("secondsPerStack", 1.0, 0.05, 60.0);
        LIBERATOR_LIBERATION_SECONDS = b.comment("Duration of Liberation in seconds (round(seconds * 20) ticks; default 3.0 s = 60 ticks).")
                .defineInRange("liberationSeconds", 3.0, 0.5, 120.0);
        b.pop();

        b.push("mystic");
        MYSTIC_ENABLED = b.comment("Enable Mystic Caster (internal id mystic).").define("enabled", true);
        MYSTIC_SECONDS_PER_STACK = b.comment("Seconds of bow draw time per stack.").defineInRange("secondsPerStack", 1.0, 0.05, 60.0);
        MYSTIC_MAX_STACKS = b.comment("Maximum stacks while drawing a bow.").defineInRange("maxStacks", 3, 1, 10);
        MYSTIC_EXTRA_ARROW_DAMAGE_RATIO = b.comment("Damage of each extra arrow as a fraction of the main arrow's base damage.").defineInRange("extraArrowDamageRatio", 0.50, 0.0, 2.0);
        MYSTIC_EXTRA_ARROW_SPREAD_DEGREES = b.comment("Half-angle in degrees of the small random spread added to extra arrows.").defineInRange("extraArrowSpreadDegrees", 2.5, 0.0, 15.0);
        b.pop();

        b.push("phalanx");
        PHALANX_ENABLED = b.comment("Enable Phalanx Caster (internal id phalanx).").define("enabled", true);
        PHALANX_SNEAK_DAMAGE_REDUCTION = b.comment("Fraction of incoming damage removed while sneaking (0.40 = take 60%).").defineInRange("sneakDamageReduction", 0.40, 0.0, 0.95);
        PHALANX_BURST_DAMAGE = b.comment("Fixed damage of the burst triggered by a sneaking melee hit (HP).").defineInRange("burstDamage", 4.0, 0.0, 100.0);
        PHALANX_BURST_RADIUS = b.comment("Radius of the burst around the struck victim (blocks).").defineInRange("burstRadius", 3.5, 0.0, 16.0);
        PHALANX_BURST_COOLDOWN_SECONDS = b.comment("Cooldown between bursts (seconds).").defineInRange("burstCooldownSeconds", 3.0, 0.0, 120.0);
        b.pop();

        b.push("swordmaster");
        SWORDMASTER_ENABLED = b.comment("Enable Swordmaster (internal id swordmaster).").define("enabled", true);
        SWORDMASTER_SECOND_STRIKE_RATIO = b.comment("Second strike damage as a fraction of the actual damage of the first hit.").defineInRange("secondStrikeRatio", 0.50, 0.0, 1.0);
        b.pop();

        b.push("reaper");
        REAPER_ENABLED = b.comment("Enable Reaper (internal id reaper).").define("enabled", true);
        REAPER_SPLASH_RADIUS = b.comment("Radius around the struck victim for the splash (blocks).").defineInRange("splashRadius", 2.5, 0.0, 16.0);
        REAPER_SPLASH_RATIO = b.comment("Splash damage as a fraction of the actual melee damage.").defineInRange("splashRatio", 0.50, 0.0, 1.0);
        REAPER_HEAL_PER_ENEMY = b.comment("Health restored per damaged enemy (HP).").defineInRange("healPerEnemy", 1.0, 0.0, 20.0);
        REAPER_MAX_TARGETS_HEALED = b.comment("Maximum number of damaged enemies counted for healing per swing (including the main target).").defineInRange("maxTargetsHealed", 3, 1, 16);
        REAPER_EXTERNAL_HEALING_MULTIPLIER = b.comment("Multiplier for EXTERNAL healing received while wearing Reaper. Food and natural regeneration are always zero and are not relaxed by this value.")
                .defineInRange("externalHealingMultiplier", 0.0, 0.0, 1.0);
        b.pop();

        b.push("chain");
        CHAIN_ENABLED = b.comment("Enable Chain Caster (internal id chain).").define("enabled", true);
        CHAIN_MAX_BOUNCES = b.comment("Maximum number of extra bounces after the arrow hit.").defineInRange("maxBounces", 2, 0, 10);
        CHAIN_SEARCH_RADIUS = b.comment("Search radius around the previous target for each bounce (blocks).").defineInRange("searchRadius", 8.0, 0.5, 24.0);
        CHAIN_HOP_RATIO = b.comment("Each bounce deals this fraction of the previous hit's actual damage.").defineInRange("hopRatio", 0.85, 0.0, 1.0);
        CHAIN_SLOW_TICKS = b.comment("Duration of Slow I applied to a bounced target (ticks).").defineInRange("slowTicks", 10, 0, 200);
        CHAIN_COOLDOWN_SECONDS = b.comment("Per-player internal cooldown between arrow bounce triggers (seconds).").defineInRange("cooldownSeconds", 0.5, 0.0, 60.0);
        b.pop();

        b.push("incantation");
        INCANTATION_ENABLED = b.comment("Enable Incantation Medic (internal id incantation).").define("enabled", true);
        INCANTATION_HEAL_RATIO = b.comment("Healing as a fraction of the actual melee damage.").defineInRange("healRatio", 0.15, 0.0, 1.0);
        INCANTATION_HEAL_CAP = b.comment("Maximum healing per trigger (HP).").defineInRange("healCap", 4.0, 0.0, 100.0);
        INCANTATION_COOLDOWN_SECONDS = b.comment("Cooldown after a successful heal (seconds).").defineInRange("cooldownSeconds", 0.3, 0.0, 60.0);
        b.pop();

        b.push("guardian");
        GUARDIAN_ENABLED = b.comment("Enable Guardian (internal id guardian).").define("enabled", true);
        GUARDIAN_ABSORPTION = b.comment("Absorption HP granted to each shielded target.").defineInRange("absorption", 4.0, 0.0, 40.0);
        GUARDIAN_DURATION_SECONDS = b.comment("Duration of the granted absorption (seconds).").defineInRange("durationSeconds", 6.0, 0.5, 120.0);
        GUARDIAN_COOLDOWN_SECONDS = b.comment("Cooldown after a successful shield block trigger (seconds).").defineInRange("cooldownSeconds", 10.0, 0.0, 300.0);
        b.pop();

        b.push("allies");
        ALLY_POLICY = b.comment("Which players count as allies for support effects: SMART, ALL_PLAYERS, TEAM_ONLY, PETS_ONLY.")
                .defineEnum("policy", AllyPolicy.SMART);
        ALLY_HEAL_PETS = b.comment("Whether owned pets and mounts count as allies. Entities tagged tactical_archetypes:allies always count.").define("healPets", true);
        ALLY_RADIUS = b.comment("Shared ally radius for support effects (blocks, 1.0..8.0).").defineInRange("radius", 8.0, 1.0, 8.0);
        b.pop();

        SPEC = b.build();
    }

    private TaConfig() {
    }

    public static void onConfigLoading(ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() != SPEC) {
            return;
        }
        migrateDefaultsIfNeeded();
    }

    public static void migrateDefaultsIfNeeded() {
        if (!SPEC.isLoaded()) {
            return;
        }
        int version = CONFIG_VERSION.get();
        if (version >= CURRENT_CONFIG_VERSION) {
            return;
        }
        if (Math.abs(LIBERATOR_LIBERATION_SECONDS.get() - 10.0) < 1.0e-6) {
            LIBERATOR_LIBERATION_SECONDS.set(3.0);
        }
        if (Math.abs(CHAIN_SEARCH_RADIUS.get() - 4.0) < 1.0e-6) {
            CHAIN_SEARCH_RADIUS.set(8.0);
        }
        if (Math.abs(MUSHA_HEAL_RATIO.get() - 0.15) < 1.0e-6) {
            MUSHA_HEAL_RATIO.set(0.30);
        }
        if (Math.abs(MUSHA_HEAL_CAP.get() - 2.0) < 1.0e-6) {
            MUSHA_HEAL_CAP.set(6.0);
        }
        CONFIG_VERSION.set(CURRENT_CONFIG_VERSION);
        SPEC.save();
        TacticalArchetypes.LOGGER.info("Migrated {} config defaults to schema version {}",
                TacticalArchetypes.MODID, CURRENT_CONFIG_VERSION);
    }

    public static boolean isLoaded() {
        return SPEC.isLoaded();
    }

    public static boolean isEnchantmentEnabled(Archetype archetype) {
        return switch (archetype) {
            case MUSHA -> MUSHA_ENABLED.get();
            case LIBERATOR -> LIBERATOR_ENABLED.get();
            case MYSTIC -> MYSTIC_ENABLED.get();
            case PHALANX -> PHALANX_ENABLED.get();
            case SWORDMASTER -> SWORDMASTER_ENABLED.get();
            case REAPER -> REAPER_ENABLED.get();
            case CHAIN -> CHAIN_ENABLED.get();
            case INCANTATION -> INCANTATION_ENABLED.get();
            case GUARDIAN -> GUARDIAN_ENABLED.get();
        };
    }

    public static boolean isEffectivelyEnabled(Archetype archetype) {
        return MASTER_ENABLED.get() && isEnchantmentEnabled(archetype);
    }
}
