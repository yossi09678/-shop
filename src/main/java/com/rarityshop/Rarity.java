package com.rarityshop;

public enum Rarity {
    COMMON("コモン", "<white>", 2.0, 'C'),
    UNCOMMON("アンコモン", "<yellow>", 8.0, 'U'),
    RARE("レア", "<aqua>", 40.0, 'R'),
    EPIC("エピック", "<light_purple>", 250.0, 'E'),
    LEGENDARY("レジェンダリー", "<gold>", 1500.0, 'L');

    private final String label;
    private final String color;
    private final double defaultBase;
    private final char code;

    Rarity(String label, String color, double defaultBase, char code) {
        this.label = label;
        this.color = color;
        this.defaultBase = defaultBase;
        this.code = code;
    }

    public double defaultBase() { return defaultBase; }

    /** MiniMessage 形式の色付きラベル */
    public String tag() { return color + label; }

    public Rarity next() {
        Rarity[] v = values();
        return v[(ordinal() + 1) % v.length];
    }

    public static Rarity fromCode(char c) {
        for (Rarity r : values()) {
            if (r.code == Character.toUpperCase(c)) return r;
        }
        return COMMON;
    }

    public static Rarity parse(String s, Rarity def) {
        if (s == null) return def;
        try {
            return valueOf(s.toUpperCase());
        } catch (IllegalArgumentException e) {
            return def;
        }
    }
}
