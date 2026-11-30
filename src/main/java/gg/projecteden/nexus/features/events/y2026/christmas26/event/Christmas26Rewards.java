package gg.projecteden.nexus.features.events.y2026.christmas26.event;

import gg.projecteden.nexus.features.quests.QuestReward;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.UUID;
import java.util.function.BiConsumer;

@Getter
@AllArgsConstructor
public enum Christmas26Rewards implements QuestReward {
	;

	private final BiConsumer<UUID, Integer> consumer;
}
