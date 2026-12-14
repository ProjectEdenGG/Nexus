package gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers;

import gg.projecteden.nexus.utils.ActionBarUtils;
import gg.projecteden.api.common.utils.TimeUtils.TickTime;
import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.models.AttributeModifierListener;
import gg.projecteden.nexus.utils.JsonBuilder;
import gg.projecteden.nexus.utils.MaterialTag;
import gg.projecteden.nexus.utils.MaterialTag.MatchMode;
import gg.projecteden.nexus.utils.Tasks;
import org.bukkit.HeightMap;
import org.bukkit.Material;
import org.bukkit.World.Environment;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.block.data.type.Campfire;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class DeepFreezeHandler extends AttributeModifierListener {

	private record State(Map<UUID, Integer> cold) { }

	private static final Set<Material> WARM_BLOCKS;

	static {
		WARM_BLOCKS = new HashSet<>(Set.of(Material.TORCH, Material.WALL_TORCH, Material.LANTERN));
		WARM_BLOCKS.addAll(new MaterialTag("copper_lantern", MatchMode.CONTAINS).getValues());
	}

	private int taskId;
	private final Map<UUID, Integer> cold = new HashMap<>();

	public DeepFreezeHandler() {
		super("deep_freeze", Attribute.MOVEMENT_SPEED, Attribute.BLOCK_BREAK_SPEED);
	}

	@Override
	public void onStart() {
		State state = loadState(State.class);
		if (state != null) {
			cold.putAll(state.cold());
		}

		taskId = repeat(0, TickTime.SECOND, () -> Christmas26.get().getOnlinePlayers().forEach(this::update));
	}

	@Override
	public void onStop() {
		saveState(new State(cold));
		Tasks.cancel(taskId);
		cold.clear();
		super.onStop();
	}

	@Override
	public void onReset() {
		Tasks.cancel(taskId);
		cold.clear();
		super.onReset();
	}

	@Override
	@EventHandler
	public void onWorldChange(PlayerChangedWorldEvent event) {
		super.onWorldChange(event);
		cold.remove(event.getPlayer().getUniqueId());
	}

	@Override
	@EventHandler
	public void onQuit(PlayerQuitEvent event) {
		super.onQuit(event);
		cold.remove(event.getPlayer().getUniqueId());
	}

	private void update(Player player) {
		int previous = cold.getOrDefault(player.getUniqueId(), 0);
		int level = 0;
		if (isParticipating(player) && player.getWorld().getEnvironment() == Environment.NORMAL) {
			int change = isWarm(player) ? -3 : player.isInWater() ? 3 : 1;
			level = Math.clamp(previous + change, 0, 30);
		}

		if (level >= 10 && previous < 10)
			ActionBarUtils.sendActionBar(player, new JsonBuilder("&bYou're getting cold. Find shelter or a heat source."));
		if (level >= 20 && previous < 20)
			ActionBarUtils.sendActionBar(player, new JsonBuilder("&bYou're freezing!"));

		cold.put(player.getUniqueId(), level);
		setModifier(player, Attribute.MOVEMENT_SPEED, level >= 20 ? -0.25 : 0, Operation.MULTIPLY_SCALAR_1);
		setModifier(player, Attribute.BLOCK_BREAK_SPEED, level >= 20 ? -0.40 : 0, Operation.MULTIPLY_SCALAR_1);
	}

	private boolean isWarm(Player player) {
		var eyes = player.getEyeLocation();
		if (!player.isInWater() && player.getWorld().getHighestBlockYAt(eyes, HeightMap.MOTION_BLOCKING) >= eyes.getBlockY())
			return true;

		var origin = eyes.getBlock();
		for (int x = -3; x <= 3; ++x)
			for (int y = -2; y <= 1; ++y)
				for (int z = -3; z <= 3; ++z) {
					var block = origin.getRelative(x, y, z);
					if (WARM_BLOCKS.contains(block.getType()))
						return true;
					if (block.getBlockData() instanceof Campfire campfire && campfire.isLit())
						return true;
				}
		return false;
	}
}
