package gg.projecteden.nexus.features.events.y2026.christmas26.event;

import gg.projecteden.nexus.features.quests.tasks.common.IQuest;
import gg.projecteden.nexus.features.quests.tasks.common.IQuestTask;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

@Getter
public enum Christmas26Quests implements IQuest {
	;

	private final List<IQuestTask> tasks;

	Christmas26Quests(IQuestTask... tasks) {
		this.tasks = Arrays.asList(tasks);
	}
}
