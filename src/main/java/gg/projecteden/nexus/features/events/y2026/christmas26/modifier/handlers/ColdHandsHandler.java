package gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers;

import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.models.ModifierListener;
import gg.projecteden.nexus.utils.Tasks;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageEvent;

import java.time.Duration;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class ColdHandsHandler extends ModifierListener {

	private record State(Map<UUID, Long> cooldowns, Set<UUID> pending) { }

	private static final long COOLDOWN = Duration.ofSeconds(30).toMillis();
	private final Map<UUID, Long> cooldowns = new HashMap<>();
	private final Set<UUID> pending = new HashSet<>();

	@Override
	public void onStart() {
		State state = loadState(State.class);
		if (state == null) return;

		cooldowns.putAll(state.cooldowns());
		pending.addAll(state.pending());
		if (!pending.isEmpty())
			Tasks.wait(1, () -> Set.copyOf(pending).forEach(this::shuffle));
	}

	@Override
	public void onStop() {
		cooldowns.values().removeIf(expiry -> expiry <= System.currentTimeMillis());
		saveState(new State(cooldowns, pending));
	}

	@Override
	public void onReset() {
		cooldowns.clear();
		pending.clear();
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onDamage(EntityDamageEvent event) {
		if (!(event.getEntity() instanceof Player player) || !appliesTo(player) || event.getFinalDamage() <= 0) return;

		long now = System.currentTimeMillis();
		if (now < cooldowns.getOrDefault(player.getUniqueId(), 0L)) return;

		UUID id = player.getUniqueId();
		cooldowns.put(id, now + COOLDOWN);
		pending.add(id);
		Tasks.wait(1, () -> shuffle(id));
	}

	private void shuffle(UUID id) {
		if (!pending.remove(id)) return;

		Player player = Bukkit.getPlayer(id);
		if (player == null || !appliesTo(player)) return;

		var inventory = player.getInventory();
		var items = inventory.getStorageContents();
		Collections.shuffle(Arrays.asList(items));
		inventory.setStorageContents(items);
	}
}
