package gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers;

import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.models.ModifierListener;
import gg.projecteden.nexus.utils.Tasks;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SharedLifelineHandler extends ModifierListener {

	private record State(Map<UUID, Double> sharedHealth, double fraction, double lethalLoss, boolean initialized) { }

	private final Map<UUID, Double> sharedHealth = new HashMap<>();
	private double fraction = 1;
	private double lethalLoss;
	private boolean initialized;
	private boolean collapsing;
	private int taskId;

	@Override
	public void onStart() {
		State state = loadState(State.class);
		if (state != null) {
			sharedHealth.putAll(state.sharedHealth());
			fraction = state.fraction();
			lethalLoss = state.lethalLoss();
			initialized = state.initialized();
		}

		taskId = repeat(1, 1, this::syncHealth);
	}

	@Override
	public void onStop() {
		saveState(new State(sharedHealth, fraction, lethalLoss, initialized));
		Tasks.cancel(taskId);
		sharedHealth.clear();
	}

	@Override
	public void onReset() {
		Tasks.cancel(taskId);
		sharedHealth.clear();
	}

	@EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
	public void onDeath(PlayerDeathEvent event) {
		if (!isActive() || collapsing) return;

		var player = event.getEntity();
		var previous = sharedHealth.get(player.getUniqueId());
		if (previous == null) return;

		double reviveHealth = Math.min(1, previous);
		event.setReviveHealth(reviveHealth);
		event.setCancelled(true);
		lethalLoss += reviveHealth;
	}

	@EventHandler
	public void onWorldChange(PlayerChangedWorldEvent event) {
		if (!isParticipating(event.getPlayer()))
			sharedHealth.remove(event.getPlayer().getUniqueId());
	}

	@EventHandler
	public void onQuit(PlayerQuitEvent event) {
		sharedHealth.remove(event.getPlayer().getUniqueId());
	}

	private void syncHealth() {
		var players = Christmas26.get().getOnlinePlayers().get().stream().filter(this::isParticipating).toList();
		if (players.isEmpty()) return;

		double change = -lethalLoss;
		double current = 0;
		double maximum = 0;
		for (Player player : players) {
			double health = player.getHealth();
			double maxHealth = player.getMaxHealth();
			double previous = sharedHealth.getOrDefault(player.getUniqueId(), health);
			change += health - Math.min(previous, maxHealth);
			current += health;
			maximum += maxHealth;
		}

		fraction = initialized ? Math.clamp(fraction + change / maximum, 0, 1) : current / maximum;
		initialized = true;
		lethalLoss = 0;

		sharedHealth.clear();
		if (fraction <= 1e-6) {
			collapsing = true;
			players.forEach(player -> player.setHealth(0));
			collapsing = false;
			initialized = false;
			fraction = 1;
			return;
		}

		for (Player player : players) {
			double health = player.getMaxHealth() * fraction;
			player.setHealth(health);
			sharedHealth.put(player.getUniqueId(), player.getHealth());
		}
	}
}
