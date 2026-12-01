package gg.projecteden.nexus.features.events.y2026.christmas26.sidebar;

import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26;
import gg.projecteden.parchment.sidebar.Sidebar;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;

public class Christmas26Sidebar {

	public static final int UPDATE_TICK_INTERVAL = 4;
	private final Map<Player, Christmas25SidebarLayout> sidebars = new HashMap<>();

	public Christmas25SidebarLayout createSidebar(Player player) {
		return new Christmas25SidebarLayout(player);
	}


	public void update() {
		Christmas26.get().getOnlinePlayers().forEach(player ->
			sidebars.computeIfAbsent(player, $ -> createSidebar(player)));

		sidebars.forEach(((player, layout) ->
			layout.refresh()));
	}

	public void handleJoin(Player player) {
		sidebars.put(player, createSidebar(player));

		Christmas25SidebarLayout layout = sidebars.get(player);
		Sidebar.get(player).applyLayout(layout);
		layout.start();

		update();
	}

	public void handleQuit(Player player) {
		Christmas25SidebarLayout layout = sidebars.remove(player);
		if (layout != null)
			layout.stop();

		Sidebar.get(player).applyLayout(null);
		update();
	}

	public void handleEnd() {
		sidebars.forEach((player, scoreboard) ->
			Sidebar.get(player).applyLayout(null));
		sidebars.clear();
	}
}
