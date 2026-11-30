package com.rarityshop;

import org.bukkit.Material;

import java.util.LinkedHashSet;

public final class Genre {
    private final String id;
    private String name;
    private Material icon;
    private final boolean builtin;
    private final LinkedHashSet<Material> items = new LinkedHashSet<>();

    public Genre(String id, String name, Material icon, boolean builtin) {
        this.id = id;
        this.name = name;
        this.icon = icon;
        this.builtin = builtin;
    }

    public String id() { return id; }
    public String name() { return name; }
    public Material icon() { return icon; }
    public boolean builtin() { return builtin; }
    public LinkedHashSet<Material> items() { return items; }
    public void setName(String name) { this.name = name; }
    public void setIcon(Material icon) { this.icon = icon; }
}
