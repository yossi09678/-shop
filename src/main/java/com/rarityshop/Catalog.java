package com.rarityshop;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;

/** ジャンルとアイテムごとのレア度設定を catalog.yml に保存・管理する */
public final class Catalog {
    /** 1個しか手に入らない/サバイバルで入手不可のアイテム(販売対象外) */
    private static final Set<Material> BANNED = new HashSet<>();

    static {
        for (String n : new String[]{
                "DRAGON_EGG", "BEDROCK", "COMMAND_BLOCK", "CHAIN_COMMAND_BLOCK", "REPEATING_COMMAND_BLOCK",
                "COMMAND_BLOCK_MINECART", "STRUCTURE_BLOCK", "STRUCTURE_VOID", "JIGSAW", "BARRIER", "LIGHT",
                "DEBUG_STICK", "KNOWLEDGE_BOOK", "SPAWNER", "TRIAL_SPAWNER", "VAULT", "REINFORCED_DEEPSLATE",
                "END_PORTAL_FRAME", "BUDDING_AMETHYST", "FARMLAND", "PETRIFIED_OAK_SLAB", "TEST_BLOCK",
                "TEST_INSTANCE_BLOCK", "WRITTEN_BOOK", "FILLED_MAP", "PLAYER_HEAD", "CHORUS_PLANT",
                "END_PORTAL", "NETHER_PORTAL", "FROGSPAWN", "BUNDLE_TEMPLATE"}) {
            Material m = Material.matchMaterial(n);
            if (m != null) BANNED.add(m);
        }
    }

    private final ShopPlugin plugin;
    private final File file;
    private final Map<String, Genre> genres = new LinkedHashMap<>();
    private final Map<Material, Entry> entries = new EnumMap<>(Material.class);

    public Catalog(ShopPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "catalog.yml");
    }

    public ShopPlugin plugin() { return plugin; }

    public boolean isAllowed(Material m) {
        return m != null && m.isItem() && !m.isAir()
                && !m.name().startsWith("LEGACY_")
                && !m.name().endsWith("_SPAWN_EGG")
                && !BANNED.contains(m);
    }

    // ---------- 読み書き ----------

    public void load() {
        genres.clear();
        entries.clear();
        if (!file.exists()) {
            DefaultCatalog.build(this);
            save();
            return;
        }
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection is = y.getConfigurationSection("items");
        if (is != null) {
            for (String key : is.getKeys(false)) {
                Material m = Material.matchMaterial(key);
                if (m == null) continue;
                Rarity r = Rarity.parse(is.getString(key + ".rarity"), Rarity.COMMON);
                entries.put(m, new Entry(r, is.getDouble(key + ".factor", 1.0)));
            }
        }
        ConfigurationSection gs = y.getConfigurationSection("genres");
        if (gs != null) {
            for (String id : gs.getKeys(false)) {
                ConfigurationSection s = gs.getConfigurationSection(id);
                if (s == null) continue;
                Material icon = Material.matchMaterial(s.getString("icon", "CHEST"));
                Genre g = new Genre(id, s.getString("name", id), icon == null ? Material.CHEST : icon,
                        s.getBoolean("builtin"));
                for (String n : s.getStringList("items")) {
                    Material m = Material.matchMaterial(n);
                    if (m != null && isAllowed(m)) {
                        ensureEntry(m);
                        g.items().add(m);
                    }
                }
                genres.put(id, g);
            }
        }
    }

    public void save() {
        YamlConfiguration y = new YamlConfiguration();
        for (Map.Entry<Material, Entry> e : entries.entrySet()) {
            String k = "items." + e.getKey().name();
            y.set(k + ".rarity", e.getValue().rarity().name());
            y.set(k + ".factor", e.getValue().factor());
        }
        for (Genre g : genres.values()) {
            String k = "genres." + g.id();
            y.set(k + ".name", g.name());
            y.set(k + ".icon", g.icon().name());
            y.set(k + ".builtin", g.builtin());
            List<String> names = new ArrayList<>();
            for (Material m : g.items()) names.add(m.name());
            y.set(k + ".items", names);
        }
        try {
            plugin.getDataFolder().mkdirs();
            y.save(file);
        } catch (IOException ex) {
            plugin.getLogger().severe("catalog.yml を保存できませんでした: " + ex.getMessage());
        }
    }

    // ---------- ジャンル ----------

    public Collection<Genre> genres() { return genres.values(); }

    public Genre addBuiltin(String id, String name, Material icon) {
        Genre g = new Genre(id, name, icon == null ? Material.CHEST : icon, true);
        genres.put(id, g);
        return g;
    }

    public Genre createCustom(String name) {
        int n = 1;
        String id;
        do {
            id = "custom_" + n++;
        } while (genres.containsKey(id));
        Genre g = new Genre(id, name, Material.CHEST, false);
        genres.put(id, g);
        save();
        return g;
    }

    public void deleteGenre(String id) {
        genres.remove(id);
        save();
    }

    public Genre findGenre(String q) {
        Genre g = genres.get(q);
        if (g != null) return g;
        for (Genre x : genres.values()) {
            if (x.name().equalsIgnoreCase(q)) return x;
        }
        return null;
    }

    // ---------- アイテムごとのレア度 ----------

    public Entry entry(Material m) { return entries.get(m); }

    public Set<Material> pricedMaterials() { return entries.keySet(); }

    public void putEntry(Material m, Entry e) { entries.put(m, e); }

    /** 未登録のアイテムはコモン(factor 1.0)で登録する */
    public Entry ensureEntry(Material m) {
        return entries.computeIfAbsent(m, k -> new Entry(Rarity.COMMON, 1.0));
    }

    public void cycleRarity(Material m) {
        Entry e = ensureEntry(m);
        entries.put(m, new Entry(e.rarity().next(), e.factor()));
        save();
    }

    public void setFactor(Material m, double factor) {
        Entry e = ensureEntry(m);
        entries.put(m, new Entry(e.rarity(), factor));
        save();
    }
}
