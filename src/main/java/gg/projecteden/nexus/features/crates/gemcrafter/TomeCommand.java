package gg.projecteden.nexus.features.crates.gemcrafter;

import gg.projecteden.nexus.features.crates.gemcrafter.TomeItem.TomeLevel;
import gg.projecteden.nexus.features.crates.gemcrafter.TomeItem.TomeType;
import gg.projecteden.nexus.features.customenchants.EnchantUtils;
import gg.projecteden.nexus.features.menus.MenuUtils;
import gg.projecteden.nexus.features.menus.api.ClickableItem;
import gg.projecteden.nexus.features.menus.api.annotations.Rows;
import gg.projecteden.nexus.features.menus.api.annotations.Title;
import gg.projecteden.nexus.features.menus.api.content.InventoryProvider;
import gg.projecteden.nexus.framework.commands.models.CustomCommand;
import gg.projecteden.nexus.framework.commands.models.annotations.Arg;
import gg.projecteden.nexus.framework.commands.models.annotations.Description;
import gg.projecteden.nexus.framework.commands.models.annotations.Path;
import gg.projecteden.nexus.framework.commands.models.annotations.Permission;
import gg.projecteden.nexus.framework.commands.models.annotations.Permission.Group;
import gg.projecteden.nexus.framework.commands.models.events.CommandEvent;
import gg.projecteden.nexus.utils.ItemBuilder;
import gg.projecteden.nexus.utils.Nullables;
import gg.projecteden.nexus.utils.PlayerUtils;
import gg.projecteden.nexus.utils.PlayerUtils.Dev;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

@Permission(Group.ADMIN)
@NoArgsConstructor
public class TomeCommand extends CustomCommand implements Listener {

	public TomeCommand(@NonNull CommandEvent event) {
		super(event);
	}

	@Path("<type> <level> [player]")
	@Description("Give the specified player a tome of type/level")
	void give(TomeType type, TomeLevel level, @Arg("self") Player player) {
		PlayerUtils.giveItem(player, new TomeItem(type, level, null).toItemStack());
	}

	@EventHandler(priority = EventPriority.HIGHEST)
	public void onClick(PlayerInteractEvent event) {
		if (!event.getAction().isRightClick()) return;
		if (event.getHand() != EquipmentSlot.HAND) return;

		ItemStack item = event.getItem();
		if (Nullables.isNullOrAir(item)) return;
		if (TomeItem.of(item) == null) return;
		event.setCancelled(true);

		new TomeEnchantSelectionMenu(item).open(event.getPlayer());
	}

	@Rows(3)
	@Title("Tome Enchants")
	private static class TomeEnchantSelectionMenu extends InventoryProvider {

		private final ItemStack item;

		private TomeEnchantSelectionMenu(ItemStack item) {
			this.item = item;
		}

		@Override
		public void init() {
			Enchantment[] enchantments = TomeItem.of(item).getType().getEnchantments();
			if (enchantments.length >= 8) {
				List<ClickableItem> items = new ArrayList<>();
				for (int i = 0; i < 5; i++) {
					int finalI = i;
					items.add(ClickableItem.of(new ItemBuilder(Material.ENCHANTED_BOOK)
							.name("&e" + EnchantUtils.getDisplayName(enchantments[i], enchantments[i].getMaxLevel() + 1)).build(),
						e -> {
							new ItemBuilder(item, true).pdc(pdc -> pdc.set(TomeItem.KEY, PersistentDataType.INTEGER, finalI)).build();
							e.getPlayer().closeInventory();
						}));
				}
				MenuUtils.centerItems(items.toArray(new ClickableItem[0]), contents, 1, false);
				items.clear();
				for (int i = 5; i < enchantments.length; i++) {
					int finalI = i;
					items.add(ClickableItem.of(new ItemBuilder(Material.ENCHANTED_BOOK)
							.name("&e" + EnchantUtils.getDisplayName(enchantments[i], enchantments[i].getMaxLevel() + 1)).build(),
						e -> {
							new ItemBuilder(item, true).pdc(pdc -> pdc.set(TomeItem.KEY, PersistentDataType.INTEGER, finalI)).build();
							e.getPlayer().closeInventory();
						}));
				}
				MenuUtils.centerItems(items.toArray(new ClickableItem[0]), contents, 2, false);
			}
			else {
				List<ClickableItem> items = new ArrayList<>();
				for (int i = 0; i < enchantments.length; i++) {
					int finalI = i;
					items.add(ClickableItem.of(new ItemBuilder(Material.ENCHANTED_BOOK)
							.name("&e" + EnchantUtils.getDisplayName(enchantments[i], enchantments[i].getMaxLevel() + 1)).build(),
						e -> {
							new ItemBuilder(item, true).pdc(pdc -> pdc.set(TomeItem.KEY, PersistentDataType.INTEGER, finalI)).build();
							e.getPlayer().closeInventory();
						}));
				}
				MenuUtils.centerItems(items.toArray(new ClickableItem[0]), contents, 1, false);
			}
		}
	}
}
