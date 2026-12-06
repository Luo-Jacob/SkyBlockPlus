package com.skyblockplus.island;

import org.bukkit.Material;

public enum IslandFlag {
    // Protection flags (minimum role required)
    BLOCK_BREAK(Type.PROTECTION, Material.IRON_PICKAXE, IslandRole.MEMBER, false),
    BLOCK_PLACE(Type.PROTECTION, Material.GRASS_BLOCK, IslandRole.MEMBER, false),
    CONTAINER_ACCESS(Type.PROTECTION, Material.CHEST, IslandRole.MEMBER, false),
    DOOR_USE(Type.PROTECTION, Material.OAK_DOOR, IslandRole.COOP, false),
    REDSTONE_USE(Type.PROTECTION, Material.LEVER, IslandRole.COOP, false),
    ANIMAL_DAMAGE(Type.PROTECTION, Material.COOKED_BEEF, IslandRole.MEMBER, false),
    MONSTER_DAMAGE(Type.PROTECTION, Material.IRON_SWORD, IslandRole.COOP, false),
    ITEM_PICKUP(Type.PROTECTION, Material.HOPPER, IslandRole.COOP, false),
    ITEM_DROP(Type.PROTECTION, Material.DROPPER, IslandRole.COOP, false),
    TECH_MACHINE_USE(Type.PROTECTION, Material.REPEATER, IslandRole.MEMBER, false),
    PVP(Type.PROTECTION, Material.DIAMOND_SWORD, IslandRole.OWNER, false),

    // Setting flags (boolean toggle)
    ANIMAL_SPAWN(Type.SETTING, Material.EGG, null, true),
    MONSTER_SPAWN(Type.SETTING, Material.ZOMBIE_HEAD, null, true),
    FIRE_SPREAD(Type.SETTING, Material.FLINT_AND_STEEL, null, false),
    MOB_GRIEFING(Type.SETTING, Material.CREEPER_HEAD, null, false),
    LEAF_DECAY(Type.SETTING, Material.OAK_LEAVES, null, true),
    LOCKED(Type.SETTING, Material.IRON_BARS, null, false),
    VOID_TELEPORT(Type.SETTING, Material.ENDER_PEARL, null, true),
    FLY_ALLOWED(Type.SETTING, Material.FEATHER, null, false);

    public enum Type {
        PROTECTION,
        SETTING
    }

    private final Type type;
    private final Material icon;
    private final IslandRole defaultRole;
    private final boolean defaultSetting;

    IslandFlag(Type type, Material icon, IslandRole defaultRole, boolean defaultSetting) {
        this.type = type;
        this.icon = icon;
        this.defaultRole = defaultRole;
        this.defaultSetting = defaultSetting;
    }

    public Type getType() {
        return type;
    }

    public Material getIcon() {
        return icon;
    }

    public IslandRole getDefaultRole() {
        return defaultRole;
    }

    public boolean getDefaultSetting() {
        return defaultSetting;
    }
}
