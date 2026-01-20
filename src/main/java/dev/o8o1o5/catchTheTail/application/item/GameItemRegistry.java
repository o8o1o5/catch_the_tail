package dev.o8o1o5.catchTheTail.application.item;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemRarity;

import java.util.*;

public class GameItemRegistry {

    private static final Map<String, CustomGameItem> ITEMS = new HashMap<>();

    // Static initializer to define all custom game items
    static {
        // COMPASS OF HATRED
        registerItem(new CustomGameItem(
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
        registerItem(new CustomGameItem(
                ItemConstants.COMPASS_OF_HATRED_COOLDOWN_ENHANCE_MODULE,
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

        registerItem(new CustomGameItem(
                ItemConstants.COMPASS_OF_HATRED_STEALTH_ENHANCE_MODULE,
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

        registerItem(new CustomGameItem(
                ItemConstants.COMPASS_OF_HATRED_GLOWING_ENHANCE_MODULE,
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

        // LANCE OF RETRIBUTION
        registerItem(new CustomGameItem(
                ItemConstants.LANCE_OF_RETRIBUTION_ID,
                Material.PAPER,
                "심판의 장창",
                // Lore from ItemManager.java
                java.util.Arrays.asList(
                    ChatColor.GRAY + "창을 던진 자와 맞은 자, 누가 심판받을 것인가",
                    "",
                    ChatColor.GRAY + "사용 시:",
                    ChatColor.GRAY + "사용자의 대상을 " + ChatColor.GOLD + "심판" + ChatColor.GRAY + "한다.",
                    ChatColor.GRAY + "사용자는 " + ChatColor.GOLD + "생명의 계약" + ChatColor.GRAY + " 상태에 접어든다.",
                    ChatColor.GRAY + "생명의 계약 지속 중 " + ChatColor.AQUA + "증오의 나침반" + ChatColor.GRAY + "의 재사용 대기시간을 3초로 설정한다.",
                    "",
                    ChatColor.DARK_GRAY + "" + ChatColor.ITALIC + "심판: 이 상태효과에 걸린 플레이어는 추적 경고음과 추적 경고 메세지를 받을 수 없다.",
                    ChatColor.DARK_GRAY + "" + ChatColor.ITALIC + "생명의 계약: 이 상태효과에 걸린 플레이어는 최대 HP의 5칸을 생명의 신에게 위탁한다.",
                    ChatColor.DARK_GRAY + "" + ChatColor.ITALIC + "             HP를 대가로 생명의 신에게 신속 I, 힘 I 효과를 부여받는다.",
                    ChatColor.DARK_GRAY + "" + ChatColor.ITALIC + "             위탁한 HP는 대상을 처치할 시 회수할 수 있지만,",
                    ChatColor.DARK_GRAY + "" + ChatColor.ITALIC + "             회수하지 못하고 죽을 시 소멸하여 되찾을 수 없다."
                ),
                ItemRarity.EPIC,
                Set.of(ItemCategory.COMBAT, ItemCategory.EVASION), // Using Set.of for multiple categories
                true, // hasCooldown
                5,    // cooldownDurationSeconds (5s)
                true,  // isDisposable (single-use)
                0 // Supply Weight: 2 (Rare)
        ));

        // Example: Target Information Paper (Placeholder)
        registerItem(new CustomGameItem(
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
        registerItem(new CustomGameItem(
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
        registerItem(new CustomGameItem(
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

    private static void registerItem(CustomGameItem item) {
        if (ITEMS.containsKey(item.getId())) {
            throw new IllegalArgumentException("Duplicate item ID: " + item.getId());
        }
        ITEMS.put(item.getId(), item);
    }

    public static CustomGameItem getItem(String id) {
        return ITEMS.get(id);
    }

    public static Map<String, CustomGameItem> getAllItems() {
        return Collections.unmodifiableMap(ITEMS);
    }
}
