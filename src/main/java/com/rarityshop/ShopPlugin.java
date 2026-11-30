package com.rarityshop;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

public final class ShopPlugin extends JavaPlugin {
    private Economy economy;
    private Catalog catalog;
    private PriceService prices;
    private final Map<UUID, Consumer<String>> prompts = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        catalog = new Catalog(this);
        catalog.load();
        prices = new PriceService(this, catalog);
        getServer().getPluginManager().registerEvents(new GuiListener(this), this);
        Commands.register(this);

        // 経済プラグインは Vault より後に登録されることがあるため、起動後に確認する
        getServer().getScheduler().runTask(this, () -> {
            if (eco() == null) {
                getLogger().warning("Vault対応の経済プラグイン(EssentialsX等)が見つかりません。売買はできません。");
            }
            if (getConfig().getBoolean("audit-recipes", true)) {
                int n = prices.audit(s -> getLogger().warning(s));
                if (n == 0) getLogger().info("レシピ監査: 問題なし");
            }
        });
    }

    @Override
    public void onDisable() {
        // 売却画面を開いたままのプレイヤーのアイテムを失わないよう、停止時に精算する
        for (Player p : getServer().getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder(false) instanceof Gui g) {
                if (g instanceof SellMenu m) m.settle();
                p.closeInventory();
            }
        }
    }

    public void reloadAll() {
        reloadConfig();
        catalog.load();
    }

    public Catalog catalog() { return catalog; }

    public PriceService prices() { return prices; }

    public Map<UUID, Consumer<String>> prompts() { return prompts; }

    public double buyMultiplier() { return getConfig().getDouble("buy-multiplier", 1.5); }

    public double rarityBase(Rarity r) {
        return getConfig().getDouble("rarity-base-prices." + r.name(), r.defaultBase());
    }

    // ---------- 経済 ----------

    public Economy eco() {
        if (economy == null) {
            RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
            if (rsp != null) economy = rsp.getProvider();
        }
        return economy;
    }

    public String money(double d) {
        Economy e = eco();
        return e == null ? String.format("%.2f", d) : e.format(d);
    }

    public String balanceText(Player p) {
        Economy e = eco();
        return e == null ? "-" : money(e.getBalance(p));
    }

    public boolean pay(Player p, double amount) {
        Economy e = eco();
        return e != null && e.depositPlayer(p, amount).transactionSuccess();
    }

    /** /shop での購入。インベントリに入りきらなかった分は返金する */
    public void buy(Player p, Material m, int amount) {
        Economy e = eco();
        if (e == null) {
            p.sendMessage(Ui.c("<red>経済システムが利用できません。"));
            return;
        }
        double unit = prices.buyPrice(m);
        if (unit < 0) return;
        double total = PriceService.round(unit * amount);
        if (e.getBalance(p) < total) {
            p.sendMessage(Ui.c("<red>所持金が足りません。必要: " + Ui.esc(money(total))));
            return;
        }
        EconomyResponse r = e.withdrawPlayer(p, total);
        if (!r.transactionSuccess()) {
            p.sendMessage(Ui.c("<red>支払いに失敗しました。"));
            return;
        }
        int left = give(p, m, amount);
        int bought = amount - left;
        if (left > 0) e.depositPlayer(p, PriceService.round(unit * left));
        if (bought <= 0) {
            p.sendMessage(Ui.c("<red>インベントリがいっぱいです。"));
            return;
        }
        p.sendMessage(Ui.c("<green>購入: ")
                .append(Component.translatable(m.translationKey()).color(NamedTextColor.WHITE))
                .append(Ui.c(" <gray>x" + bought + " <red>-" + Ui.esc(money(PriceService.round(unit * bought))))));
    }

    /** 渡せなかった個数を返す */
    private int give(Player p, Material m, int amount) {
        int left = amount;
        int max = m.getMaxStackSize();
        while (left > 0) {
            int n = Math.min(left, max);
            Map<Integer, ItemStack> rest = p.getInventory().addItem(new ItemStack(m, n));
            if (!rest.isEmpty()) {
                int notAdded = rest.values().stream().mapToInt(ItemStack::getAmount).sum();
                return left - (n - notAdded);
            }
            left -= n;
        }
        return 0;
    }

    /** チャット入力待ち(ジャンル名の入力など) */
    public void prompt(Player p, String message, Consumer<String> handler) {
        p.closeInventory();
        prompts.put(p.getUniqueId(), handler);
        p.sendMessage(Ui.c(message));
    }
}
