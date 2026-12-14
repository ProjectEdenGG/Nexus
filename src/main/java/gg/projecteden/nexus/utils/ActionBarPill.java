package gg.projecteden.nexus.utils;

import gg.projecteden.nexus.features.actionbar.ActionBars;
import gg.projecteden.nexus.features.resourcepack.ResourcePack;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

public final class ActionBarPill {
	public enum Side { LEFT, RIGHT }

	private static final Key FONT = Key.key("minecraft:pill");
	private static final int GAP = 3;
	private static final int MAX_LABEL_LENGTH = 10;
	// Saturn trims one transparent column from these glyphs. Restore the 5px advance.
	private static final String NARROW = "!'(),.:;>[]`|}";
	private final Side side;
	private final int priority;
	private final int width;
	private final Component compact;
	private final Component expanded;
	private final Component fallback;

	/** Short hotbar label, refreshed every two seconds by its owner. */
	public ActionBarPill(Side side, String label, TextColor color, String fallback) {
		this(side, label, color, fallback, 0);
	}

	/** Higher priorities sit closer to the hotbar. Equal priorities sort by source key. */
	public ActionBarPill(Side side, String label, TextColor color, String fallback, int priority) {
		this.priority = priority;
		this.fallback = Component.text(fallback, color);
		label = normalizeLabel(label);

		this.side = side;
		width = 10 + label.length() * 5;
		// The hotbar extends 91px from center, and the offhand slot extends 120px.
		compact = render(label, color, 95);
		expanded = render(label, color, 124);
	}

	private static String normalizeLabel(String label) {
		if (label == null || label.isBlank())
			return "?";

		var result = new StringBuilder();
		label.toUpperCase(Locale.ROOT).codePoints().limit(MAX_LABEL_LENGTH)
			.forEach(cp -> result.append(cp >= ' ' && cp <= '~' ? (char) cp : '?'));
		return result.toString().isBlank() ? "?" : result.toString();
	}

	private static String spacedLabel(String label) {
		var text = new StringBuilder();
		for (char c : label.toCharArray()) {
			text.append(c);
			if (NARROW.indexOf(c) >= 0)
				text.append('\uE004');
		}
		return text.toString();
	}

	private Component render(String label, TextColor color, int inset) {
		int left = side == Side.LEFT ? -inset - width : inset;
		var frame = Component.text().shadowColor(ShadowColor.none()).append(PixelSpacing.of(left));
		// Cancel the trailing pixel on each 5px slice with a -1 advance in the pill font.
		String background = "\uE000\uE003" + "\uE001\uE003".repeat(label.length()) + "\uE002\uE003";
		return frame.append(Component.text(background, color).font(FONT))
			.append(PixelSpacing.of(5 - width))
			.append(Component.text(spacedLabel(label), NamedTextColor.WHITE).font(FONT))
			.append(PixelSpacing.of(5 - left - width)).build();
	}

	public Component component(Side occupied) {
		return side == occupied ? expanded : compact;
	}

	public static Component stack(Map<String, ActionBarPill> pills, Side occupied) {
		var ordered = pills.entrySet().stream()
			.sorted(Comparator.<Map.Entry<String, ActionBarPill>>comparingInt(entry -> entry.getValue().priority)
				.reversed().thenComparing(Map.Entry::getKey))
			.toList();

		var frame = Component.text();
		int left = 0, right = 0;
		for (var entry : ordered) {
			var pill = entry.getValue();
			int shift = pill.side == Side.LEFT ? -left : right;
			if (Math.abs(shift) >= 2048)
				continue;
			if (shift != 0)
				frame.append(PixelSpacing.of(shift));
			frame.append(pill.component(occupied));
			if (shift != 0)
				frame.append(PixelSpacing.of(-shift));

			if (pill.side == Side.LEFT)
				left += pill.width + GAP;
			else
				right += pill.width + GAP;
		}
		return frame.build();
	}

	/** Register once for states that can change without a command or event. */
	public void watch(String key, Predicate<Player> enabled) {
		Map<UUID, Integer> refreshAt = new HashMap<>();
		Tasks.repeat(0, 5, () -> {
			int tick = Bukkit.getCurrentTick();
			refreshAt.keySet().removeIf(id -> Bukkit.getPlayer(id) == null);
			for (Player player : PlayerUtils.OnlinePlayers.getAll()) {
				UUID id = player.getUniqueId();
				if (!enabled.test(player)) {
					if (refreshAt.remove(id) != null)
						ActionBarUtils.clear(player, key);
				} else if (tick >= refreshAt.getOrDefault(id, tick)) {
					show(player, key);
					refreshAt.put(id, tick + 40);
				}
			}
		});
	}

	public void show(Player player, String key) {
		if (ResourcePack.isEnabledFor(player))
			ActionBars.showPill(player, key, this);
		else
			ActionBarUtils.sendActionBar(player, key, fallback, ActionBarUtils.Priority.LOW, 60, false, -1);
	}
}
