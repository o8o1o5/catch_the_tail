package dev.o8o1o5.catchTheTail.adapter.out.bridge;

import dev.o8o1o5.catchTheTail.application.item.GameItemRegistry;

import dev.o8o1o5.catchTheTail.CatchTheTail; // Add import for CatchTheTail

public class TexturesModule extends dev.o8o1o5.myTextures.api.TexturesModule {

    private final CatchTheTail plugin;

    public TexturesModule(CatchTheTail plugin) { // 생성자 수정
        super("CatchTheTail");
        this.plugin = plugin;
    }

    @Override
    public void onRegister() {
        // Iterate through the registry and register all custom items
        GameItemRegistry.getAllItems().values().forEach(customItem -> {
            register(customItem.toTexturesItemBuilder());
        });
    }
}

