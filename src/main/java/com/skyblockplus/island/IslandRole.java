package com.skyblockplus.island;

public enum IslandRole {
    VISITOR(0),
    COOP(1),
    MEMBER(2),
    ADMIN(3),
    OWNER(4);

    private final int weight;

    IslandRole(int weight) {
        this.weight = weight;
    }

    public int getWeight() {
        return weight;
    }

    public boolean isAtLeast(IslandRole required) {
        return this.weight >= required.weight;
    }

    public IslandRole nextProtectionRole() {
        return switch (this) {
            case VISITOR -> COOP;
            case COOP -> MEMBER;
            case MEMBER -> ADMIN;
            case ADMIN -> OWNER;
            case OWNER -> VISITOR;
        };
    }

    public static IslandRole fromString(String value, IslandRole fallback) {
        if (value == null) return fallback;
        try {
            return valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
