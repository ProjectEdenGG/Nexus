package gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers;

import gg.projecteden.nexus.utils.ActionBarUtils;
import gg.projecteden.api.common.utils.TimeUtils.TickTime;
import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.models.ModifierListener;
import gg.projecteden.nexus.utils.JsonBuilder;
import gg.projecteden.nexus.utils.PlayerUtils.Dev;
import gg.projecteden.nexus.utils.Tasks;
import gg.projecteden.nexus.utils.worldgroup.WorldGroup;
import net.kyori.adventure.util.TriState;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.World.Environment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SunBurnHandler extends ModifierListener {

	private record State(Map<UUID, Integer> sunBurnTicks) { }

	private int taskId;
	private Map<UUID, Integer> sunBurnTicks = new HashMap<>();

	@Override
	public void onStart() {
		State state = loadState(State.class);
		if (state != null) {
			sunBurnTicks.putAll(state.sunBurnTicks());
		}

		this.taskId = repeat(TickTime.SECOND, TickTime.SECOND, () -> {
			Christmas26.get().getOnlinePlayers().forEach(player -> {
				if (isInSun(player)) {
					sunBurnTicks.put(player.getUniqueId(), Math.min(sunBurnTicks.getOrDefault(player.getUniqueId(), 0) + 1, 2));
					light(player);
				}
				else {
					extinguish(player);
					sunBurnTicks.put(player.getUniqueId(), Math.max(sunBurnTicks.getOrDefault(player.getUniqueId(), 0) - 1, 0));
				}

				if (sunBurnTicks.get(player.getUniqueId()) >= 2)
					damage(player);
			});
		});
	}

	private void damage(Player player) {
		drainHealth(player, 1, 0);
		if (!player.isDead()) {
			player.playHurtAnimation(0.0f);
			player.getWorld().playSound(
				player.getLocation(),
				Sound.ENTITY_PLAYER_HURT_ON_FIRE,
				SoundCategory.PLAYERS,
				1f,
				1f
			);
		}
		ActionBarUtils.sendActionBar(player, new JsonBuilder("&cYou are burning from sunlight!"));
	}

	private void light(Player player) {
		player.setVisualFire(TriState.TRUE);
	}

	private void extinguish(Player player) {
		player.setVisualFire(TriState.NOT_SET);
	}

	private boolean isInSun(Player player) {
		World world = player.getWorld();
		if (world.getEnvironment() != Environment.NORMAL) return false;
		if (world.hasStorm() || world.isThundering()) return false;
		if (!world.isDayTime()) return false;
		if (player.isInWater()) return false;

		Location eyes = player.getEyeLocation();
		return world.getHighestBlockYAt(eyes, HeightMap.MOTION_BLOCKING) < eyes.getBlockY();
	}

	@Override
	public void onStop() {
		saveState(new State(sunBurnTicks));
		Tasks.cancel(taskId);
	}

	@Override
	public void onReset() {
		Tasks.cancel(taskId);
		Christmas26.get().getOnlinePlayers().forEach(this::extinguish);
	}

	@EventHandler
	public void onJoin(PlayerJoinEvent event) {
		if (isActive()) return;
		if (WorldGroup.of(event.getPlayer()) != WorldGroup.CHRISTMAS_26) return;
		extinguish(event.getPlayer());
	}

	@EventHandler
	public void onWorldChange(PlayerChangedWorldEvent event) {
		if (isActive()) return;
		if (WorldGroup.of(event.getPlayer()) != WorldGroup.CHRISTMAS_26) return;
		extinguish(event.getPlayer());
	}
}
