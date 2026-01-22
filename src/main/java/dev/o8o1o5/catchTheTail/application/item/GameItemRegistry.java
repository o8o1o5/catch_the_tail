package dev.o8o1o5.catchTheTail.application.item;

import dev.o8o1o5.catchTheTail.domain.item.GameItemInfo;
import dev.o8o1o5.catchTheTail.domain.item.ItemCategory;
import dev.o8o1o5.catchTheTail.domain.item.ItemConstants;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemRarity;

import java.util.*;

public class GameItemRegistry {

    private static final Map<String, GameItemInfo> ITEMS = new HashMap<>();

    // Static initializer to define all custom game items
    static {
        // COMPASS OF HATRED
        registerItem(new GameItemInfo(
                ItemConstants.COMPASS_OF_HATRED_ID,
                Material.COMPASS,
                "증오의 나침반",
                Collections.singletonList(ChatColor.GRAY + "" + ChatColor.ITALIC + "\"향긋한 피비린내가 날, 부르는구나.\" - 워윅"),
                ItemRarity.COMMON,
                Set.of(ItemCategory.TRACKING), // Using Set.of for categories
                true, // hasCooldown
                30,   // cooldownDurationSeconds (30s)
                false, // isDisposable (multi-use)
                0 // Supply Weight: 0 (Does not appear in supply crates)
        ));

        // 증오의 나침반 강화 모듈
        registerItem(new GameItemInfo(
                ItemConstants.COMPASS_OF_HATRED_COOLDOWN_ENHANCE_MODULE_ID,
                Material.PAPER,
                "증오의 나침반 재사용 대기시간 강화 모듈",
                Arrays.asList(
                        ChatColor.GRAY + "증오의 나침반의 재사용 대기시간을 5초 줄인다.",
                        "",
                        ChatColor.DARK_GRAY + "" + ChatColor.ITALIC + "같은 종류의 강화 모듈은 중복하여 사용할 수 없다."
                ),
                ItemRarity.RARE,
                Set.of(ItemCategory.UPGRADE),
                false,
                0,
                true,
                1
        ));

        registerItem(new GameItemInfo(
                ItemConstants.COMPASS_OF_HATRED_STEALTH_ENHANCE_MODULE_ID,
                Material.PAPER,
                "증오의 나침반 잠행 강화 모듈",
                Arrays.asList(
                        ChatColor.GRAY + "증오의 나침반의 사용 알람을 보내지 않도록 한다.",
                        "",
                        ChatColor.DARK_GRAY + "" + ChatColor.ITALIC + "같은 종류의 강화 모듈은 중복하여 사용할 수 없다."
                ),
                ItemRarity.RARE,
                Set.of(ItemCategory.UPGRADE),
                false,
                0,
                true,
                1
        ));

        registerItem(new GameItemInfo(
                ItemConstants.COMPASS_OF_HATRED_GLOWING_ENHANCE_MODULE_ID,
                Material.PAPER,
                "증오의 나침반 발광 강화 모듈",
                Arrays.asList(
                        ChatColor.GRAY + "증오의 나침반의 사용 시 대상에게 3초간 발광 효과를 부여한다.",
                        "",
                        ChatColor.DARK_GRAY + "" + ChatColor.ITALIC + "같은 종류의 강화 모듈은 중복하여 사용할 수 없다."
                ),
                ItemRarity.RARE,
                Set.of(ItemCategory.UPGRADE),
                false,
                0,
                true,
                1
        ));

        // Example: Target Information Paper (Placeholder)
        registerItem(new GameItemInfo(
                ItemConstants.TARGET_INFO_PAPER_ID,
                Material.PAPER,
                "타겟 정보지",
                Collections.singletonList(ChatColor.YELLOW + "누군가의 타겟 정보가 담겨 있다..."),
                ItemRarity.COMMON,
                Set.of(ItemCategory.INFORMATION),
                false, 0, true, // No cooldown, single-use
                10 // Supply Weight: 10 (Common)
        ));

        // Example: Iron to Diamond Upgrade Kit (Placeholder)
        registerItem(new GameItemInfo(
                ItemConstants.DIAMOND_UPGRADE_KIT_ID,
                Material.PAPER, // Placeholder material
                "다이아몬드 업그레이드 키트",
                Collections.singletonList(ChatColor.AQUA + "철 장비를 다이아몬드로 승급시킨다."),
                ItemRarity.RARE,
                Set.of(ItemCategory.UPGRADE),
                false, 0, true, // No cooldown, single-use
                5 // Supply Weight: 5 (Uncommon)
        ));

        // Supply Signal Converter
        registerItem(new GameItemInfo(
                ItemConstants.SUPPLY_SIGNAL_CONVERTER_ID,
                Material.RABBIT_FOOT,
                "보급 신호 전환기",
                Arrays.asList(
                        ChatColor.GRAY + "우클릭하여 보급상자 추적 모드를 변경합니다.",
                        ChatColor.GRAY + "(전체 -> 중급 -> 상급 -> 최상급)"
                ),
                ItemRarity.COMMON,
                Set.of(ItemCategory.UTILITY),
                false, // hasCooldown
                0,
                false, // isDisposable (reusable)
                0 // Does not appear in supply crates
        ));

        // ... add more items here


    }

    private static void registerItem(GameItemInfo item) {
        if (ITEMS.containsKey(item.getId())) {
            throw new IllegalArgumentException("Duplicate item ID: " + item.getId());
        }
        ITEMS.put(item.getId(), item);
    }

    public static GameItemInfo getItem(String id) {
        return ITEMS.get(id);
    }

    public static Map<String, GameItemInfo> getAllItems() {
        return Collections.unmodifiableMap(ITEMS);
    }
}
