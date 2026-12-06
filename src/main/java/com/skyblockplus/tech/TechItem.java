package com.skyblockplus.tech;

import org.bukkit.Material;

import java.util.List;

public record TechItem(
        String id,
        TechCategory category,
        Material material,
        String nameZh,
        String nameEn,
        List<String> loreZh,
        List<String> loreEn,
        int researchXpLevels,
        int outputAmount,
        Material[] recipe9,
        boolean machine,
        int energyCapacity,
        int energyRate
) {
    public String getName(String lang) {
        return "zh_CN".equals(lang) ? nameZh : nameEn;
    }

    public List<String> getLore(String lang) {
        return "zh_CN".equals(lang) ? loreZh : loreEn;
    }
}
