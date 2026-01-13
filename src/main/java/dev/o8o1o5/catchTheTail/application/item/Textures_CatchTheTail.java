package dev.o8o1o5.catchTheTail.application.item;

import dev.o8o1o5.myTextures.api.MyTexturesAPI;
import dev.o8o1o5.myTextures.api.TexturesItemBuilder;
import dev.o8o1o5.myTextures.api.TexturesModule;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemRarity;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.List;

public class Textures_CatchTheTail extends TexturesModule {

    public static final String COMPASS_OF_HATRED = "compass_of_hatred";
    public static final String LANCE_OF_RETRIBUTION = "lance_of_retribution";

    public Textures_CatchTheTail() {
        super("CatchTheTail");
    }

    @Override
    public void onRegister() {
        register(new TexturesItemBuilder(COMPASS_OF_HATRED)
                .material(Material.COMPASS)
                .name("증오의 나침반")
                .addLore(ChatColor.GRAY + "" + ChatColor.ITALIC + "\"향긋한 피비린내가 날, 부르는구나.\" - 워윅"));
        register(new TexturesItemBuilder(LANCE_OF_RETRIBUTION)
                .material(Material.PAPER)
                .name("심판의 장창")
                .addLore(ChatColor.GRAY + "창을 던진 자와 맞은 자, 누가 심판받을 것인가")
                .addLore("")
                .addLore(ChatColor.GRAY + "사용 시:")
                .addLore(ChatColor.GRAY + "사용자의 대상을 " + ChatColor.GOLD + "심판" + ChatColor.GRAY + "한다.")
                .addLore(ChatColor.GRAY + "사용자는 " + ChatColor.GOLD + "생명의 계약" + ChatColor.GRAY + " 상태에 접어든다.")
                .addLore(ChatColor.GOLD + "생명의 계약" + ChatColor.GRAY + " 지속 중 " + ChatColor.AQUA + "증오의 나침반" + ChatColor.GRAY + "의 재사용 대기시간을 3초로 설정한다.")
                .addLore("")
                .addLore(ChatColor.DARK_GRAY + "" + ChatColor.ITALIC + "심판: 이 상태효과에 걸린 플레이어는 추적 경고음과 추적 경고 메세지를 받을 수 없다.")
                .addLore(ChatColor.DARK_GRAY + "" + ChatColor.ITALIC + "생명의 계약: 이 상태효과에 걸린 플레이어는 최대 HP의 5칸을 생명의 신에게 위탁한다.")
                .addLore(ChatColor.DARK_GRAY + "" + ChatColor.ITALIC + "             HP를 대가로 생명의 신에게 신속 I, 힘 I 효과를 부여받는다.")
                .addLore(ChatColor.DARK_GRAY + "" + ChatColor.ITALIC + "             위탁한 HP는 대상을 처치할 시 회수할 수 있지만,")
                .addLore(ChatColor.DARK_GRAY + "" + ChatColor.ITALIC + "             회수하지 못하고 죽을 시 소멸하여 되찾을 수 없다.")
                .rarity(ItemRarity.EPIC));
    }

    public ItemStack createItem(String id, int amount) {
        ItemStack item = MyTexturesAPI.createItem(id);
        if (item == null) return null;

        item.setAmount(amount);

        return item;
    }

    public List<String> getAllItemIds() {
        return Arrays.asList(COMPASS_OF_HATRED, LANCE_OF_RETRIBUTION);
    }

}
