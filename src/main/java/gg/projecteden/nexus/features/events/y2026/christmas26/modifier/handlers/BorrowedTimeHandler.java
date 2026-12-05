package gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers;

import gg.projecteden.api.common.utils.TimeUtils.TickTime;
import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.models.ModifierListener;
import gg.projecteden.nexus.utils.JsonBuilder;
import gg.projecteden.nexus.utils.Tasks;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerExpChangeEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class BorrowedTimeHandler extends ModifierListener {

	private record State(Map<UUID, Integer> seconds) { }

	private static final int MAX_SECONDS = 15 * 60;
	private static final int SECONDS_PER_XP = 5;
	private final Map<UUID, Integer> seconds = new HashMap<>();
	private int taskId;

	@Override
	public void onStart() {
		State state = loadState(State.class);
		if (state != null) {
			seconds.putAll(state.seconds());
		}

		taskId = repeat(TickTime.SECOND, TickTime.SECOND, () -> Christmas26.get().getOnlinePlayers().forEach(this::tick));
	}

	@Override
	public void onStop() {
		saveState(new State(seconds));
		Tasks.cancel(taskId);
		seconds.clear();
	}

	@Override
	public void onReset() {
		Tasks.cancel(taskId);
		seconds.clear();
	}

	@EventHandler(priority = EventPriority.MONITOR)
	public void onExperience(PlayerExpChangeEvent event) {
		var player = event.getPlayer();
		if (event.getAmount() <= 0 || !appliesTo(player)) return;

		int time = seconds.getOrDefault(player.getUniqueId(), MAX_SECONDS);
		seconds.put(player.getUniqueId(), (int) Math.min(MAX_SECONDS, time + (long) SECONDS_PER_XP * event.getAmount()));
	}

	private void tick(Player player) {
		if (!isParticipating(player)) return;

		int remaining = Math.max(0, seconds.getOrDefault(player.getUniqueId(), MAX_SECONDS) - 1);
		seconds.put(player.getUniqueId(), remaining);
		if (remaining == 0)
			drainHealth(player, 1, 0);

		if (remaining <= 60 || remaining % 60 == 0)
			player.sendActionBar(new JsonBuilder("&cBorrowed Time: " + "%d:%02d".formatted(remaining / 60, remaining % 60)));
	}
}
