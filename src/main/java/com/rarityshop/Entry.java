package com.rarityshop;

/** アイテム1種類の価格設定。売却価格 = レア度の基準価格 × factor */
public record Entry(Rarity rarity, double factor) {}
