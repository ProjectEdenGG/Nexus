package gg.projecteden.nexus.features.events.y2026.christmas26;

import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.Christmas26Modifier;
import gg.projecteden.nexus.features.listeners.events.PlayerChangingWorldEvent;
import gg.projecteden.nexus.models.christmas26.Christmas26User;
import gg.projecteden.nexus.models.christmas26.Christmas26UserService;
import gg.projecteden.nexus.utils.JsonBuilder;
import gg.projecteden.nexus.utils.Tasks;
import gg.projecteden.nexus.utils.worldgroup.WorldGroup;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.NotNull;
import tech.blastmc.holograms.api.events.HologramSpawnEvent;
import tech.blastmc.holograms.api.models.line.Offset;

import java.util.List;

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
		handleJoin(event.getPlayer(), true);
	}

	@EventHandler
	public void onJoinWorld(PlayerChangedWorldEvent event) {
		if (WorldGroup.of(event.getPlayer()) != WorldGroup.CHRISTMAS_26) return;
		handleJoin(event.getPlayer(), WorldGroup.of(event.getFrom()) != WorldGroup.CHRISTMAS_26);
	}

	public void handleJoin(Player player, boolean announceChaos) {
		Tasks.wait(5, () -> Christmas26.get().getSidebar().handleJoin(player));
		if (announceChaos)
			Tasks.wait(10, () -> sendModifierSummary(player));
	}

	public static void sendModifierSummary(Player player) {
		Christmas26User user = SERVICE.get0();
		if (user.getActiveModifiers().isEmpty()) return;

		JsonBuilder builder = new JsonBuilder().line().next("&6&lChaos").newline();
		for (Christmas26Modifier modifier : user.getActiveModifiers())
			builder.next(" &f- &c&l" + modifier.getTitle()).newline()
				.next("&7" + modifier.getDescription()).newline();

		builder.send(player);
	}

	public void handleQuit(@NotNull Player player) {
		Christmas26.get().getSidebar().handleQuit(player);
	}

	@EventHandler
	public void onHologramShow(HologramSpawnEvent event) {
		String id = event.getHologram().getId();
		if (id == null || !id.startsWith("christmas_chaos_") || id.equals("christmas_chaos_0")) return;

		var hasSeenCutscene = SERVICE.get0().getStage().getHasSeenCutscene();
		if (hasSeenCutscene == null || hasSeenCutscene.test(event.getPlayer())) return;

		event.setLines(List.of(
			"&6&lSanta is appeased for now",
			"&f&oNew donation goals will appear soon",
			Offset.of(1.5f)
		));
	}

}
