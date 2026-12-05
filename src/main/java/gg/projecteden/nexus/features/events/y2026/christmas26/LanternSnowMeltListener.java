package gg.projecteden.nexus.features.events.y2026.christmas26;

import com.destroystokyo.paper.event.server.ServerTickEndEvent;
import gg.projecteden.nexus.utils.WorldGuardFlagUtils;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Snow;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.HashSet;
import java.util.Set;

public class LanternSnowMeltListener implements Listener {

	private static final int MELT_RADIUS = 5;
	private static final int GROUND_DEPTH = 4;
	private static final Set<Material> MELTABLE_GROUND = Set.of(Material.GRASS_BLOCK, Material.DIRT, Material.SPRUCE_LEAVES);

	@EventHandler
	public void onTick(ServerTickEndEvent event) {
		var christmas = Christmas26.get();
		if (!christmas.isEventActive()) return;

		var world = christmas.getOverworld();
		if (world == null) return;

		Set<Block> targets = new HashSet<>();
		for (var player : world.getPlayers()) {
			if (player.isDead() || player.getGameMode() == GameMode.SPECTATOR) continue;

			var inventory = player.getInventory();
			if (inventory.getItemInMainHand().getType() == Material.LANTERN || inventory.getItemInOffHand().getType() == Material.LANTERN)
				findTargets(player, targets);
		}

		targets.forEach(this::meltLayer);
	}

	private void findTargets(Player player, Set<Block> targets) {
		Block origin = player.getLocation().getBlock();
		var world = origin.getWorld();
		for (int x = -MELT_RADIUS; x <= MELT_RADIUS; ++x) {
			for (int z = -MELT_RADIUS; z <= MELT_RADIUS; ++z) {
				int horizontalDistance = x * x + z * z;
				if (horizontalDistance > MELT_RADIUS * MELT_RADIUS) continue;
				if (!world.isChunkLoaded((origin.getX() + x) >> 4, (origin.getZ() + z) >> 4)) continue;

				for (int y = -MELT_RADIUS; y <= MELT_RADIUS; ++y) {
					if (horizontalDistance + y * y > MELT_RADIUS * MELT_RADIUS) continue;

					int blockY = origin.getY() + y;
					if (blockY < world.getMinHeight() || blockY >= world.getMaxHeight()) continue;

					Block block = origin.getRelative(x, y, z);
					if (isSnow(block) && isTopLayer(block) && hasMeltableGround(block)
						&& !targets.contains(block) && WorldGuardFlagUtils.canBreak(player, block))
						targets.add(block);
				}
			}
		}
	}

	private boolean isTopLayer(Block block) {
		return block.getY() + 1 >= block.getWorld().getMaxHeight() || !isSnow(block.getRelative(BlockFace.UP));
	}

	private boolean isSnow(Block block) {
		Material type = block.getType();
		return type == Material.SNOW || type == Material.SNOW_BLOCK;
	}

	private boolean hasMeltableGround(Block block) {
		for (int depth = 1; depth <= GROUND_DEPTH && block.getY() - depth >= block.getWorld().getMinHeight(); ++depth)
			if (MELTABLE_GROUND.contains(block.getRelative(BlockFace.DOWN, depth).getType()))
				return true;
		return false;
	}

	private void meltLayer(Block block) {
		if (block.getType() == Material.SNOW_BLOCK) {
			Snow snow = (Snow) Material.SNOW.createBlockData();
			snow.setLayers(snow.getMaximumLayers() - 1);
			block.setBlockData(snow,  true);
		} else if (block.getBlockData() instanceof Snow snow) {
			if (snow.getLayers() == snow.getMinimumLayers()) {
				block.setType(Material.AIR, true);
			} else {
				snow.setLayers(snow.getLayers() - 1);
				block.setBlockData(snow, true);
			}
		}
	}
}
