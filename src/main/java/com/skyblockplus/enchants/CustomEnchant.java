package com.skyblockplus.enchants;

import org.bukkit.Material;

public enum CustomEnchant {
    AUTO_SMELT(Material.BLAZE_POWDER, 1, 400.0, 2, Target.DIGGER),
    REPLANTER(Material.WHEAT_SEEDS, 1, 350.0, 2, Target.HOE_AXE),
    TELEKINESIS(Material.ENDER_EYE, 1, 500.0, 3, Target.ALL_TOOLS),
    LIFESTEAL(Material.REDSTONE, 3, 600.0, 3, Target.WEAPON),
    XP_BOOST(Material.EXPERIENCE_BOTTLE, 3, 450.0, 2, Target.ALL_TOOLS),
    LIGHTNING(Material.LIGHTNING_ROD, 3, 800.0, 4, Target.WEAPON),
    VEIN_MINER(Material.DIAMOND_ORE, 3, 550.0, 3, Target.DIGGER),
    SPEED_BOOTS(Material.SUGAR, 2, 500.0, 2, Target.BOOTS),
    NIGHT_VISION(Material.GOLDEN_CARROT, 1, 350.0, 2, Target.HELMET),
    HEALTH_BOOST(Material.GOLDEN_APPLE, 3, 700.0, 3, Target.CHESTPLATE),
    FROST_ASPECT(Material.BLUE_ICE, 2, 550.0, 3, Target.WEAPON),
    SNIPER_BOW(Material.ARROW, 3, 600.0, 3, Target.BOW),
    // High-tier Endgame Enchants
    WITHER_BLADE(Material.WITHER_SKELETON_SKULL, 3, 900.0, 4, Target.WEAPON),
    CRITICAL_STRIKE(Material.NETHERITE_SWORD, 3, 1000.0, 5, Target.WEAPON),
    EXECUTE(Material.NETHERITE_AXE, 3, 1100.0, 5, Target.WEAPON),
    VAMPIRE_ARROW(Material.GHAST_TEAR, 3, 850.0, 4, Target.BOW),
    EXPLOSIVE_ARROW(Material.TNT, 2, 1200.0, 6, Target.BOW),
    HASTE_MINER(Material.GOLDEN_PICKAXE, 2, 950.0, 4, Target.DIGGER),
    ABSORPTION_SHIELD(Material.TOTEM_OF_UNDYING, 3, 1200.0, 6, Target.CHESTPLATE),
    FEATHER_SPRING(Material.RABBIT_FOOT, 2, 750.0, 3, Target.BOOTS);

    public enum Target {
        DIGGER,
        HOE_AXE,
        WEAPON,
        ALL_TOOLS,
        HELMET,
        CHESTPLATE,
        BOOTS,
        BOW
    }

    private final Material icon;
    private final int maxLevel;
    private final double baseCoins;
    private final int baseCrystals;
    private final Target target;

    CustomEnchant(Material icon, int maxLevel, double baseCoins, int baseCrystals, Target target) {
        this.icon = icon;
        this.maxLevel = maxLevel;
        this.baseCoins = baseCoins;
        this.baseCrystals = baseCrystals;
        this.target = target;
    }

    public Material getIcon() { return icon; }
    public int getMaxLevel() { return maxLevel; }
    public Target getTarget() { return target; }

    public double getCoinCost(int currentLevel) {
        return Math.round(baseCoins * (currentLevel + 1));
    }

    public int getCrystalCost(int currentLevel) {
        return baseCrystals * (currentLevel + 1);
    }

    public boolean isCompatible(Material m) {
        if (m == null || m.isAir()) return false;
        return isCompatibleName(m.name());
    }

    public boolean isCompatibleName(String n) {
        if (n == null || n.isBlank()) return false;
        return switch (target) {
            case DIGGER -> n.endsWith("_PICKAXE") || n.endsWith("_SHOVEL");
            case HOE_AXE -> n.endsWith("_HOE") || n.endsWith("_AXE");
            case WEAPON -> n.endsWith("_SWORD") || n.endsWith("_AXE") || n.equals("TRIDENT");
            case ALL_TOOLS -> n.endsWith("_PICKAXE") || n.endsWith("_SHOVEL") || n.endsWith("_AXE")
                    || n.endsWith("_HOE") || n.endsWith("_SWORD") || n.equals("TRIDENT");
            case HELMET -> n.endsWith("_HELMET") || n.equals("TURTLE_HELMET");
            case CHESTPLATE -> n.endsWith("_CHESTPLATE");
            case BOOTS -> n.endsWith("_BOOTS");
            case BOW -> n.equals("BOW") || n.equals("CROSSBOW");
        };
    }

    public String describeEffect(String lang) {
        boolean zh = "zh_CN".equals(lang);
        return switch (this) {
            case AUTO_SMELT -> zh ? "挖掘矿石/圆石/沙子自动熔炼成锭或成品" : "Auto-smelts mined ores, cobble & sand";
            case REPLANTER -> zh ? "收获成熟作物后自动补种幼苗" : "Auto-replants mature crops using inventory seeds";
            case TELEKINESIS -> zh ? "掉落物直接进入背包，防止掉入虚空" : "Drops go directly into your inventory";
            case LIFESTEAL -> zh ? "攻击有概率吸取目标生命值" : "Chance to heal health on hit";
            case XP_BOOST -> zh ? "额外获得 +50%/级 挖掘与杀怪经验" : "Grants +50%/lv bonus block & mob XP";
            case LIGHTNING -> zh ? "攻击有概率召唤闪电并造成额外伤害" : "Chance to strike lightning for bonus damage";
            case VEIN_MINER -> zh ? "挖掘矿石时连锁开采相连矿脉 (最多4×等级个)" : "Mines connected ore veins (up to 4x level blocks)";
            case SPEED_BOOTS -> zh ? "穿戴靴子常驻获得速度 I/II 移动加成" : "Passive Speed I/II while worn on boots";
            case NIGHT_VISION -> zh ? "穿戴头盔常驻获得永久夜视效果" : "Passive Night Vision while worn on helmet";
            case HEALTH_BOOST -> zh ? "穿戴胸甲常驻获得生命提升 (+4血/级)" : "Passive Health Boost (+2 hearts/lv) on chestplate";
            case FROST_ASPECT -> zh ? "攻击附加缓慢 II 冰霜减速效果" : "Applies Slowness II (3s) to targets on hit";
            case SNIPER_BOW -> zh ? "弓箭远程命中额外提升 +15%/级 伤害" : "Deals +15%/lv bonus projectile damage";
            case WITHER_BLADE -> zh ? "攻击有概率赋予目标凋零效果造成持续伤害" : "Chance to inflict Wither II on hit";
            case CRITICAL_STRIKE -> zh ? "攻击有概率触发 1.5 倍致命暴击伤害" : "Chance to deal 1.5x Critical Strike damage";
            case EXECUTE -> zh ? "攻击生命值低于 35% 的目标时造成额外 +20%/级 斩杀伤害" : "Deals +20%/lv bonus damage to targets below 35% HP";
            case VAMPIRE_ARROW -> zh ? "弓箭命中敌人时为自身回复生命值 (+1血/级)" : "Restores health (+0.5 hearts/lv) on projectile hit";
            case EXPLOSIVE_ARROW -> zh ? "箭矢命中概率引爆不破坏方块的范围冲击波伤害" : "Chance to trigger a block-safe AoE blast on hit";
            case HASTE_MINER -> zh ? "使用挖掘工具时赋予急迫 I/II 极速挖掘增益" : "Grants Haste I/II while mining blocks";
            case ABSORPTION_SHIELD -> zh ? "穿戴胸甲常驻周期性获得伤害吸收护盾" : "Periodically grants golden Absorption shield hearts";
            case FEATHER_SPRING -> zh ? "穿戴靴子获得跳跃提升并减免高达 70% 摔落伤害" : "Grants Jump Boost & reduces fall damage up to 70%";
        };
    }

    public static String toRoman(int level) {
        return switch (level) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            default -> String.valueOf(level);
        };
    }
}
