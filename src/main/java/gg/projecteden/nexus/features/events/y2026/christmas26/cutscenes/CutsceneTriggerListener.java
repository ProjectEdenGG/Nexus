package gg.projecteden.nexus.features.events.y2026.christmas26.cutscenes;

import gg.projecteden.nexus.features.dialogue.Dialogue;
import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26;
import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26Stage;
import gg.projecteden.nexus.features.regionapi.MovementType;
import gg.projecteden.nexus.features.regionapi.events.player.PlayerEnteredRegionEvent;
import gg.projecteden.nexus.utils.PlayerUtils.Dev;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class CutsceneTriggerListener implements Listener {

	@EventHandler
	public void onEnterRegion(PlayerEnteredRegionEvent event) {
		if (!event.getRegion().getId().equals("christmas_tree")) return;
		if (event.getMovementType() != MovementType.MOVE) return;

		var overworld = Christmas26.get().getOverworld();
		if (event.getNewLocation().getWorld() != overworld) return;
		if (event.getPlayer().getWorld() != overworld) return;

		trigger(event.getPlayer());
	}

	private void trigger(Player player) {
		if (Dialogue.isActive(player)) return;

		var stage = Christmas26.get().getUserService().get0().getStage();
		if (stage == Christmas26Stage.SANTAS_LETTER && !stage.getHasSeenCutscene().test(player))
			SantasLetterCutscene.play(player);
	}

}
