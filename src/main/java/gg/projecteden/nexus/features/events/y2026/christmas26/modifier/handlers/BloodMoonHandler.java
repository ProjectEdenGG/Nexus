package gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers;

import gg.projecteden.api.common.utils.TimeUtils.TickTime;
import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.models.ModifierListener;
import gg.projecteden.nexus.features.survival.Sleep.WorldGroupSkipNightActionBarMessageEvent;
import gg.projecteden.nexus.features.survival.Sleep.WorldGroupSkipNightEvent;
import gg.projecteden.nexus.utils.Tasks;
import gg.projecteden.nexus.utils.worldgroup.WorldGroup;
import org.bukkit.entity.Enemy;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.world.TimeSkipEvent;

public class BloodMoonHandler extends ModifierListener {

	private record State(int remaining, long lastNight) { }

	private static final long SUNSET = 12_000;
	private static final long BEFORE_DAWN = 22_000;
	private int taskId;
	private int remaining;
	private long lastNight = Long.MIN_VALUE;

	@Override
	public void onStart() {
		State state = loadState(State.class);
		if (state != null) {
			remaining = state.remaining();
			lastNight = state.lastNight();
		}

		taskId = repeat(0, TickTime.SECOND, this::tick);
	}

	@Override
	public void onStop() {
		saveState(new State(remaining, lastNight));
		Tasks.cancel(taskId);
	}

	@Override
	public void onReset() {
		Tasks.cancel(taskId);
	}

	@EventHandler(ignoreCancelled = true)
	public void onSleep(TimeSkipEvent event) {
		if (!isActive() || event.getWorld() != Christmas26.get().getOverworld()) return;
		if (event.getSkipReason() != TimeSkipEvent.SkipReason.NIGHT_SKIP) return;

		startNight();
		if (remaining > 0)
			event.setCancelled(true);
	}

	@EventHandler
	public void onKill(EntityDeathEvent event) {
		if (!isActive() || remaining == 0 || !(event.getEntity() instanceof Enemy)) return;
		if (event.getEntity().getWorld() != Christmas26.get().getOverworld()) return;

		var killer = event.getEntity().getKiller();
		if (killer == null || !appliesTo(killer)) return;

		--remaining;
		if (remaining == 0) {
			announce("&aBlood Moon: Dawn is coming.");
		} else if (remaining <= 5 || remaining % 10 == 0) {
			announce("&cBlood Moon: " + remaining + " monsters left.");
		}
	}

	private void tick() {
		var world = Christmas26.get().getOverworld();
		if (world.getTime() < SUNSET) return;

		startNight();
		if (remaining > 0 && world.getTime() > BEFORE_DAWN)
			world.setFullTime(world.getFullTime() - world.getTime() + BEFORE_DAWN);
	}

	private void startNight() {
		var world = Christmas26.get().getOverworld();
		long day = Math.floorDiv(world.getFullTime(), 24_000);
		if (day == lastNight) return;

		int players = (int) Christmas26.get().getOnlinePlayers().get().stream()
			.filter(this::isParticipating).filter(player -> player.getWorld() == world).count();
		if (players == 0) return;

		lastNight = day;
		remaining = Math.clamp(players * 6, 10, 60);
		announce("&cBlood Moon: Kill " + remaining + " monsters to bring dawn.");
	}

	@EventHandler
	public void onSleepMessage(WorldGroupSkipNightActionBarMessageEvent event) {
		if (!isActive()) return;
		if (remaining == 0) return;
		if (event.getWorldGroup() == WorldGroup.CHRISTMAS_26)
			event.setCancelled(true);
	}

	@EventHandler
	public void onSleep(WorldGroupSkipNightEvent event) {
		if (!isActive()) return;
		if (remaining == 0) return;
		if (event.getWorldGroup() == WorldGroup.CHRISTMAS_26)
			event.setCancelled(true);
	}

}
