package gg.projecteden.nexus.features.customenchants.enchants;

import gg.projecteden.nexus.features.customenchants.models.CustomEnchant;
import gg.projecteden.nexus.utils.Enchant;
import gg.projecteden.nexus.utils.MaterialTag;
import org.bukkit.Material;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;

import static gg.projecteden.api.common.utils.RandomUtils.chanceOf;
import static gg.projecteden.nexus.utils.Nullables.isNullOrAir;

public class MidasTouchEnchant extends CustomEnchant implements Listener {

	@Override
	public int getMaxLevel() {
		return 5;
	}

	@EventHandler(ignoreCancelled = true)
	public void on(BlockBreakEvent event) {
		var block = event.getBlock();
		var player = event.getPlayer();
		var tool = player.getInventory().getItemInMainHand();

		if (isNullOrAir(block) || isNullOrAir(tool))
			return;

		if (MaterialTag.HOES.isNotTagged(tool))
			return;

		if (!tool.containsEnchantment(Enchant.MIDAS_TOUCH))
			return;

		int level = tool.getItemMeta().getEnchantLevel(Enchant.MIDAS_TOUCH);
		int chance = 2 + level;
		if (!chanceOf(chance))
			return;

		if (block.getType() == Material.CARROTS) {
			Ageable ageable = (Ageable) block.getState();
			if (ageable.getAge() != ageable.getMaximumAge())
				return;
			block.getWorld().dropItemNaturally(block.getLocation().toCenterLocation(), new ItemStack(Material.GOLDEN_CARROT));
		}

		if (block.getType() == Material.OAK_LEAVES || block.getType() == Material.DARK_OAK_LEAVES) {
			Leaves leaves = (Leaves) block.getState();
			if (leaves.isPersistent())
				return;
			block.getWorld().dropItemNaturally(block.getLocation().toCenterLocation(), new ItemStack(Material.GOLDEN_APPLE));
		}
	}

	@Override
	public List<Material> getSupportedMaterials() {
		return MaterialTag.HOES.getValues().stream().toList();
	}
}
