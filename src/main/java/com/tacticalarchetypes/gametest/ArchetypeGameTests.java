package com.tacticalarchetypes.gametest;

import com.mojang.authlib.GameProfile;
import com.tacticalarchetypes.Archetype;
import com.tacticalarchetypes.TacticalArchetypes;
import com.tacticalarchetypes.combat.ExternalHealingGuard;
import com.tacticalarchetypes.creative.CreativeTabContributor;
import com.tacticalarchetypes.creative.EnchantedBookVariants;
import com.tacticalarchetypes.creative.TaCreativeTabs;
import com.tacticalarchetypes.handler.GuardianShieldManager;
import com.tacticalarchetypes.handler.LiberatorHandler;
import com.tacticalarchetypes.handler.MushaHandler;
import com.tacticalarchetypes.handler.MysticHandler;
import com.tacticalarchetypes.handler.PhalanxHandler;
import com.tacticalarchetypes.handler.ReaperHandler;
import com.tacticalarchetypes.handler.SwordmasterHandler;
import com.tacticalarchetypes.math.LiberatorClock;
import com.tacticalarchetypes.state.PlayerArchetypeState;
import com.tacticalarchetypes.state.TaAttachments;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.ArrowLooseEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Headless runtime verification. Run with {@code .\gradlew.bat runGameTestServer}.
 *
 * <p>These tests exercise the real 1.21.1 registries, data pack loading and the event pipeline through
 * {@code LivingEntity#hurt}, not just the pure formulas covered by JUnit. The class and its empty structure
 * template are test-only and excluded from the release jar by {@code build.gradle}.</p>
 */
@GameTestHolder(TacticalArchetypes.MODID)
@PrefixGameTestTemplate(false)
public final class ArchetypeGameTests {

    private ArchetypeGameTests() {
    }

    private static FakePlayer player(GameTestHelper helper, String name) {
        return FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), name));
    }

    /** FakePlayerFactory does not place the player in the test structure; proximity checks need this. */
    private static void placeInTest(GameTestHelper helper, FakePlayer player) {
        Vec3 center = Vec3.atCenterOf(helper.absolutePos(new BlockPos(0, 1, 0)));
        player.setPos(center.x, center.y, center.z);
    }

    private static Holder<Enchantment> holder(GameTestHelper helper, Archetype archetype) {
        Registry<Enchantment> registry = helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        return registry.getHolderOrThrow(archetype.key());
    }

    private static ItemStack enchanted(GameTestHelper helper, Item item, Archetype archetype) {
        ItemStack stack = new ItemStack(item);
        stack.enchant(holder(helper, archetype), 1);
        return stack;
    }

    private static Zombie zombie(GameTestHelper helper, float x, float y, float z) {
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, x, y, z);
        zombie.setNoAi(true);
        zombie.setNoGravity(true);
        AttributeInstance armor = zombie.getAttribute(Attributes.ARMOR);
        if (armor != null) {
            armor.setBaseValue(0.0);
        }
        AttributeInstance toughness = zombie.getAttribute(Attributes.ARMOR_TOUGHNESS);
        if (toughness != null) {
            toughness.setBaseValue(0.0);
        }
        return zombie;
    }

    private static boolean near(float actual, float expected, float tolerance) {
        return Math.abs(actual - expected) <= tolerance;
    }

    // ------------------------------------------------------------------ data and availability

    @GameTest(template = "gametest_empty")
    public static void enchantmentsLoadWithCorrectSchemaAndPools(GameTestHelper helper) {
        Registry<Enchantment> registry = helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        Map<Archetype, Integer> weights = new EnumMap<>(Archetype.class);
        weights.put(Archetype.MUSHA, 4);
        weights.put(Archetype.LIBERATOR, 2);
        weights.put(Archetype.MYSTIC, 6);
        weights.put(Archetype.PHALANX, 3);
        weights.put(Archetype.SWORDMASTER, 10);
        weights.put(Archetype.REAPER, 3);
        weights.put(Archetype.CHAIN, 2);
        weights.put(Archetype.INCANTATION, 4);
        weights.put(Archetype.GUARDIAN, 4);

        for (Archetype archetype : Archetype.values()) {
            Holder<Enchantment> h = registry.getHolderOrThrow(archetype.key());
            helper.assertTrue(h.value().getMaxLevel() == 1, archetype.id() + " must be single level");
            helper.assertTrue(h.value().getWeight() == weights.get(archetype),
                    archetype.id() + " weight mismatch: " + h.value().getWeight());
        }

        Holder<Enchantment> musha = holder(helper, Archetype.MUSHA);
        Holder<Enchantment> liberator = holder(helper, Archetype.LIBERATOR);
        Holder<Enchantment> mystic = holder(helper, Archetype.MYSTIC);
        Holder<Enchantment> phalanx = holder(helper, Archetype.PHALANX);
        Holder<Enchantment> swordmaster = holder(helper, Archetype.SWORDMASTER);
        Holder<Enchantment> reaper = holder(helper, Archetype.REAPER);
        Holder<Enchantment> chain = holder(helper, Archetype.CHAIN);
        Holder<Enchantment> incantation = holder(helper, Archetype.INCANTATION);
        Holder<Enchantment> guardian = holder(helper, Archetype.GUARDIAN);

        Holder<Enchantment>[] chest = new Holder[] {musha, liberator, phalanx, reaper, incantation};
        for (int i = 0; i < chest.length; i++) {
            for (int j = i + 1; j < chest.length; j++) {
                helper.assertFalse(Enchantment.areCompatible(chest[i], chest[j]),
                        "chest archetypes must be mutually exclusive");
            }
        }
        helper.assertFalse(Enchantment.areCompatible(mystic, chain), "mystic and chain must be exclusive on bows");
        helper.assertTrue(Enchantment.areCompatible(musha, swordmaster), "cross-slot enchantments must coexist");
        helper.assertTrue(Enchantment.areCompatible(liberator, guardian), "cross-slot enchantments must coexist");

        helper.assertTrue(musha.value().canEnchant(new ItemStack(Items.DIAMOND_CHESTPLATE)), "musha supports chest armor");
        helper.assertFalse(musha.value().canEnchant(new ItemStack(Items.DIAMOND_SWORD)), "musha is not a sword enchantment");
        helper.assertFalse(guardian.value().canEnchant(new ItemStack(Items.DIAMOND_SWORD)), "guardian is shield-only");
        helper.assertTrue(guardian.value().canEnchant(new ItemStack(Items.SHIELD)), "guardian supports shields");
        helper.assertTrue(swordmaster.value().canEnchant(new ItemStack(Items.IRON_SWORD)), "swordmaster supports swords");
        helper.assertFalse(swordmaster.value().canEnchant(new ItemStack(Items.IRON_AXE)), "swordmaster excludes axes");
        helper.assertTrue(mystic.value().canEnchant(new ItemStack(Items.BOW)), "mystic supports bows");
        helper.assertFalse(mystic.value().canEnchant(new ItemStack(Items.CROSSBOW)), "mystic excludes crossbows");
        helper.assertTrue(chain.value().canEnchant(new ItemStack(Items.BOW)), "chain supports bows");
        helper.assertTrue(chain.value().canEnchant(new ItemStack(Items.CROSSBOW)), "chain supports crossbows");

        List<Holder<Enchantment>> tablePool = registry.getTag(EnchantmentTags.IN_ENCHANTING_TABLE)
                .orElseThrow().stream().toList();
        List<EnchantmentInstance> bookResults = EnchantmentHelper.getAvailableEnchantmentResults(
                30, new ItemStack(Items.BOOK), tablePool.stream());
        for (Archetype archetype : Archetype.values()) {
            boolean inTable = tablePool.stream().anyMatch(h -> h.is(archetype.key()));
            boolean availableOnBook = bookResults.stream().anyMatch(i -> i.enchantment.is(archetype.key()));
            helper.assertTrue(inTable, archetype.id() + " must be in the enchanting-table pool");
            helper.assertTrue(availableOnBook, archetype.id() + " must be obtainable on an enchanted book at power 30");
        }
        helper.succeed();
    }

    @GameTest(template = "gametest_empty")
    public static void enchantedBooksArePresentInCreativeTabContents(GameTestHelper helper) {
        for (ResourceKey<CreativeModeTab> key : CreativeTabContributor.TARGET_TABS) {
            CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.getHolderOrThrow(key).value();
            tab.buildContents(new CreativeModeTab.ItemDisplayParameters(FeatureFlags.DEFAULT_FLAGS, true,
                    helper.getLevel().registryAccess()));
            for (Archetype archetype : Archetype.values()) {
                Holder<Enchantment> enchantment = holder(helper, archetype);
                boolean inParent = tab.getDisplayItems().stream().anyMatch(stack ->
                        EnchantedBookVariants.isVariantOf(stack, enchantment));
                boolean inSearch = tab.getSearchTabDisplayItems().stream().anyMatch(stack ->
                        EnchantedBookVariants.isVariantOf(stack, enchantment));
                helper.assertTrue(inParent, key.location() + " parent tab lacks the enchanted book for " + archetype.id());
                helper.assertTrue(inSearch, key.location() + " search tab lacks the enchanted book for " + archetype.id());
            }
        }
        CreativeModeTab dedicated = BuiltInRegistries.CREATIVE_MODE_TAB.getHolderOrThrow(TaCreativeTabs.ARCHETYPE_BOOKS.getKey()).value();
        dedicated.buildContents(new CreativeModeTab.ItemDisplayParameters(FeatureFlags.DEFAULT_FLAGS, true,
                helper.getLevel().registryAccess()));
        helper.assertTrue(dedicated.getDisplayItems().size() == Archetype.values().length,
                "dedicated tab must contain exactly 9 archetype books, got " + dedicated.getDisplayItems().size());
        for (Archetype archetype : Archetype.values()) {
            Holder<Enchantment> enchantment = holder(helper, archetype);
            boolean inParent = dedicated.getDisplayItems().stream().anyMatch(stack ->
                    EnchantedBookVariants.isVariantOf(stack, enchantment));
            boolean inSearch = dedicated.getSearchTabDisplayItems().stream().anyMatch(stack ->
                    EnchantedBookVariants.isVariantOf(stack, enchantment));
            helper.assertTrue(inParent, "dedicated creative tab lacks the enchanted book for " + archetype.id());
            helper.assertTrue(inSearch, "dedicated creative tab search entries lack the enchanted book for " + archetype.id());
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------ E01 Soloblade

    @GameTest(template = "gametest_empty")
    public static void mushaBerserkStatsDamageHealsOnHitAndBlocksExternalHealing(GameTestHelper helper) {
        FakePlayer player = player(helper, "ta_musha");
        player.setItemSlot(EquipmentSlot.CHEST, enchanted(helper, Items.DIAMOND_CHESTPLATE, Archetype.MUSHA));
        player.setHealth(10.0f);
        MushaHandler.tick(player);

        AttributeInstance moveSpeed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        helper.assertTrue(moveSpeed != null, "player must have movement speed");
        AttributeModifier speedMod = moveSpeed.getModifier(MushaHandler.MOVEMENT_SPEED_MODIFIER_ID);
        helper.assertTrue(speedMod != null, "half health must install the movement-speed modifier");
        helper.assertTrue(near((float) speedMod.amount(), 0.25f, 1.0e-4f),
                "half health movement-speed bonus must be +25%, got " + speedMod.amount());
        helper.assertTrue(near((float) moveSpeed.getValue(), (float) (moveSpeed.getBaseValue() * 1.25), 1.0e-3f),
                "movement speed value must be base * 1.25, got " + moveSpeed.getValue());

        AttributeInstance kbResist = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        helper.assertTrue(kbResist != null, "player must have knockback resistance");
        AttributeModifier kbMod = kbResist.getModifier(MushaHandler.KNOCKBACK_RESISTANCE_MODIFIER_ID);
        helper.assertTrue(kbMod != null, "half health must install the knockback-resistance modifier");
        helper.assertTrue(near((float) kbMod.amount(), 0.50f, 1.0e-4f),
                "half health knockback-resistance bonus must be +50%, got " + kbMod.amount());

        Zombie target = zombie(helper, 2.0f, 2.0f, 2.0f);
        float before = player.getHealth();
        helper.assertTrue(target.hurt(player.damageSources().playerAttack(player), 10.0f),
                "the main hit must land");
        // Half-health Musha adds +50% melee damage: 10.0 -> 15.0 HP lost, healing 15.0 * 0.30 = 4.5 HP.
        helper.assertTrue(near(target.getHealth(), 5.0f, 0.02f),
                "zombie must lose 15 HP (+50% melee damage), got " + target.getHealth());
        helper.assertTrue(near(player.getHealth() - before, 4.5f, 0.05f),
                "15 actual damage must heal 4.5 HP (30%), got " + (player.getHealth() - before));

        float afterAttackHeal = player.getHealth();
        player.heal(2.0f);
        helper.assertTrue(near(player.getHealth(), afterAttackHeal, 1.0e-4f),
                "external healing must be cancelled for Soloblade");
        helper.succeed();
    }

    // ------------------------------------------------------------------ E03 Mystic Caster

    @GameTest(template = "gametest_empty")
    public static void mysticReleaseSpawnsExtraArrowsWithoutAmmoCost(GameTestHelper helper) {
        FakePlayer archer = player(helper, "ta_mystic");
        placeInTest(helper, archer);
        ItemStack bow = enchanted(helper, Items.BOW, Archetype.MYSTIC);
        archer.setItemSlot(EquipmentSlot.MAINHAND, bow);
        archer.getInventory().add(new ItemStack(Items.ARROW, 10));
        archer.startUsingItem(InteractionHand.MAIN_HAND);
        ServerLevel level = helper.getLevel();

        // Below one second (19 ticks) there is no stack and therefore no extra arrow.
        NeoForge.EVENT_BUS.post(new ArrowLooseEvent(archer, bow, level, 19, true));
        helper.assertTrue(extraArrows(level, archer) == 0, "under 1s of draw must fire no extra arrows");

        // Three seconds of draw = three stacks, even though the vanilla main arrow is not fired by this event.
        NeoForge.EVENT_BUS.post(new ArrowLooseEvent(archer, bow, level, 60, true));
        List<Arrow> extras = level.getEntitiesOfClass(Arrow.class, archer.getBoundingBox().inflate(8.0),
                a -> a.getPersistentData().getBoolean(MysticHandler.EXTRA_ARROW_TAG));
        helper.assertTrue(extras.size() == 3, "3s of draw must spawn 3 extra arrows, got " + extras.size());
        for (Arrow extra : extras) {
            helper.assertTrue(near((float) extra.getBaseDamage(), 1.0f, 1.0e-4f),
                    "extra arrow base damage must be half of the vanilla 2.0, got " + extra.getBaseDamage());
            helper.assertTrue(extra.getWeaponItem() == null, "extra arrows must not inherit the bow's enchantments");
            helper.assertTrue(extra.pickup == net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED,
                    "extra arrows must not be pickup-able");
        }
        int arrowsLeft = archer.getInventory().countItem(Items.ARROW);
        helper.assertTrue(arrowsLeft == 10, "extra arrows must not consume inventory ammunition, left=" + arrowsLeft);

        // All 3 extra arrows + 1 main arrow hitting the same zombie within i-frames must all deal damage (no i-frame loss).
        Zombie dummy = zombie(helper, 3.0f, 2.0f, 3.0f);
        AttributeInstance dummyMax = dummy.getAttribute(Attributes.MAX_HEALTH);
        if (dummyMax != null) {
            dummyMax.setBaseValue(100.0);
        }
        dummy.setHealth(100.0f);
        Arrow mainArrow = new Arrow(level, archer, new ItemStack(Items.ARROW), bow);
        helper.assertTrue(dummy.hurt(level.damageSources().arrow(mainArrow, archer), 6.0f), "main arrow hits");
        for (Arrow extra : extras) {
            helper.assertTrue(dummy.hurt(level.damageSources().arrow(extra, archer), 3.0f),
                    "each extra arrow must bypass i-frames and deal full damage");
        }
        helper.assertTrue(near(dummy.getHealth(), 100.0f - 6.0f - 9.0f, 0.05f),
                "main(6) + 3 extra(3 each) must deal 15 total HP, health=" + dummy.getHealth());

        // Block impact on an extra arrow must discard it cleanly so no arrow lingers on the ground.
        Arrow blockProbe = extras.get(0);
        BlockHitResult blockHit = new BlockHitResult(blockProbe.position(), Direction.UP, blockProbe.blockPosition(), false);
        NeoForge.EVENT_BUS.post(new ProjectileImpactEvent(blockProbe, blockHit));
        helper.assertTrue(blockProbe.isRemoved(), "extra arrow hitting a block must be discarded immediately");

        // Power V bow adds 0.5 + 0.5 * (5 - 1) = 2.5 -> mainBaseDamage = 4.5 -> 50% = 2.25.
        ItemStack powerBow = enchanted(helper, Items.BOW, Archetype.MYSTIC);
        Registry<Enchantment> enchReg = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        powerBow.enchant(enchReg.getHolderOrThrow(Enchantments.POWER), 5);
        NeoForge.EVENT_BUS.post(new ArrowLooseEvent(archer, powerBow, level, 20, true));
        List<Arrow> powerExtras = level.getEntitiesOfClass(Arrow.class, archer.getBoundingBox().inflate(8.0),
                a -> a.getPersistentData().getBoolean(MysticHandler.EXTRA_ARROW_TAG) && !extras.contains(a));
        helper.assertTrue(powerExtras.size() == 1, "1s draw with Power V bow must spawn 1 extra arrow, got " + powerExtras.size());
        helper.assertTrue(near((float) powerExtras.get(0).getBaseDamage(), 2.25f, 1.0e-3f),
                "Power V extra arrow base damage must be 2.25 (50% of 4.5), got " + powerExtras.get(0).getBaseDamage());
        helper.succeed();
    }

    private static int extraArrows(ServerLevel level, FakePlayer archer) {
        return level.getEntitiesOfClass(Arrow.class, archer.getBoundingBox().inflate(8.0),
                a -> a.getPersistentData().getBoolean(MysticHandler.EXTRA_ARROW_TAG)).size();
    }

    // ------------------------------------------------------------------ E05 Swordmaster

    @GameTest(template = "gametest_empty")
    public static void swordmasterFollowUpOnlyWithEnchantedSwordAndNotOnKill(GameTestHelper helper) {
        FakePlayer sworder = player(helper, "ta_sword");
        sworder.setItemSlot(EquipmentSlot.MAINHAND, enchanted(helper, Items.DIAMOND_SWORD, Archetype.SWORDMASTER));
        Zombie first = zombie(helper, 2.0f, 2.0f, 2.0f);
        helper.assertTrue(first.hurt(sworder.damageSources().playerAttack(sworder), 10.0f), "first sword hit lands");
        helper.assertTrue(near(first.getHealth(), 5.0f, 0.02f),
                "10 actual damage must produce a 5 HP follow-up, health=" + first.getHealth());

        FakePlayer axer = player(helper, "ta_axe");
        axer.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_AXE));
        Zombie second = zombie(helper, 4.0f, 2.0f, 2.0f);
        helper.assertTrue(second.hurt(axer.damageSources().playerAttack(axer), 10.0f), "axe hit lands");
        helper.assertTrue(near(second.getHealth(), 10.0f, 0.02f),
                "an axe must not trigger Swordmaster, health=" + second.getHealth());

        Zombie dying = zombie(helper, 6.0f, 2.0f, 2.0f);
        dying.setHealth(5.0f);
        helper.assertTrue(dying.hurt(sworder.damageSources().playerAttack(sworder), 10.0f), "lethal hit lands");
        helper.assertTrue(dying.isDeadOrDying(), "a first-hit kill must leave the target dead with no follow-up");
        helper.succeed();
    }

    // ------------------------------------------------------------------ E06 Reaper

    @GameTest(template = "gametest_empty")
    public static void reaperSplashesFiveEnemiesButHealsAtMostThreeTimes(GameTestHelper helper) {
        FakePlayer player = player(helper, "ta_reaper");
        player.setItemSlot(EquipmentSlot.CHEST, enchanted(helper, Items.DIAMOND_CHESTPLATE, Archetype.REAPER));
        player.setHealth(10.0f);

        Zombie main = zombie(helper, 3.0f, 2.0f, 3.0f);
        Zombie[] extras = new Zombie[] {
                zombie(helper, 3.8f, 2.0f, 3.0f),
                zombie(helper, 2.2f, 2.0f, 3.0f),
                zombie(helper, 3.0f, 2.0f, 3.8f),
                zombie(helper, 3.0f, 2.0f, 2.2f)
        };
        helper.assertTrue(main.hurt(player.damageSources().playerAttack(player), 10.0f), "reaper main hit lands");
        for (int i = 0; i < extras.length; i++) {
            helper.assertTrue(near(extras[i].getHealth(), 15.0f, 0.03f),
                    "extra " + i + " must take 50% splash (5 HP), health=" + extras[i].getHealth());
        }
        helper.assertTrue(near(player.getHealth(), 13.0f, 0.02f),
                "five damaged enemies still heal at most 3 HP, health=" + player.getHealth());
        helper.assertTrue(ExternalHealingGuard.isFasting(player), "Reaper wearer must be fasting");

        float afterAttackHeal = player.getHealth();
        player.heal(2.0f);
        helper.assertTrue(near(player.getHealth(), afterAttackHeal, 1.0e-4f),
                "food/potion style external healing must be cancelled for Reaper");
        helper.succeed();
    }

    // ------------------------------------------------------------------ E08 Incantation Medic

    @GameTest(template = "gametest_empty")
    public static void incantationNeverHealsSelfWithoutAllies(GameTestHelper helper) {
        FakePlayer player = player(helper, "ta_solo");
        player.setItemSlot(EquipmentSlot.CHEST, enchanted(helper, Items.IRON_CHESTPLATE, Archetype.INCANTATION));
        player.setHealth(10.0f);
        Zombie target = zombie(helper, 2.0f, 2.0f, 2.0f);
        helper.assertTrue(target.hurt(player.damageSources().playerAttack(player), 10.0f), "hit lands");
        helper.assertTrue(near(player.getHealth(), 10.0f, 1.0e-4f),
                "Incantation Medic must never heal its own wearer, health=" + player.getHealth());
        PlayerArchetypeState state = player.getData(TaAttachments.PLAYER_STATE.get());
        helper.assertTrue(state.getIncantationCooldownTicks() == 0,
                "no valid ally must not consume the cooldown, got " + state.getIncantationCooldownTicks());
        helper.succeed();
    }

    @GameTest(template = "gametest_empty")
    public static void incantationHealsWoundedOwnedPetButNotSelf(GameTestHelper helper) {
        FakePlayer player = player(helper, "ta_healer");
        placeInTest(helper, player);
        player.setItemSlot(EquipmentSlot.CHEST, enchanted(helper, Items.IRON_CHESTPLATE, Archetype.INCANTATION));
        player.setHealth(10.0f);
        Wolf wolf = helper.spawn(EntityType.WOLF, 1.0f, 2.0f, 1.0f);
        wolf.setNoAi(true);
        wolf.setNoGravity(true);
        wolf.tame(player);
        float wounded = wolf.getMaxHealth() * 0.4f;
        wolf.setHealth(wounded);
        float before = wolf.getHealth();

        Zombie target = zombie(helper, 2.0f, 2.0f, 2.0f);
        helper.assertTrue(target.hurt(player.damageSources().playerAttack(player), 10.0f), "hit lands");
        helper.assertTrue(near(wolf.getHealth() - before, 1.5f, 0.03f),
                "10 actual damage must heal the tamed pet for 1.5 HP, got " + (wolf.getHealth() - before));
        helper.assertTrue(near(player.getHealth(), 10.0f, 1.0e-4f),
                "the healer must not heal himself, health=" + player.getHealth());
        PlayerArchetypeState state = player.getData(TaAttachments.PLAYER_STATE.get());
        helper.assertTrue(state.getIncantationCooldownTicks() > 0, "a successful heal must start the 0.3s cooldown");
        helper.succeed();
    }

    // ------------------------------------------------------------------ E04 Phalanx Caster

    @GameTest(template = "gametest_empty")
    public static void phalanxSneakReductionAndBurstCooldown(GameTestHelper helper) {
        FakePlayer sneaking = player(helper, "ta_sneak");
        sneaking.setItemSlot(EquipmentSlot.CHEST, enchanted(helper, Items.LEATHER_CHESTPLATE, Archetype.PHALANX));
        sneaking.setHealth(20.0f);
        sneaking.setShiftKeyDown(true);
        // LivingDamageEvent.Pre carries the post-armor/pre-absorption value; 10 in -> 6 out (40% less).
        DamageContainer sneakContainer = new DamageContainer(sneaking.damageSources().generic(), 10.0f);
        LivingDamageEvent.Pre sneakEvent = new LivingDamageEvent.Pre(sneaking, sneakContainer);
        PhalanxHandler.onDamagePre(sneakEvent);
        helper.assertTrue(near(sneakEvent.getNewDamage(), 6.0f, 1.0e-4f),
                "sneaking must scale a 10 HP post-armor hit to 6 HP, got " + sneakEvent.getNewDamage());

        Zombie main = zombie(helper, 3.0f, 2.0f, 3.0f);
        Zombie bystander = zombie(helper, 3.8f, 2.0f, 3.0f);
        helper.assertTrue(main.hurt(sneaking.damageSources().playerAttack(sneaking), 10.0f), "sneak attack lands");
        helper.assertTrue(near(main.getHealth(), 6.0f, 0.03f),
                "burst must also hit the surviving main enemy for 4 HP, health=" + main.getHealth());
        helper.assertTrue(near(bystander.getHealth(), 16.0f, 0.03f),
                "burst must hit nearby hostile for 4 HP, health=" + bystander.getHealth());
        PlayerArchetypeState state = sneaking.getData(TaAttachments.PLAYER_STATE.get());
        helper.assertTrue(state.getPhalanxCooldownTicks() > 0, "burst must start its cooldown");

        main.setHealth(20.0f);
        bystander.setHealth(20.0f);
        main.invulnerableTime = 0;
        helper.assertTrue(main.hurt(sneaking.damageSources().playerAttack(sneaking), 10.0f), "second sneak attack lands");
        helper.assertTrue(near(bystander.getHealth(), 20.0f, 0.03f),
                "a second hit inside the 3s cooldown must not burst again, bystander=" + bystander.getHealth());
        helper.succeed();
    }

    // ------------------------------------------------------------------ E02 Liberator

    @GameTest(template = "gametest_empty")
    public static void liberatorChargesTriggersAndBoostsFollowingHits(GameTestHelper helper) {
        FakePlayer player = player(helper, "ta_liberator");
        player.setItemSlot(EquipmentSlot.CHEST, enchanted(helper, Items.DIAMOND_CHESTPLATE, Archetype.LIBERATOR));
        PlayerArchetypeState state = player.getData(TaAttachments.PLAYER_STATE.get());
        for (int i = 0; i < 400; i++) {
            LiberatorHandler.tick(player);
        }
        LiberatorClock clock = state.getLiberator();
        helper.assertTrue(clock.stacks() == 20, "20 seconds of charging must reach 20 stacks, got " + clock.stacks());

        Zombie target = zombie(helper, 2.0f, 2.0f, 2.0f);
        AttributeInstance maxHealth = target.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(40.0);
        }
        target.setHealth(40.0f);
        helper.assertTrue(target.hurt(player.damageSources().playerAttack(player), 10.0f), "triggering hit lands");
        helper.assertTrue(near(target.getHealth(), 10.0f, 0.05f),
                "triggering first hit must be boosted immediately (10 * 3 = 30), health=" + target.getHealth());
        helper.assertTrue(clock.isLiberated(), "the hit must enter liberation");
        helper.assertTrue(clock.remainingTicks() == 60, "default liberation must last 3s = 60 ticks, got " + clock.remainingTicks());
        helper.assertTrue(near((float) clock.bonus(), 2.0f, 1.0e-4f), "20 stacks must lock +200%, got " + clock.bonus());

        target.setHealth(40.0f);
        target.invulnerableTime = 0;
        float before = target.getHealth();
        helper.assertTrue(target.hurt(player.damageSources().playerAttack(player), 5.0f), "boosted hit lands");
        helper.assertTrue(near(before - target.getHealth(), 15.0f, 0.05f),
                "5 incoming damage must become 15 (+200%), lost=" + (before - target.getHealth()));

        for (int i = 0; i < 60; i++) {
            LiberatorHandler.tick(player);
        }
        helper.assertTrue(!clock.isLiberated(), "liberation must end after 60 more ticks");
        helper.assertTrue(clock.stacks() == 0, "stacks must be zero when liberation ends");
        for (int i = 0; i < 20; i++) {
            LiberatorHandler.tick(player);
        }
        helper.assertTrue(clock.stacks() == 1, "charging from zero must resume after liberation, got " + clock.stacks());
        helper.succeed();
    }

    // ------------------------------------------------------------------ E07 Chain Caster

    @GameTest(template = "gametest_empty")
    public static void chainBouncesTwiceWithDecaySlowAndCooldown(GameTestHelper helper) {
        FakePlayer shooter = player(helper, "ta_chain");
        ItemStack bow = enchanted(helper, Items.BOW, Archetype.CHAIN);
        ServerLevel level = helper.getLevel();
        Zombie main = zombie(helper, 1.0f, 2.0f, 1.0f);
        Zombie hop1 = zombie(helper, 7.5f, 2.0f, 1.0f); // 6.5 blocks away: verifies expanded 8.0-block search radius
        Zombie hop2 = zombie(helper, 7.5f, 2.0f, 7.5f); // 6.5 blocks from hop1
        for (Zombie z : new Zombie[] {main, hop1, hop2}) {
            AttributeInstance maxHealth = z.getAttribute(Attributes.MAX_HEALTH);
            if (maxHealth != null) {
                maxHealth.setBaseValue(30.0);
            }
            z.setHealth(30.0f);
        }
        Arrow arrow = new Arrow(level, shooter, new ItemStack(Items.ARROW), bow);

        helper.assertTrue(main.hurt(level.damageSources().arrow(arrow, shooter), 10.0f), "arrow hit lands");
        helper.assertTrue(near(main.getHealth(), 20.0f, 0.03f), "main target keeps normal arrow damage, got " + main.getHealth());
        helper.assertTrue(near(hop1.getHealth(), 21.5f, 0.05f), "first hop must deal 8.5, health=" + hop1.getHealth());
        helper.assertTrue(near(hop2.getHealth(), 22.775f, 0.08f), "second hop must deal 7.225, health=" + hop2.getHealth());
        helper.assertTrue(hop1.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "first hop must be slowed");
        helper.assertTrue(hop2.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "second hop must be slowed");
        PlayerArchetypeState state = shooter.getData(TaAttachments.PLAYER_STATE.get());
        helper.assertTrue(state.getChainCooldownTicks() > 0, "ranged trigger must start the 0.5s cooldown");
        helper.succeed();
    }

    @GameTest(template = "gametest_empty")
    public static void phalanxAndChainHitNonEnemyMobsButProtectPets(GameTestHelper helper) {
        FakePlayer attacker = player(helper, "ta_non_enemy");
        placeInTest(helper, attacker);
        attacker.setItemSlot(EquipmentSlot.CHEST, enchanted(helper, Items.LEATHER_CHESTPLATE, Archetype.PHALANX));
        attacker.setShiftKeyDown(true);

        Pig pig1 = helper.spawn(EntityType.PIG, 2.0f, 2.0f, 2.0f);
        Pig pig2 = helper.spawn(EntityType.PIG, 2.8f, 2.0f, 2.0f);
        Wolf pet = helper.spawn(EntityType.WOLF, 2.4f, 2.0f, 2.0f);
        for (net.minecraft.world.entity.Mob m : new net.minecraft.world.entity.Mob[] {pig1, pig2, pet}) {
            m.setNoAi(true);
            m.setNoGravity(true);
        }
        pet.tame(attacker);
        float petBefore = pet.getHealth();

        // Phalanx sneak hit on a non-Enemy Pig must burst onto pig2 while sparing the tamed Wolf.
        helper.assertTrue(pig1.hurt(attacker.damageSources().playerAttack(attacker), 2.0f), "sneak hit on pig lands");
        helper.assertTrue(near(pig1.getHealth(), 4.0f, 0.05f), "pig1 must take 2 + 4 burst HP, health=" + pig1.getHealth());
        helper.assertTrue(near(pig2.getHealth(), 6.0f, 0.05f), "pig2 must take 4 burst HP, health=" + pig2.getHealth());
        helper.assertTrue(near(pet.getHealth(), petBefore, 1.0e-4f), "tamed pet must never be hurt by Phalanx burst");

        // Chain Caster arrow on pig1 must bounce to pig2 and skip the tamed Wolf.
        pig1.setHealth(10.0f);
        pig2.setHealth(10.0f);
        pig1.invulnerableTime = 0;
        pig2.invulnerableTime = 0;
        ItemStack bow = enchanted(helper, Items.BOW, Archetype.CHAIN);
        ServerLevel level = helper.getLevel();
        Arrow arrow = new Arrow(level, attacker, new ItemStack(Items.ARROW), bow);
        helper.assertTrue(pig1.hurt(level.damageSources().arrow(arrow, attacker), 4.0f), "chain arrow hits pig1");
        helper.assertTrue(near(pig2.getHealth(), 10.0f - 3.4f, 0.05f),
                "chain must bounce to pig2 for 3.4 HP, health=" + pig2.getHealth());
        helper.assertTrue(near(pet.getHealth(), petBefore, 1.0e-4f), "tamed pet must never be hit by Chain bounce");
        helper.succeed();
    }

    @GameTest(template = "gametest_empty")
    public static void incantationHealsWoundedOtherPlayer(GameTestHelper helper) {
        FakePlayer healer = player(helper, "ta_incant_healer");
        FakePlayer ally = player(helper, "ta_incant_ally");
        placeInTest(helper, healer);
        placeInTest(helper, ally);
        healer.setItemSlot(EquipmentSlot.CHEST, enchanted(helper, Items.IRON_CHESTPLATE, Archetype.INCANTATION));
        healer.setHealth(10.0f);
        ally.setHealth(10.0f);

        ServerLevel level = helper.getLevel();
        level.addNewPlayer(ally);
        try {
            Zombie target = zombie(helper, 2.0f, 2.0f, 2.0f);
            helper.assertTrue(target.hurt(healer.damageSources().playerAttack(healer), 10.0f), "hit lands");
            helper.assertTrue(near(ally.getHealth(), 11.5f, 0.05f),
                    "wounded other player must be healed for 1.5 HP, got " + ally.getHealth());
            helper.assertTrue(near(healer.getHealth(), 10.0f, 1.0e-4f),
                    "healer must never heal themselves, got " + healer.getHealth());
        } finally {
            level.removePlayerImmediately(ally, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------ E09 Guardian

    @GameTest(template = "gametest_empty")
    public static void guardianBlockGrantsAbsorptionWithoutHealing(GameTestHelper helper) {
        FakePlayer player = player(helper, "ta_guardian");
        player.setItemSlot(EquipmentSlot.OFFHAND, enchanted(helper, Items.SHIELD, Archetype.GUARDIAN));
        player.setHealth(20.0f);
        player.startUsingItem(InteractionHand.OFF_HAND);

        DamageContainer container = new DamageContainer(helper.getLevel().damageSources().generic(), 5.0f);
        LivingShieldBlockEvent event = new LivingShieldBlockEvent(player, container, true);
        NeoForge.EVENT_BUS.post(event);
        PlayerArchetypeState state = player.getData(TaAttachments.PLAYER_STATE.get());
        helper.assertTrue(state.getGuardianCooldownTicks() == 200,
                "Guardian must start a 10s (200 tick) cooldown, got " + state.getGuardianCooldownTicks());
        helper.assertTrue(GuardianShieldManager.pendingCount() == 1, "grant must be deferred to the server tick");
        helper.assertTrue(player.getAbsorptionAmount() == 0.0f, "the grant must not happen inside the block event");

        helper.runAfterDelay(2, () -> {
            helper.assertTrue(near(player.getAbsorptionAmount(), 4.0f, 1.0e-4f),
                    "deferred grant must give 4 absorption, got " + player.getAbsorptionAmount());
            helper.assertTrue(near(player.getHealth(), 20.0f, 1.0e-4f),
                    "Guardian is absorption, not healing; health=" + player.getHealth());
            helper.assertTrue(!player.hasEffect(MobEffects.ABSORPTION),
                    "Guardian must use its own transient modifier, not a vanilla effect");
            helper.succeed();
        });
    }

    @GameTest(template = "gametest_empty", timeoutTicks = 200)
    public static void guardianAbsorptionExpiresAfterSixSeconds(GameTestHelper helper) {
        FakePlayer player = player(helper, "ta_guardian_expiry");
        player.setItemSlot(EquipmentSlot.OFFHAND, enchanted(helper, Items.SHIELD, Archetype.GUARDIAN));
        player.setHealth(20.0f);
        player.startUsingItem(InteractionHand.OFF_HAND);
        DamageContainer container = new DamageContainer(helper.getLevel().damageSources().generic(), 5.0f);
        NeoForge.EVENT_BUS.post(new LivingShieldBlockEvent(player, container, true));

        helper.runAfterDelay(3, () -> {
            helper.assertTrue(near(player.getAbsorptionAmount(), 4.0f, 1.0e-4f),
                    "shield must exist before expiry, got " + player.getAbsorptionAmount());
            helper.runAfterDelay(123, () -> {
                helper.assertTrue(near(player.getAbsorptionAmount(), 0.0f, 1.0e-4f),
                        "shield must be gone after 6s (120 ticks), got " + player.getAbsorptionAmount());
                AttributeInstance maxAbsorption = player.getAttribute(Attributes.MAX_ABSORPTION);
                helper.assertTrue(maxAbsorption != null
                                && !maxAbsorption.hasModifier(GuardianShieldManager.SHIELD_MODIFIER_ID),
                        "expiry must remove the transient MAX_ABSORPTION modifier exactly once");
                helper.succeed();
            });
        });
    }
}
