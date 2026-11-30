package gg.projecteden.nexus.features.events.y2026.christmas26.event;

import gg.projecteden.nexus.features.quests.interactable.InteractableNPC;
import lombok.AllArgsConstructor;
import lombok.Getter;
import net.citizensnpcs.api.npc.NPC;

import java.util.function.Predicate;

@Getter
@AllArgsConstructor
public enum Christmas26NPCs implements InteractableNPC {
	;

	private final String name;
	private final int npcId;
	private final Predicate<NPC> predicate;
}
