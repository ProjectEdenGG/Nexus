package gg.projecteden.nexus.features.events.y2026.christmas26;

import gg.projecteden.nexus.features.listeners.events.PlayerChangingWorldEvent;
import gg.projecteden.nexus.models.christmas26.Christmas26UserService;
import gg.projecteden.nexus.utils.Tasks;
import gg.projecteden.nexus.utils.worldgroup.WorldGroup;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.NotNull;

public class Christmas26Listener implements Listener {

	private static final Christmas26UserService SERVICE = new Christmas26UserService();

	@EventHandler
	public void onQuit(PlayerQuitEvent event) {
		if (WorldGroup.of(event.getPlayer()) != WorldGroup.CHRISTMAS_26) return;
		SERVICE.edit(event.getPlayer(), user -> user.setLastLocation(event.getPlayer().getLocation()));
		handleQuit(event.getPlayer());
	}

	@EventHandler
	public void onWorldChange(PlayerChangingWorldEvent event) {
		if (WorldGroup.of(event.getPlayer()) != WorldGroup.CHRISTMAS_26) return;
		if (WorldGroup.of(event.getToWorld()) == WorldGroup.CHRISTMAS_26) return;
		SERVICE.edit(event.getPlayer(), user -> user.setLastLocation(event.getPlayer().getLocation()));
		handleQuit(event.getPlayer());
	}

	@EventHandler
	public void onJoin(PlayerJoinEvent event) {
		if (WorldGroup.of(event.getPlayer()) != WorldGroup.CHRISTMAS_26) return;
		handleJoin(event.getPlayer());
	}

	@EventHandler
	public void onJoinWorld(PlayerChangedWorldEvent event) {
		if (WorldGroup.of(event.getFrom()) == WorldGroup.CHRISTMAS_26) return;
		if (WorldGroup.of(event.getPlayer()) != WorldGroup.CHRISTMAS_26) return;
		handleJoin(event.getPlayer());
	}

	public void handleJoin(Player player) {
		Tasks.wait(5, () -> Christmas26.get().getSidebar().handleJoin(player));
	}

	public void handleQuit(@NotNull Player player) {
		Christmas26.get().getSidebar().handleQuit(player);
	}

}
