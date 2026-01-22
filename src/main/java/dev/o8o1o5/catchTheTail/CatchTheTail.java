package dev.o8o1o5.catchTheTail;

import dev.o8o1o5.catchTheTail.adapter.in.command.GameCommand;
import dev.o8o1o5.catchTheTail.adapter.in.listener.PortalListener;
import dev.o8o1o5.catchTheTail.adapter.in.listener.GameListener;
import dev.o8o1o5.catchTheTail.adapter.in.listener.ItemListener;
import dev.o8o1o5.catchTheTail.application.game.GameSession;
import dev.o8o1o5.catchTheTail.application.game.SupplyCrateManager;
import dev.o8o1o5.catchTheTail.application.handler.CompassEnhanceModuleUsingHandler;
import dev.o8o1o5.catchTheTail.application.handler.SupplySignalConverterUsingHandler;
import dev.o8o1o5.catchTheTail.application.handler.TargetInfoPaperUsingHandler;
import dev.o8o1o5.catchTheTail.application.handler.UpgradeKitUsingHandler;
import dev.o8o1o5.catchTheTail.application.game.GameManager;
import dev.o8o1o5.catchTheTail.application.item.ItemManager;
import dev.o8o1o5.catchTheTail.application.player.PlayerManager;
import dev.o8o1o5.catchTheTail.application.target.TargetManager;
import dev.o8o1o5.myTextures.api.MyTexturesAPI;
import dev.o8o1o5.catchTheTail.domain.item.ItemConstants; // Added import
import dev.o8o1o5.catchTheTail.adapter.out.bridge.TexturesModule;
import dev.o8o1o5.catchTheTail.adapter.in.listener.SupplyCrateListener;
import org.bukkit.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Optional;

public final class CatchTheTail extends JavaPlugin {

    private GameManager gameManager;
    private PlayerManager playerManager; // Add PlayerManager
    private dev.o8o1o5.catchTheTail.application.item.ItemManager itemManager;
    private TexturesModule texturesModule;

    @Override
    public void onEnable() {
        // 브릿지 모듈을 먼저 초기화 하겠습니다.
        this.texturesModule = new TexturesModule(this);

        // TargetManager와 SupplyCrateManager는 GameSession 클래스가 GameManager에 의해 인스턴스화 되는 시점에 초기화됩니다.
        // 이는 의존성 문제를 해결하기 위함이기도 하지만 타겟 시스템과 보급 상자 시스템은 게임 세션이 Active하지 않을 때에는 불요함을 고려한 설계이기도 합니다.
        this.playerManager = new PlayerManager(this);
        this.gameManager = new GameManager(this);
        this.itemManager = new ItemManager(this); // ItemManager는 PlayerManager보다 나중에 초기화되어야 합니다.

        // MyTexturesAPI 정책에 따르면 Module.onRegister()는 메인 클래스의 onEnable 안에서 명시적으로 호출되는것이 좋습니다.
        texturesModule.onRegister();
        MyTexturesAPI.registerModule(texturesModule);

        // 이벤트 리스너의 등록
        getServer().getPluginManager().registerEvents(new GameListener(this), this);
        getServer().getPluginManager().registerEvents(new PortalListener(), this);
        getServer().getPluginManager().registerEvents(new ItemListener(this), this);
        getServer().getPluginManager().registerEvents(new SupplyCrateListener(this), this);
        
        // 이벤트 핸들러의 등록
        getServer().getPluginManager().registerEvents(new CompassEnhanceModuleUsingHandler(this), this);
        getServer().getPluginManager().registerEvents(new SupplySignalConverterUsingHandler(this), this); // Register the new handler
        getServer().getPluginManager().registerEvents(new UpgradeKitUsingHandler(this), this);
        getServer().getPluginManager().registerEvents(new TargetInfoPaperUsingHandler(this), this);

        // 명령어의 등록
        getCommand("꼬리잡기").setExecutor(new GameCommand(this));

        // 게임 루프의 실행
        // BorderSyncTask는 이제 GameManager에서 게임 시작 시 직접 스케줄링합니다. (기차 문제 해결)
        new BukkitRunnable() {

            @Override
            public void run() {
                gameManager.tick();
            }

        }.runTaskTimer(this, 0L, 5L); // Run every 5 ticks (0.25s) for the Master Tick system

        World world = Bukkit.getWorld("world");

        if (world != null) {
            world.setGameRule(GameRule.ANNOUNCE_ADVANCEMENTS, false);
            getLogger().info("도전과제 알림이 비활성화되었습니다.");
        } else {
            getLogger().warning("월드 'world'를 찾을 수 없어 도전과제 알림을 비활성화할 수 없습니다.");
        }

        // 증오의 나침반 레시피 추가 (나중에 RecipeManager 등을 만들어 분리함을 고려할 수 있습니다)
        ItemStack compassOfHatred = itemManager.createItem(ItemConstants.COMPASS_OF_HATRED_ID, 1); // Modified to use ItemConstants

        if (compassOfHatred != null) {
            NamespacedKey key = new NamespacedKey(this, "compass_of_hatred_recipe");
            ShapelessRecipe recipe = new ShapelessRecipe(key, compassOfHatred);
            recipe.addIngredient(1, Material.COMPASS);
            Bukkit.addRecipe(recipe);
            getLogger().info("증오의 나침반 레시피가 추가되었습니다.");
        } else {
            getLogger().warning("증오의 나침반 아이템을 생성할 수 없어 레시피를 추가하지 못했습니다.");
        }
        
        getLogger().info("꼬리잡기 시스템이 성공적으로 동기화되었습니다.");
    }

    // Getters
    public GameManager getGameManager() {
        return gameManager;
    }
    public TexturesModule getTexturesModule() {
        return texturesModule;
    }
    public ItemManager getItemManager() {
        return itemManager;
    }
    public PlayerManager getPlayerManager() {
        return playerManager;
    }

    @Override
    public void onDisable() {
        if (gameManager != null) {
            gameManager.stopGame();
        }

        // 플러그인 비활성화 시 도전과제 알림 다시 활성화
        World world = Bukkit.getWorld("world");

        if (world != null) {
            world.setGameRule(GameRule.ANNOUNCE_ADVANCEMENTS, true);
            getLogger().info("도전과제 알림이 다시 활성화되었습니다.");
        }

        getLogger().info("꼬리잡기 플러그인이 종료됩니다.");
    }
}