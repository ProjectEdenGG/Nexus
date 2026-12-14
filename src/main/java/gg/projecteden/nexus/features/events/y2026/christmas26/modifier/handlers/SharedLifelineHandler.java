package gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers;

import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.models.AttributeModifierListener;
import gg.projecteden.nexus.utils.Tasks;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SharedLifelineHandler extends AttributeModifierListener {

	private static final double MAX_HEALTH = 40;

	private record State(Double health) { }

	private final Map<UUID, Double> lastSyncedHealth = new HashMap<>();
	private double health = MAX_HEALTH;
	private boolean lethalHit;
	private int taskId;

	public SharedLifelineHandler() {
		super("shared_lifeline", Attribute.MAX_HEALTH);
	}

	@Override
	public void onStart() {
		State state = loadState(State.class);
		if (state != null && state.health() != null)
			health = state.health();
		lethalHit = health <= 0;
		syncHealth();
		taskId = repeat(1, 1, this::syncHealth);
	}

	@Override
	public void onStop() {
		saveState(new State(lethalHit ? 0 : health));
		onReset();
	}

	@Override
	public void onReset() {
		Tasks.cancel(taskId);
		lastSyncedHealth.clear();
		super.onReset();
	}

	private void syncHealth() {
		var online = Christmas26.get().getOnlinePlayers().get();
		var players = online.stream().filter(this::isParticipating).toList();
		for (Player player : online) {
			if (!isParticipating(player))
				clear(player);
		}
		if (players.isEmpty()) {
			lastSyncedHealth.clear();
			return;
		}

		double change = 0;
		for (Player player : players) {
			double current = player.getHealth();
			double previous = lastSyncedHealth.getOrDefault(player.getUniqueId(), current);
			change += current - Math.min(previous, player.getMaxHealth());
			if (Math.abs(player.getMaxHealth() - MAX_HEALTH) > 1e-6) {
				setModifier(player, Attribute.MAX_HEALTH, 0, Operation.MULTIPLY_SCALAR_1);
				setModifier(player, Attribute.MAX_HEALTH, MAX_HEALTH / player.getMaxHealth() - 1, Operation.MULTIPLY_SCALAR_1);
			}
		}

		health = lethalHit ? 0 : Math.clamp(health + change, 0, MAX_HEALTH);
		lastSyncedHealth.clear();
		for (Player player : players) {
			double target = Math.min(health, player.getMaxHealth());
			double current = player.getHealth();
			if (target < current - 1e-6)
				drainHealth(player, current - target, target);
			else if (target != current)
				player.setHealth(target);
			if (!player.isDead())
				lastSyncedHealth.put(player.getUniqueId(), player.getHealth());
		}
		if (health == 0) {
			health = MAX_HEALTH;
			lethalHit = false;
		}
	}

	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
	public void onDeath(PlayerDeathEvent event) {
		Double previous = lastSyncedHealth.get(event.getEntity().getUniqueId());
		if (!isActive() || previous == null) return;

		event.setReviveHealth(Math.min(1, previous));
		event.setCancelled(true);
		lethalHit = true;
	}

	@Override
	@EventHandler
	public void onWorldChange(PlayerChangedWorldEvent event) {
		super.onWorldChange(event);
		if (!isParticipating(event.getPlayer()))
			lastSyncedHealth.remove(event.getPlayer().getUniqueId());
	}

	@Override
	@EventHandler
	public void onQuit(PlayerQuitEvent event) {
		lastSyncedHealth.remove(event.getPlayer().getUniqueId());
		super.onQuit(event);
	}
}
