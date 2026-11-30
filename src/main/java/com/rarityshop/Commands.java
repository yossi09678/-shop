package com.rarityshop;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class Commands {
    private Commands() {}

    public static void register(ShopPlugin plugin) {
        plugin.getCommand("sell").setExecutor(new Sell(plugin));
        plugin.getCommand("shop").setExecutor(new Shop(plugin));
        plugin.getCommand("shopedit").setExecutor(new ShopEdit(plugin));
    }

    // ---------------- /sell ----------------
    private static final class Sell implements TabExecutor {
        private final ShopPlugin plugin;

        Sell(ShopPlugin plugin) { this.plugin = plugin; }

        @Override
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!(s instanceof Player p)) {
                s.sendMessage("プレイヤーのみ使えます。");
                return true;
            }
            if (a.length == 0) {
                new SellMenu(plugin, p).open(p);
                return true;
            }
            switch (a[0].toLowerCase()) {
                case "hand" -> sellHand(p);
                case "all" -> sellAll(p);
                default -> p.sendMessage(Ui.c("<yellow>/sell <gray>GUIで売却  <yellow>/sell hand <gray>手に持った分  <yellow>/sell all <gray>インベントリ全部"));
            }
            return true;
        }

        private void sellHand(Player p) {
            ItemStack it = p.getInventory().getItemInMainHand();
            double v = plugin.prices().sellValue(it);
            if (v < 0) {
                p.sendMessage(Ui.c("<red>手に持っているアイテムは売却できません。"));
                return;
            }
            if (!plugin.pay(p, v)) {
                p.sendMessage(Ui.c("<red>経済システムが利用できません。"));
                return;
            }
            int n = it.getAmount();
            p.getInventory().setItemInMainHand(null);
            p.sendMessage(Ui.c("<green>売却しました: <white>" + n + "個 <green>+" + Ui.esc(plugin.money(v))));
        }

        private void sellAll(Player p) {
            ItemStack[] contents = p.getInventory().getStorageContents();
            List<Integer> slots = new ArrayList<>();
            double total = 0;
            int count = 0;
            for (int i = 0; i < contents.length; i++) {
                ItemStack it = contents[i];
                if (it == null) continue;
                double v = plugin.prices().sellValue(it);
                if (v < 0) continue;
                total += v;
                count += it.getAmount();
                slots.add(i);
            }
            if (slots.isEmpty()) {
                p.sendMessage(Ui.c("<red>売却できるアイテムがありません。"));
                return;
            }
            total = PriceService.round(total);
            if (!plugin.pay(p, total)) {
                p.sendMessage(Ui.c("<red>経済システムが利用できません。"));
                return;
            }
            for (int i : slots) p.getInventory().setItem(i, null);
            p.sendMessage(Ui.c("<green>売却しました: <white>" + count + "個 <green>+" + Ui.esc(plugin.money(total))));
        }

        @Override
        public List<String> onTabComplete(CommandSender s, Command c, String l, String[] a) {
            return a.length == 1 ? List.of("hand", "all") : List.of();
        }
    }

    // ---------------- /shop ----------------
    private static final class Shop implements TabExecutor {
        private final ShopPlugin plugin;

        Shop(ShopPlugin plugin) { this.plugin = plugin; }

        @Override
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!(s instanceof Player p)) {
                s.sendMessage("プレイヤーのみ使えます。");
                return true;
            }
            if (a.length == 0) {
                new GenreMenu(plugin, p).open(p);
                return true;
            }
            Genre g = plugin.catalog().findGenre(String.join(" ", a));
            if (g == null || g.items().isEmpty()) {
                p.sendMessage(Ui.c("<red>そのジャンルは見つかりません。/shop で一覧を開けます。"));
            } else {
                new ItemListMenu(plugin, p, g, 0).open(p);
            }
            return true;
        }

        @Override
        public List<String> onTabComplete(CommandSender s, Command c, String l, String[] a) {
            List<String> out = new ArrayList<>();
            String prefix = a.length == 0 ? "" : a[0].toLowerCase();
            for (Genre g : plugin.catalog().genres()) {
                if (g.items().isEmpty()) continue;
                if (g.id().toLowerCase().startsWith(prefix)) out.add(g.id());
                if (g.name().toLowerCase().startsWith(prefix)) out.add(g.name());
            }
            return out;
        }
    }

    // ---------------- /shopedit ----------------
    private static final class ShopEdit implements TabExecutor {
        private final ShopPlugin plugin;

        ShopEdit(ShopPlugin plugin) { this.plugin = plugin; }

        @Override
        public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
            if (!s.hasPermission("rarityshop.edit")) {
                s.sendMessage(Ui.c("<red>権限がありません。"));
                return true;
            }
            if (a.length == 0) {
                if (s instanceof Player p) new EditMenu(plugin, p).open(p);
                else s.sendMessage("GUIはプレイヤーのみ使えます。reload / audit / factor は使えます。");
                return true;
            }
            switch (a[0].toLowerCase()) {
                case "reload" -> {
                    plugin.reloadAll();
                    s.sendMessage(Ui.c("<green>config.yml と catalog.yml を読み込み直しました。"));
                }
                case "audit" -> {
                    int n = plugin.prices().audit(m -> s.sendMessage(Component.text(m)));
                    s.sendMessage(Ui.c("<green>監査完了: 警告 " + n + " 件"));
                }
                case "factor" -> {
                    if (a.length < 3) {
                        s.sendMessage(Ui.c("<yellow>/shopedit factor <アイテム名> <倍率> <gray>(売却価格 = レア度の基準価格 × 倍率)"));
                        return true;
                    }
                    Material m = Material.matchMaterial(a[1]);
                    if (m == null || !plugin.catalog().isAllowed(m)) {
                        s.sendMessage(Ui.c("<red>そのアイテムは設定できません。"));
                        return true;
                    }
                    double f;
                    try {
                        f = Double.parseDouble(a[2]);
                    } catch (NumberFormatException ex) {
                        s.sendMessage(Ui.c("<red>倍率は数字で指定してください。"));
                        return true;
                    }
                    if (f <= 0) {
                        s.sendMessage(Ui.c("<red>倍率は0より大きくしてください。"));
                        return true;
                    }
                    plugin.catalog().setFactor(m, f);
                    s.sendMessage(Ui.c("<green>" + m.name() + " の売却価格: " + Ui.esc(plugin.money(plugin.prices().sellPrice(m)))
                            + " / 購入価格: " + Ui.esc(plugin.money(plugin.prices().buyPrice(m)))));
                }
                default -> s.sendMessage(Ui.c("<yellow>/shopedit [reload|audit|factor]"));
            }
            return true;
        }

        @Override
        public List<String> onTabComplete(CommandSender s, Command c, String l, String[] a) {
            List<String> out = new ArrayList<>();
            if (a.length == 1) {
                for (String x : List.of("reload", "audit", "factor")) {
                    if (x.startsWith(a[0].toLowerCase())) out.add(x);
                }
            } else if (a.length == 2 && a[0].equalsIgnoreCase("factor")) {
                for (Material m : plugin.catalog().pricedMaterials()) {
                    if (m.name().toLowerCase().startsWith(a[1].toLowerCase())) out.add(m.name());
                    if (out.size() >= 50) break;
                }
            }
            return out;
        }
    }
}
