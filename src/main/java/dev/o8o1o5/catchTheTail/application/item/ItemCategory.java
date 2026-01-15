package dev.o8o1o5.catchTheTail.application.item;

public enum ItemCategory {
    COMBAT,     // 전투 (e.g., Swords, Lance of Retribution)
    TRACKING,   // 추적 (e.g., Compass of Hatred)
    EVASION,    // 도망/회피 (e.g., items that give speed or invisibility)
    INFORMATION,// 정보 (e.g., Target Info Paper)
    UTILITY,    // 유틸리티 (e.g., Potions, general helpful items)
    CONSUMABLE, // 소모품 (e.g., Food, Potions) - can overlap with UTILITY
    UPGRADE,    // 업그레이드 (e.g., items to turn Iron to Diamond)
    RESOURCE    // 자원 (if we ever decide to reintroduce limited resources from crates)
}