package gg.projecteden.nexus.utils;

import gg.projecteden.api.common.utils.TimeUtils.TickTime;
import gg.projecteden.nexus.features.actionbar.ActionBars;
import gg.projecteden.nexus.utils.PlayerUtils.OnlinePlayers;
import gg.projecteden.parchment.HasPlayer;
import lombok.AllArgsConstructor;
import lombok.Data;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;
import org.bukkit.entity.Player;

import java.util.List;

public class ActionBarUtils {

	// Higher priorities win. CONSTANT widgets must return the cursor to center.
	public enum Priority { LOW, NORMAL, HIGH, CONSTANT }

	public static void sendActionBar(HasPlayer player, String text, Priority priority) {
		sendActionBar(player, new JsonBuilder(text), priority);
	}

	public static void sendActionBar(HasPlayer player, ComponentLike text, Priority priority) {
		sendActionBar(player, priority.name(), text, priority, -1, true, -1);
	}

	/** Replaces this source only. Use a negative width for ordinary text, or supply the exact font advance. */
	public static void sendActionBar(HasPlayer player, String key, ComponentLike text, Priority priority, long duration, boolean fade, int width) {
		if (player != null)
			ActionBars.show(player.getPlayer(), key, priority, text.asComponent(), duration, fade, width);
	}

	public static void clear(HasPlayer player, String key) {
		if (player != null)
			ActionBars.show(player.getPlayer(), key, Priority.NORMAL, null, 0, false, 0);
	}

	// One player

	public static void sendActionBar(final HasPlayer player, ActionBar actionBar) {
		sendActionBar(player, actionBar.getText(), actionBar.getDuration(), actionBar.isFade());
	}

	public static void sendActionBar(final HasPlayer player, final String message) {
		sendActionBar(player, StringUtils.colorize(message), -1);
	}

	public static void sendActionBar(final HasPlayer player, final ComponentLike component) {
		sendActionBar(player, component, -1);
	}

	public static void sendActionBar(final Player player, Component component) {
		sendActionBar(player, new JsonBuilder(component), -1);
	}

	public static void sendActionBar(final HasPlayer player, final String message, TickTime duration) {
		sendActionBar(player, message, duration.get(), true);
	}

	public static void sendActionBar(final HasPlayer player, final String message, long duration) {
		sendActionBar(player, message, duration, true);
	}

	public static void sendActionBar(final HasPlayer player, final ComponentLike component, TickTime duration) {
		sendActionBar(player, component, duration.get(), true);
	}

	public static void sendActionBar(final HasPlayer player, final ComponentLike component, long duration) {
		sendActionBar(player, component, duration, true);
	}

	public static void sendActionBar(final HasPlayer player, final String message, TickTime duration, boolean fade) {
		sendActionBar(player, new JsonBuilder(message), duration.get(), fade);
	}

	public static void sendActionBar(final HasPlayer player, final String message, long duration, boolean fade) {
		sendActionBar(player, new JsonBuilder(message), duration, fade);
	}

	public static void sendActionBar(final HasPlayer player, final ComponentLike component, TickTime duration, boolean fade) {
		sendActionBar(player, component, duration.get(), fade);
	}

	public static void sendActionBar(final HasPlayer player, final ComponentLike component, long duration, boolean fade) {
		sendActionBar(player, Priority.NORMAL.name(), component, Priority.NORMAL, duration, fade, -1);
	}

	// List of players

	public static void sendActionBar(final List<? extends HasPlayer> players, ActionBar actionBar) {
		for (HasPlayer player : players)
			sendActionBar(player, actionBar.getText(), actionBar.getDuration(), actionBar.isFade());
	}

	public static void sendActionBar(final List<? extends HasPlayer> players, String message) {
		sendActionBar(players, message, -1);
	}

	public static void sendActionBar(final List<? extends HasPlayer> players, String message, long duration) {
		sendActionBar(players, message, duration, true);
	}

	public static void sendActionBar(final List<? extends HasPlayer> players, String message, long duration, boolean fade) {
		for (HasPlayer player : players)
			sendActionBar(player, message, duration, fade);
	}

	// All players

	public static void sendActionBarToAllPlayers(ActionBar actionBar) {
		for (Player player : OnlinePlayers.getAll())
			sendActionBar(player, actionBar.getText(), actionBar.getDuration(), actionBar.isFade());
	}

	public static void sendActionBarToAllPlayers(String message) {
		sendActionBarToAllPlayers(message, -1);
	}

	public static void sendActionBarToAllPlayers(String message, long duration) {
		sendActionBarToAllPlayers(message, duration, true);
	}

	public static void sendActionBarToAllPlayers(String message, long duration, boolean fade) {
		for (Player player : OnlinePlayers.getAll())
			sendActionBar(player, message, duration, fade);
	}

	@Data
	@AllArgsConstructor
	public static class ActionBar {
		private String text;
		private long duration;
		private boolean fade;
	}
}
