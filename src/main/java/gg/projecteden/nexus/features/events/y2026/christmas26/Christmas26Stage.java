package gg.projecteden.nexus.features.events.y2026.christmas26;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.bukkit.entity.Player;

import java.util.function.Predicate;

@Getter
@AllArgsConstructor
public enum Christmas26Stage {
	DONATIONS(p -> true),
	SANTAS_LETTER(p -> Christmas26.get().getUserService().get(p).isSeenSantasLetterCutscene()),
	SANTAS_ARRIVAL(null),
	AFTERMATH(null),
	COMPLETE(null);

	private Predicate<Player> hasSeenCutscene;
}
