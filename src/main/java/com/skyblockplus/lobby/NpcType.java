package com.skyblockplus.lobby;

public enum NpcType {
    HUB("&b✦ 综合主菜单 ✦"),
    CREATE_ISLAND("&a🌱 创建空岛"),
    JOIN_ISLAND("&a🤝 申请加入空岛"),
    MARKET("&6🛒 岛屿商店与市场"),
    AUCTION("&e🏷 玩家拍卖行"),
    TECH("&b⚡ SkyTech 科技图鉴"),
    CRATE("&6🎁 主城幸运抽奖箱"),
    RESOURCE_WORLD("&2⛏ 前往资源世界 (Lv>50)"),
    VISIT("&e✈ 参观开放空岛 (/visit)"),
    TOP("&6🏆 空岛排行榜"),
    CHECKIN("&a📅 每日签到"),
    SKILLS("&a⚔ RPG 技能训练师"),
    ENCHANT("&d✨ 自定义附魔师"),
    PVP_ARENA("&c⚔ PVP 竞技场");

    private final String defaultDisplayName;

    NpcType(String defaultDisplayName) {
        this.defaultDisplayName = defaultDisplayName;
    }

    public String getDefaultDisplayName() {
        return defaultDisplayName;
    }

    public static NpcType fromString(String s) {
        if (s == null) return null;
        try {
            return valueOf(s.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
