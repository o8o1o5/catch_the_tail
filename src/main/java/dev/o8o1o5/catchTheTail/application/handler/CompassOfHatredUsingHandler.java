package dev.o8o1o5.catchTheTail.application.handler;

import dev.o8o1o5.catchTheTail.CatchTheTail;
import dev.o8o1o5.catchTheTail.application.game.GameManager;
import dev.o8o1o5.catchTheTail.application.game.GameSession;
import dev.o8o1o5.catchTheTail.application.item.ItemManager;
import dev.o8o1o5.catchTheTail.application.player.PlayerManager;
import dev.o8o1o5.catchTheTail.application.target.TargetManager;
import dev.o8o1o5.catchTheTail.domain.event.CompassOfHatredUsedEvent;
import dev.o8o1o5.catchTheTail.domain.item.ItemConstants;
import dev.o8o1o5.catchTheTail.domain.player.GamePlayer;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.UUID;

public class CompassOfHatredUsingHandler implements Listener {

    private final CatchTheTail plugin;
    private final GameManager gameManager;
    private final PlayerManager playerManager;
    private final ItemManager itemManager;
    private final GameSession activeGameSession;
    private final TargetManager targetManager;

    public CompassOfHatredUsingHandler(CatchTheTail plugin) {
        this.plugin = plugin;
        this.gameManager = plugin.getGameManager();
        this.playerManager = plugin.getPlayerManager();
        this.itemManager = plugin.getItemManager();
        this.activeGameSession = gameManager.getActiveGameSession();
        this.targetManager = activeGameSession.getTargetManager();
    }

    @EventHandler
    public void onCompassOfHatredUsed(CompassOfHatredUsedEvent event) {
        GamePlayer gamePlayer = event.getGamePlayer();
        Player player = gamePlayer.getBukkitPlayer();
        ItemStack compassItem = event.getItem();

        if (!activeGameSession.isGameInProgress() || !gamePlayer.isOnline()) {
            return;
        }

        plugin.getLogger().info("  - Hunter " + gamePlayer.getBukkitPlayer().getName() + "'s Compass Level: " + gamePlayer.getCompassLevel());
        // Level 0 check
        if (gamePlayer.getCompassLevel() == 0) {
            gamePlayer.sendMessage("§c나침반이 아직 활성화되지 않았습니다. 보급 상자를 열어 포인트를 획득하세요.");
            plugin.getLogger().info("  - Returning: Compass level is 0.");
            return;
        }

        UUID targetUUID = targetManager.getTarget(gamePlayer.getPlayerUuid());
        if (targetUUID == null) {
            gamePlayer.sendMessage("§e추적할 타겟이 없습니다.");
            plugin.getLogger().info("  - Returning: No target UUID found for hunter.");
            return;
        }

        GamePlayer targetGamePlayer = playerManager.getGamePlayer(targetUUID);
        Player bukkitHunter = gamePlayer.getBukkitPlayer();
        if (targetGamePlayer == null || !targetGamePlayer.isOnline() || !bukkitHunter.getWorld().equals(targetGamePlayer.getBukkitPlayer().getWorld())) {
            gamePlayer.sendMessage("§c타겟을 찾을 수 없거나 다른 차원에 있습니다.");
            plugin.getLogger().info("  - Returning: Target " + (targetGamePlayer != null ? targetGamePlayer.getBukkitPlayer().getName() : "N/A") + " is null, offline, or in a different world.");
            return;
        }
        Player bukkitTarget = targetGamePlayer.getBukkitPlayer();
        long currentTime = System.currentTimeMillis();

        if (currentTime < gamePlayer.getCompassCooldownEnd()) {
            long remainingSeconds = (gamePlayer.getCompassCooldownEnd() - currentTime) / 1000;
            gamePlayer.sendMessage("§e나침반 재사용 대기시간: " + remainingSeconds + "초");
            return;
        }

        bukkitHunter.setCompassTarget(bukkitTarget.getLocation());

        long cooldownDurationMillis;
        String message;

        int compassLevel = gamePlayer.getCompassLevel();
        switch (compassLevel) {
            case 1:
                cooldownDurationMillis = 60 * 1000;
                message = "§a나침반이 타겟(" + bukkitTarget.getName() + ")을 가리킵니다.";
                break;
            case 2:
                cooldownDurationMillis = 30 * 1000;
                message = "§a나침반이 타겟(" + bukkitTarget.getName() + ")을 가리킵니다.";
                break;
            case 3:
            default: // Handle levels above 3 as level 3
                cooldownDurationMillis = 15 * 1000;
                int distance = (int) bukkitHunter.getLocation().distance(bukkitTarget.getLocation());
                message = "§a나침반이 타겟(" + bukkitTarget.getName() + ")을 가리킵니다. [거리: " + distance + "m]";
                break;
        }

        // 재사용 대기시간 감소 모듈 적용
        // TODO: 여기도 5초 하드코딩 상수가 있어요
        long reductionAmountMillis = (long) 5 * 1000L; // 초를 밀리초로 변환
        cooldownDurationMillis = Math.max(1000L, cooldownDurationMillis - reductionAmountMillis); // 최소 1초 (1000ms) 쿨다운

        if (targetGamePlayer.isJudged()) {
            gamePlayer.sendMessage("§e[정보] §f타겟 " + bukkitTarget.getName() + "님은 현재 '심판' 상태이므로 추적 경고를 받지 않습니다.");
        } else {
            gamePlayer.sendMessage(message);
            // 발광 모듈 로직 추가
            if (itemManager.hasCompassEnhanceModule(compassItem, ItemConstants.COMPASS_OF_HATRED_GLOWING_ENHANCE_MODULE_KEY)) {
                bukkitTarget.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 20 * 3, 0)); // 3초 (20틱 * 3초)
            }
            bukkitHunter.playSound(bukkitHunter.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.2f);
            if (!itemManager.hasCompassEnhanceModule(compassItem, ItemConstants.COMPASS_OF_HATRED_STEALTH_ENHANCE_MODULE_KEY)) {
                // 잠행 모듈이 없으면 경고 메시지 전송
                targetGamePlayer.sendMessage("§6[경고] §f누군가 당신을 추적했습니다!");
            }
        }

        gamePlayer.setCompassCooldownEnd(currentTime + cooldownDurationMillis);
    }
}
