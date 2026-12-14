package gg.projecteden.nexus.features.events.y2026.christmas26.modifier.models;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import gg.projecteden.api.common.utils.TimeUtils.TickTime;
import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.Christmas26Modifier;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers.MarkedForDeathHandler;
import gg.projecteden.nexus.models.christmas26.Christmas26UserService;
import gg.projecteden.nexus.utils.JsonBuilder;
import gg.projecteden.nexus.utils.Tasks;
import gg.projecteden.nexus.utils.worldgroup.WorldGroup;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;

public abstract class ModifierListener implements Listener {

	private record StoredState(Integer delay, JsonElement data) { }

	private static final Christmas26UserService SERVICE = new Christmas26UserService();
	private static final Gson GSON = new Gson();

	private Integer nextTick;
	private Integer restoredDelay;

	public abstract void onStart();

	public abstract void onStop();

	public void onReset() { }

	protected <T> T loadState(Class<T> type) {
		String key = Christmas26Modifier.of(this).name();
		StoredState state = GSON.fromJson(SERVICE.get0().getModifierStates().get(key), StoredState.class);
		if (state == null) return null;

		restoredDelay = state.delay();
		return GSON.fromJson(state.data(), type);
	}

	protected void saveState(Object state) {
		String key = Christmas26Modifier.of(this).name();
		Integer delay = nextTick == null ? null : Math.max(1, nextTick - Bukkit.getCurrentTick());
		StoredState stored = new StoredState(delay, GSON.toJsonTree(state));
		var user = SERVICE.get0();
		user.getModifierStates().put(key, GSON.toJson(stored));
		// Plugin shutdown can cancel queued writes before they reach MongoDB.
		SERVICE.saveSync(user);
	}

	protected int repeat(TickTime delay, TickTime interval, Runnable task) {
		return repeat(delay.get(), interval.get(), task);
	}

	protected int repeat(long delay, TickTime interval, Runnable task) {
		return repeat(delay, interval.get(), task);
	}

	protected int repeat(long delay, long interval, Runnable task) {
		long firstDelay = restoredDelay == null ? delay : restoredDelay;
		nextTick = Bukkit.getCurrentTick() + Math.toIntExact(firstDelay);
		return Tasks.repeat(firstDelay, interval, () -> {
			nextTick = Bukkit.getCurrentTick() + Math.toIntExact(interval);
			task.run();
		});
	}

	public boolean isActive() {
		Christmas26Modifier modifier = Christmas26Modifier.of(this);
		return modifier != null && modifier.getListener() == this && SERVICE.get0().getActiveModifiers().contains(modifier);
	}

	protected boolean isParticipating(Player player) {
		return !player.isDead() &&
			WorldGroup.of(player) == WorldGroup.CHRISTMAS_26 &&
			player.getGameMode() == GameMode.SURVIVAL &&
			!SERVICE.get(player).isModifierImmune();
	}

	protected boolean appliesTo(Player player) {
		return isActive() && isParticipating(player);
	}

	protected void announce(String message) {
		Christmas26.get().getOnlinePlayers().forEach(player -> new JsonBuilder().newline().next(message).line().send(player));
	}

	protected void drainHealth(Player player, double amount, double minimum) {
		double health = player.getHealth();
		double next = Math.min(health, Math.max(minimum, health - amount));
		if (next == health) return;

		if (Christmas26Modifier.MARKED_FOR_DEATH.getListener() instanceof MarkedForDeathHandler marked)
			marked.recordHealthLoss(player, health - next);
		player.setHealth(next);
		player.playHurtAnimation(0f);
		player.getWorld().playSound(
			player.getLocation(),
			Sound.ENTITY_PLAYER_HURT,
			SoundCategory.PLAYERS,
			1f,
			1f
		);
	}

}
