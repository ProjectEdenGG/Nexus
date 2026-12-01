package gg.projecteden.nexus.features.events.y2026.christmas26.rewards;

import gg.projecteden.nexus.Nexus;
import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26;
import gg.projecteden.nexus.features.events.y2026.christmas26.rewards.models.RewardListener;
import gg.projecteden.nexus.features.menus.api.SignMenuFactory.Menu;
import gg.projecteden.nexus.features.resourcepack.decoration.DecorationType;
import gg.projecteden.nexus.features.resourcepack.decoration.catalog.Catalog.Tab;
import gg.projecteden.nexus.features.resourcepack.decoration.catalog.Catalog.Theme;
import gg.projecteden.nexus.hooks.Hook;
import gg.projecteden.nexus.models.christmas26.Christmas26User;
import gg.projecteden.nexus.models.christmas26.Christmas26User.InputTradeItem;
import gg.projecteden.nexus.models.christmas26.Christmas26UserService;
import gg.projecteden.nexus.utils.JsonBuilder;
import gg.projecteden.nexus.utils.RandomUtils;
import gg.projecteden.nexus.utils.StringUtils;
import net.citizensnpcs.api.event.NPCRightClickEvent;
import net.citizensnpcs.api.npc.NPC;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MenuType;
import org.bukkit.inventory.Merchant;
import org.bukkit.inventory.MerchantRecipe;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DecorReward extends RewardListener {

	private static final int NPC_ID = 5723;
	private static final Christmas26UserService SERVICE = new Christmas26UserService();

	private static final Map<Material, Integer> INPUT_MIN = new HashMap<>() {{
		put(Material.EMERALD, 1);
		put(Material.COOKIE, 5);
		put(Material.SNOW_BLOCK, 6);
		put(Material.PACKED_ICE, 2);
	}};
	private static final Map<Material, Integer> INPUT_MAX = new HashMap<>() {{
		put(Material.EMERALD, 3);
		put(Material.COOKIE, 10);
		put(Material.SNOW_BLOCK, 12);
		put(Material.PACKED_ICE, 8);
	}};
	private static final List<DecorationType> HOLIDAY_DECOR = new ArrayList<>(DecorationType.ofTheme(Theme.HOLIDAY));
	private static final List<DecorationType> GENERAL_DECOR = new ArrayList<>(DecorationType.ofTheme(Theme.GENERAL).stream()
		.filter(type -> Arrays.stream(type.getTypeConfigTabs()).toList().contains(Tab.FURNITURE)).toList());

	@Override
	public void onStart() {
		NPC npc = Hook.CITIZENS.getNPC(NPC_ID);
		if (npc != null)
			npc.spawn(npc.getStoredLocation());

		Christmas26User user = SERVICE.get0();

		if (user.getDecorTrades().isEmpty())
			changeStock(false);
	}

	@Override
	public void onStop() { }

	@Override
	public void onReset() {
		NPC npc = Hook.CITIZENS.getNPC(NPC_ID);
		if (npc != null)
			npc.despawn();
		else
			Nexus.log("Could not despawn decor NPC at christmas chaos");
	}

	public void changeStock(boolean announce) {
		Christmas26User user = SERVICE.get0();
		user.getDecorTrades().clear();

		List<DecorationType> holiday = new ArrayList<>(HOLIDAY_DECOR);
		List<DecorationType> general = new ArrayList<>(GENERAL_DECOR);

		for (int i = 0; i < 10; i++) {
			DecorationType decor = RandomUtils.randomElement(i < 7 ? holiday : general);
			(i < 7 ? holiday : general).remove(decor);

			Material input = RandomUtils.randomElement(INPUT_MIN.keySet());
			int amount = RandomUtils.randomInt(INPUT_MIN.get(input), INPUT_MAX.get(input));

			user.getDecorTrades().put(decor, new InputTradeItem(input, amount));
		}

		SERVICE.save(user);
		merchant = null;

		if (announce) {
			JsonBuilder json = new JsonBuilder(StringUtils.getPrefix("Christmas Chaos") + "The Decor Trader's stock has changed!");
			Christmas26.get().getOnlinePlayers().forEach(json::send);
		}
	}

	@EventHandler
	public void onClick(NPCRightClickEvent event) {
		if (event.getNPC().getId() != NPC_ID) return;
		open(event.getClicker());
	}

	private static Merchant merchant;

	public static void open(Player player) {
		Christmas26User user = SERVICE.get0();

		if (merchant == null) {
			List<MerchantRecipe> recipes = new ArrayList<>();
			user.getDecorTrades().keySet().stream().sorted().forEach((decor) -> {
				MerchantRecipe recipe = new MerchantRecipe(decor.getConfig().getItem(), Integer.MAX_VALUE);
				recipe.setExperienceReward(false);
				recipe.setVillagerExperience(0);
				InputTradeItem input = user.getDecorTrades().get(decor);
				recipe.addIngredient(new ItemStack(input.getMaterial(), input.getAmount()));

				recipes.add(recipe);
			});

			merchant = Bukkit.createMerchant();
			merchant.setRecipes(recipes);
		}

		MenuType.MERCHANT.builder()
			.merchant(merchant)
			.title(Component.text("Decor Trader"))
			.build(player)
			.open();
	}


}
