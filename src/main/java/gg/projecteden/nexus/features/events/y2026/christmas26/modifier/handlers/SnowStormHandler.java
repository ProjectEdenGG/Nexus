package gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers;

import gg.projecteden.api.common.utils.TimeUtils.TickTime;
import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.models.ModifierListener;
import gg.projecteden.nexus.utils.Tasks;
import org.bukkit.GameRules;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.type.Snow;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.BlockFormEvent;

import java.util.concurrent.ThreadLocalRandom;

public class SnowStormHandler extends ModifierListener {

	private record State(long lastWeatherDay, int weatherDelay) { }

	private int taskId;
	private int weatherDelay;

	@Override
	public void onStart() {
		State state = loadState(State.class);
		if (state != null) {
			lastWeatherDay = state.lastWeatherDay();
			weatherDelay = state.weatherDelay();
		}

		Christmas26.get().getOverworld().setGameRule(GameRules.MAX_SNOW_ACCUMULATION_HEIGHT, 8);
		taskId = repeat(TickTime.SECOND, TickTime.SECOND, this::tickWeather);
	}

	@Override
	public void onStop() {
		Tasks.cancel(taskId);
		saveState(new State(lastWeatherDay, weatherDelay));
	}

	@Override
	public void onReset() {
		Tasks.cancel(taskId);
		Christmas26.get().getOverworld().setGameRule(GameRules.MAX_SNOW_ACCUMULATION_HEIGHT, 1);
	}

	@EventHandler(ignoreCancelled = true)
	public void onSnowAccumulate(BlockFormEvent event) {
		if (!isActive() || event.getClass() != BlockFormEvent.class) return;

		Block block = event.getBlock();
		if (!block.getWorld().equals(Christmas26.get().getOverworld())) return;
		if (!(block.getBlockData() instanceof Snow current)) return;
		if (current.getLayers() != 7) return;

		BlockState newState = event.getNewState();
		if (!(newState.getBlockData() instanceof Snow next)) return;
		if (next.getLayers() != 8) return;
		if (block.getY() - 3 >= block.getWorld().getMinHeight()
			&& block.getRelative(BlockFace.DOWN, 1).getType() == Material.SNOW_BLOCK
			&& block.getRelative(BlockFace.DOWN, 2).getType() == Material.SNOW_BLOCK
			&& block.getRelative(BlockFace.DOWN, 3).getType() == Material.SNOW_BLOCK)
			return;

		newState.setType(Material.SNOW_BLOCK);
	}

	private long lastWeatherDay = Long.MIN_VALUE;

	private void tickWeather() {
		var world = Christmas26.get().getOverworld();
		long day = Math.floorDiv(world.getFullTime(), 24_000L);
		if (day != lastWeatherDay) {
			lastWeatherDay = day;
			weatherDelay = 5;
		} else if (weatherDelay > 0 && --weatherDelay == 0) {
			world.setStorm(ThreadLocalRandom.current().nextBoolean());
			world.setThundering(false);
		}
	}

}
