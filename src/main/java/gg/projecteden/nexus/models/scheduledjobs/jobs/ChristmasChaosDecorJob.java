package gg.projecteden.nexus.models.scheduledjobs.jobs;

import gg.projecteden.api.common.annotations.Async;
import gg.projecteden.api.mongodb.models.scheduledjobs.common.AbstractJob;
import gg.projecteden.api.mongodb.models.scheduledjobs.common.Schedule;
import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26;
import gg.projecteden.nexus.features.events.y2026.christmas26.challenges.Christmas26Challenge;
import gg.projecteden.nexus.features.events.y2026.christmas26.rewards.DecorReward;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.concurrent.CompletableFuture;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Schedule("0 */4 * * *")
@Async
public class ChristmasChaosDecorJob extends AbstractJob {
	@Override
	protected CompletableFuture<JobStatus> run() {
		if (!Christmas26.get().isEventActive()) return completed();
		if (!Christmas26.get().hasCompleted(Christmas26Challenge.EMERALDS)) return completed();

		((DecorReward) Christmas26Challenge.EMERALDS.getRewardListenerInstance()).changeStock(true);
		return completed();
	}
}
