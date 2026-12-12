package com.example.rarityfx;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.BiPredicate;

public class RarityFxClient implements ClientModInitializer {

    // ======================= sounds =======================
    record Cue(String id, float pitch, float vol, int delayMs) { }

    static Cue c(String id, float pitch, float vol, int delay) { return new Cue(id, pitch, vol, delay); }

    static final String ORB = "entity.experience_orb.pickup", LEVEL = "entity.player.levelup",
            TOAST = "ui.toast.challenge_complete", CHIME = "block.amethyst_block.chime",
            TWINK = "entity.firework_rocket.twinkle", BLAST = "entity.firework_rocket.blast",
            LBLAST = "entity.firework_rocket.large_blast", ENCH = "block.enchantment_table.use",
            BOOM = "entity.generic.explode", THUNDER = "entity.lightning_bolt.thunder",
            TTHUNDER = "item.trident.thunder", TP = "entity.enderman.teleport",
            PORTAL = "block.portal.trigger", SONIC = "entity.warden.sonic_boom",
            WITHER = "entity.wither.spawn", GROWL = "entity.ender_dragon.growl",
            PSPAWN = "block.end_portal.spawn", TOTEM = "item.totem.use",
            BEACON = "block.beacon.activate", BPOWER = "block.beacon.power_select",
            ANVIL = "block.anvil.land", PLING = "block.note_block.pling",
            BELL = "block.note_block.bell", NCHIME = "block.note_block.chime";

    /** Sound packs. Index = the "sound" argument of a style. */
    static final Cue[][] PACKS = {
            {},                                                                                   // 0 none
            {c(ORB, 1.0f, 0.5f, 0)},                                                             // 1 soft
            {c(LEVEL, 1.0f, 1f, 0), c(CHIME, 1.5f, 0.6f, 150)},                                  // 2 level-up
            {c(TOAST, 1.0f, 1f, 0), c(LEVEL, 0.8f, 0.7f, 250), c(BELL, 1.0f, 0.6f, 450)},        // 3 big
            {c(TWINK, 1.0f, 0.8f, 0), c(TWINK, 1.3f, 0.8f, 90), c(TWINK, 1.7f, 0.8f, 180), c(CHIME, 1.2f, 0.7f, 250)}, // 4 sparkle
            {c(ENCH, 1.0f, 0.8f, 0), c(CHIME, 1.5f, 0.7f, 120), c(LEVEL, 1.3f, 0.5f, 300)},      // 5 magic
            {c(BOOM, 1.0f, 0.9f, 0), c(BLAST, 0.8f, 0.8f, 60), c(TWINK, 1.0f, 0.8f, 300)},       // 6 boom
            {c(TP, 0.7f, 0.9f, 0), c(PORTAL, 0.8f, 0.4f, 100), c(TP, 0.5f, 0.7f, 300)},          // 7 void
            {c(THUNDER, 1.0f, 1f, 0), c(TTHUNDER, 0.9f, 0.8f, 80), c(BOOM, 0.6f, 0.6f, 200)},    // 8 thunder
            {c(TOAST, 1.0f, 1f, 0), c(LEVEL, 1.0f, 0.8f, 150), c(PLING, 1.0f, 0.9f, 300), c(PLING, 1.26f, 0.9f, 380),
                    c(PLING, 1.5f, 0.9f, 460), c(PLING, 2.0f, 0.9f, 540)},                       // 9 fanfare
            {c(BEACON, 1.0f, 1f, 0), c(BPOWER, 1.0f, 0.9f, 400), c(TOAST, 1.0f, 0.8f, 600)},     // 10 beacon
            {c(TOTEM, 1.0f, 1f, 0), c(LEVEL, 1.2f, 0.8f, 400), c(CHIME, 1.0f, 0.8f, 600)},       // 11 totem
            {c(GROWL, 1.0f, 1f, 0), c(PSPAWN, 1.0f, 0.5f, 400), c(TOAST, 1.0f, 0.8f, 900)},      // 12 dragon
            {c(PORTAL, 0.5f, 0.8f, 0), c(PORTAL, 0.45f, 0.8f, 700), c(TP, 0.4f, 0.9f, 1200),      // 13 BLACK HOLE
                    c(WITHER, 0.5f, 0.5f, 1500), c(SONIC, 0.6f, 1f, 2300), c(BOOM, 0.7f, 1f, 2350),
                    c(THUNDER, 0.8f, 0.8f, 2400), c(TOAST, 0.8f, 1f, 2600), c(LEVEL, 0.9f, 0.9f, 3000),
                    c(NCHIME, 1.0f, 1f, 3300), c(NCHIME, 1.26f, 1f, 3400), c(NCHIME, 1.5f, 1f, 3500), c(NCHIME, 2.0f, 1f, 3600)},
            {c(LBLAST, 1.0f, 1f, 0), c(BELL, 1.0f, 0.9f, 0), c(BELL, 1.26f, 0.9f, 120), c(BELL, 1.5f, 0.9f, 240),
                    c(BELL, 2.0f, 0.9f, 360), c(TOAST, 1.0f, 1f, 500), c(LEVEL, 1.0f, 0.9f, 800)}, // 14 nova
            {c(ORB, 0.8f, 0.7f, 0), c(ORB, 0.9f, 0.7f, 60), c(ORB, 1.0f, 0.7f, 120), c(ORB, 1.1f, 0.7f, 180),
                    c(ORB, 1.2f, 0.7f, 240), c(ORB, 1.3f, 0.7f, 300), c(ORB, 1.4f, 0.7f, 360), c(ORB, 1.5f, 0.7f, 420),
                    c(ORB, 1.7f, 0.7f, 480), c(ORB, 2.0f, 0.7f, 540), c(TOAST, 1.0f, 1f, 700), c(BLAST, 1.0f, 0.8f, 700)}, // 15 jackpot
            {c(BLAST, 1.0f, 0.9f, 0), c(LBLAST, 1.0f, 0.9f, 150), c(TWINK, 1.0f, 0.8f, 350), c(BLAST, 1.2f, 0.9f, 500),
                    c(TWINK, 1.4f, 0.8f, 700)},                                                   // 16 fireworks
            {c(ANVIL, 0.6f, 0.9f, 0), c(BOOM, 0.9f, 0.9f, 30), c(THUNDER, 0.7f, 0.7f, 100)},     // 17 crush
            {c(THUNDER, 1.0f, 0.9f, 0), c(TTHUNDER, 1.0f, 0.8f, 60), c(CHIME, 1.4f, 0.6f, 250)}, // 18 zap
            {c(ANVIL, 1.5f, 0.3f, 0), c(ORB, 1.0f, 0.5f, 100)},                                  // 19 mechanical
            {c(ENCH, 1.2f, 0.5f, 0), c(CHIME, 1.3f, 0.6f, 100)},                                 // 20 mystic
    };

    // ======================= styles =======================
    enum Pat { NONE, BURST, FOUNTAIN, RAIN, SPIRAL, ORBIT, RISE, SNOW, IMPLODE, CROSS,
        BLACKHOLE, TWINKLE, METEOR, HELIX, GALAXY, FIREWORKS }

    static final class S {
        String label; int power; Pat pat; int count; float dur, scale, flash, shake;
        int glow, rings, beams, sound, bolts; boolean rainbow, bh; int[] pal;
        S bh() { this.bh = true; return this; }
        S bolts(int n) { this.bolts = n; return this; }
    }

    /** glow: 0 none, 1 solid edge glow, 2 rainbow edge glow, 3 fast pulse. sound = index into PACKS. */
    static S s(String label, int power, Pat pat, int count, float dur, float scale, int glow, int rings,
               int beams, float flash, float shake, boolean rainbow, int sound, int... pal) {
        S x = new S();
        x.label = label; x.power = power; x.pat = pat; x.count = count; x.dur = dur; x.scale = scale;
        x.glow = glow; x.rings = rings; x.beams = beams; x.flash = flash; x.shake = shake;
        x.rainbow = rainbow; x.sound = sound; x.pal = pal;
        return x;
    }

    record Rule(BiPredicate<String, ItemStack> match, int style) { }

    static final List<S> STYLES = new ArrayList<>();
    static final List<Rule> RULES = new ArrayList<>();

    static BiPredicate<String, ItemStack> k(String... keys) {
        return (p, st) -> { for (String key : keys) if (p.contains(key)) return true; return false; };
    }
    static BiPredicate<String, ItemStack> eq(String... names) {
        return (p, st) -> { for (String n : names) if (p.equals(n)) return true; return false; };
    }
    static boolean ends(String p, String... suf) { for (String x : suf) if (p.endsWith(x)) return true; return false; }

    static BiPredicate<String, ItemStack> gear(String prefix, boolean armor) {
        return (p, st) -> p.startsWith(prefix) && (armor
                ? ends(p, "_helmet", "_chestplate", "_leggings", "_boots", "_horse_armor", "_nautilus_armor")
                : ends(p, "_sword", "_pickaxe", "_axe", "_shovel", "_hoe", "_spear"));
    }
    static boolean top(String p) { return p.startsWith("diamond_") || p.startsWith("netherite_"); }

    /** Register a style + the rule that picks it. Rules are tested in registration order; first match wins. */
    static void reg(BiPredicate<String, ItemStack> match, S style) {
        STYLES.add(style);
        RULES.add(new Rule(match, STYLES.size() - 1));
    }
    static void base(S style) { STYLES.add(style); }

    static {
        // ---- 0-4: base tiers (fallback = vanilla rarity) ----
        base(s("COMMON", 0, Pat.NONE, 0, 0.9f, 1.0f, 0, 0, 0, 0, 0, false, 0, 0xAAAAAA));
        base(s("UNCOMMON", 1, Pat.BURST, 14, 1.3f, 1.25f, 0, 0, 0, 0, 0, false, 1, 0xFFFF55, 0xFFFFFF));
        base(s("RARE", 2, Pat.BURST, 40, 1.8f, 1.5f, 1, 0, 0, 0, 0, false, 1, 0x55FFFF, 0xFFFFFF, 0x5555FF));
        base(s("EPIC", 3, Pat.BURST, 90, 2.4f, 1.75f, 1, 1, 0, 0, 0, false, 2, 0xFF55FF, 0x55FFFF, 0xFFFFFF, 0xFFD700));
        base(s("LEGENDARY", 4, Pat.BURST, 220, 3.4f, 2.0f, 2, 3, 12, 1f, 3, true, 3, 0xFFAA00));

        // ================= MYTHIC: BLACK HOLES =================
        reg(eq("netherite_block"), s("SINGULARITY", 5, Pat.BLACKHOLE, 260, 4.6f, 2.3f, 3, 3, 8, 0.9f, 3, false, 13, 0x9B30FF, 0xFF3300, 0xFFFFFF).bh());
        reg(eq("netherite_ingot"), s("EVENT HORIZON", 5, Pat.BLACKHOLE, 220, 4.4f, 2.1f, 3, 3, 6, 0.8f, 3, false, 13, 0xFF8800, 0xFFDD00, 0xFFFFFF).bh());
        reg(eq("dragon_egg"), s("DEVOURER", 5, Pat.BLACKHOLE, 300, 4.8f, 2.4f, 3, 4, 10, 1f, 3, false, 13, 0xFF00AA, 0x8800FF, 0xFFFFFF).bh().bolts(3));
        reg(eq("heavy_core"), s("DENSE CORE", 5, Pat.BLACKHOLE, 200, 4.2f, 2.0f, 3, 3, 0, 0.7f, 3, false, 13, 0x888888, 0x444444, 0xFFFFFF).bh());
        reg(k("echo_shard", "sculk", "recovery_compass"), s("VOID ECHO", 4, Pat.BLACKHOLE, 160, 3.8f, 1.8f, 1, 2, 0, 0.4f, 1, false, 13, 0x00B0C8, 0x003C5A, 0xFFFFFF).bh());
        reg(k("end_portal_frame", "ender_chest"), s("RIFT", 4, Pat.BLACKHOLE, 180, 4.0f, 1.9f, 1, 2, 4, 0.6f, 2, false, 13, 0x33FF99, 0x6600FF, 0xFFFFFF).bh());
        reg(k("bedrock", "command_block", "barrier", "structure_block", "jigsaw"), s("OMNIPOTENT", 5, Pat.BLACKHOLE, 320, 5.0f, 2.5f, 2, 4, 12, 1f, 3, true, 13, 0xFFFFFF).bh().bolts(4));

        // ================= NEW SPECIFIC STYLES (checked before the older rules) =================
        reg(eq("diamond_block"), s("DIAMOND VAULT", 4, Pat.GALAXY, 200, 3.4f, 2.1f, 1, 2, 4, 0.5f, 1, false, 10, 0x4DEEEA, 0xFFFFFF, 0x00AAFF));
        reg(eq("emerald_block"), s("EMERALD VAULT", 4, Pat.FIREWORKS, 180, 3.2f, 2.0f, 1, 2, 0, 0.4f, 0, false, 16, 0x00E070, 0xA0FFC0, 0xFFFFFF));
        reg(eq("gold_block"), s("GOLD RUSH", 4, Pat.FIREWORKS, 200, 3.2f, 2.0f, 1, 2, 6, 0.4f, 1, false, 15, 0xFFD700, 0xFFF2A0, 0xFFAA00));
        reg(eq("iron_block"), s("IRON MASS", 3, Pat.METEOR, 60, 2.2f, 1.7f, 0, 1, 0, 0, 1, false, 17, 0xD8D8D8, 0xFFFFFF, 0x888888));
        reg(eq("redstone_block"), s("SURGE", 3, Pat.BURST, 50, 2.1f, 1.7f, 3, 1, 0, 0.3f, 1, false, 18, 0xFF2222, 0xFFAAAA, 0xFFFFFF).bolts(3));
        reg(eq("lapis_block"), s("LAPIS HELIX", 3, Pat.HELIX, 70, 2.3f, 1.7f, 1, 1, 0, 0, 0, false, 5, 0x2B4BFF, 0x6A8CFF, 0xFFFFFF));
        reg(eq("coal_block"), s("METEORS", 3, Pat.METEOR, 70, 2.3f, 1.7f, 0, 0, 0, 0, 1, false, 17, 0xFF6A00, 0x333333, 0xFFDD00));
        reg(k("copper_block", "oxidized", "weathered", "exposed_copper"), s("PATINA", 2, Pat.TWINKLE, 50, 1.9f, 1.5f, 0, 0, 0, 0, 0, false, 4, 0x56C4A6, 0xE07B39, 0xFFFFFF));
        reg(k("amethyst_block", "amethyst_cluster", "budding"), s("GEODE", 3, Pat.TWINKLE, 90, 2.2f, 1.7f, 1, 1, 0, 0, 0, false, 4, 0xB57BFF, 0xE0B0FF, 0xFFFFFF));
        reg((p, st) -> p.startsWith("raw_"), s("RAW", 2, Pat.HELIX, 40, 1.8f, 1.4f, 0, 0, 0, 0, 0, false, 20, 0xD8A878, 0xFFD700, 0xFFFFFF));
        reg(k("diamond_ore"), s("DEEP FIND", 3, Pat.GALAXY, 100, 2.4f, 1.7f, 1, 1, 0, 0.25f, 0, false, 2, 0x4DEEEA, 0xFFFFFF));
        reg((p, st) -> p.endsWith("_ore"), s("ORE", 1, Pat.BURST, 20, 1.3f, 1.2f, 0, 0, 0, 0, 0, false, 1, 0xBBBBBB, 0x888888, 0xFFDD88));
        reg(eq("saddle", "name_tag", "lead", "bundle"), s("LOOT", 2, Pat.TWINKLE, 50, 1.9f, 1.5f, 1, 0, 0, 0, 0, false, 4, 0xFFD700, 0xFFFFFF));
        reg(eq("bow", "crossbow", "fishing_rod", "shield"), s("ARSENAL", 2, Pat.CROSS, 40, 1.7f, 1.4f, 0, 0, 0, 0, 0, false, 19, 0xCCCCCC, 0xFF8844));
        reg(k("firework_rocket", "firework_star"), s("SHOW", 3, Pat.FIREWORKS, 160, 3.0f, 1.8f, 2, 0, 0, 0.3f, 0, true, 16, 0xFFFFFF));
        reg(k("wind_charge", "breeze_rod"), s("GUST", 3, Pat.SPIRAL, 100, 2.2f, 1.7f, 1, 2, 0, 0, 0, false, 5, 0xCFEFFF, 0xFFFFFF));
        reg(k("ominous", "trial_key"), s("OMEN", 4, Pat.BURST, 150, 3.0f, 2.0f, 3, 2, 0, 0.5f, 2, false, 8, 0x2F0F4F, 0xFF2222, 0xFFAA00).bolts(2));
        reg(k("golden_carrot", "glistering"), s("GILDED FEAST", 2, Pat.FOUNTAIN, 50, 1.8f, 1.4f, 1, 0, 0, 0, 0, false, 1, 0xFFD700, 0xFFF2A0));
        reg(eq("dragon_breath"), s("DRAGON BREATH", 4, Pat.FOUNTAIN, 120, 2.8f, 1.8f, 1, 2, 0, 0.3f, 0, false, 12, 0xFF55FF, 0xAA00FF, 0xFFFFFF));
        reg(k("ghast_tear", "phantom_membrane"), s("SPECTRAL", 3, Pat.TWINKLE, 80, 2.2f, 1.6f, 1, 0, 0, 0, 0, false, 4, 0xAAFFFF, 0xFFFFFF, 0x88AAFF));
        reg(k("nautilus_shell", "scute", "turtle"), s("SHELL", 2, Pat.SPIRAL, 40, 1.7f, 1.4f, 0, 0, 0, 0, 0, false, 1, 0x66DDAA, 0xFFFFFF));
        reg(k("wither_rose"), s("WITHER", 4, Pat.BURST, 140, 3.0f, 2.0f, 3, 2, 0, 0.4f, 2, false, 7, 0x222222, 0x777777, 0xFFFFFF));
        reg(k("tipped_arrow", "spectral_arrow"), s("ARCHER", 2, Pat.METEOR, 36, 1.7f, 1.4f, 0, 0, 0, 0, 0, false, 19, 0xFFDD88, 0xFFFFFF));
        reg((p, st) -> ends(p, "_sword") && !top(p), s("STEEL", 1, Pat.CROSS, 20, 1.3f, 1.2f, 0, 0, 0, 0, 0, false, 19, 0xE0E0E0, 0xFFFFFF));
        reg((p, st) -> ends(p, "_pickaxe", "_axe", "_shovel", "_hoe") && !top(p), s("TOOLWORK", 1, Pat.BURST, 20, 1.3f, 1.2f, 0, 0, 0, 0, 0, false, 19, 0xBBBBBB, 0xFFAA55));
        reg((p, st) -> ends(p, "_helmet", "_chestplate", "_leggings", "_boots") && !top(p), s("PLATING", 2, Pat.ORBIT, 34, 1.7f, 1.4f, 0, 1, 0, 0, 0, false, 19, 0xCCCCCC, 0x8899AA));

        // ================= OLDER STYLES =================
        reg(k("netherite_scrap", "ancient_debris"), s("SCRAP", 3, Pat.RISE, 80, 2.2f, 1.7f, 1, 0, 0, 0, 0, false, 2, 0x8A5A44, 0x3A2A22, 0xFF6A00));
        reg(gear("netherite_", true), s("NETHERITE AEGIS", 4, Pat.ORBIT, 200, 3.2f, 2.1f, 3, 3, 8, 0.6f, 3, false, 3, 0x4A3B52, 0xFF3300, 0xAA00FF));
        reg(gear("netherite_", false), s("NETHERITE BLADE", 4, Pat.CROSS, 200, 3.2f, 2.1f, 3, 3, 8, 0.6f, 3, false, 3, 0x2A2A2A, 0xFF3300, 0xFFAA00));
        reg(k("netherite"), s("NETHERITE", 4, Pat.IMPLODE, 160, 3.0f, 2.0f, 3, 2, 6, 0.5f, 2, false, 3, 0x4A3B52, 0xFF3300, 0xFFFFFF));
        reg(k("totem"), s("TOTEM", 4, Pat.SPIRAL, 220, 3.4f, 2.1f, 1, 3, 6, 0.6f, 2, false, 11, 0x44FF44, 0xFFD700, 0xFFFFFF));
        reg(k("elytra"), s("WINGS", 4, Pat.RISE, 200, 3.2f, 2.0f, 2, 2, 4, 0.5f, 1, false, 3, 0xCFE8FF, 0xFFFFFF, 0xB57BFF));
        reg(k("nether_star"), s("NOVA", 4, Pat.BURST, 260, 3.5f, 2.2f, 2, 3, 12, 0.9f, 3, true, 14, 0xFFFFFF));
        reg(k("enchanted_golden_apple"), s("GOD APPLE", 4, Pat.SPIRAL, 240, 3.4f, 2.1f, 2, 3, 12, 0.7f, 2, true, 9, 0xFFD700));
        reg(k("dragon_head"), s("DRAGON", 4, Pat.IMPLODE, 240, 3.6f, 2.2f, 3, 3, 10, 0.8f, 3, false, 12, 0xAA00FF, 0xFF55FF, 0x6600AA));
        reg(k("beacon"), s("BEACON", 4, Pat.RISE, 120, 3.0f, 2.0f, 1, 3, 16, 0.5f, 0, false, 10, 0x7FFFFF, 0xFFFFFF, 0x00BFFF));
        reg(k("trident"), s("STORM", 4, Pat.RAIN, 200, 3.0f, 2.0f, 3, 2, 6, 0.8f, 2, false, 8, 0x66CCFF, 0xFFFFFF, 0xFFFF66).bolts(2));
        reg(k("mace"), s("CRUSH", 4, Pat.BURST, 200, 3.0f, 2.0f, 1, 3, 0, 0.5f, 3, false, 17, 0xBBBBBB, 0xFFFFFF, 0xFF8800));
        reg(k("end_crystal"), s("CRYSTAL", 4, Pat.BURST, 180, 3.0f, 2.0f, 2, 2, 6, 0.6f, 2, false, 3, 0xFF55FF, 0xFFFFFF));

        reg(gear("diamond_", true), s("DIAMOND AEGIS", 3, Pat.ORBIT, 110, 2.4f, 1.8f, 3, 2, 0, 0, 0, false, 2, 0x4DEEEA, 0x1FB5C9, 0xFFFFFF));
        reg(gear("diamond_", false), s("DIAMOND BLADE", 3, Pat.CROSS, 120, 2.3f, 1.8f, 1, 1, 2, 0.3f, 1, false, 2, 0x4DEEEA, 0xFFFFFF));
        reg(k("diamond"), s("DIAMOND", 3, Pat.BURST, 110, 2.3f, 1.8f, 1, 2, 0, 0.3f, 0, false, 2, 0x4DEEEA, 0xFFFFFF, 0x00AAFF));
        reg(k("golden_apple"), s("DIVINE APPLE", 3, Pat.SPIRAL, 90, 2.2f, 1.7f, 1, 1, 0, 0, 0, false, 2, 0xFFD700, 0xFFFFFF));
        reg(k("emerald"), s("EMERALD", 3, Pat.CROSS, 80, 2.0f, 1.6f, 1, 1, 0, 0, 0, false, 2, 0x00E070, 0xA0FFC0));
        reg(k("obsidian"), s("OBSIDIAN", 3, Pat.IMPLODE, 80, 2.1f, 1.6f, 3, 1, 0, 0, 0, false, 2, 0x5A00B0, 0x2A0050, 0xFFFFFF));
        reg(k("enchanted_book"), s("ARCANE", 3, Pat.ORBIT, 70, 2.2f, 1.6f, 1, 1, 0, 0, 0, false, 5, 0xFF55FF, 0x7755FF, 0xFFFFFF));
        reg(k("blaze", "fire_charge", "lava_bucket"), s("INFERNO", 3, Pat.FOUNTAIN, 70, 2.0f, 1.6f, 1, 1, 0, 0, 1, false, 6, 0xFF6A00, 0xFFCC00, 0xFF2200));
        reg(k("shulker"), s("SHULKER", 3, Pat.ORBIT, 90, 2.3f, 1.7f, 1, 1, 0, 0, 0, false, 2, 0xCE93D8, 0xFFE0FF));
        reg(k("heart_of_the_sea"), s("ABYSS", 3, Pat.SPIRAL, 90, 2.3f, 1.7f, 1, 2, 0, 0, 0, false, 2, 0x2F6BFF, 0x00D0FF));
        reg(k("spawner"), s("SPAWNER", 3, Pat.CROSS, 80, 2.2f, 1.7f, 3, 1, 0, 0.3f, 0, false, 2, 0xFF2222, 0x222222));
        reg(k("skull", "_head"), s("SKULL", 3, Pat.RISE, 90, 2.3f, 1.7f, 1, 0, 0, 0, 0, false, 2, 0x222222, 0xAAAAAA, 0xFF2222));

        reg(k("ender_pearl", "ender_eye"), s("VOID PEARL", 2, Pat.IMPLODE, 40, 1.6f, 1.4f, 1, 0, 0, 0, 0, false, 7, 0x9B30FF, 0x00FFAA));
        reg(k("gunpowder", "tnt", "firework"), s("BOOM", 2, Pat.BURST, 60, 1.5f, 1.5f, 0, 0, 0, 0.35f, 2, false, 6, 0xFF8800, 0xFFDD00, 0x555555));
        reg(k("gold"), s("GILT", 2, Pat.FOUNTAIN, 40, 1.6f, 1.4f, 1, 0, 0, 0, 0, false, 1, 0xFFD700, 0xFFF2A0));
        reg(k("amethyst"), s("AMETHYST", 2, Pat.ORBIT, 32, 1.6f, 1.4f, 1, 0, 0, 0, 0, false, 4, 0xB57BFF, 0xE0B0FF));
        reg(k("glowstone", "glow_"), s("GLOW", 2, Pat.BURST, 36, 1.5f, 1.4f, 3, 0, 0, 0, 0, false, 1, 0xFFE066, 0xFFAA00));
        reg((p, st) -> p.equals("ice") || p.endsWith("_ice") || p.contains("snow"), s("FROST", 2, Pat.SNOW, 50, 1.8f, 1.4f, 1, 0, 0, 0, 0, false, 4, 0xAEEBFF, 0xFFFFFF));
        reg(k("prismarine", "sea_lantern", "nautilus", "sponge", "conduit"), s("TIDAL", 2, Pat.SPIRAL, 40, 1.7f, 1.4f, 0, 1, 0, 0, 0, false, 1, 0x30E0C0, 0x2090FF));
        reg(k("experience_bottle"), s("XP SURGE", 2, Pat.RISE, 45, 1.7f, 1.4f, 0, 0, 0, 0, 0, false, 15, 0x7CFF2A, 0xE8FF6A));
        reg(k("music_disc", "disc_fragment"), s("MELODY", 2, Pat.ORBIT, 45, 1.8f, 1.4f, 2, 0, 0, 0, 0, true, 9, 0xFFFFFF));
        reg(k("potion"), s("BREW", 2, Pat.RISE, 40, 1.7f, 1.4f, 1, 0, 0, 0, 0, false, 5, 0xFF77DD, 0xAA55FF));
        reg(k("spawn_egg"), s("PARTY", 2, Pat.RAIN, 70, 2.0f, 1.5f, 2, 0, 0, 0, 0, true, 16, 0xFFFFFF));
        reg((p, st) -> st.isEnchanted(), s("SHIMMER", 2, Pat.ORBIT, 50, 1.9f, 1.5f, 2, 0, 0, 0, 0, false, 20, 0xC8A2FF, 0xFFFFFF));

        reg(k("redstone"), s("REDSTONE", 1, Pat.SPIRAL, 22, 1.3f, 1.2f, 3, 0, 0, 0, 0, false, 1, 0xFF2222, 0xAA0000));
        reg(k("lapis"), s("LAPIS", 1, Pat.ORBIT, 18, 1.3f, 1.2f, 0, 0, 0, 0, 0, false, 1, 0x2B4BFF, 0x6A8CFF));
        reg(k("iron"), s("IRON", 1, Pat.CROSS, 16, 1.2f, 1.15f, 0, 0, 0, 0, 0, false, 19, 0xD8D8D8, 0xFFFFFF));
        reg(k("copper"), s("COPPER", 1, Pat.BURST, 18, 1.2f, 1.15f, 0, 0, 0, 0, 0, false, 1, 0xE07B39, 0x56C4A6));
        reg(k("quartz"), s("QUARTZ", 1, Pat.SNOW, 20, 1.3f, 1.2f, 0, 0, 0, 0, 0, false, 1, 0xFFFFFF, 0xF0E6DC));
        reg(k("slime", "honey", "magma_cream"), s("GOO", 1, Pat.FOUNTAIN, 18, 1.2f, 1.2f, 0, 0, 0, 0, 0, false, 1, 0x7CFF4D, 0xCFFF9A));
        reg(k("nether_wart", "crimson", "warped", "shroomlight", "soul_"), s("NETHER GROWTH", 1, Pat.RISE, 20, 1.3f, 1.2f, 0, 0, 0, 0, 0, false, 1, 0xCC2244, 0x22AAAA));
        reg(k("coal", "charcoal"), s("EMBER", 1, Pat.RISE, 16, 1.2f, 1.1f, 0, 0, 0, 0, 0, false, 0, 0x333333, 0xFF6A00));

        // ================= NEW LOWER-RARITY STYLES =================
        reg(k("cauldron", "brewing_stand"), s("ALCHEMY", 2, Pat.RISE, 40, 1.7f, 1.4f, 1, 0, 0, 0, 0, false, 5, 0x66FF99, 0xAA66FF));
        reg(eq("bell"), s("CHIME", 2, Pat.ORBIT, 36, 1.7f, 1.4f, 1, 0, 0, 0, 0, false, 2, 0xFFD700, 0xFFFFFF));
        reg(k("anvil", "smithing_table", "grindstone"), s("FORGE", 2, Pat.BURST, 50, 1.6f, 1.5f, 0, 0, 0, 0.2f, 1, false, 17, 0xFF8800, 0xFFDD00, 0xFFFFFF));
        reg((p, st) -> p.equals("map") || p.equals("filled_map") || p.equals("clock") || p.equals("spyglass") || p.endsWith("compass"),
                s("NAVIGATOR", 2, Pat.SPIRAL, 36, 1.6f, 1.4f, 0, 0, 0, 0, 0, false, 20, 0xFFD27F, 0xFFFFFF));
        reg(k("note_block", "jukebox"), s("RHYTHM", 1, Pat.ORBIT, 20, 1.3f, 1.2f, 0, 0, 0, 0, 0, true, 1, 0xFFFFFF));
        reg(k("button", "lever", "piston", "dispenser", "dropper", "hopper", "observer", "comparator", "repeater"),
                s("MECHANISM", 1, Pat.CROSS, 18, 1.3f, 1.2f, 0, 0, 0, 0, 0, false, 19, 0xFF2222, 0xAAAAAA));
        reg(k("torch", "lantern", "campfire"), s("LIGHT", 1, Pat.RISE, 18, 1.3f, 1.2f, 1, 0, 0, 0, 0, false, 1, 0xFFE066, 0xFFAA00));
        reg(k("pumpkin", "jack_o_lantern"), s("HARVEST", 1, Pat.FOUNTAIN, 24, 1.3f, 1.2f, 0, 0, 0, 0, 0, false, 1, 0xFF8800, 0xFFCC44));
        reg(k("minecart"), s("RAILWAY", 1, Pat.METEOR, 18, 1.3f, 1.2f, 0, 0, 0, 0, 0, false, 19, 0xCCCCCC, 0xFF8844));
        reg(k("book"), s("LORE", 1, Pat.ORBIT, 20, 1.3f, 1.2f, 0, 0, 0, 0, 0, false, 1, 0xCFAF7F, 0xFFFFFF));
        reg(k("bucket"), s("LIQUID", 1, Pat.FOUNTAIN, 20, 1.2f, 1.2f, 0, 0, 0, 0, 0, false, 1, 0x3F76E4, 0xAEEBFF));
        reg(k("banner"), s("COLORS", 1, Pat.RAIN, 30, 1.5f, 1.2f, 0, 0, 0, 0, 0, true, 1, 0xFFFFFF));
        reg((p, st) -> p.endsWith("_dye"), s("PIGMENT", 1, Pat.RAIN, 24, 1.4f, 1.2f, 0, 0, 0, 0, 0, true, 1, 0xFFFFFF));
        reg((p, st) -> p.endsWith("_bed"), s("DREAM", 1, Pat.SNOW, 22, 1.4f, 1.2f, 0, 0, 0, 0, 0, false, 1, 0xFF9999, 0xFFFFFF));
        reg(eq("chest", "trapped_chest", "barrel"), s("STASH", 1, Pat.FOUNTAIN, 16, 1.2f, 1.1f, 0, 0, 0, 0, 0, false, 1, 0xCFA060, 0xFFE0A0));
        reg(k("wool", "carpet"), s("FLUFF", 0, Pat.SNOW, 10, 1.0f, 1.0f, 0, 0, 0, 0, 0, false, 0, 0xFFB6C1, 0xFFFFFF));
        reg(k("glass"), s("CLARITY", 0, Pat.TWINKLE, 12, 1.0f, 1.0f, 0, 0, 0, 0, 0, false, 0, 0xFFFFFF, 0xCCEEFF));

        // ================= COMMON (last) =================
        reg(k("rotten_flesh", "bone", "string", "spider_eye", "arrow", "feather", "leather"),
                s("GRIME", 0, Pat.SNOW, 8, 1.0f, 1.0f, 0, 0, 0, 0, 0, false, 0, 0x6B6B3B, 0x8A8A4A));
        reg(k("bread", "apple", "carrot", "potato", "beef", "porkchop", "chicken", "mutton", "rabbit", "cod",
                "salmon", "cookie", "melon_slice", "berries", "pie", "stew", "soup", "cake", "cooked"),
                s("SNACK", 0, Pat.FOUNTAIN, 10, 1.0f, 1.0f, 0, 0, 0, 0, 0, false, 0, 0xFFAA55, 0xFFDD88));
        reg(k("log", "planks", "stick", "wood"), s("TIMBER", 0, Pat.BURST, 8, 0.9f, 1.0f, 0, 0, 0, 0, 0, false, 0, 0xA0724A, 0x6B4A2B));
        reg(k("seeds", "sapling", "wheat", "grass", "fern", "flower", "leaves", "vine", "tulip", "dandelion", "poppy"),
                s("SPROUT", 0, Pat.RISE, 10, 1.0f, 1.0f, 0, 0, 0, 0, 0, false, 0, 0x55FF55, 0x00AA00));
        reg(k("dirt", "gravel", "sand", "cobble", "stone", "netherrack", "deepslate", "andesite", "diorite",
                "granite", "clay", "tuff", "mud"), s("DUST", 0, Pat.SNOW, 8, 1.0f, 1.0f, 0, 0, 0, 0, 0, false, 0, 0x9E9E9E, 0xBDBDBD));
    }

    static int styleFor(ItemStack s) {
        String p = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
        for (Rule r : RULES) if (r.match().test(p, s)) return r.style();
        return Math.min(3, s.getRarity().ordinal());
    }

    // ======================= state =======================
    static final class P { float ox, oy, vx, vy, g, size, life, ang0, omega, r0, delay; int kind, rgb; }

    static final class Fx {
        long start; S st; ItemStack stack; String name;
        List<P> ps = new ArrayList<>();
        List<float[]> bolts = new ArrayList<>();
    }

    record Pending(long at, Cue cue) { }

    static final Random RNG = new Random();
    static volatile Fx current;
    static boolean enabled = true, sound = true, calm = false;
    static float volume = 1f;
    static long lastWeak = 0;
    static final List<Pending> pending = new ArrayList<>();

    static Player lastPlayer;
    static Map<Item, Integer> lastInv = new HashMap<>();
    static Set<Item> lastNearbyDrops = new HashSet<>();

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(RarityFxClient::tick);

        HudElementRegistry.attachElementAfter(
                VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("rarityfx", "overlay"),
                (graphics, deltaTracker) -> render(graphics));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
                dispatcher.register(ClientCommandManager.literal("rarityfx")
                        .then(ClientCommandManager.literal("toggle").executes(c -> {
                            enabled = !enabled;
                            c.getSource().sendFeedback(Component.literal("Rarity FX " + (enabled ? "on" : "off")));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("sound").executes(c -> {
                            sound = !sound;
                            c.getSource().sendFeedback(Component.literal("Rarity FX sound " + (sound ? "on" : "off")));
                            return 1;
                        }))
                        // calm mode: no screen flashes, no shake, no strobing lightning (photosensitivity-friendly)
                        .then(ClientCommandManager.literal("calm").executes(c -> {
                            calm = !calm;
                            c.getSource().sendFeedback(Component.literal("Calm mode " + (calm ? "on (no flashes/shake)" : "off")));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("volume")
                                .then(ClientCommandManager.argument("percent", IntegerArgumentType.integer(0, 100))
                                        .executes(c -> {
                                            volume = IntegerArgumentType.getInteger(c, "percent") / 100f;
                                            c.getSource().sendFeedback(Component.literal("Rarity FX volume " + Math.round(volume * 100) + "%"));
                                            return 1;
                                        })))
                        .then(ClientCommandManager.literal("styles").executes(c -> { listStyles(c.getSource(), 1); return 1; })
                                .then(ClientCommandManager.argument("page", IntegerArgumentType.integer(1, 50)).executes(c -> {
                                    listStyles(c.getSource(), IntegerArgumentType.getInteger(c, "page"));
                                    return 1;
                                })))
                        .then(ClientCommandManager.literal("style")
                                .then(ClientCommandManager.argument("n", IntegerArgumentType.integer(0, 500))
                                        .executes(c -> {
                                            int n = IntegerArgumentType.getInteger(c, "n");
                                            if (n >= STYLES.size()) {
                                                c.getSource().sendFeedback(Component.literal("Max style is " + (STYLES.size() - 1)));
                                                return 0;
                                            }
                                            Minecraft mc = Minecraft.getInstance();
                                            ItemStack held = mc.player == null ? ItemStack.EMPTY : mc.player.getMainHandItem();
                                            trigger(held.isEmpty() ? new ItemStack(Items.DIAMOND) : held.copyWithCount(1), n);
                                            return 1;
                                        })))
                        .then(ClientCommandManager.literal("which").executes(c -> {
                            Minecraft mc = Minecraft.getInstance();
                            ItemStack held = mc.player == null ? ItemStack.EMPTY : mc.player.getMainHandItem();
                            if (held.isEmpty()) return 0;
                            int n = styleFor(held);
                            c.getSource().sendFeedback(Component.literal("Style " + n + ": " + STYLES.get(n).label));
                            return 1;
                        }))));
    }

    static void listStyles(net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource src, int page) {
        int per = 24, from = (page - 1) * per;
        if (from >= STYLES.size()) { src.sendFeedback(Component.literal("No such page. Styles: " + STYLES.size())); return; }
        src.sendFeedback(Component.literal("--- styles page " + page + "/" + ((STYLES.size() + per - 1) / per) + " ---"));
        StringBuilder sb = new StringBuilder();
        for (int i = from; i < Math.min(STYLES.size(), from + per); i++) {
            sb.append(i).append(":").append(STYLES.get(i).label).append("   ");
            if ((i - from) % 6 == 5 || i == Math.min(STYLES.size(), from + per) - 1) {
                src.sendFeedback(Component.literal(sb.toString()));
                sb.setLength(0);
            }
        }
    }

    // ======================= pickup detection (no mixin) =======================
    static void tick(Minecraft mc) {
        // scheduled sound cues
        if (!pending.isEmpty()) {
            long now = System.currentTimeMillis();
            for (int i = pending.size() - 1; i >= 0; i--) {
                Pending pd = pending.get(i);
                if (now >= pd.at()) { playCue(mc, pd.cue()); pending.remove(i); }
            }
        }

        Player p = mc.player;
        if (p == null || mc.level == null) { lastPlayer = null; return; }

        Map<Item, Integer> inv = new HashMap<>();
        Map<Item, ItemStack> sample = new HashMap<>();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.isEmpty()) continue;
            inv.merge(s.getItem(), s.getCount(), Integer::sum);
            sample.putIfAbsent(s.getItem(), s);
        }

        if (p == lastPlayer && mc.screen == null && enabled) {
            ItemStack best = null;
            int bestStyle = -1, bestPower = -1;
            for (Map.Entry<Item, Integer> e : inv.entrySet()) {
                int before = lastInv.getOrDefault(e.getKey(), 0);
                if (e.getValue() > before && lastNearbyDrops.contains(e.getKey())) {
                    ItemStack s = sample.get(e.getKey());
                    int st = styleFor(s);
                    if (STYLES.get(st).power > bestPower) { bestPower = STYLES.get(st).power; bestStyle = st; best = s; }
                }
            }
            if (best != null) trigger(best.copyWithCount(1), bestStyle);
        }

        Set<Item> nearby = new HashSet<>();
        for (ItemEntity ie : mc.level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(4.0))) {
            nearby.add(ie.getItem().getItem());
        }
        lastPlayer = p;
        lastInv = inv;
        lastNearbyDrops = nearby;
    }

    static void playCue(Minecraft mc, Cue cue) {
        if (!sound || volume <= 0f) return;
        SoundEvent se = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(cue.id()));
        if (se == null) return;
        mc.getSoundManager().play(SimpleSoundInstance.forUI(se, cue.pitch(), Math.min(1f, cue.vol() * volume)));
    }

    // ======================= trigger / spawn =======================
    static void trigger(ItemStack stack, int styleIdx) {
        Minecraft mc = Minecraft.getInstance();
        S st = STYLES.get(styleIdx);
        long now = System.currentTimeMillis();

        Fx cur = current;
        if (cur != null && now - cur.start < cur.st.dur * 1000f && cur.st.power > st.power) return;
        if (st.power == 0) {
            if (now - lastWeak < 600) return;
            lastWeak = now;
        }

        Fx fx = new Fx();
        fx.start = now;
        fx.st = st;
        fx.stack = stack;
        fx.name = stack.getHoverName().getString();

        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        spawn(fx, st, w, h, w / 2f, st.power == 0 ? h - 70 : h / 3f);
        current = fx;

        pending.clear();
        if (sound && st.sound > 0 && st.sound < PACKS.length) {
            for (Cue cue : PACKS[st.sound]) {
                if (cue.delayMs() <= 0) playCue(mc, cue);
                else pending.add(new Pending(now + cue.delayMs(), cue));
            }
        }
    }

    static int hue(float h) { return Color.HSBtoRGB(((h % 1f) + 1f) % 1f, 0.7f, 1f) & 0xFFFFFF; }

    static int pick(S st) { return st.rainbow ? hue(RNG.nextFloat()) : st.pal[RNG.nextInt(st.pal.length)]; }

    static void spawn(Fx fx, S st, int w, int h, float ox, float oy) {
        if (st.pat == Pat.BLACKHOLE) spawnBlackHole(fx, st, ox, oy);
        else if (st.pat == Pat.FIREWORKS) spawnFireworks(fx, st, w, h);
        else for (int i = 0; i < st.count; i++) {
            P q = new P();
            q.rgb = pick(st);
            q.size = 2 + (st.power >= 3 && RNG.nextBoolean() ? 1 : 0);
            float dur = st.dur;
            switch (st.pat) {
                case BURST -> {
                    double a = RNG.nextDouble() * Math.PI * 2;
                    float sp = 100 + RNG.nextFloat() * (150 + st.count);
                    q.ox = ox; q.oy = oy; q.vx = (float) Math.cos(a) * sp; q.vy = (float) Math.sin(a) * sp - 40;
                    q.g = 160; q.life = dur * (0.45f + RNG.nextFloat() * 0.35f);
                }
                case FOUNTAIN -> {
                    double a = Math.toRadians(-90 + (RNG.nextFloat() - 0.5f) * 70);
                    float sp = 180 + RNG.nextFloat() * 200;
                    q.ox = ox; q.oy = oy + 20; q.vx = (float) Math.cos(a) * sp; q.vy = (float) Math.sin(a) * sp;
                    q.g = 420; q.life = dur * (0.5f + RNG.nextFloat() * 0.3f);
                }
                case RAIN -> {
                    q.ox = RNG.nextFloat() * w; q.oy = -10 - RNG.nextFloat() * 60;
                    q.vx = (RNG.nextFloat() - 0.5f) * 30; q.vy = 120 + RNG.nextFloat() * 140;
                    q.life = dur * (0.6f + RNG.nextFloat() * 0.35f);
                }
                case SPIRAL -> {
                    q.kind = 1; q.ox = ox; q.oy = oy; q.ang0 = RNG.nextFloat() * 6.283f;
                    q.omega = (RNG.nextBoolean() ? 1 : -1) * (3 + RNG.nextFloat() * 3);
                    q.vx = 60 + RNG.nextFloat() * 160; q.life = dur * (0.5f + RNG.nextFloat() * 0.3f);
                }
                case ORBIT -> {
                    q.kind = 2; q.ox = ox; q.oy = oy; q.ang0 = RNG.nextFloat() * 6.283f;
                    q.omega = 2 + RNG.nextFloat() * 2; q.r0 = 40 + RNG.nextFloat() * 70;
                    q.life = dur * (0.6f + RNG.nextFloat() * 0.35f);
                }
                case RISE -> {
                    q.ox = RNG.nextFloat() * w; q.oy = h + 10;
                    q.vx = (RNG.nextFloat() - 0.5f) * 20; q.vy = -(60 + RNG.nextFloat() * 130);
                    q.life = dur * (0.6f + RNG.nextFloat() * 0.35f);
                }
                case SNOW -> {
                    q.kind = 3; q.ox = RNG.nextFloat() * w; q.oy = -10 - RNG.nextFloat() * 50; q.ang0 = RNG.nextFloat() * 6.283f;
                    q.vx = (RNG.nextFloat() - 0.5f) * 20; q.vy = 40 + RNG.nextFloat() * 60;
                    q.life = dur * (0.7f + RNG.nextFloat() * 0.3f);
                }
                case IMPLODE -> {
                    q.kind = 4; q.ox = ox; q.oy = oy; q.ang0 = RNG.nextFloat() * 6.283f;
                    q.r0 = 150 + RNG.nextFloat() * 150; q.life = dur * (0.35f + RNG.nextFloat() * 0.2f);
                }
                case CROSS -> {
                    double a = RNG.nextInt(8) * Math.PI / 4;
                    float sp = 80 + RNG.nextFloat() * 320;
                    q.ox = ox; q.oy = oy; q.vx = (float) Math.cos(a) * sp; q.vy = (float) Math.sin(a) * sp;
                    q.life = dur * (0.4f + RNG.nextFloat() * 0.3f);
                }
                case TWINKLE -> {
                    q.kind = 6; q.ox = ox + (RNG.nextFloat() - 0.5f) * 260; q.oy = oy + (RNG.nextFloat() - 0.3f) * 120;
                    q.ang0 = RNG.nextFloat() * 6.283f; q.delay = RNG.nextFloat() * dur * 0.5f;
                    q.life = dur * (0.3f + RNG.nextFloat() * 0.3f);
                }
                case METEOR -> {
                    q.kind = 7; q.ox = -40 + RNG.nextFloat() * w * 0.8f; q.oy = -20 - RNG.nextFloat() * 40;
                    q.vx = 200 + RNG.nextFloat() * 200; q.vy = 250 + RNG.nextFloat() * 250;
                    q.delay = RNG.nextFloat() * dur * 0.5f; q.life = dur * 0.35f;
                }
                case HELIX -> {
                    q.kind = 8; q.ox = ox; q.oy = h * 0.85f - (i / 2) * 8f; q.vy = -120;
                    q.ang0 = (i % 2) * 3.1416f; q.r0 = 45; q.life = dur * 0.8f;
                }
                case GALAXY -> {
                    q.kind = 9; q.ox = ox; q.oy = oy; q.ang0 = (i % 3) * 2.094f + (RNG.nextFloat() - 0.5f) * 0.5f;
                    q.omega = 1.5f; q.r0 = 20 + RNG.nextFloat() * 140; q.life = dur * (0.6f + RNG.nextFloat() * 0.3f);
                }
                default -> { continue; }
            }
            fx.ps.add(q);
        }

        if (st.bolts > 0) {
            for (int b = 0; b < st.bolts; b++) {
                int segs = 14;
                float[] pts = new float[(segs + 1) * 2];
                float sx = w * (0.2f + RNG.nextFloat() * 0.6f), ex = ox + (RNG.nextFloat() - 0.5f) * 60;
                for (int i = 0; i <= segs; i++) {
                    float f = i / (float) segs;
                    pts[i * 2] = sx + (ex - sx) * f + (i == 0 || i == segs ? 0 : (RNG.nextFloat() - 0.5f) * 50);
                    pts[i * 2 + 1] = -10 + (oy + 10) * f;
                }
                fx.bolts.add(pts);
            }
        }
        if (st.power >= 4) { // extra falling confetti
            for (int i = 0; i < 100; i++) {
                P q = new P();
                q.ox = RNG.nextFloat() * w; q.oy = -10 - RNG.nextFloat() * 40;
                q.vx = (RNG.nextFloat() - 0.5f) * 40; q.vy = 80 + RNG.nextFloat() * 140;
                q.size = 2 + RNG.nextInt(3); q.life = st.dur * (0.7f + RNG.nextFloat() * 0.3f);
                q.rgb = hue(RNG.nextFloat());
                fx.ps.add(q);
            }
        }
    }

    static void spawnFireworks(Fx fx, S st, int w, int h) {
        int bursts = Math.max(3, st.count / 35), per = Math.max(10, st.count / bursts);
        for (int b = 0; b < bursts; b++) {
            float bx = w * (0.15f + RNG.nextFloat() * 0.7f), by = h * (0.1f + RNG.nextFloat() * 0.4f);
            float delay = RNG.nextFloat() * st.dur * 0.5f;
            int col = pick(st);
            for (int i = 0; i < per; i++) {
                P q = new P();
                double a = RNG.nextDouble() * Math.PI * 2;
                float sp = 60 + RNG.nextFloat() * 110;
                q.ox = bx; q.oy = by; q.vx = (float) Math.cos(a) * sp; q.vy = (float) Math.sin(a) * sp;
                q.g = 90; q.size = 2; q.delay = delay; q.life = 1.0f + RNG.nextFloat() * 0.4f;
                q.rgb = RNG.nextInt(5) == 0 ? 0xFFFFFF : col;
                fx.ps.add(q);
            }
        }
    }

    static void spawnBlackHole(Fx fx, S st, float ox, float oy) {
        float p1 = st.dur * 0.5f;
        float dir = RNG.nextBoolean() ? 1 : -1;
        for (int i = 0; i < st.count; i++) { // accretion inflow
            P q = new P();
            q.kind = 5; q.ox = ox; q.oy = oy; q.ang0 = RNG.nextFloat() * 6.283f;
            q.omega = dir * (3.5f + RNG.nextFloat() * 2f); q.r0 = 70 + RNG.nextFloat() * 260;
            q.size = 2 + (RNG.nextInt(4) == 0 ? 1 : 0); q.delay = RNG.nextFloat() * p1 * 0.4f;
            q.life = p1 * (0.55f + RNG.nextFloat() * 0.4f) ;
            if (q.delay + q.life > p1) q.life = p1 - q.delay;
            q.rgb = pick(st);
            fx.ps.add(q);
        }
        for (int i = 0; i < st.count; i++) { // ejecta after the collapse
            P q = new P();
            double a = RNG.nextDouble() * Math.PI * 2;
            float sp = 120 + RNG.nextFloat() * 420;
            q.ox = ox; q.oy = oy; q.vx = (float) Math.cos(a) * sp; q.vy = (float) Math.sin(a) * sp;
            q.g = 140; q.size = 2 + RNG.nextInt(3); q.delay = p1; q.life = (st.dur - p1) * (0.5f + RNG.nextFloat() * 0.5f);
            q.rgb = pick(st);
            fx.ps.add(q);
        }
    }

    // ======================= render =======================
    static int argb(float a, int rgb) {
        int al = Math.max(0, Math.min(255, (int) (a * 255)));
        return (al << 24) | (rgb & 0xFFFFFF);
    }

    static void frame(GuiGraphics g, int w, int h, int rgb, float alpha, int layers, int th) {
        for (int i = 0; i < layers; i++) {
            int col = argb(alpha * (1f - i / (float) layers), rgb), in = i * th;
            g.fill(in, in, w - in, in + th, col);
            g.fill(in, h - in - th, w - in, h - in, col);
            g.fill(in, in + th, in + th, h - in - th, col);
            g.fill(w - in - th, in + th, w - in, h - in - th, col);
        }
    }

    static void line(GuiGraphics g, float x1, float y1, float x2, float y2, int col, int th) {
        int steps = Math.max(1, (int) (Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1)) / 2f));
        for (int i = 0; i <= steps; i++) {
            float f = i / (float) steps;
            int x = (int) (x1 + (x2 - x1) * f), y = (int) (y1 + (y2 - y1) * f);
            g.fill(x, y, x + th, y + th, col);
        }
    }

    static void render(GuiGraphics g) {
        Fx fx = current;
        if (fx == null || !enabled) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui) return;

        S st = fx.st;
        float t = (System.currentTimeMillis() - fx.start) / 1000f;
        if (t > st.dur) { current = null; return; }

        int w = g.guiWidth(), h = g.guiHeight();
        float k = t / st.dur;
        float fade = k < 0.7f ? 1f : Math.max(0f, (1f - k) / 0.3f);
        int c0 = st.pal[0];
        float p1 = st.dur * 0.5f;                 // black hole: collapse -> release
        float t0 = st.bh ? t - p1 : t;            // time since the "reveal"
        float cx = w / 2f, cy = st.power == 0 ? h - 70 : h / 3f;

        // black hole: darkness closing in + disc
        float grow = 0f;
        if (st.bh) {
            grow = t < p1 ? t / p1 : Math.max(0f, 1f - (t - p1) / (st.dur * 0.2f));
            frame(g, w, h, 0x000000, grow * 0.55f, 12, 6);
            float R = 30f * st.scale * (float) Math.pow(grow, 0.7);
            if (R > 2f) {
                int Ri = (int) R;
                for (int dy = -Ri; dy <= Ri; dy++) {
                    int half = (int) Math.sqrt(R * R - dy * dy);
                    g.fill((int) cx - half, (int) cy + dy, (int) cx + half, (int) cy + dy + 1, argb(0.97f, 0x000000));
                }
                int dots = 90 + Ri;
                for (int d = 0; d < dots; d++) { // photon ring + lens ring
                    double a = d * Math.PI * 2 / dots;
                    int rx = (int) (cx + Math.cos(a) * (R + 3)), ry = (int) (cy + Math.sin(a) * (R + 3));
                    g.fill(rx, ry, rx + 2, ry + 2, argb(0.95f, 0xFFFFFF));
                    int r2x = (int) (cx + Math.cos(a) * (R + 7)), r2y = (int) (cy + Math.sin(a) * (R + 7));
                    g.fill(r2x, r2y, r2x + 2, r2y + 2, argb(0.7f, c0));
                    float lr = R * (1.8f + 0.1f * (float) Math.sin(t * 5));
                    int lx = (int) (cx + Math.cos(a) * lr), ly = (int) (cy + Math.sin(a) * lr * 0.9f);
                    g.fill(lx, ly, lx + 1, ly + 1, argb(0.25f * grow, st.pal[Math.min(1, st.pal.length - 1)]));
                }
            }
            if (t > p1) { // relativistic jets
                float a = Math.max(0f, 1f - (t - p1) / (st.dur * 0.35f)) * 0.6f;
                int jc = st.pal[Math.min(1, st.pal.length - 1)];
                g.fillGradient((int) cx - 3, 0, (int) cx + 3, (int) cy, argb(0f, jc), argb(a, jc));
                g.fillGradient((int) cx - 3, (int) cy, (int) cx + 3, h, argb(a, jc), argb(0f, jc));
            }
        }

        // flash
        if (!calm && st.flash > 0 && t0 >= 0 && t0 < 0.3f) g.fill(0, 0, w, h, argb((1f - t0 / 0.3f) * st.flash, 0xFFFFFF));

        // beams
        if (!st.bh || t > p1) for (int i = 0; i < st.beams; i++) {
            float a = fade * (0.25f + 0.25f * (float) Math.sin(t * (calm ? 2 : 6) + i));
            int col = st.rainbow ? hue(t * 0.5f + i / (float) st.beams) : st.pal[i % st.pal.length];
            int bx = (int) (w * (i + 0.5f) / st.beams);
            g.fillGradient(bx - 3, 0, bx + 3, h, argb(a, col), argb(0f, col));
        }

        // edge glow
        if (st.glow > 0 && (!st.bh || t > p1)) {
            float pulse = (0.6f + 0.4f * (float) Math.sin(t * (calm ? 2 : (st.glow == 3 ? 10 : 6)))) * fade;
            int col = (st.glow == 2 || st.rainbow) ? hue(t * 0.7f) : c0;
            frame(g, w, h, col, pulse * (st.power >= 3 ? 0.4f : 0.28f), 8, 4);
        }

        // shockwave rings
        for (int r = 0; r < st.rings; r++) {
            float rt = t0 - r * 0.25f;
            if (rt <= 0 || rt > 1.4f) continue;
            float rad = rt * 260f, a = (1f - rt / 1.4f) * 0.9f;
            int col = st.rainbow ? hue(t * 0.6f + r * 0.2f) : st.pal[r % st.pal.length];
            int dots = Math.max(40, (int) (rad / 2));
            for (int d = 0; d < dots; d++) {
                double ang = d * Math.PI * 2 / dots;
                int x = (int) (cx + Math.cos(ang) * rad), y = (int) (cy + Math.sin(ang) * rad);
                g.fill(x, y, x + 2, y + 2, argb(a, col));
            }
        }

        // lightning
        for (int b = 0; b < fx.bolts.size(); b++) {
            float ts = (st.bh ? p1 - 0.1f : 0f) + b * 0.22f;
            float win = calm ? 0.6f : 0.12f, u = (t - ts) / win;
            if (u < 0 || u > 1) continue;
            float a = calm ? 0.5f * (float) Math.sin(u * Math.PI) : 1f;
            float[] pts = fx.bolts.get(b);
            for (int i = 0; i < pts.length / 2 - 1; i++) {
                line(g, pts[i * 2], pts[i * 2 + 1], pts[i * 2 + 2], pts[i * 2 + 3], argb(a * 0.5f, c0), 5);
                line(g, pts[i * 2], pts[i * 2 + 1], pts[i * 2 + 2], pts[i * 2 + 3], argb(a, 0xFFFFFF), 2);
            }
        }

        // particles
        for (P q : fx.ps) {
            float tt = t - q.delay;
            if (tt < 0 || tt > q.life) continue;
            float x, y, a = 1f - tt / q.life;
            int rgb = q.rgb;
            switch (q.kind) {
                case 1 -> { float r = q.vx * tt, an = q.ang0 + q.omega * tt; x = q.ox + (float) Math.cos(an) * r; y = q.oy + (float) Math.sin(an) * r; }
                case 2 -> { float r = q.r0 * (1f + 0.15f * (float) Math.sin(tt * 4)), an = q.ang0 + q.omega * tt; x = q.ox + (float) Math.cos(an) * r; y = q.oy + (float) Math.sin(an) * r * 0.6f; }
                case 3 -> { x = q.ox + q.vx * tt + (float) Math.sin(tt * 3 + q.ang0) * 14f; y = q.oy + q.vy * tt; }
                case 4 -> { float r = q.r0 * (1f - tt / q.life); x = q.ox + (float) Math.cos(q.ang0) * r; y = q.oy + (float) Math.sin(q.ang0) * r; }
                case 5 -> {
                    float tau = tt / q.life, r = q.r0 * (float) Math.pow(1f - tau, 1.3);
                    float an = q.ang0 + q.omega * tt * (1f + 2.5f * tau);
                    x = q.ox + (float) Math.cos(an) * r; y = q.oy + (float) Math.sin(an) * r * 0.45f;
                    a = Math.min(1f, tt * 5f) * (tau < 0.9f ? 1f : (1f - tau) / 0.1f);
                    if (tau > 0.75f) rgb = 0xFFFFFF;
                }
                case 6 -> { x = q.ox; y = q.oy; a = a * (0.4f + 0.6f * Math.abs((float) Math.sin(tt * 8 + q.ang0))); }
                case 7 -> {
                    x = q.ox + q.vx * tt; y = q.oy + q.vy * tt;
                    for (int j = 1; j <= 5; j++) {
                        int tx = (int) (x - q.vx * 0.012f * j), ty = (int) (y - q.vy * 0.012f * j);
                        g.fill(tx, ty, tx + 2, ty + 2, argb(a * (1f - j / 6f), rgb));
                    }
                }
                case 8 -> { y = q.oy + q.vy * tt; x = q.ox + (float) Math.sin(y * 0.045f + q.ang0 + tt * 3f) * q.r0; }
                case 9 -> {
                    float an = q.ang0 + q.omega * tt + q.r0 * 0.035f, rr = q.r0 * Math.min(1f, 0.3f + tt * 1.2f);
                    x = q.ox + (float) Math.cos(an) * rr; y = q.oy + (float) Math.sin(an) * rr * 0.5f;
                }
                default -> { x = q.ox + q.vx * tt; y = q.oy + q.vy * tt + 0.5f * q.g * tt * tt; }
            }
            if (q.kind == 6) { // twinkle: plus-shaped star
                int xi = (int) x, yi = (int) y, c = argb(a, rgb);
                g.fill(xi - 2, yi, xi + 3, yi + 1, c);
                g.fill(xi, yi - 2, xi + 1, yi + 3, c);
            } else {
                g.fill((int) x, (int) y, (int) (x + q.size), (int) (y + q.size), argb(a, rgb));
            }
        }

        // item icon + text (black holes reveal it at the release moment)
        if (st.bh && t0 < 0) return;
        float pop = 1f + 0.6f * Math.max(0f, 1f - t0 * 6f);
        float s = st.scale * pop;
        float shx = 0, shy = 0;
        if (!calm && st.shake > 0 && t0 < 0.5f) {
            float m = (1f - t0 / 0.5f) * st.shake;
            shx = (RNG.nextFloat() - 0.5f) * 2 * m;
            shy = (RNG.nextFloat() - 0.5f) * 2 * m;
        }
        int nameColor = st.rainbow ? hue(t * 0.8f) : (st.power == 0 ? 0xDDDDDD : c0);

        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(cx + shx, cy + shy);
        pose.scale(s, s);
        g.renderItem(fx.stack, -8, -28);
        g.drawCenteredString(mc.font, Component.literal(fx.name), 0, -6, argb(fade, nameColor));
        if (st.power > 0) {
            g.drawCenteredString(mc.font, Component.literal("* " + st.label + " *"), 0, 6, argb(fade, st.rainbow ? nameColor : c0));
        }
        pose.popMatrix();
    }
}
