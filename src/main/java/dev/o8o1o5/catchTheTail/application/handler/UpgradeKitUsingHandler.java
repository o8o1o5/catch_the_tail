package dev.o8o1o5.catchTheTail.application.handler;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import dev.o8o1o5.catchTheTail.application.item.ItemManager;
import dev.o8o1o5.catchTheTail.domain.item.ItemConstants;
import dev.o8o1o5.catchTheTail.domain.event.DiamondUpgradeKitUsedEvent; // Changed import
import dev.o8o1o5.catchTheTail.domain.player.GamePlayer;
import net.kyori.adventure.sound.Sound;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;

public class UpgradeKitUsingHandler implements Listener {

    private final CatchTheTail plugin;
    private final ItemManager itemManager;
    private final Random random = new Random();

    public UpgradeKitUsingHandler(CatchTheTail plugin) {
        this.plugin = plugin;
        this.itemManager = plugin.getItemManager();
    }

    @EventHandler
    public void onDiamondUpgradeKitUsed(DiamondUpgradeKitUsedEvent event) { // Changed method name and event type
        GamePlayer gamePlayer = event.getGamePlayer();
        Player player = gamePlayer.getBukkitPlayer();
        ItemStack kitInHand = event.getItem(); // Get the kit directly from the event

        if (kitInHand == null || kitInHand.getType() == Material.AIR || !itemManager.getItemId(kitInHand).equals(ItemConstants.DIAMOND_UPGRADE_KIT_ID)) {
            player.sendMessage(ChatColor.RED + "다이아몬드 업그레이드 키트를 손에 들고 우클릭해야 합니다.");
            return;
        }

        List<ItemStack> eligibleItems = new ArrayList<>();
        PlayerInventory inv = player.getInventory();

        // Check main inventory
        for (ItemStack item : inv.getContents()) {
            if (isEquipableIronItem(item)) {
                eligibleItems.add(item);
            }
        }
        // Check armor slots
        Stream.of(inv.getHelmet(), inv.getChestplate(), inv.getLeggings(), inv.getBoots())
              .filter(this::isEquipableIronItem)
              .forEach(eligibleItems::add);
        
        if (eligibleItems.isEmpty()) {
            player.sendMessage(ChatColor.YELLOW + "인벤토리나 장비에 업그레이드할 철 장비가 없습니다!");
            return;
        }

        // Randomly select one item to upgrade
        ItemStack itemToUpgrade = eligibleItems.get(random.nextInt(eligibleItems.size()));
        
        // Perform the upgrade
        upgradeItemInPlace(player, itemToUpgrade);
        
        // Consume the kit
        kitInHand.setAmount(kitInHand.getAmount() - 1);
        player.updateInventory(); // Update inventory to show consumed kit and upgraded item

        player.playSound(Sound.sound(
                org.bukkit.Sound.BLOCK_SMITHING_TABLE_USE,
                Sound.Source.PLAYER,
                1.0f,
                1.0f
        ));
    }

    private static void upgradeItemInPlace(Player player, ItemStack itemToUpgrade) {
        Material newMaterial = getDiamondEquivalent(itemToUpgrade.getType());
        if (newMaterial == null) {
            // This should ideally not happen if isEquipableIronItem check is correct
            player.sendMessage(ChatColor.RED + "선택된 아이템은 업그레이드할 수 없습니다!");
            return;
        }

        itemToUpgrade.setType(newMaterial);
        player.sendMessage(ChatColor.GREEN + "아이템이 다이아몬드로 업그레이드되었습니다!");
    }

    private boolean isEquipableIronItem(ItemStack item) {
        return item != null && (
               item.getType() == Material.IRON_HELMET ||
               item.getType() == Material.IRON_CHESTPLATE ||
               item.getType() == Material.IRON_LEGGINGS ||
               item.getType() == Material.IRON_BOOTS ||
               item.getType() == Material.IRON_SWORD);
    }

    private static Material getDiamondEquivalent(Material ironMaterial) {
        switch (ironMaterial) {
            case IRON_HELMET: return Material.DIAMOND_HELMET;
            case IRON_CHESTPLATE: return Material.DIAMOND_CHESTPLATE;
            case IRON_LEGGINGS: return Material.DIAMOND_LEGGINGS;
            case IRON_BOOTS: return Material.DIAMOND_BOOTS;
            case IRON_SWORD: return Material.DIAMOND_SWORD;
            default: return null;
        }
    }
}
