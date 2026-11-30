package com.rarityshop;

import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;

/**
 * 初回起動時に catalog.yml を作るための初期データ。
 * 書式は "アイテム名:レア度(C/U/R/E/L):factor"。名前だけ書くと、他のジャンルで登録済みの価格設定を使う。
 * 売却価格 = config.yml のレア度基準価格 × factor
 */
final class DefaultCatalog {
    private DefaultCatalog() {}

    private record Tier(String prefix, char code, double unit) {}

    static void build(Catalog c) {
        List<String> missing = new ArrayList<>();

        genre(c, missing, "transport", "移動", "MINECART", TRANSPORT);
        genre(c, missing, "food", "フード", "COOKED_BEEF", FOOD);
        genre(c, missing, "ores", "鉱石", "DIAMOND", ORES);
        genre(c, missing, "tools", "ツール", "IRON_PICKAXE", tools());
        genre(c, missing, "armor", "防具", "IRON_CHESTPLATE", armor());
        genre(c, missing, "smithing", "鍛冶型", "NETHERITE_UPGRADE_SMITHING_TEMPLATE", SMITHING);
        genre(c, missing, "redstone", "レッドストーン", "REDSTONE", REDSTONE);
        genre(c, missing, "stone", "石系ブロック", "COBBLESTONE", STONE);
        genre(c, missing, "end", "エンド系アイテム", "ENDER_EYE", END);
        genre(c, missing, "nether", "ネザー系アイテム", "NETHERRACK", NETHER);

        genre(c, missing, "biome_forest", "平原・森林", "OAK_SAPLING", BIOME_FOREST);
        genre(c, missing, "biome_darkforest", "暗黒の森", "DARK_OAK_LOG", BIOME_DARK_FOREST);
        genre(c, missing, "biome_pale", "蒼白の庭", "PALE_OAK_LOG", BIOME_PALE);
        genre(c, missing, "biome_snow", "雪原・タイガ", "SNOW_BLOCK", BIOME_SNOW);
        genre(c, missing, "biome_desert", "砂漠", "SAND", BIOME_DESERT);
        genre(c, missing, "biome_badlands", "荒野", "RED_SAND", BIOME_BADLANDS);
        genre(c, missing, "biome_jungle", "ジャングル", "JUNGLE_LOG", BIOME_JUNGLE);
        genre(c, missing, "biome_savanna", "サバンナ", "ACACIA_LOG", BIOME_SAVANNA);
        genre(c, missing, "biome_swamp", "湿地", "LILY_PAD", BIOME_SWAMP);
        genre(c, missing, "biome_ocean", "海洋", "PRISMARINE_SHARD", BIOME_OCEAN);
        genre(c, missing, "biome_mushroom", "キノコ島", "MYCELIUM", BIOME_MUSHROOM);
        genre(c, missing, "biome_cherry", "桜の林", "CHERRY_LOG", BIOME_CHERRY);
        genre(c, missing, "biome_mountain", "山岳", "GOAT_HORN", BIOME_MOUNTAIN);
        genre(c, missing, "biome_cave", "洞窟", "AMETHYST_CLUSTER", BIOME_CAVE);
        genre(c, missing, "biome_deepdark", "深層暗黒", "SCULK", BIOME_DEEP_DARK);

        if (!missing.isEmpty()) {
            c.plugin().getLogger().info("このバージョンに存在しない/販売対象外のため除外: " + String.join(", ", missing));
        }
    }

    private static void genre(Catalog c, List<String> missing, String id, String name, String icon, List<String> specs) {
        Genre g = c.addBuiltin(id, name, Material.matchMaterial(icon));
        for (String spec : specs) {
            String[] p = spec.split(":");
            Material m = Material.matchMaterial(p[0]);
            if (m == null || !c.isAllowed(m)) {
                missing.add(p[0]);
                continue;
            }
            if (p.length >= 2) {
                double f = p.length >= 3 ? Double.parseDouble(p[2]) : 1.0;
                c.putEntry(m, new Entry(Rarity.fromCode(p[1].charAt(0)), f));
            } else {
                c.ensureEntry(m);
            }
            g.items().add(m);
        }
    }

    private static List<String> list(String... s) { return new ArrayList<>(List.of(s)); }

    private static double r2(double v) { return Math.round(v * 100.0) / 100.0; }

    // ---------- 生成するジャンル ----------

    private static List<String> tools() {
        List<String> l = new ArrayList<>();
        Tier[] tiers = {
                new Tier("WOODEN", 'C', 0.5), new Tier("STONE", 'C', 0.5), new Tier("COPPER", 'C', 2.0),
                new Tier("IRON", 'U', 1.0), new Tier("GOLDEN", 'U', 1.5), new Tier("DIAMOND", 'R', 1.5),
                new Tier("NETHERITE", 'L', 0.0)};
        String[] kinds = {"PICKAXE", "AXE", "SHOVEL", "HOE", "SWORD"};
        int[] cnt = {3, 3, 1, 2, 2};
        for (Tier t : tiers) {
            for (int i = 0; i < kinds.length; i++) {
                // ネザライト装備は「インゴット(0.8) + 素材分」。必ずネザライトインゴットより高くなる
                double f = t.prefix().equals("NETHERITE") ? 0.8 + 0.15 * cnt[i] : t.unit() * cnt[i];
                l.add(t.prefix() + "_" + kinds[i] + ":" + t.code() + ":" + r2(f));
            }
        }
        l.addAll(List.of("BOW:C:3", "CROSSBOW:U:1.2", "ARROW:C:0.3", "FISHING_ROD:C:3", "SHEARS:U:2",
                "FLINT_AND_STEEL:U:1.5", "SHIELD:U:1.2", "TRIDENT:E:1", "MACE:E:1.6", "SPYGLASS:U:2",
                "COMPASS:U:4", "CLOCK:U:6", "BRUSH:C:2", "BUCKET:U:3", "FLINT:C:0.6"));
        return l;
    }

    private static List<String> armor() {
        List<String> l = new ArrayList<>();
        Tier[] tiers = {
                new Tier("LEATHER", 'C', 0.8), new Tier("CHAINMAIL", 'U', 0.8), new Tier("COPPER", 'C', 2.0),
                new Tier("IRON", 'U', 1.0), new Tier("GOLDEN", 'U', 1.5), new Tier("DIAMOND", 'R', 1.5),
                new Tier("NETHERITE", 'L', 0.0)};
        String[] kinds = {"HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS"};
        int[] cnt = {5, 8, 7, 4};
        for (Tier t : tiers) {
            for (int i = 0; i < kinds.length; i++) {
                double f = t.prefix().equals("NETHERITE") ? 0.8 + 0.15 * cnt[i] : t.unit() * cnt[i];
                l.add(t.prefix() + "_" + kinds[i] + ":" + t.code() + ":" + r2(f));
            }
        }
        l.addAll(List.of("TURTLE_HELMET:U:4", "WOLF_ARMOR:U:3"));
        return l;
    }

    // ---------- 固定データ ----------

    private static final List<String> TRANSPORT = list(
            "RAIL:C:1.5", "POWERED_RAIL:U:1", "DETECTOR_RAIL:U:0.8", "ACTIVATOR_RAIL:U:0.8",
            "MINECART:U:4", "CHEST_MINECART:U:5", "FURNACE_MINECART:U:5", "HOPPER_MINECART:U:7", "TNT_MINECART:U:5",
            "OAK_BOAT:C:2", "SPRUCE_BOAT:C:2", "BIRCH_BOAT:C:2", "JUNGLE_BOAT:C:2", "ACACIA_BOAT:C:2",
            "DARK_OAK_BOAT:C:2", "MANGROVE_BOAT:C:2", "CHERRY_BOAT:C:2", "PALE_OAK_BOAT:C:2", "BAMBOO_RAFT:C:2",
            "SADDLE:R:1", "LEAD:U:1", "CARROT_ON_A_STICK:U:0.6", "WARPED_FUNGUS_ON_A_STICK:U:0.6",
            "ELYTRA:E:2", "ENDER_PEARL:U:1.5", "FIREWORK_ROCKET:U:0.6", "SCAFFOLDING:C:1",
            "IRON_HORSE_ARMOR:U:3", "GOLDEN_HORSE_ARMOR:U:4", "DIAMOND_HORSE_ARMOR:R:2.5");

    private static final List<String> FOOD = list(
            "APPLE:C:1.5", "BREAD:C:2", "BAKED_POTATO:C:1.2", "POTATO:C:0.6", "CARROT:C:0.6", "BEETROOT:C:0.6",
            "WHEAT:C:0.6", "BEEF:C:1", "COOKED_BEEF:C:2", "PORKCHOP:C:1", "COOKED_PORKCHOP:C:2",
            "CHICKEN:C:0.8", "COOKED_CHICKEN:C:1.6", "MUTTON:C:0.8", "COOKED_MUTTON:C:1.6",
            "RABBIT:C:0.8", "COOKED_RABBIT:C:1.6", "COD:C:0.8", "COOKED_COD:C:1.4", "SALMON:C:1",
            "COOKED_SALMON:C:1.6", "MELON_SLICE:C:0.4", "SWEET_BERRIES:C:0.5", "GLOW_BERRIES:C:0.8",
            "DRIED_KELP:C:0.4", "SUGAR:C:0.6", "EGG:C:0.6", "COOKIE:C:0.5", "PUMPKIN:C:1.5",
            "PUMPKIN_PIE:C:2.5", "CAKE:U:1.5", "MUSHROOM_STEW:C:2.5", "RABBIT_STEW:U:1", "BEETROOT_SOUP:C:2.5",
            "SUSPICIOUS_STEW:U:1", "HONEY_BOTTLE:U:0.8", "GOLDEN_CARROT:U:1.5", "GOLDEN_APPLE:R:1.5",
            "ENCHANTED_GOLDEN_APPLE:E:3");

    private static final List<String> ORES = list(
            "COAL:C:1.5", "CHARCOAL:C:1.2", "COAL_BLOCK:C:13.5",
            "RAW_COPPER:C:1.5", "COPPER_INGOT:C:2", "COPPER_BLOCK:C:18", "RAW_COPPER_BLOCK:C:13.5",
            "RAW_IRON:U:0.8", "IRON_NUGGET:C:0.4", "IRON_INGOT:U:1", "IRON_BLOCK:U:9", "RAW_IRON_BLOCK:U:7.2",
            "RAW_GOLD:U:1.2", "GOLD_NUGGET:U:0.15", "GOLD_INGOT:U:1.5", "GOLD_BLOCK:U:13.5", "RAW_GOLD_BLOCK:U:10.8",
            "LAPIS_LAZULI:U:0.6", "LAPIS_BLOCK:U:5.4",
            "DIAMOND:R:1.5", "DIAMOND_BLOCK:R:13.5", "EMERALD:R:1", "EMERALD_BLOCK:R:9",
            "AMETHYST_SHARD:U:0.8", "AMETHYST_BLOCK:U:3.2", "QUARTZ:U:0.6",
            "ANCIENT_DEBRIS:E:0.7", "NETHERITE_SCRAP:E:0.8",
            // ネザライトインゴット < ネザライトブロック(=インゴット9個分)
            "NETHERITE_INGOT:L:0.8", "NETHERITE_BLOCK:L:7.2");

    private static final List<String> SMITHING = list(
            "NETHERITE_UPGRADE_SMITHING_TEMPLATE:E:1",
            "SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE:R:6", "DUNE_ARMOR_TRIM_SMITHING_TEMPLATE:R:6",
            "COAST_ARMOR_TRIM_SMITHING_TEMPLATE:R:6", "WILD_ARMOR_TRIM_SMITHING_TEMPLATE:R:6",
            "TIDE_ARMOR_TRIM_SMITHING_TEMPLATE:R:6", "EYE_ARMOR_TRIM_SMITHING_TEMPLATE:R:6",
            "SNOUT_ARMOR_TRIM_SMITHING_TEMPLATE:R:6", "WAYFINDER_ARMOR_TRIM_SMITHING_TEMPLATE:R:6",
            "SHAPER_ARMOR_TRIM_SMITHING_TEMPLATE:R:6", "RAISER_ARMOR_TRIM_SMITHING_TEMPLATE:R:6",
            "HOST_ARMOR_TRIM_SMITHING_TEMPLATE:R:6", "RIB_ARMOR_TRIM_SMITHING_TEMPLATE:R:6",
            "WARD_ARMOR_TRIM_SMITHING_TEMPLATE:E:1.4", "VEX_ARMOR_TRIM_SMITHING_TEMPLATE:E:1.4",
            "SILENCE_ARMOR_TRIM_SMITHING_TEMPLATE:E:1.4", "SPIRE_ARMOR_TRIM_SMITHING_TEMPLATE:E:1.4",
            "FLOW_ARMOR_TRIM_SMITHING_TEMPLATE:E:1.2", "BOLT_ARMOR_TRIM_SMITHING_TEMPLATE:E:1.2");

    private static final List<String> REDSTONE = list(
            "REDSTONE:C:1.5", "REDSTONE_BLOCK:C:13.5", "REDSTONE_TORCH:C:2", "REPEATER:U:1", "COMPARATOR:U:1.5",
            "OBSERVER:U:1.2", "PISTON:U:1.2", "STICKY_PISTON:U:1.8", "DISPENSER:U:1.2", "DROPPER:U:1",
            "HOPPER:U:2", "TARGET:U:0.8", "DAYLIGHT_DETECTOR:U:2", "LEVER:C:1", "STONE_BUTTON:C:0.5",
            "STONE_PRESSURE_PLATE:C:1", "TRIPWIRE_HOOK:C:3", "TNT:U:1.5", "NOTE_BLOCK:C:4",
            "SLIME_BALL:U:0.6", "SLIME_BLOCK:U:5.4", "HONEYCOMB:C:2.5", "HONEY_BLOCK:U:4",
            "LIGHTNING_ROD:U:2.4", "REDSTONE_LAMP:U:1.5", "SCULK_SENSOR:R:0.8", "CALIBRATED_SCULK_SENSOR:R:1.2",
            "CRAFTER:U:2.5");

    private static final List<String> STONE = list(
            "STONE:C:0.5", "COBBLESTONE:C:0.4", "STONE_BRICKS:C:0.6", "MOSSY_COBBLESTONE:C:0.8",
            "MOSSY_STONE_BRICKS:C:0.9", "CRACKED_STONE_BRICKS:C:0.7", "CHISELED_STONE_BRICKS:C:0.8",
            "SMOOTH_STONE:C:0.7", "ANDESITE:C:0.4", "DIORITE:C:0.4", "GRANITE:C:0.4",
            "POLISHED_ANDESITE:C:0.5", "POLISHED_DIORITE:C:0.5", "POLISHED_GRANITE:C:0.5",
            "DEEPSLATE:C:0.5", "COBBLED_DEEPSLATE:C:0.5", "POLISHED_DEEPSLATE:C:0.7", "DEEPSLATE_BRICKS:C:0.8",
            "DEEPSLATE_TILES:C:0.8", "TUFF:C:0.4", "CALCITE:C:1", "DRIPSTONE_BLOCK:C:0.8",
            "SANDSTONE:C:0.8", "RED_SANDSTONE:C:0.8", "BRICKS:C:3", "TERRACOTTA:C:1", "MUD_BRICKS:C:1",
            "OBSIDIAN:U:1.2", "CRYING_OBSIDIAN:R:0.8", "QUARTZ_BLOCK:U:2.4", "SMOOTH_QUARTZ", "BLACKSTONE",
            "BASALT");

    private static final List<String> END = list(
            "ENDER_PEARL", "ENDER_EYE:U:2", "END_STONE:C:0.6", "END_STONE_BRICKS:C:0.8", "PURPUR_BLOCK:C:1.2",
            "PURPUR_PILLAR:C:1.3", "CHORUS_FRUIT:U:0.4", "POPPED_CHORUS_FRUIT:U:0.5", "CHORUS_FLOWER:U:1",
            "END_ROD:U:0.9", "SHULKER_SHELL:E:0.4", "SHULKER_BOX:E:1.1", "ELYTRA",
            // ドラゴンの頭は複数入手できるので販売する(ドラゴンの卵は1個だけなので対象外)
            "DRAGON_HEAD:E:3", "DRAGON_BREATH:R:1", "END_CRYSTAL:R:1.2", "ENDER_CHEST:R:1.5");

    private static final List<String> NETHER = list(
            "NETHERRACK:C:0.3", "NETHER_BRICK:C:0.5", "NETHER_BRICKS:C:1.2", "RED_NETHER_BRICKS:C:1.5",
            "NETHER_WART:C:1", "NETHER_WART_BLOCK:C:9", "WARPED_WART_BLOCK:C:3", "CRIMSON_STEM:C:1.5",
            "WARPED_STEM:C:1.5", "CRIMSON_FUNGUS:C:1", "WARPED_FUNGUS:C:1", "SHROOMLIGHT:U:0.6",
            "SOUL_SAND:C:0.6", "SOUL_SOIL:C:0.6", "GLOWSTONE_DUST:C:1.2", "GLOWSTONE:C:4.8", "QUARTZ",
            "QUARTZ_BLOCK", "MAGMA_CREAM:U:0.7", "MAGMA_BLOCK:U:2.8", "BLAZE_ROD:U:1.5", "BLAZE_POWDER:U:0.7",
            "GHAST_TEAR:R:1", "NETHER_STAR:L:1", "WITHER_SKELETON_SKULL:E:1.4", "BLACKSTONE:C:0.5",
            "BASALT:C:0.5", "GILDED_BLACKSTONE:U:0.8", "CRYING_OBSIDIAN", "WEEPING_VINES:C:0.5",
            "TWISTING_VINES:C:0.5", "RESPAWN_ANCHOR:R:4.5", "ANCIENT_DEBRIS", "NETHERITE_SCRAP",
            "NETHERITE_INGOT", "NETHERITE_BLOCK");

    private static final List<String> BIOME_FOREST = list(
            "OAK_LOG:C:1.5", "BIRCH_LOG:C:1.5", "OAK_SAPLING:C:0.5", "BIRCH_SAPLING:C:0.5", "APPLE",
            "DANDELION:C:0.3", "POPPY:C:0.3", "OXEYE_DAISY:C:0.3", "AZURE_BLUET:C:0.3", "SUNFLOWER:C:0.5",
            "LILAC:C:0.5", "ROSE_BUSH:C:0.5", "PEONY:C:0.5", "WHEAT_SEEDS:C:0.2");

    private static final List<String> BIOME_DARK_FOREST = list(
            "DARK_OAK_LOG:C:1.5", "DARK_OAK_SAPLING:C:0.5", "BROWN_MUSHROOM:C:0.5", "RED_MUSHROOM:C:0.5",
            "TOTEM_OF_UNDYING:E:1.2");

    private static final List<String> BIOME_PALE = list(
            "PALE_OAK_LOG:C:1.5", "PALE_OAK_SAPLING:C:0.5", "RESIN_CLUMP:U:0.5", "PALE_MOSS_BLOCK:C:1");

    private static final List<String> BIOME_SNOW = list(
            "SPRUCE_LOG:C:1.5", "SPRUCE_SAPLING:C:0.5", "SNOWBALL:C:0.2", "SNOW_BLOCK:C:0.8", "ICE:C:1",
            "PACKED_ICE:U:0.5", "BLUE_ICE:U:4.5", "SWEET_BERRIES", "RABBIT_FOOT:R:0.6", "RABBIT_HIDE:C:0.8",
            "FERN:C:0.3");

    private static final List<String> BIOME_DESERT = list(
            "SAND:C:0.4", "SANDSTONE", "CUT_SANDSTONE:C:0.9", "SMOOTH_SANDSTONE:C:0.9",
            "CHISELED_SANDSTONE:C:0.9", "CACTUS:C:0.6", "DEAD_BUSH:C:0.4", "SUGAR_CANE:C:0.6");

    private static final List<String> BIOME_BADLANDS = list(
            "RED_SAND:C:0.4", "RED_SANDSTONE", "TERRACOTTA", "WHITE_TERRACOTTA:C:1.2", "ORANGE_TERRACOTTA:C:1.2",
            "YELLOW_TERRACOTTA:C:1.2", "BROWN_TERRACOTTA:C:1.2", "RED_TERRACOTTA:C:1.2",
            "LIGHT_GRAY_TERRACOTTA:C:1.2", "CACTUS");

    private static final List<String> BIOME_JUNGLE = list(
            "JUNGLE_LOG:C:1.5", "JUNGLE_SAPLING:C:0.5", "BAMBOO:C:0.4", "COCOA_BEANS:C:0.6", "MELON_SLICE",
            "MELON:C:3.6", "VINE:C:0.4");

    private static final List<String> BIOME_SAVANNA = list(
            "ACACIA_LOG:C:1.5", "ACACIA_SAPLING:C:0.5", "HAY_BLOCK:C:5.4", "WHEAT");

    private static final List<String> BIOME_SWAMP = list(
            "LILY_PAD:C:0.6", "SLIME_BALL", "MANGROVE_LOG:C:1.5", "MANGROVE_PROPAGULE:C:0.5",
            "MANGROVE_ROOTS:C:0.5", "MUD:C:0.4", "CLAY_BALL:C:0.6", "CLAY:C:2.4", "BLUE_ORCHID:C:0.4",
            "VINE", "BROWN_MUSHROOM", "RED_MUSHROOM");

    private static final List<String> BIOME_OCEAN = list(
            "PRISMARINE_SHARD:U:0.4", "PRISMARINE_CRYSTALS:U:0.5", "PRISMARINE:U:1.6", "PRISMARINE_BRICKS:U:3.6",
            "SEA_LANTERN:U:3", "SPONGE:R:0.5", "KELP:C:0.3", "SEAGRASS:C:0.3", "SEA_PICKLE:C:0.6",
            "NAUTILUS_SHELL:R:0.6", "HEART_OF_THE_SEA:E:1", "INK_SAC:C:0.6", "GLOW_INK_SAC:U:0.6",
            "PUFFERFISH:C:0.8", "TROPICAL_FISH:C:0.8", "TUBE_CORAL:C:1", "BRAIN_CORAL:C:1", "BUBBLE_CORAL:C:1",
            "FIRE_CORAL:C:1", "HORN_CORAL:C:1", "TURTLE_SCUTE:U:1.2", "TRIDENT");

    private static final List<String> BIOME_MUSHROOM = list(
            "MYCELIUM:U:0.5", "BROWN_MUSHROOM_BLOCK:C:1", "RED_MUSHROOM_BLOCK:C:1", "MUSHROOM_STEM:C:0.8",
            "BROWN_MUSHROOM", "RED_MUSHROOM", "MUSHROOM_STEW");

    private static final List<String> BIOME_CHERRY = list(
            "CHERRY_LOG:C:1.5", "CHERRY_SAPLING:C:0.5", "PINK_PETALS:C:0.4", "CHERRY_LEAVES:C:0.2");

    private static final List<String> BIOME_MOUNTAIN = list(
            "GOAT_HORN:R:0.8", "POWDER_SNOW_BUCKET:U:3", "EMERALD", "COPPER_INGOT", "COAL", "IRON_INGOT");

    private static final List<String> BIOME_CAVE = list(
            "AMETHYST_SHARD", "AMETHYST_BLOCK", "GLOW_BERRIES", "DRIPSTONE_BLOCK", "POINTED_DRIPSTONE:C:0.6",
            "MOSS_BLOCK:C:0.6", "MOSS_CARPET:C:0.3", "SPORE_BLOSSOM:U:1", "AZALEA:C:0.6", "FLOWERING_AZALEA:C:0.8",
            "BIG_DRIPLEAF:C:0.6", "GLOW_LICHEN:C:0.4", "TUFF", "CALCITE", "RAW_COPPER", "LAPIS_LAZULI");

    private static final List<String> BIOME_DEEP_DARK = list(
            "SCULK:U:0.4", "SCULK_CATALYST:R:0.6", "SCULK_SHRIEKER:R:0.6", "ECHO_SHARD:E:0.6",
            "DISC_FRAGMENT_5:R:0.6", "RECOVERY_COMPASS:E:5");
}
