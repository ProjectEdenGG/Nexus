package gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers;

import gg.projecteden.api.common.utils.TimeUtils.TickTime;
import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.models.ModifierListener;
import gg.projecteden.nexus.utils.Tasks;
import org.bukkit.HeightMap;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class HighNoonHandler extends ModifierListener {

	private record State(Map<UUID, Integer> lifted, long warnedDay, long liftedDay) { }

	private static final long NOON = 6_000;
	private static final int LIFT_TICKS = Math.toIntExact(TickTime.SECOND.x(10));
	private static final int FALL_PROTECTION_TICKS = 100;
	private final Map<UUID, Integer> lifted = new HashMap<>();
	private long warnedDay = Long.MIN_VALUE;
	private long liftedDay = Long.MIN_VALUE;
	private int taskId;

	@Override
	public void onStart() {
		State state = loadState(State.class);
		if (state != null) {
			lifted.putAll(state.lifted());
			warnedDay = state.warnedDay();
			liftedDay = state.liftedDay();
		}

		taskId = repeat(0, 1, this::tick);
	}

	@Override
	public void onStop() {
		saveState(new State(lifted, warnedDay, liftedDay));
		Tasks.cancel(taskId);
		lifted.clear();
	}

	@Override
	public void onReset() {
		Tasks.cancel(taskId);
		lifted.clear();
	}

	@EventHandler(ignoreCancelled = true)
	public void onFall(EntityDamageEvent event) {
		if (!(event.getEntity() instanceof Player player) || event.getCause() != EntityDamageEvent.DamageCause.FALL) return;
		if (!appliesTo(player) || lifted.remove(player.getUniqueId()) == null) return;

		event.setDamage(Math.max(0, event.getDamage() - 6));
	}

	@EventHandler
	public void onWorldChange(PlayerChangedWorldEvent event) {
		lifted.remove(event.getPlayer().getUniqueId());
	}

	@EventHandler
	public void onQuit(PlayerQuitEvent event) {
		lifted.remove(event.getPlayer().getUniqueId());
	}

	private void tick() {
		var world = Christmas26.get().getOverworld();
		for (Player player : world.getPlayers()) {
			int ticks = lifted.getOrDefault(player.getUniqueId(), 0);
			if (ticks > FALL_PROTECTION_TICKS && isParticipating(player))
				player.setVelocity(player.getVelocity().setY(Math.min(.8, player.getVelocity().getY() + .16)));
		}
		lifted.replaceAll((id, ticks) -> ticks - 1);
		lifted.values().removeIf(ticks -> ticks <= 0);

		long time = world.getTime();
		long day = Math.floorDiv(world.getFullTime(), 24_000);
		if (time >= NOON - 200 && time < NOON && warnedDay != day) {
			warnedDay = day;
			announce("&cHigh Noon: Get under cover before noon!");
			world.getPlayers().forEach(player -> player.playSound(player.getLocation(), Sound.ITEM_GOAT_HORN_SOUND_5, 1, 1));
		}
		if (time >= NOON && time < NOON + 20 && warnedDay == day && liftedDay != day) {
			liftedDay = day;
			world.getPlayers().forEach(this::lift);
		}
	}

	private void lift(Player player) {
		if (!isParticipating(player) || player.isInsideVehicle() || player.isGliding() || player.isSwimming()) return;

		var eyes = player.getEyeLocation();
		if (player.getWorld().getHighestBlockYAt(eyes, HeightMap.MOTION_BLOCKING) >= eyes.getBlockY()) return;

		lifted.put(player.getUniqueId(), LIFT_TICKS + FALL_PROTECTION_TICKS);
		player.setFallDistance(0);
		player.setVelocity(player.getVelocity().setY(.15));
	}
}
