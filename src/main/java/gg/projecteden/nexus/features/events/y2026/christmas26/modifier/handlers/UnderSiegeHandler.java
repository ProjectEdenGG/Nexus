package gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers;

import gg.projecteden.api.common.utils.TimeUtils.TickTime;
import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.models.ModifierListener;
import gg.projecteden.nexus.utils.Tasks;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class UnderSiegeHandler extends ModifierListener {

	private record State(long remaining, List<UUID> zombies) { }

	private static final long RAID_INTERVAL = TickTime.MINUTE.x(15);
	private static final long WARNING_TIME = TickTime.MINUTE.get();
	private final List<UUID> zombies = new ArrayList<>();
	@Setter
	private long remaining = RAID_INTERVAL;
	private int taskId;

	@Override
	public void onStart() {
		State state = loadState(State.class);
		if (state != null) {
			remaining = state.remaining();
			zombies.addAll(state.zombies());
		}
		taskId = repeat(1, 1, this::tick);
	}

	@Override
	public void onStop() {
		Tasks.cancel(taskId);
		saveState(new State(remaining, zombies));
	}

	@Override
	public void onReset() {
		Tasks.cancel(taskId);
		clearRaid();
	}

	private void tick() {
		--remaining;
		if (remaining == WARNING_TIME)
			warn();
		if (remaining > 0) return;

		remaining = RAID_INTERVAL;
		raid();
	}

	private void warn() {
		announce("&cUnder Siege: A zombie raid arrives in one minute!");
		Christmas26.get().getOnlinePlayers().forEach(player ->
			player.playSound(player.getLocation(), Sound.ITEM_GOAT_HORN_SOUND_5, 1, .7f));
	}

	private void raid() {
		clearRaid();
		var world = Christmas26.get().getOverworld();
		var players = world.getPlayers().stream().filter(this::isParticipating).toList();
		if (players.isEmpty()) return;

		int waveSize = Math.clamp(players.size() * 20L, 20, 100);
		int spawned = 0;
		for (int attempt = 0; attempt < waveSize * 5 && spawned < waveSize; ++attempt) {
			Player player = players.get(attempt % players.size());
			Location location = findSpawn(player);
			if (location == null) continue;

			Zombie zombie = world.spawn(location, Zombie.class, mob -> {
				mob.setShouldBurnInDay(false);
				mob.setCanBreakDoors(true);
				mob.setRemoveWhenFarAway(true);
				mob.setPersistent(false);
			});
			if (!zombie.isValid()) continue;

			zombie.setTarget(player);
			zombies.add(zombie.getUniqueId());
			++spawned;
		}

		if (spawned > 0)
			announce("&cUnder Siege: The zombies have arrived!");
	}

	private Location findSpawn(Player player) {
		var random = ThreadLocalRandom.current();
		var origin = player.getLocation();
		var world = player.getWorld();
		double angle = random.nextDouble(2 * Math.PI);
		double radius = random.nextDouble(15, 30);
		int x = (int) Math.floor(origin.getX() + Math.cos(angle) * radius);
		int z = (int) Math.floor(origin.getZ() + Math.sin(angle) * radius);
		if (!world.isChunkLoaded(x >> 4, z >> 4)) return null;

		int start = Math.max(world.getMinHeight() + 1, origin.getBlockY() - 4);
		int end = Math.min(world.getMaxHeight() - 2, origin.getBlockY() + 4);
		for (int y = start; y <= end; ++y) {
			if (world.getBlockAt(x, y - 1, z).getType().isSolid() && world.getBlockAt(x, y, z).getType().isAir()
				&& world.getBlockAt(x, y + 1, z).getType().isAir())
				return new Location(world, x + .5, y, z + .5);
		}
		return null;
	}

	private void clearRaid() {
		for (UUID id : zombies)
			if (Bukkit.getEntity(id) instanceof Zombie zombie)
				zombie.remove();
		zombies.clear();
	}
}
