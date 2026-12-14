package gg.projecteden.nexus.features.dialogue;

import gg.projecteden.nexus.features.resourcepack.ResourcePack;
import gg.projecteden.nexus.framework.features.Feature;
import gg.projecteden.nexus.utils.ActionBarUtils;
import gg.projecteden.nexus.utils.Tasks;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class Dialogue extends Feature implements Listener {
	private static final Map<UUID, Playback> active = new HashMap<>();
	private static final Set<UUID> quitting = new HashSet<>();
	private static boolean stopping;

	@Override
	public void onStart() {
		stopping = false;
	}

	static void play(Player player, Script script) {
		if (!Bukkit.isPrimaryThread()) {
			Tasks.sync(() -> play(player, script));
			return;
		}
		start(player, script, script.pages(DialogueRegistry.getCurrent()));
	}

	static void preview(Player player, DialoguePage page) {
		start(player, null, List.of(page));
	}

	private static void start(Player player, Script script, List<DialoguePage> pages) {
		UUID id = player.getUniqueId();
		if (stopping || quitting.contains(id) || !player.isOnline())
			return;

		cancel(player);
		// A cancellation callback may have started a newer script.
		if (active.containsKey(id) || !player.isOnline())
			return;

		var session = new DialogueSession(pages, script == null, script == null || ResourcePack.isEnabledFor(player),
			(frame, width) -> ActionBarUtils.sendActionBar(player, "dialogue", frame, ActionBarUtils.Priority.HIGH, -1, false, width), sound -> sound.receiver(player).play());
		var registry = pages.getFirst().registry();
		int task = Tasks.repeat(1, 1, () -> {
			if (!player.isOnline() || registry != DialogueRegistry.getCurrent()) {
				cancel(player);
				return;
			}
			try {
				session.tick();
			} catch (RuntimeException ex) {
				cancel(player);
				throw ex;
			}
		});
		active.put(id, new Playback(player, script, session, task));
		try {
			session.start();
		} catch (RuntimeException ex) {
			cancel(player);
			throw ex;
		}
	}

	public static boolean isActive(Player player) {
		return active.containsKey(player.getUniqueId());
	}

	public static void cancel(Player player) {
		if (!Bukkit.isPrimaryThread()) {
			Tasks.sync(() -> cancel(player));
			return;
		}
		var playback = active.get(player.getUniqueId());
		if (playback != null)
			playback.end(false);
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onSneak(PlayerToggleSneakEvent event) {
		if (!event.isSneaking())
			return;
		var playback = active.get(event.getPlayer().getUniqueId());
		if (playback == null)
			return;
		try {
			if (playback.session.advance())
				playback.end(true);
		} catch (RuntimeException ex) {
			playback.end(false);
			throw ex;
		}
	}

	@EventHandler
	public void onQuit(PlayerQuitEvent event) {
		UUID id = event.getPlayer().getUniqueId();
		quitting.add(id);
		try {
			cancel(event.getPlayer());
		} finally {
			quitting.remove(id);
		}
	}

	@Override
	public void onStop() {
		stopping = true;
		for (var playback : List.copyOf(active.values())) {
			try {
				playback.end(false);
			} catch (RuntimeException ex) {
				ex.printStackTrace();
			}
		}
	}

	private record Playback(Player player, Script script, DialogueSession session, int task) {
		void end(boolean completed) {
			if (!active.remove(player.getUniqueId(), this))
				return;
			Tasks.cancel(task);
			if (player.isOnline() && !quitting.contains(player.getUniqueId()))
				ActionBarUtils.clear(player, "dialogue");
			if (script != null) {
				var callback = completed ? script.getOnComplete() : script.getOnCancel();
				if (callback != null)
					callback.accept(player);
			}
		}
	}
}
