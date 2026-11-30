package com.rarityshop;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public final class Ui {
    private static final MiniMessage MM = MiniMessage.miniMessage();

    private Ui() {}

    /** MiniMessage 文字列 → Component(斜体なし) */
    public static Component c(String mm) {
        return MM.deserialize(mm).decoration(TextDecoration.ITALIC, false);
    }

    /** ユーザー入力や通貨表記を MiniMessage に埋め込む前のエスケープ */
    public static String esc(String s) {
        return MM.escapeTags(s);
    }

    public static ItemStack named(Material m, String name, String... lore) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(c(name));
        List<Component> l = new ArrayList<>();
        for (String s : lore) l.add(c(s));
        meta.lore(l);
        meta.addItemFlags(ItemFlag.values());
        it.setItemMeta(meta);
        return it;
    }

    public static ItemStack filler() {
        ItemStack it = new ItemStack(Material.BLACK_STAINED_GLASS_PANE);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(Component.text(" "));
        it.setItemMeta(meta);
        return it;
    }
}
