package gg.projecteden.nexus.features.events.y2026.christmas26.event;

import gg.projecteden.nexus.features.quests.interactable.InteractableEntity;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.bukkit.entity.Entity;

import java.util.UUID;
import java.util.function.Predicate;

@Getter
@AllArgsConstructor
public enum Christmas26Entities implements InteractableEntity {
	;

	private final String name;
	private final UUID uuid;
	private final Predicate<Entity> predicate;
}
