package com.rarityshop;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Container;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.BundleMeta;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.function.Consumer;

/** 価格計算。売却価格 = レア度の基準価格 × factor、購入価格 = 売却価格 × buy-multiplier */
public final class PriceService {
    private record Pair(String base, int count) {}

    /** 「ブロック → 材料×個数」。ブロックは必ず材料1個より高くなるよう補正する */
    private static final Map<String, Pair> PAIRS = new HashMap<>();

    static {
        String[][] p = {
                {"NETHERITE_BLOCK", "NETHERITE_INGOT", "9"}, {"IRON_BLOCK", "IRON_INGOT", "9"},
                {"GOLD_BLOCK", "GOLD_INGOT", "9"}, {"COPPER_BLOCK", "COPPER_INGOT", "9"},
                {"DIAMOND_BLOCK", "DIAMOND", "9"}, {"EMERALD_BLOCK", "EMERALD", "9"},
                {"COAL_BLOCK", "COAL", "9"}, {"LAPIS_BLOCK", "LAPIS_LAZULI", "9"},
                {"REDSTONE_BLOCK", "REDSTONE", "9"}, {"RAW_IRON_BLOCK", "RAW_IRON", "9"},
                {"RAW_COPPER_BLOCK", "RAW_COPPER", "9"}, {"RAW_GOLD_BLOCK", "RAW_GOLD", "9"},
                {"QUARTZ_BLOCK", "QUARTZ", "4"}, {"AMETHYST_BLOCK", "AMETHYST_SHARD", "4"},
                {"SLIME_BLOCK", "SLIME_BALL", "9"}, {"HAY_BLOCK", "WHEAT", "9"}, {"MELON", "MELON_SLICE", "9"},
                {"NETHER_WART_BLOCK", "NETHER_WART", "9"}, {"GLOWSTONE", "GLOWSTONE_DUST", "4"},
                {"MAGMA_BLOCK", "MAGMA_CREAM", "4"}, {"SNOW_BLOCK", "SNOWBALL", "4"}, {"CLAY", "CLAY_BALL", "4"},
                {"BLUE_ICE", "PACKED_ICE", "9"}, {"PRISMARINE_BRICKS", "PRISMARINE_SHARD", "9"},
                {"PRISMARINE", "PRISMARINE_SHARD", "4"}};
        for (String[] x : p) PAIRS.put(x[0], new Pair(x[1], Integer.parseInt(x[2])));
    }

    private final ShopPlugin plugin;
    private final Catalog catalog;

    public PriceService(ShopPlugin plugin, Catalog catalog) {
        this.plugin = plugin;
        this.catalog = catalog;
    }

    public static double round(double v) { return Math.round(v * 100.0) / 100.0; }

    private double raw(Entry e) {
        return round(Math.max(0.01, plugin.rarityBase(e.rarity()) * e.factor()));
    }

    /** 売却価格(1個)。未登録なら -1 */
    public double sellPrice(Material m) {
        Entry e = catalog.entry(m);
        if (e == null) return -1;
        double p = raw(e);
        Pair pr = PAIRS.get(m.name());
        if (pr != null) {
            Material base = Material.matchMaterial(pr.base());
            Entry be = base == null ? null : catalog.entry(base);
            if (be != null) {
                double bp = raw(be);
                // ブロックが材料1個以下の値段にならないようにする(例: ネザライトインゴット < ネザライトブロック)
                if (p <= bp) p = bp * pr.count();
            }
        }
        return round(p);
    }

    /** 購入価格(1個)。未登録なら -1 */
    public double buyPrice(Material m) {
        double s = sellPrice(m);
        return s < 0 ? -1 : round(s * plugin.buyMultiplier());
    }

    /** 名前・エンチャント・中身入りの容器などは売却不可 */
    public boolean isPlain(ItemStack it) {
        if (!it.hasItemMeta()) return true;
        ItemMeta meta = it.getItemMeta();
        if (meta.hasDisplayName() || meta.hasLore() || meta.hasEnchants()) return false;
        if (meta instanceof BlockStateMeta bsm && bsm.hasBlockState()
                && bsm.getBlockState() instanceof Container c && !c.getSnapshotInventory().isEmpty()) return false;
        if (meta instanceof BundleMeta b && b.hasItems()) return false;
        return true;
    }

    /** スタック全体の売却額。売却できなければ -1。耐久が減った道具は残り耐久の割合で減額(最低10%) */
    public double sellValue(ItemStack it) {
        if (it == null || it.getType().isAir()) return -1;
        double unit = sellPrice(it.getType());
        if (unit < 0 || !isPlain(it)) return -1;
        double mult = 1.0;
        ItemMeta meta = it.getItemMeta();
        if (meta instanceof Damageable d && d.hasDamage()) {
            int max = it.getType().getMaxDurability();
            if (max > 0) mult = Math.max(0.1, 1.0 - (double) d.getDamage() / max);
        }
        return round(unit * mult * it.getAmount());
    }

    // ---------- レシピ監査 ----------

    /**
     * 「ショップで材料を買う → 作る → 売る」で儲かってしまうレシピを探す。
     * 条件: 完成品の売却額 > 材料の購入額。材料がすべて価格登録済みのレシピだけが対象。
     */
    public int audit(Consumer<String> out) {
        int warn = 0;
        double mult = plugin.buyMultiplier();
        Iterator<Recipe> it = Bukkit.recipeIterator();
        while (it.hasNext() && warn < 30) {
            Recipe r = it.next();
            double cost = craftCost(r);
            if (cost < 0) continue;
            ItemStack res = r.getResult();
            double sell = sellPrice(res.getType());
            if (sell < 0) continue;
            double revenue = sell * res.getAmount();
            if (revenue > cost * mult + 0.0001) {
                warn++;
                out.accept("[監査] " + res.getType() + " x" + res.getAmount() + " の売却額 " + round(revenue)
                        + " が材料の購入額 " + round(cost * mult) + " を超えています(factor を下げてください)");
            }
        }
        return warn;
    }

    /** 材料の売却額の合計(各材料は選択肢のうち最安)。計算できなければ -1 */
    private double craftCost(Recipe r) {
        List<RecipeChoice> choices = new ArrayList<>();
        if (r instanceof ShapedRecipe sr) {
            Map<Character, RecipeChoice> map = sr.getChoiceMap();
            for (String row : sr.getShape()) {
                for (char ch : row.toCharArray()) {
                    if (ch == ' ') continue;
                    RecipeChoice c = map.get(ch);
                    if (c != null) choices.add(c);
                }
            }
        } else if (r instanceof ShapelessRecipe sl) {
            choices.addAll(sl.getChoiceList());
        } else {
            return -1;
        }
        double sum = 0;
        for (RecipeChoice c : choices) {
            if (!(c instanceof RecipeChoice.MaterialChoice mc)) return -1;
            double best = -1;
            for (Material m : mc.getChoices()) {
                double p = sellPrice(m);
                if (p >= 0 && (best < 0 || p < best)) best = p;
            }
            if (best < 0) return -1;
            sum += best;
        }
        return sum;
    }
}
