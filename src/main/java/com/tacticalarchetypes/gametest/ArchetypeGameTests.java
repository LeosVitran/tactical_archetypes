package com.tacticalarchetypes.gametest;

import com.mojang.authlib.GameProfile;
import com.tacticalarchetypes.Archetype;
import com.tacticalarchetypes.TacticalArchetypes;
import com.tacticalarchetypes.combat.ExternalHealingGuard;
import com.tacticalarchetypes.creative.EnchantedBookVariants;
import com.tacticalarchetypes.creative.TaCreativeTabs;
import com.tacticalarchetypes.enchant.TaEnchantments;
import com.tacticalarchetypes.handler.GuardianShieldManager;
import com.tacticalarchetypes.handler.LiberatorHandler;
import com.tacticalarchetypes.handler.MushaHandler;
import com.tacticalarchetypes.handler.MysticHandler;
import com.tacticalarchetypes.handler.PhalanxHandler;
import com.tacticalarchetypes.math.LiberatorClock;
import com.tacticalarchetypes.state.PlayerArchetypeState;
import com.tacticalarchetypes.state.TaAttachments;
import java.util.ArrayList;
import java.util.function.Consumer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.event.entity.player.ArrowLooseEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Headless runtime verification on Forge 1.19.2. Run with {@code .\gradlew.bat runGameTestServer}.
 */
@GameTestHolder(TacticalArchetypes.MODID)
@PrefixGameTestTemplate(false)
public final class ArchetypeGameTests {

    private ArchetypeGameTests() {
    }

    private static FakePlayer player(GameTestHelper helper, String name) {
        return FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), name));
    }

    private static void placeInTest(GameTestHelper helper, FakePlayer player) {
        Vec3 center = Vec3.atCenterOf(helper.absolutePos(new BlockPos(0, 1, 0)));
        player.setPos(center.x, center.y, center.z);
    }

    private static ItemStack enchanted(Item item, Archetype archetype) {
        ItemStack stack = new ItemStack(item);
        stack.enchant(TaEnchantments.get(archetype), 1);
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

    private static void assertTrue(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static void assertFalse(GameTestHelper helper, boolean condition, String message) {
        if (condition) {
            helper.fail(message);
        }
    }

    // ------------------------------------------------------------------ data and availability

    @GameTest(template = "gametest_empty")
    public static void enchantmentsLoadWithCorrectSchemaAndPools(GameTestHelper helper) {
        for (Archetype archetype : Archetype.values()) {
            Enchantment ench = TaEnchantments.get(archetype);
            assertTrue(helper, ench != null, archetype.id() + " must be registered");
            assertTrue(helper, ench.getMaxLevel() == 1, archetype.id() + " must be single level");
            assertTrue(helper, !ench.isTreasureOnly(), archetype.id() + " must not be treasure-only");
            assertTrue(helper, ench.isTradeable(), archetype.id() + " must be tradeable");
            assertTrue(helper, ench.isDiscoverable(), archetype.id() + " must be discoverable");
        }

        Enchantment musha = TaEnchantments.get(Archetype.MUSHA);
        Enchantment liberator = TaEnchantments.get(Archetype.LIBERATOR);
        Enchantment mystic = TaEnchantments.get(Archetype.MYSTIC);
        Enchantment phalanx = TaEnchantments.get(Archetype.PHALANX);
        Enchantment swordmaster = TaEnchantments.get(Archetype.SWORDMASTER);
        Enchantment reaper = TaEnchantments.get(Archetype.REAPER);
        Enchantment chain = TaEnchantments.get(Archetype.CHAIN);
        Enchantment incantation = TaEnchantments.get(Archetype.INCANTATION);
        Enchantment guardian = TaEnchantments.get(Archetype.GUARDIAN);

        Enchantment[] chest = new Enchantment[] {musha, liberator, phalanx, reaper, incantation};
        for (int i = 0; i < chest.length; i++) {
            for (int j = i + 1; j < chest.length; j++) {
                assertFalse(helper, chest[i].isCompatibleWith(chest[j]),
                        "chest archetypes must be mutually exclusive");
            }
        }
        assertFalse(helper, mystic.isCompatibleWith(chain), "mystic and chain must be exclusive on bows");
        assertTrue(helper, musha.isCompatibleWith(swordmaster), "cross-slot enchantments must coexist");
        assertTrue(helper, liberator.isCompatibleWith(guardian), "cross-slot enchantments must coexist");

        assertTrue(helper, musha.canEnchant(new ItemStack(Items.DIAMOND_CHESTPLATE)), "musha supports chest armor");
        assertFalse(helper, musha.canEnchant(new ItemStack(Items.DIAMOND_SWORD)), "musha is not a sword enchantment");
        assertFalse(helper, guardian.canEnchant(new ItemStack(Items.DIAMOND_SWORD)), "guardian is shield-only");
        assertTrue(helper, guardian.canEnchant(new ItemStack(Items.SHIELD)), "guardian supports shields");
        assertTrue(helper, swordmaster.canEnchant(new ItemStack(Items.IRON_SWORD)), "swordmaster supports swords");
        assertFalse(helper, swordmaster.canEnchant(new ItemStack(Items.IRON_AXE)), "swordmaster excludes axes");
        assertTrue(helper, mystic.canEnchant(new ItemStack(Items.BOW)), "mystic supports bows");
        assertFalse(helper, mystic.canEnchant(new ItemStack(Items.CROSSBOW)), "mystic excludes crossbows");
        assertTrue(helper, chain.canEnchant(new ItemStack(Items.BOW)), "chain supports bows");
        assertTrue(helper, chain.canEnchant(new ItemStack(Items.CROSSBOW)), "chain supports crossbows");

        List<EnchantmentInstance> bookResults = EnchantmentHelper.getAvailableEnchantmentResults(
                30, new ItemStack(Items.BOOK), false);
        for (Archetype archetype : Archetype.values()) {
            Enchantment ench = TaEnchantments.get(archetype);
            boolean availableOnBook = bookResults.stream().anyMatch(i -> i.enchantment == ench);
            assertTrue(helper, availableOnBook, archetype.id() + " must be obtainable on an enchanted book at power 30");
        }
        helper.succeed();
    }

    @GameTest(template = "gametest_empty")
    public static void enchantedBooksArePresentInCreativeTabContents(GameTestHelper helper) {
        NonNullList<ItemStack> items = NonNullList.create();
        TaCreativeTabs.ARCHETYPE_BOOKS.fillItemList(items);
        assertTrue(helper, items.size() == Archetype.values().length,
                "dedicated tab must contain exactly 9 archetype books, got " + items.size());
        for (Archetype archetype : Archetype.values()) {
            Enchantment ench = TaEnchantments.get(archetype);
            boolean present = items.stream().anyMatch(stack -> EnchantedBookVariants.isVariantOf(stack, ench));
            assertTrue(helper, present, "dedicated creative tab lacks the enchanted book for " + archetype.id());
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------ E01 Soloblade

    @GameTest(template = "gametest_empty")
    public static void mushaBerserkStatsDamageHealsOnHitAndBlocksExternalHealing(GameTestHelper helper) {
        FakePlayer player = player(helper, "ta_musha");
        player.setItemSlot(EquipmentSlot.CHEST, enchanted(Items.DIAMOND_CHESTPLATE, Archetype.MUSHA));
        player.setHealth(10.0f);
        MushaHandler.tick(player);

        AttributeInstance moveSpeed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        assertTrue(helper, moveSpeed != null, "player must have movement speed");
        AttributeModifier speedMod = moveSpeed.getModifier(MushaHandler.MOVEMENT_SPEED_MODIFIER_ID);
        assertTrue(helper, speedMod != null, "half health must install the movement-speed modifier");
        assertTrue(helper, near((float) speedMod.getAmount(), 0.25f, 1.0e-4f),
                "half health movement-speed bonus must be +25%, got " + speedMod.getAmount());
        assertTrue(helper, near((float) moveSpeed.getValue(), (float) (moveSpeed.getBaseValue() * 1.25), 1.0e-3f),
                "movement speed value must be base * 1.25, got " + moveSpeed.getValue());

        AttributeInstance kbResist = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        assertTrue(helper, kbResist != null, "player must have knockback resistance");
        AttributeModifier kbMod = kbResist.getModifier(MushaHandler.KNOCKBACK_RESISTANCE_MODIFIER_ID);
        assertTrue(helper, kbMod != null, "half health must install the knockback-resistance modifier");
        assertTrue(helper, near((float) kbMod.getAmount(), 0.50f, 1.0e-4f),
                "half health knockback-resistance bonus must be +50%, got " + kbMod.getAmount());

        Zombie target = zombie(helper, 2.0f, 2.0f, 2.0f);
        float before = player.getHealth();
        assertTrue(helper, target.hurt(DamageSource.playerAttack(player), 10.0f),
                "the main hit must land");
        assertTrue(helper, near(target.getHealth(), 5.0f, 0.02f),
                "zombie must lose 15 HP (+50% melee damage), got " + target.getHealth());
        assertTrue(helper, near(player.getHealth() - before, 4.5f, 0.05f),
                "15 actual damage must heal 4.5 HP (30%), got " + (player.getHealth() - before));

        float afterAttackHeal = player.getHealth();
        player.heal(2.0f);
        assertTrue(helper, near(player.getHealth(), afterAttackHeal, 1.0e-4f),
                "external healing must be cancelled for Soloblade");
        helper.succeed();
    }

    // ------------------------------------------------------------------ E03 Mystic Caster

    @GameTest(template = "gametest_empty")
    public static void mysticReleaseSpawnsExtraArrowsWithoutAmmoCost(GameTestHelper helper) {
        FakePlayer archer = player(helper, "ta_mystic");
        placeInTest(helper, archer);
        ItemStack bow = enchanted(Items.BOW, Archetype.MYSTIC);
        archer.setItemSlot(EquipmentSlot.MAINHAND, bow);
        archer.getInventory().add(new ItemStack(Items.ARROW, 10));
        archer.startUsingItem(InteractionHand.MAIN_HAND);
        ServerLevel level = helper.getLevel();

        MinecraftForge.EVENT_BUS.post(new ArrowLooseEvent(archer, bow, level, 19, true));
        assertTrue(helper, extraArrows(level, archer) == 0, "under 1s of draw must fire no extra arrows");

        MinecraftForge.EVENT_BUS.post(new ArrowLooseEvent(archer, bow, level, 60, true));
        List<Arrow> extras = level.getEntitiesOfClass(Arrow.class, archer.getBoundingBox().inflate(8.0),
                a -> a.getPersistentData().getBoolean(MysticHandler.EXTRA_ARROW_TAG));
        assertTrue(helper, extras.size() == 3, "3s of draw must spawn 3 extra arrows, got " + extras.size());
        for (Arrow extra : extras) {
            assertTrue(helper, near((float) extra.getBaseDamage(), 1.0f, 1.0e-4f),
                    "extra arrow base damage must be half of the vanilla 2.0, got " + extra.getBaseDamage());
            assertTrue(helper, extra.pickup == AbstractArrow.Pickup.DISALLOWED,
                    "extra arrows must not be pickup-able");
        }
        int arrowsLeft = archer.getInventory().countItem(Items.ARROW);
        assertTrue(helper, arrowsLeft == 10, "extra arrows must not consume inventory ammunition, left=" + arrowsLeft);

        Zombie dummy = zombie(helper, 3.0f, 2.0f, 3.0f);
        AttributeInstance dummyMax = dummy.getAttribute(Attributes.MAX_HEALTH);
        if (dummyMax != null) {
            dummyMax.setBaseValue(100.0);
        }
        dummy.setHealth(100.0f);
        Arrow mainArrow = new Arrow(level, archer);
        assertTrue(helper, dummy.hurt(DamageSource.arrow(mainArrow, archer), 6.0f), "main arrow hits");
        for (Arrow extra : extras) {
            assertTrue(helper, dummy.hurt(DamageSource.arrow(extra, archer), 3.0f),
                    "each extra arrow must bypass i-frames and deal full damage");
        }
        assertTrue(helper, near(dummy.getHealth(), 100.0f - 6.0f - 9.0f, 0.05f),
                "main(6) + 3 extra(3 each) must deal 15 total HP, health=" + dummy.getHealth());

        Arrow blockProbe = extras.get(0);
        BlockHitResult blockHit = new BlockHitResult(blockProbe.position(), Direction.UP, blockProbe.blockPosition(), false);
        MinecraftForge.EVENT_BUS.post(new ProjectileImpactEvent(blockProbe, blockHit));
        assertTrue(helper, blockProbe.isRemoved(), "extra arrow hitting a block must be discarded immediately");

        // In 1.19.2 BowItem Power V adds 5 * 0.5 + 0.5 = 3.0 -> mainBaseDamage = 5.0 -> 50% = 2.5.
        ItemStack powerBow = enchanted(Items.BOW, Archetype.MYSTIC);
        powerBow.enchant(Enchantments.POWER_ARROWS, 5);
        MinecraftForge.EVENT_BUS.post(new ArrowLooseEvent(archer, powerBow, level, 20, true));
        List<Arrow> powerExtras = level.getEntitiesOfClass(Arrow.class, archer.getBoundingBox().inflate(8.0),
                a -> a.getPersistentData().getBoolean(MysticHandler.EXTRA_ARROW_TAG) && !extras.contains(a));
        assertTrue(helper, powerExtras.size() == 1, "1s draw with Power V bow must spawn 1 extra arrow, got " + powerExtras.size());
        assertTrue(helper, near((float) powerExtras.get(0).getBaseDamage(), 2.5f, 1.0e-3f),
                "Power V extra arrow base damage must be 2.5 (50% of 5.0), got " + powerExtras.get(0).getBaseDamage());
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
        sworder.setItemSlot(EquipmentSlot.MAINHAND, enchanted(Items.DIAMOND_SWORD, Archetype.SWORDMASTER));
        Zombie first = zombie(helper, 2.0f, 2.0f, 2.0f);
        assertTrue(helper, first.hurt(DamageSource.playerAttack(sworder), 10.0f), "first sword hit lands");
        assertTrue(helper, near(first.getHealth(), 5.0f, 0.02f),
                "10 actual damage must produce a 5 HP follow-up, health=" + first.getHealth());

        assertFalse(helper, first.hurt(DamageSource.GENERIC, 6), "slash must preserve main damage threshold");
        first.hurt(DamageSource.GENERIC, 12);
        assertTrue(helper, near(first.getHealth(), 3, 0.02f), "only excess damage applies");

        FakePlayer axer = player(helper, "ta_axe");
        axer.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_AXE));
        Zombie second = zombie(helper, 4.0f, 2.0f, 2.0f);
        assertTrue(helper, second.hurt(DamageSource.playerAttack(axer), 10.0f), "axe hit lands");
        assertTrue(helper, near(second.getHealth(), 10.0f, 0.02f),
                "an axe must not trigger Swordmaster, health=" + second.getHealth());

        Zombie dying = zombie(helper, 6.0f, 2.0f, 2.0f);
        dying.setHealth(5.0f);
        assertTrue(helper, dying.hurt(DamageSource.playerAttack(sworder), 10.0f), "lethal hit lands");
        assertTrue(helper, dying.isDeadOrDying(), "a first-hit kill must leave the target dead with no follow-up");
        helper.succeed();
    }

    // ------------------------------------------------------------------ E06 Reaper

    @GameTest(template = "gametest_empty")
    public static void reaperSplashesFiveEnemiesButHealsAtMostThreeTimes(GameTestHelper helper) {
        FakePlayer player = player(helper, "ta_reaper");
        player.setItemSlot(EquipmentSlot.CHEST, enchanted(Items.DIAMOND_CHESTPLATE, Archetype.REAPER));
        player.setHealth(10.0f);

        Zombie main = zombie(helper, 3.0f, 2.0f, 3.0f);
        Zombie[] extras = new Zombie[] {
                zombie(helper, 3.8f, 2.0f, 3.0f),
                zombie(helper, 2.2f, 2.0f, 3.0f),
                zombie(helper, 3.0f, 2.0f, 3.8f),
                zombie(helper, 3.0f, 2.0f, 2.2f)
        };
        assertTrue(helper, main.hurt(DamageSource.playerAttack(player), 10.0f), "reaper main hit lands");
        for (int i = 0; i < extras.length; i++) {
            assertTrue(helper, near(extras[i].getHealth(), 15.0f, 0.03f),
                    "extra " + i + " must take 50% splash (5 HP), health=" + extras[i].getHealth());
        }
        assertTrue(helper, near(player.getHealth(), 13.0f, 0.02f),
                "five damaged enemies still heal at most 3 HP, health=" + player.getHealth());
        assertTrue(helper, ExternalHealingGuard.isFasting(player), "Reaper wearer must be fasting");

        float afterAttackHeal = player.getHealth();
        player.heal(2.0f);
        assertTrue(helper, near(player.getHealth(), afterAttackHeal, 1.0e-4f),
                "food/potion style external healing must be cancelled for Reaper");
        helper.succeed();
    }

    // ------------------------------------------------------------------ E08 Incantation Medic

    @GameTest(template = "gametest_empty")
    public static void incantationNeverHealsSelfWithoutAllies(GameTestHelper helper) {
        FakePlayer player = player(helper, "ta_solo");
        player.setItemSlot(EquipmentSlot.CHEST, enchanted(Items.IRON_CHESTPLATE, Archetype.INCANTATION));
        player.setHealth(10.0f);
        Zombie target = zombie(helper, 2.0f, 2.0f, 2.0f);
        assertTrue(helper, target.hurt(DamageSource.playerAttack(player), 10.0f), "hit lands");
        assertTrue(helper, near(player.getHealth(), 10.0f, 1.0e-4f),
                "Incantation Medic must never heal its own wearer, health=" + player.getHealth());
        PlayerArchetypeState state = TaAttachments.get(player);
        assertTrue(helper, state.getIncantationCooldownTicks() == 0,
                "no valid ally must not consume the cooldown, got " + state.getIncantationCooldownTicks());
        helper.succeed();
    }

    @GameTest(template = "gametest_empty")
    public static void incantationHealsWoundedOwnedPetButNotSelf(GameTestHelper helper) {
        FakePlayer player = player(helper, "ta_healer");
        placeInTest(helper, player);
        player.setItemSlot(EquipmentSlot.CHEST, enchanted(Items.IRON_CHESTPLATE, Archetype.INCANTATION));
        player.setHealth(10.0f);
        Wolf wolf = helper.spawn(EntityType.WOLF, 1.0f, 2.0f, 1.0f);
        wolf.setNoAi(true);
        wolf.setNoGravity(true);
        wolf.tame(player);
        float wounded = wolf.getMaxHealth() * 0.4f;
        wolf.setHealth(wounded);
        float before = wolf.getHealth();

        Zombie target = zombie(helper, 2.0f, 2.0f, 2.0f);
        assertTrue(helper, target.hurt(DamageSource.playerAttack(player), 10.0f), "hit lands");
        assertTrue(helper, near(wolf.getHealth() - before, 1.5f, 0.03f),
                "10 actual damage must heal the tamed pet for 1.5 HP, got " + (wolf.getHealth() - before));
        assertTrue(helper, near(player.getHealth(), 10.0f, 1.0e-4f),
                "the healer must not heal himself, health=" + player.getHealth());
        PlayerArchetypeState state = TaAttachments.get(player);
        assertTrue(helper, state.getIncantationCooldownTicks() > 0, "a successful heal must start the 0.3s cooldown");
        helper.succeed();
    }

    // ------------------------------------------------------------------ E04 Phalanx Caster

    @GameTest(template = "gametest_empty")
    public static void phalanxSneakReductionAndBurstCooldown(GameTestHelper helper) {
        FakePlayer sneaking = player(helper, "ta_sneak");
        sneaking.setItemSlot(EquipmentSlot.CHEST, enchanted(Items.LEATHER_CHESTPLATE, Archetype.PHALANX));
        sneaking.setHealth(20.0f);
        sneaking.setShiftKeyDown(true);
        LivingDamageEvent sneakEvent = new LivingDamageEvent(sneaking, DamageSource.GENERIC, 10.0f);
        PhalanxHandler.onDamagePre(sneakEvent);
        assertTrue(helper, near(sneakEvent.getAmount(), 6.0f, 1.0e-4f),
                "sneaking must scale a 10 HP post-armor hit to 6 HP, got " + sneakEvent.getAmount());

        Zombie main = zombie(helper, 3.0f, 2.0f, 3.0f);
        Zombie bystander = zombie(helper, 3.8f, 2.0f, 3.0f);
        assertTrue(helper, main.hurt(DamageSource.playerAttack(sneaking), 10.0f), "sneak attack lands");
        assertTrue(helper, near(main.getHealth(), 6.0f, 0.03f),
                "burst must also hit the surviving main enemy for 4 HP, health=" + main.getHealth());
        assertTrue(helper, near(bystander.getHealth(), 16.0f, 0.03f),
                "burst must hit nearby hostile for 4 HP, health=" + bystander.getHealth());
        PlayerArchetypeState state = TaAttachments.get(sneaking);
        assertTrue(helper, state.getPhalanxCooldownTicks() > 0, "burst must start its cooldown");

        main.setHealth(20.0f);
        bystander.setHealth(20.0f);
        main.invulnerableTime = 0;
        assertTrue(helper, main.hurt(DamageSource.playerAttack(sneaking), 10.0f), "second sneak attack lands");
        assertTrue(helper, near(bystander.getHealth(), 20.0f, 0.03f),
                "a second hit inside the 3s cooldown must not burst again, bystander=" + bystander.getHealth());
        helper.succeed();
    }

    // ------------------------------------------------------------------ E02 Liberator

    @GameTest(template = "gametest_empty")
    public static void liberatorChargesTriggersAndBoostsFollowingHits(GameTestHelper helper) {
        FakePlayer player = player(helper, "ta_liberator");
        player.setItemSlot(EquipmentSlot.CHEST, enchanted(Items.DIAMOND_CHESTPLATE, Archetype.LIBERATOR));
        PlayerArchetypeState state = TaAttachments.get(player);
        for (int i = 0; i < 400; i++) {
            LiberatorHandler.tick(player);
        }
        LiberatorClock clock = state.getLiberator();
        assertTrue(helper, clock.stacks() == 20, "20 seconds of charging must reach 20 stacks, got " + clock.stacks());

        Zombie target = zombie(helper, 2.0f, 2.0f, 2.0f);
        AttributeInstance maxHealth = target.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(40.0);
        }
        target.setHealth(40.0f);
        assertTrue(helper, target.hurt(DamageSource.playerAttack(player), 10.0f), "triggering hit lands");
        assertTrue(helper, near(target.getHealth(), 10.0f, 0.05f),
                "triggering first hit must be boosted immediately (10 * 3 = 30), health=" + target.getHealth());
        assertTrue(helper, clock.isLiberated(), "the hit must enter liberation");
        assertTrue(helper, clock.remainingTicks() == 60, "default liberation must last 3s = 60 ticks, got " + clock.remainingTicks());
        assertTrue(helper, near((float) clock.bonus(), 2.0f, 1.0e-4f), "20 stacks must lock +200%, got " + clock.bonus());

        target.setHealth(40.0f);
        target.invulnerableTime = 0;
        float before = target.getHealth();
        assertTrue(helper, target.hurt(DamageSource.playerAttack(player), 5.0f), "boosted hit lands");
        assertTrue(helper, near(before - target.getHealth(), 15.0f, 0.05f),
                "5 incoming damage must become 15 (+200%), lost=" + (before - target.getHealth()));

        for (int i = 0; i < 60; i++) {
            LiberatorHandler.tick(player);
        }
        assertTrue(helper, !clock.isLiberated(), "liberation must end after 60 more ticks");
        assertTrue(helper, clock.stacks() == 0, "stacks must be zero when liberation ends");
        for (int i = 0; i < 20; i++) {
            LiberatorHandler.tick(player);
        }
        assertTrue(helper, clock.stacks() == 1, "charging from zero must resume after liberation, got " + clock.stacks());
        helper.succeed();
    }

    // ------------------------------------------------------------------ E07 Chain Caster

    @GameTest(template = "gametest_empty")
    public static void chainBouncesTwiceWithDecaySlowAndCooldown(GameTestHelper helper) {
        FakePlayer shooter = player(helper, "ta_chain");
        placeInTest(helper, shooter);
        ItemStack bow = enchanted(Items.BOW, Archetype.CHAIN);
        shooter.setItemSlot(EquipmentSlot.MAINHAND, bow);
        ServerLevel level = helper.getLevel();
        Zombie main = zombie(helper, 1.0f, 2.0f, 1.0f);
        Zombie hop1 = zombie(helper, 7.5f, 2.0f, 1.0f);
        Zombie hop2 = zombie(helper, 7.5f, 2.0f, 7.5f);
        for (Zombie z : new Zombie[] {main, hop1, hop2}) {
            AttributeInstance maxHealth = z.getAttribute(Attributes.MAX_HEALTH);
            if (maxHealth != null) {
                maxHealth.setBaseValue(30.0);
            }
            z.setHealth(30.0f);
        }
        Arrow arrow = new Arrow(level, shooter);
        level.addFreshEntity(arrow);

        assertTrue(helper, main.hurt(DamageSource.arrow(arrow, shooter), 10.0f), "arrow hit lands");
        assertTrue(helper, near(main.getHealth(), 20.0f, 0.03f), "main target keeps normal arrow damage, got " + main.getHealth());
        assertTrue(helper, near(hop1.getHealth(), 21.5f, 0.05f), "first hop must deal 8.5, health=" + hop1.getHealth());
        assertTrue(helper, near(hop2.getHealth(), 22.775f, 0.08f), "second hop must deal 7.225, health=" + hop2.getHealth());
        assertTrue(helper, hop1.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "first hop must be slowed");
        assertTrue(helper, hop2.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "second hop must be slowed");
        PlayerArchetypeState state = TaAttachments.get(shooter);
        assertTrue(helper, state.getChainCooldownTicks() > 0, "ranged trigger must start the 0.5s cooldown");
        arrow.discard();
        helper.succeed();
    }

    @GameTest(template = "gametest_empty")
    public static void phalanxAndChainHitNonEnemyMobsButProtectPets(GameTestHelper helper) {
        FakePlayer attacker = player(helper, "ta_non_enemy");
        placeInTest(helper, attacker);
        attacker.setItemSlot(EquipmentSlot.CHEST, enchanted(Items.LEATHER_CHESTPLATE, Archetype.PHALANX));
        attacker.setShiftKeyDown(true);

        Pig pig1 = helper.spawn(EntityType.PIG, 2.0f, 2.0f, 2.0f);
        Pig pig2 = helper.spawn(EntityType.PIG, 2.8f, 2.0f, 2.0f);
        Wolf pet = helper.spawn(EntityType.WOLF, 2.4f, 2.0f, 2.0f);
        for (Mob m : new Mob[] {pig1, pig2, pet}) {
            m.setNoAi(true);
            m.setNoGravity(true);
        }
        pet.tame(attacker);
        float petBefore = pet.getHealth();

        assertTrue(helper, pig1.hurt(DamageSource.playerAttack(attacker), 2.0f), "sneak hit on pig lands");
        assertTrue(helper, near(pig1.getHealth(), 4.0f, 0.05f), "pig1 must take 2 + 4 burst HP, health=" + pig1.getHealth());
        assertTrue(helper, near(pig2.getHealth(), 6.0f, 0.05f), "pig2 must take 4 burst HP, health=" + pig2.getHealth());
        assertTrue(helper, near(pet.getHealth(), petBefore, 1.0e-4f), "tamed pet must never be hurt by Phalanx burst");

        pig1.setHealth(10.0f);
        pig2.setHealth(10.0f);
        pig1.invulnerableTime = 0;
        pig2.invulnerableTime = 0;
        ItemStack bow = enchanted(Items.BOW, Archetype.CHAIN);
        attacker.setItemSlot(EquipmentSlot.MAINHAND, bow);
        ServerLevel level = helper.getLevel();
        Arrow arrow = new Arrow(level, attacker);
        level.addFreshEntity(arrow);
        assertTrue(helper, pig1.hurt(DamageSource.arrow(arrow, attacker), 4.0f), "chain arrow hits pig1");
        assertTrue(helper, near(pig2.getHealth(), 10.0f - 3.4f, 0.05f),
                "chain must bounce to pig2 for 3.4 HP, health=" + pig2.getHealth());
        assertTrue(helper, near(pet.getHealth(), petBefore, 1.0e-4f), "tamed pet must never be hit by Chain bounce");
        arrow.discard();
        helper.succeed();
    }

    @GameTest(template = "gametest_empty")
    public static void incantationHealsWoundedOtherPlayer(GameTestHelper helper) {
        FakePlayer healer = player(helper, "ta_incant_healer");
        FakePlayer ally = player(helper, "ta_incant_ally");
        placeInTest(helper, healer);
        placeInTest(helper, ally);
        healer.setItemSlot(EquipmentSlot.CHEST, enchanted(Items.IRON_CHESTPLATE, Archetype.INCANTATION));
        healer.setHealth(10.0f);
        ally.setHealth(10.0f);

        ServerLevel level = helper.getLevel();
        level.addNewPlayer(ally);
        try {
            Zombie target = zombie(helper, 2.0f, 2.0f, 2.0f);
            assertTrue(helper, target.hurt(DamageSource.playerAttack(healer), 10.0f), "hit lands");
            assertTrue(helper, near(ally.getHealth(), 11.5f, 0.05f),
                    "wounded other player must be healed for 1.5 HP, got " + ally.getHealth());
            assertTrue(helper, near(healer.getHealth(), 10.0f, 1.0e-4f),
                    "healer must never heal themselves, got " + healer.getHealth());
        } finally {
            level.removePlayerImmediately(ally, Entity.RemovalReason.DISCARDED);
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------ E09 Guardian

    @GameTest(template = "gametest_empty")
    public static void guardianBlockGrantsAbsorptionWithoutHealing(GameTestHelper helper) {
        FakePlayer player = player(helper, "ta_guardian");
        player.setItemSlot(EquipmentSlot.OFFHAND, enchanted(Items.SHIELD, Archetype.GUARDIAN));
        player.setHealth(20.0f);
        player.startUsingItem(InteractionHand.OFF_HAND);

        ShieldBlockEvent event = new ShieldBlockEvent(player, DamageSource.GENERIC, 5.0f);
        MinecraftForge.EVENT_BUS.post(event);
        PlayerArchetypeState state = TaAttachments.get(player);
        assertTrue(helper, state.getGuardianCooldownTicks() == 200,
                "Guardian must start a 10s (200 tick) cooldown, got " + state.getGuardianCooldownTicks());
        assertTrue(helper, GuardianShieldManager.pendingCount() == 1, "grant must be deferred to the server tick");
        assertTrue(helper, player.getAbsorptionAmount() == 0.0f, "the grant must not happen inside the block event");

        helper.runAfterDelay(2, () -> {
            assertTrue(helper, near(player.getAbsorptionAmount(), 4.0f, 1.0e-4f),
                    "deferred grant must give 4 absorption, got " + player.getAbsorptionAmount());
            assertTrue(helper, near(player.getHealth(), 20.0f, 1.0e-4f),
                    "Guardian is absorption, not healing; health=" + player.getHealth());
            assertTrue(helper, !player.hasEffect(MobEffects.ABSORPTION),
                    "Guardian must manage absorption directly, not via vanilla potion effect");
            helper.succeed();
        });
    }

    @GameTest(template = "gametest_empty", timeoutTicks = 200)
    public static void guardianAbsorptionExpiresAfterSixSeconds(GameTestHelper helper) {
        FakePlayer player = player(helper, "ta_guardian_expiry");
        player.setItemSlot(EquipmentSlot.OFFHAND, enchanted(Items.SHIELD, Archetype.GUARDIAN));
        player.setHealth(20.0f);
        player.startUsingItem(InteractionHand.OFF_HAND);
        MinecraftForge.EVENT_BUS.post(new ShieldBlockEvent(player, DamageSource.GENERIC, 5.0f));

        helper.runAfterDelay(3, () -> {
            assertTrue(helper, near(player.getAbsorptionAmount(), 4.0f, 1.0e-4f),
                    "shield must exist before expiry, got " + player.getAbsorptionAmount());
            helper.runAfterDelay(123, () -> {
                assertTrue(helper, near(player.getAbsorptionAmount(), 0.0f, 1.0e-4f),
                        "shield must be gone after 6s (120 ticks), got " + player.getAbsorptionAmount());
                helper.succeed();
            });
        });
    }

    @GameTest(template = "gametest_empty", batch = "combat_regression")
    public static void mysticExtrasPreserveDamageThresholdAndRemainingTicks(GameTestHelper helper) {
        FakePlayer archer = player(helper, "ta_frames");
        ServerLevel level = helper.getLevel();
        Arrow arrow = new Arrow(level, archer);
        arrow.getPersistentData().putBoolean(MysticHandler.EXTRA_ARROW_TAG, true);
        DamageSource extra = DamageSource.arrow(arrow, archer);
        Zombie target = zombie(helper, 2, 2, 2);
        target.hurt(DamageSource.GENERIC, 10);
        target.invulnerableTime = 14;
        assertTrue(helper, target.hurt(extra, 3), "extra arrow must bypass an existing cooldown");
        assertTrue(helper, target.invulnerableTime == 14, "extra arrow must preserve the remaining ticks");
        assertFalse(helper, target.hurt(DamageSource.GENERIC, 6), "the 10 HP threshold must survive");
        assertTrue(helper, target.hurt(DamageSource.GENERIC, 12), "a stronger hit still deals its excess");
        assertTrue(helper, near(target.getHealth(), 5, 0.01f), "expected 10 + 3 + (12 - 10) damage");

        Zombie fresh = zombie(helper, 4, 2, 2);
        fresh.hurt(extra, 3);
        assertTrue(helper, fresh.invulnerableTime == 0, "an extra arriving first must not block the main arrow");
        Arrow main = new Arrow(level, archer);
        fresh.hurt(DamageSource.arrow(main, archer), 6);
        assertTrue(helper, near(fresh.getHealth(), 11, 0.01f), "both arrows must deal full damage");
        helper.succeed();
    }

    @GameTest(template = "gametest_empty", batch = "combat_regression")
    public static void lethalFollowUpsEmitOneDeathWithTheKillingSource(GameTestHelper helper) {
        FakePlayer player = player(helper, "ta_lethal");
        player.setItemSlot(EquipmentSlot.MAINHAND, enchanted(Items.DIAMOND_SWORD, Archetype.SWORDMASTER));
        assertSingleDeath(helper, player, 12, "tactical_archetypes.secondary_slash");

        player.setItemSlot(EquipmentSlot.CHEST, enchanted(Items.IRON_CHESTPLATE, Archetype.PHALANX));
        player.setShiftKeyDown(true);
        // With both enchantments Phalanx runs first. A lethal burst must suppress the slash.
        assertSingleDeath(helper, player, 12, "tactical_archetypes.phalanx_burst");
        TaAttachments.get(player).setPhalanxCooldownTicks(0);
        assertSingleDeath(helper, player, 18, "tactical_archetypes.secondary_slash");

        Zombie protectedTarget = zombie(helper, 5, 2, 2);
        protectedTarget.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        protectedTarget.setHealth(5);
        protectedTarget.hurt(DamageSource.playerAttack(player), 10);
        assertTrue(helper, protectedTarget.isAlive() && protectedTarget.getOffhandItem().isEmpty(),
                "a lethal primary hit saved by a totem must not queue a slash");
        helper.succeed();
    }

    private static void assertSingleDeath(GameTestHelper helper, FakePlayer player, float hp, String expected) {
        Zombie victim = zombie(helper, 2, 2, 2);
        victim.setHealth(hp);
        List<DamageSource> deaths = new ArrayList<>();
        Consumer<LivingDeathEvent> observer = event -> {
            if (event.getEntity() == victim) {
                deaths.add(event.getSource());
            }
        };
        MinecraftForge.EVENT_BUS.addListener(observer);
        try {
            victim.hurt(DamageSource.playerAttack(player), 10);
            assertTrue(helper, victim.isDeadOrDying() && deaths.size() == 1 && expected.equals(deaths.get(0).getMsgId()),
                    "expected one death from " + expected + ", got " + deaths);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(observer);
        }
    }

    @GameTest(template = "gametest_empty", batch = "combat_regression")
    public static void cancelledIncantationDoesNotConsumeCooldown(GameTestHelper helper) {
        FakePlayer healer = player(helper, "ta_veto");
        placeInTest(helper, healer);
        healer.setItemSlot(EquipmentSlot.CHEST, enchanted(Items.IRON_CHESTPLATE, Archetype.INCANTATION));
        Wolf wolf = helper.spawn(EntityType.WOLF, 1.0f, 2.0f, 1.0f);
        wolf.tame(healer);
        wolf.setHealth(5);
        PlayerArchetypeState state = TaAttachments.get(healer);
        Consumer<LivingHealEvent> veto = event -> {
            if (event.getEntity() == wolf) {
                event.setCanceled(true);
            }
        };
        MinecraftForge.EVENT_BUS.addListener(veto);
        try {
            zombie(helper, 2, 2, 2).hurt(DamageSource.playerAttack(healer), 10);
            assertTrue(helper, wolf.getHealth() == 5 && state.getIncantationCooldownTicks() == 0,
                    "cancelled healing must not spend cooldown");
        } finally {
            MinecraftForge.EVENT_BUS.unregister(veto);
        }
        zombie(helper, 3, 2, 2).hurt(DamageSource.playerAttack(healer), 10);
        assertTrue(helper, near(wolf.getHealth(), 6.5f, 0.01f) && state.getIncantationCooldownTicks() == 6,
                "the next successful hit must heal immediately and start cooldown");
        helper.succeed();
    }

    @GameTest(template = "gametest_empty", batch = "combat_regression", timeoutTicks = 200)
    public static void guardianRemovesOnlyItsTopUpAndRespectsNewAbsorption(GameTestHelper helper) {
        FakePlayer original = player(helper, "ta_original");
        FakePlayer hurt = player(helper, "ta_hurt");
        FakePlayer refreshed = player(helper, "ta_refresh");
        FakePlayer stronger = player(helper, "ta_stronger");
        List<FakePlayer> players = List.of(original, hurt, refreshed, stronger);
        for (FakePlayer player : players) {
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 800, 0));
            player.setAbsorptionAmount(2);
            GuardianShieldManager.scheduleGrant(player);
        }
        helper.runAfterDelay(3, () -> {
            for (FakePlayer player : players) {
                assertTrue(helper, player.getAbsorptionAmount() == 4, "Guardian must top up 2 HP to 4");
            }
            hurt.setAbsorptionAmount(1);
            refreshed.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1200, 0));
            stronger.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1200, 1));
            helper.runAfterDelay(123, () -> {
                assertTrue(helper, original.getAbsorptionAmount() == 2, "only the 2 HP top-up expires");
                assertTrue(helper, hurt.getAbsorptionAmount() == 1, "do not refill consumed absorption");
                assertTrue(helper, refreshed.getAbsorptionAmount() == 4, "a fresh Absorption I must be preserved");
                assertTrue(helper, stronger.getAbsorptionAmount() == 8, "a later Absorption II must be preserved");
                helper.succeed();
            });
        });
    }
}
