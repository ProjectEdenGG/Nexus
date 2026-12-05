package gg.projecteden.nexus.features.events.y2026.christmas26.modifier.models;

import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26;
import gg.projecteden.nexus.utils.JsonBuilder;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.bukkit.Sound;

@Getter
@AllArgsConstructor
public enum WarningStage {
	FAR("The horns of chaos echo in the distance..."),
	NORMAL("The horns of chaos draw closer..."),
	CLOSE("The horns of chaos are approaching...");

	String message;

	public void announce() {
		JsonBuilder json = new JsonBuilder().line().next("&7&o" + getMessage()).line();
		Christmas26.get().getOnlinePlayers().forEach(player -> {
			json.send(player);
			player.playSound(player.getLocation().clone().add(0, 10, 0), Sound.ITEM_GOAT_HORN_SOUND_5, 3f, .6f);
		});
	}
}
