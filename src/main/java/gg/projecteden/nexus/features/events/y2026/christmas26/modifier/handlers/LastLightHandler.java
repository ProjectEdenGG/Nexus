package gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers;

import gg.projecteden.api.common.utils.TimeUtils.TickTime;
import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.models.ModifierListener;
import gg.projecteden.nexus.models.nerd.Nerd;
import gg.projecteden.nexus.utils.Tasks;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display.Brightness;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerMoveEvent;

public class LastLightHandler extends ModifierListener {

	private record Position(double x, double y, double z) { }
	private record State(int nextLocation, int remaining, Position position) { }

	private static final int INTERVAL_SECONDS = 20 * 60;
	private static final int[][] OFFSETS = {
		{450, 0}, {-600, -600}, {0, 1000}, {650, -650},
		{-1000, 0}, {600, 600}, {0, -850}, {-450, 450},
		{160, 0}, {-160, 0},
	};

	private int taskId;
	private int nextLocation;
	private int remaining;
	private Location location;
	private BlockDisplay beacon;

	@Override
	public void onStart() {
		State state = loadState(State.class);
		if (state == null) {
			placeBeacon();
		} else {
			nextLocation = state.nextLocation();
			remaining = state.remaining();
			Position position = state.position();
			if (position != null)
				spawnBeacon(new Location(Christmas26.get().getOverworld(), position.x(), position.y(), position.z()));
		}
		taskId = repeat(TickTime.SECOND, TickTime.SECOND, this::tick);
	}

	@Override
	public void onStop() {
		Tasks.cancel(taskId);
		Position position = location == null ? null : new Position(location.getX(), location.getY(), location.getZ());
		saveState(new State(nextLocation, remaining, position));
		removeBeacon();
	}

	@Override
	public void onReset() {
		Tasks.cancel(taskId);
		removeBeacon();
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onMove(PlayerMoveEvent event) {
		if (location == null || !event.hasChangedPosition() || event.getTo().getWorld() != location.getWorld()) return;

		if (event.getTo().distanceSquared(location) <= 4 && appliesTo(event.getPlayer()))
			claim(event.getPlayer());
	}

	private void tick() {
		if (location == null && Christmas26.get().getOnlinePlayers().count() >= 2) {
			if (--remaining <= 0)
				placeBeacon();
			return;
		}

		if (location == null) return;

		for (Player player : location.getWorld().getPlayers())
			if (isParticipating(player) && player.getLocation().distanceSquared(location) <= 4) {
				claim(player);
				return;
			}

		if (--remaining > 0) return;

		Christmas26.get().getOnlinePlayers().forEach(player -> {
			if (isParticipating(player))
				drainHealth(player, 2, 2);
		});
		announce("&cLast Light: The unclaimed beacon drains a heart.");
		remaining = INTERVAL_SECONDS;
	}

	private void placeBeacon() {
		var world = Christmas26.get().getOverworld();
		var spawn = Christmas26.get().getSpawn();
		var border = world.getWorldBorder();
		for (int attempt = 0; attempt < OFFSETS.length; ++attempt) {
			int[] offset = OFFSETS[nextLocation % OFFSETS.length];
			nextLocation = (nextLocation + 1) % OFFSETS.length;
			int x = spawn.getBlockX() + offset[0];
			int z = spawn.getBlockZ() + offset[1];
			Location position = new Location(world, x + .5, spawn.getY(), z + .5);
			if (!border.isInside(position)) continue;

			int y = world.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES) + 1;
			position.setY(y);
			spawnBeacon(position);
			remaining = INTERVAL_SECONDS;
			announce("&eLast Light: Claim the beacon at " + x + ", " + y + ", " + z + "!");
			return;
		}

		remaining = 60;
	}

	private void spawnBeacon(Location position) {
		location = position;
		position.getChunk().load();
		beacon = position.getWorld().spawn(position.getBlock().getLocation(), BlockDisplay.class, display -> {
			display.setBlock(Material.BEACON.createBlockData());
			display.setBrightness(new Brightness(15, 15));
			display.setGlowing(true);
			display.setPersistent(false);
		});
	}

	private void claim(Player capturer) {
		removeBeacon();
		remaining = INTERVAL_SECONDS;
		Christmas26.get().getOnlinePlayers().forEach(player -> {
			if (isParticipating(player))
				player.setHealth(player.getMaxHealth());
		});
		announce(Nerd.of(capturer).getColoredName() + " &aclaimed Last Light. The drain pauses for 20 minutes!");
	}

	private void removeBeacon() {
		if (beacon != null)
			beacon.remove();
		beacon = null;
		location = null;
	}
}
