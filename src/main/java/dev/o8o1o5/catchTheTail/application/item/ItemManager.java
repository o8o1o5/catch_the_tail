package dev.o8o1o5.catchTheTail.application.item;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import dev.o8o1o5.catchTheTail.application.handler.CompassEnhanceModuleUsingHandler;
import dev.o8o1o5.catchTheTail.application.player.PlayerManager;
import dev.o8o1o5.catchTheTail.domain.item.GameItemInfo;
import dev.o8o1o5.catchTheTail.domain.item.ItemConstants;
import dev.o8o1o5.catchTheTail.domain.player.GamePlayer;
import dev.o8o1o5.myTextures.api.MyTexturesAPI;
import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public class ItemManager {
    private final CatchTheTail plugin;
    private final PlayerManager playerManager;

    public ItemManager(CatchTheTail plugin) {
        this.plugin = plugin;
        this.playerManager = plugin.getPlayerManager();
    }

    public ItemStack createItem(String id, int amount) {
        plugin.getLogger().info("createItem called for ID: " + id + ", amount: " + amount);
        // Retrieve CustomGameItem definition
        GameItemInfo customItem = GameItemRegistry.getItem(id);
        if (customItem == null) {
            plugin.getLogger().warning("  - Attempted to create unknown item ID: " + id);
            return null;
        }

        ItemStack item = MyTexturesAPI.createItem(id); // MyTexturesAPI still uses the ID
        if (item == null) {
            plugin.getLogger().warning("  - MyTexturesAPI failed to create item with ID: " + id);
            return null;
        }

        item.setAmount(amount);
        plugin.getLogger().info("  - Successfully created item " + id);
        return item;
    }

    // Update this to reflect the new ItemConstants
    public String getItemId(ItemStack item) {
        if (item == null) {
            plugin.getLogger().info("getItemId called with null item. Returning null.");
            return null;
        }
        String itemId = MyTexturesAPI.getItemId(item);
        plugin.getLogger().info("getItemId called for item: " + item.getType().name() + ", returned ID: " + itemId);
        return itemId;
    }

    public void updateCompassLore(GamePlayer gamePlayer) {
        Player player = gamePlayer.getBukkitPlayer();

        ItemStack compassRef = createItem(ItemConstants.COMPASS_OF_HATRED_ID, 1);
        if (compassRef == null) return;

        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && ItemConstants.COMPASS_OF_HATRED_ID.equals(getItemId(item))) {
                ItemMeta meta = item.getItemMeta();
                if (meta == null) continue;

                List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();

                // Remove the old level line
                lore.removeIf(line -> line.startsWith("§7레벨:"));

                // Add the new level line
                int level = gamePlayer.getCompassLevel();
                int pointsInLevel = gamePlayer.getCompassPoints() % 5;
                lore.add("§7레벨: §bLv." + level + " [" + pointsInLevel + "/5]");

                // 기존 강화 Lore 줄 제거
                lore.removeIf(line -> line.contains("재사용 대기시간 감소:") || line.contains("잠행 활성화:") || line.contains("발광 활성화:"));

                // 강화 Lore 추가
                if (hasCompassEnhanceModule(item, ItemConstants.COMPASS_OF_HATRED_COOLDOWN_ENHANCE_MODULE_KEY)) {
                    // 하드코딩된 5초를 상수로 변환하는 작업이 필요합니다.
                    // TODO: I HATE HARD CODED CONSTANT FUCK FUCK FUCK!@@@@@
                    // TODO: 아마도 현재 재사용 대기시간에 따른 동적 *(곱연산) 대기시간 감소 로직도 좋을 듯
                    lore.add(ChatColor.DARK_GRAY + "재사용 대기시간 감소: " + "5" + "초");
                }
                if (hasCompassEnhanceModule(item, ItemConstants.COMPASS_OF_HATRED_STEALTH_ENHANCE_MODULE_KEY)) {
                    lore.add(ChatColor.DARK_GRAY + "잠행 활성화: 사용 시 알람 비활성화");
                }
                if (hasCompassEnhanceModule(item, ItemConstants.COMPASS_OF_HATRED_GLOWING_ENHANCE_MODULE_KEY)) {
                    lore.add(ChatColor.DARK_GRAY + "발광 활성화: 사용 시 대상에게 발광 효과 (3초)");
                }

                meta.setLore(lore); // 통합된 Lore 설정
                item.setItemMeta(meta);
            }
        }
    }

    public boolean hasCompassEnhanceModule(ItemStack item, NamespacedKey key) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }

        ItemMeta meta = item.getItemMeta();

        return meta.getPersistentDataContainer().get(key, PersistentDataType.BOOLEAN);
    }
}
