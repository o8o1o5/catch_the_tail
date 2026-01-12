package dev.o8o1o5.catchTheTail.listener;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import dev.o8o1o5.catchTheTail.Textures_CatchTheTail; // Import for Textures_CatchTheTail
import org.bukkit.potion.PotionEffect;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.potion.PotionEffectType; // Import for PotionEffectType
import org.bukkit.scheduler.BukkitRunnable; // Import for BukkitRunnable

import java.util.UUID;

public class ItemListener implements Listener {
    private final CatchTheTail plugin;

    public ItemListener(CatchTheTail plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onCompassInteract(PlayerInteractEvent event) {
        if (!plugin.getGameManager().isGameInProgress()) {
            return;
        }

        Player hunter = event.getPlayer();
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        ItemStack item = hunter.getInventory().getItemInMainHand();
        ItemStack compassOfHatredRef = plugin.getItemManager().createItem(Textures_CatchTheTail.COMPASS_OF_HATRED, 1);

        if (compassOfHatredRef == null || !item.isSimilar(compassOfHatredRef)) {
            return;
        }

        // 타겟 정보 가져오기 (공통 로직)
        UUID targetUUID = plugin.getGameManager().getTargetManager().getTarget(hunter.getUniqueId());
        if (targetUUID == null) {
            hunter.sendMessage("§e추적할 타겟이 없습니다.");
            return;
        }
        Player target = Bukkit.getPlayer(targetUUID);
        if (target == null || !target.isOnline() || !hunter.getWorld().equals(target.getWorld())) {
            hunter.sendMessage("§c타겟을 찾을 수 없거나 다른 차원에 있습니다.");
            return;
        }


        if (hunter.isSneaking()) {
            // --- 희생 메커니즘 (웅크리기 + 우클릭) ---
            // 이 액션은 쿨타임과 관계없이 발동

            // 타겟에게 발광 효과 적용
            target.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.GLOWING, 200, 0)); // 10초

            // 나침반 파괴
            item.setAmount(item.getAmount() - 1); // 현재 아이템의 개수를 1 감소

            // 피드백 사운드 및 메시지
            hunter.playSound(hunter.getLocation(), Sound.ENTITY_ITEM_BREAK, 1.0f, 1.0f);
            hunter.sendMessage("§b[특수] §f나침반을 파괴하여 타겟(" + target.getName() + ")에게 10초간 발광 효과를 부여했습니다!");
            target.sendMessage("§c[경고] §f추격자가 나침반을 파괴하여 당신의 위치를 10초간 드러냅니다!");

        } else {
            // --- 일반 추적 메커니즘 ---

            // 쿨타임 확인
            if (hunter.hasCooldown(item.getType())) { // 쿨타임은 아이템 타입에 적용
                return; // 쿨타임 중이면 아무것도 하지 않음 (클라이언트에서 시각적으로 표시)
            }

            // 나침반이 타겟을 가리키도록 설정
            hunter.setCompassTarget(target.getLocation());

            // NEW: 대상이 심판받았는지 확인 - 대상에게 추적 메시지/소리 억제
            if (plugin.getGameManager().isPlayerJudged(target.getUniqueId())) {
                hunter.sendMessage("§e[정보] §f타겟 " + target.getName() + "님은 현재 '심판' 상태이므로 추적 경고를 받지 않습니다.");
            } else {
                int distance = (int) hunter.getLocation().distance(target.getLocation());
                hunter.sendMessage("§a나침반이 타겟(" + target.getName() + ")을 가리킵니다. [거리: " + distance + "m]");
                hunter.playSound(hunter.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.2f);
                target.sendMessage("§6[경고] §f누군가 당신을 추적했습니다!");
            }
            // 쿨타임 적용
            int cooldownTicks;
            if (plugin.getGameManager().isPlayerUnderPact(hunter.getUniqueId())) {
                cooldownTicks = 200; // '생명의 계약' 상태일 때 10초 (200 ticks)
                hunter.sendMessage("§d[생명의 계약] §f나침반의 재사용 대기시간이 10초로 감소했습니다.");
            } else {
                cooldownTicks = 600; // 기본 30초 (600 ticks)
            }
            hunter.setCooldown(item.getType(), cooldownTicks);
        }
    }

    @EventHandler
    public void onLanceOfRetributionInteract(PlayerInteractEvent event) {
        if (!plugin.getGameManager().isGameInProgress()) {
            return;
        }

        Player user = event.getPlayer();
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        ItemStack item = user.getInventory().getItemInMainHand();
        ItemStack lanceOfRetributionRef = plugin.getItemManager().createItem(Textures_CatchTheTail.LANCE_OF_RETRIBUTION, 1);

        if (lanceOfRetributionRef == null || !item.isSimilar(lanceOfRetributionRef)) {
            return;
        }

        event.setCancelled(true); // Prevent default item interaction

        // 1. Get the user's target
        UUID targetUUID = plugin.getGameManager().getTargetManager().getTarget(user.getUniqueId());
        if (targetUUID == null) {
            user.sendMessage("§c추적할 타겟이 없습니다.");
            return;
        }
        Player target = Bukkit.getPlayer(targetUUID);
        if (target == null || !target.isOnline() || !user.getWorld().equals(target.getWorld())) {
            user.sendMessage("§c타겟을 찾을 수 없거나 다른 차원에 있습니다.");
            return;
        }

        // --- Apply '심판' (Judgment) effect ---
        // Mark target as judged in GameManager
        plugin.getGameManager().addJudgedPlayer(target.getUniqueId());

        // Apply visual/mechanical debuff (e.g., Slowness to represent being 'judged')
        // Duration: 10 seconds (200 ticks)
        target.addPotionEffect(new org.bukkit.potion.PotionEffect(PotionEffectType.SLOWNESS, 200, 1));
        target.addPotionEffect(new org.bukkit.potion.PotionEffect(PotionEffectType.BLINDNESS, 200, 0)); // Visual disorientation

        // Send messages
        user.sendMessage("§b[심판] §f타겟 " + target.getName() + "님에게 10초간 '심판' 효과를 부여했습니다!");
        target.sendMessage("§c[경고] §f당신은 " + user.getName() + "님의 '심판'을 받아 10초간 추적당하지 않습니다!");

        // --- Activate '생명의 계약' (Pact of Life) for the user ---
        final double dedicatedHP = 10.0; // 2.5 hearts
        AttributeInstance maxHealth = user.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth != null) {
            double newMaxHealth = Math.max(2.0, maxHealth.getBaseValue() - dedicatedHP); // Ensure max health doesn't go below 1 heart (2.0)
            maxHealth.setBaseValue(newMaxHealth);
            user.setHealth(Math.min(user.getHealth(), newMaxHealth)); // Adjust current health if it exceeds new max
            // Pass the judged target's UUID to the GameManager
            plugin.getGameManager().addPactOfLifePlayer(user.getUniqueId(), targetUUID, dedicatedHP, target.getUniqueId());

            // Apply Speed and Strength
            user.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, Integer.MAX_VALUE, 0));
            user.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, Integer.MAX_VALUE, 0));

            user.sendMessage("§d[생명의 계약] §f최대 체력이 " + (dedicatedHP / 2.0) + "칸 감소하고 '" + target.getName() + "'님과 '생명의 계약'을 맺었습니다.");
            user.playSound(user.getLocation(), Sound.ENTITY_ILLUSIONER_PREPARE_BLINDNESS, 1.0f, 0.5f); // Sound for pact
        } else {
            user.sendMessage("§c[오류] §f최대 체력 속성을 찾을 수 없어 '생명의 계약'을 맺을 수 없습니다.");
            plugin.getLogger().warning("Player " + user.getName() + " does not have MAX_HEALTH attribute.");
        }


        // Remove item
        item.setAmount(item.getAmount() - 1); // Consume one lance

        // The BukkitRunnable to remove 'judged' status is now removed,
        // as it will be handled when the Pact of Life ends.
    }
}