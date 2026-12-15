package gg.projecteden.nexus.features.actionbar;

import com.destroystokyo.paper.event.server.ServerTickEndEvent;
import gg.projecteden.nexus.features.dialogue.DialogueRegistry;
import gg.projecteden.nexus.features.dialogue.DialogueText;
import gg.projecteden.nexus.framework.features.Feature;
import gg.projecteden.nexus.utils.ActionBarPill;
import gg.projecteden.nexus.utils.ActionBarPill.Side;
import gg.projecteden.nexus.utils.ActionBarUtils.Priority;
import gg.projecteden.nexus.utils.PixelSpacing;
import gg.projecteden.nexus.utils.Tasks;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.flattener.ComponentFlattener;
import net.kyori.adventure.text.flattener.FlattenerListener;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.MainHand;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class ActionBars extends Feature implements Listener {
	private static final Map<UUID, Display> displays = new HashMap<>();
	private static final int REFRESH = 40;

	public static void show(Player player, String key, Priority priority, Component text, long duration, boolean fade, int width) {
		show(player, key, priority, text, duration, fade, width, null);
	}

	public static void showPill(Player player, String key, ActionBarPill pill) {
		show(player, key, Priority.CONSTANT, pill.component(null), 60, false, 0, pill);
	}

	private static void show(Player player, String key, Priority priority, Component text, long duration, boolean fade, int width, ActionBarPill pill) {
		if (!Bukkit.isPrimaryThread()) {
			Tasks.sync(() -> show(player, key, priority, text, duration, fade, width, pill));
			return;
		}
		if (player == null || !player.isOnline())
			return;

		var display = displays.computeIfAbsent(player.getUniqueId(), ignored -> new Display());
		var previous = display.entries.remove(key);
		if (previous != null && previous.priority == Priority.CONSTANT)
			display.constantsChanged = true;
		if (text != null) {
			long lifetime = duration < 0 ? REFRESH : fade ? Math.max(duration, REFRESH) : duration + 1;
			display.entries.put(key, new Entry(priority, text, Bukkit.getCurrentTick() + lifetime, fade, width, pill));
			if (priority == Priority.CONSTANT)
				display.constantsChanged = true;
		}
	}

	@EventHandler
	public void onTick(ServerTickEndEvent event) {
		int tick = Bukkit.getCurrentTick();
		displays.entrySet().removeIf(entry -> {
			Player player = Bukkit.getPlayer(entry.getKey());
			if (player == null)
				return true;
			var display = entry.getValue();
			var frame = display.update(tick, player);
			if (frame != null)
				player.sendActionBar(frame);
			return display.entries.isEmpty();
		});
	}

	@EventHandler
	public void onQuit(PlayerQuitEvent event) {
		displays.remove(event.getPlayer().getUniqueId());
	}

	@Override
	public void onStop() {
		displays.clear();
	}

	record Entry(Priority priority, Component text, long expires, boolean fade, int width, ActionBarPill pill) {}

	/** Draw one text row around the current cursor and return to it, even for odd widths. */
	public static Component centeredLine(Component text) {
		int width = TextWidth.measure(text);
		int left = width / 2;
		return Component.empty().append(PixelSpacing.of(-left)).append(text).append(PixelSpacing.of(left - width));
	}

	// Saturn's dialogue atlas supplies the same glyph advances as ordinary chat text.
	static final class TextWidth implements FlattenerListener {
		private final DialogueText font = DialogueRegistry.getCurrent().getText();
		private final ArrayDeque<Boolean> bold = new ArrayDeque<>();
		private int width;

		static int measure(Component text) {
			var listener = new TextWidth();
			ComponentFlattener.basic().flatten(text, listener);
			return listener.width;
		}

		@Override
		public void pushStyle(Style style) {
			bold.push(switch (style.decoration(TextDecoration.BOLD)) {
				case TRUE -> true;
				case FALSE -> false;
				case NOT_SET -> Boolean.TRUE.equals(bold.peek());
			});
		}

		@Override
		public void popStyle(Style style) {
			bold.pop();
		}

		@Override
		public void component(String text) {
			width += font.width(text);
			// Bold spaces advance an extra pixel too, including trailing spaces before a color reset.
			if (Boolean.TRUE.equals(bold.peek()))
				width += (int) text.codePoints().filter(cp -> cp != 0x200C).count();
		}
	}

	static final class Display {
		final Map<String, Entry> entries = new LinkedHashMap<>();
		private Entry visible;
		private boolean constantsChanged;
		private int lastSent;

		private Side occupied;
		private Component widgets = Component.empty();

		private Component layoutWidgets() {
			var frame = Component.text();
			var pills = new HashMap<String, ActionBarPill>();
			entries.forEach((key, entry) -> {
				if (entry.pill != null)
					pills.put(key, entry.pill);
				else if (entry.priority == Priority.CONSTANT)
					frame.append(entry.text);
			});
			if (!pills.isEmpty())
				frame.append(ActionBarPill.stack(pills, occupied));
			return frame.build();
		}

		Component update(int tick, Player player) {
			boolean hasPill = false;
			Entry winner = null;
			boolean constants = false;
			var iterator = entries.values().iterator();
			while (iterator.hasNext()) {
				var entry = iterator.next();
				if (entry.expires <= tick) {
					iterator.remove();
					if (entry.priority == Priority.CONSTANT)
						constantsChanged = true;
				} else if (entry.priority == Priority.CONSTANT) {
					constants = true;
					hasPill |= entry.pill != null;
				} else if (winner == null || entry.priority.compareTo(winner.priority) >= 0)
					winner = entry;
			}

			if (hasPill) {
				Side side = null;
				if (!player.getInventory().getItemInOffHand().getType().isAir())
					side = player.getMainHand() == MainHand.RIGHT ? Side.LEFT : Side.RIGHT;
				constantsChanged |= occupied != side;
				occupied = side;
			}

			if (constantsChanged)
				widgets = layoutWidgets();

			boolean changed = constantsChanged || visible != winner;
			boolean fadeOut = !constantsChanged && visible != null && visible.fade && visible.expires <= tick;
			constantsChanged = false;
			visible = winner;
			if (entries.isEmpty())
				return changed && !fadeOut ? Component.space() : null;

			// Refresh once more 40 ticks before expiry so the client can fade naturally.
			if (!changed && tick - lastSent < REFRESH && (winner == null || winner.expires - tick != REFRESH))
				return null;
			lastSent = tick;
			if (!constants)
				return winner.text;

			// Minecraft centers the combined advance. Each constant starts and ends at screen center.
			int offset = 0;
			if (winner != null) {
				int width = winner.width < 0 ? TextWidth.measure(winner.text) : winner.width;
				offset = Math.min(width / 2, 2047);
			}
			var frame = Component.text();
			if (offset != 0)
				frame.append(PixelSpacing.of(offset));
			frame.append(widgets);
			if (offset != 0)
				frame.append(PixelSpacing.of(-offset));
			if (winner != null)
				frame.append(winner.text);
			return frame.build();
		}
	}
}
