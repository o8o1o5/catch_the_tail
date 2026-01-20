package dev.o8o1o5.catchTheTail;

import dev.o8o1o5.catchTheTail.adapter.command.GameCommand;
import dev.o8o1o5.catchTheTail.adapter.listener.PortalListener;
import dev.o8o1o5.catchTheTail.adapter.listener.GameListener;
import dev.o8o1o5.catchTheTail.adapter.listener.ItemListener;
import dev.o8o1o5.catchTheTail.application.CompassEnhanceModuleHandler;
import dev.o8o1o5.catchTheTail.application.SupplySignalConverterHandler;
import dev.o8o1o5.catchTheTail.application.TargetInfoPaperHandler;
import dev.o8o1o5.catchTheTail.application.UpgradeKitHandler;
import dev.o8o1o5.catchTheTail.application.game.GameManager;
import dev.o8o1o5.catchTheTail.application.player.PlayerManager;
import dev.o8o1o5.myTextures.api.MyTexturesAPI;
import dev.o8o1o5.catchTheTail.application.item.ItemConstants; // Added import
import dev.o8o1o5.catchTheTail.application.item.ItemManager;
import dev.o8o1o5.catchTheTail.adapter.listener.SupplyCrateListener;
import org.bukkit.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

public final class CatchTheTail extends JavaPlugin {

    // 이제 개별 매니저 대신 전체를 총괄하는 GameManager 하나만 둡니다. (숲의 뿌리)

    private GameManager gameManager;

    private ItemManager itemManager;

    private PlayerManager playerManager; // Add PlayerManager

    private CompassEnhanceModuleHandler compassEnhancementHandler; // Declare new field



    @Override

    public void onEnable() {
        // 1. 게임의 모든 데이터를 관리하는 매니저 초기화
        this.playerManager = new PlayerManager(this); // Initialize PlayerManager
        this.gameManager = new GameManager(this); // GameManager는 itemManager에 직접적인 의존성이 없어 먼저 초기화 가능
        this.itemManager = new ItemManager(this); // ItemManager를 먼저 초기화 (CompassEnhancementHandler에 대한 참조는 나중에 설정)
        this.compassEnhancementHandler = new CompassEnhanceModuleHandler(this); // CompassEnhancementHandler는 ItemManager에 대한 참조 필요

        // ItemManager에 CompassEnhancementHandler를 주입하여 순환 참조 해결
        itemManager.setCompassEnhancementHandler(compassEnhancementHandler);
        itemManager.onRegister(); // onRegister는 setCompassEnhancementHandler 이후에 호출되어야 함
        MyTexturesAPI.registerModule(itemManager);

        // 2. 이벤트 리스너 등록 (신경망 연결)
        getServer().getPluginManager().registerEvents(new GameListener(this), this);
        getServer().getPluginManager().registerEvents(new PortalListener(), this);
        getServer().getPluginManager().registerEvents(new ItemListener(this), this);
        getServer().getPluginManager().registerEvents(new SupplyCrateListener(this), this);
        
        // 2. 이벤트 핸들러 등록
        getServer().getPluginManager().registerEvents(compassEnhancementHandler, this);
        getServer().getPluginManager().registerEvents(new SupplySignalConverterHandler(this), this); // Register the new handler
        getServer().getPluginManager().registerEvents(new UpgradeKitHandler(this), this);
        getServer().getPluginManager().registerEvents(new TargetInfoPaperHandler(this), this);

        // 3. 명령어 등록
        getCommand("꼬리잡기").setExecutor(new GameCommand(this));

        // 4. 1초마다 반복되는 게임 루프 (심장 박동)
        new BukkitRunnable() {

            @Override

            public void run() {
                gameManager.tick();
            }

        }.runTaskTimer(this, 0L, 5L); // Run every 5 ticks (0.25s) for the Master Tick system

        // BorderSyncTask는 이제 GameManager에서 게임 시작 시 직접 스케줄링합니다.
        World world = Bukkit.getWorld("world");

        if (world != null) {
            // 도전과제 알림 비활성화
            world.setGameRule(GameRule.ANNOUNCE_ADVANCEMENTS, false);
            getLogger().info("도전과제 알림이 비활성화되었습니다.");
        } else {
            getLogger().warning("월드 'world'를 찾을 수 없어 도전과제 알림을 비활성화할 수 없습니다.");
        }

        // 증오의 나침반 레시피 추가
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


        getLogger().info("꼬리잡기 시스템이 완벽하게 동기화되었습니다.");
    }

    // 다른 클래스(GameListener 등)에서 매니저에 접근할 수 있게 해주는 통로
    public GameManager getGameManager() {
        return gameManager;
    }

    public ItemManager getItemManager() {
        return itemManager;
    }

    public PlayerManager getPlayerManager() {
        return playerManager;
    }

    public CompassEnhanceModuleHandler getCompassEnhancementHandler() {
        return compassEnhancementHandler;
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