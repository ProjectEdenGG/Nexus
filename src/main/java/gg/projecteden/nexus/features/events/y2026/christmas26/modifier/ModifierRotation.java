package gg.projecteden.nexus.features.events.y2026.christmas26.modifier;

import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.models.WarningStage;
import gg.projecteden.nexus.models.christmas26.Christmas26UserService;
import gg.projecteden.nexus.utils.JsonBuilder;
import gg.projecteden.nexus.utils.RandomUtils;
import gg.projecteden.nexus.utils.Tasks;
import it.sauronsoftware.cron4j.Scheduler;
import lombok.RequiredArgsConstructor;
import org.bukkit.Sound;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.TimeZone;
import java.util.concurrent.ThreadLocalRandom;

@RequiredArgsConstructor
public class ModifierRotation {

	private static final Christmas26UserService SERVICE = new Christmas26UserService();
	private static final ZoneId ZONE = ZoneId.of("America/New_York");
	private static final int REPEAT_COOLDOWN_DAYS = 3;

	private Scheduler scheduler;

	public void start() {
		if (scheduler != null) return;

		scheduler = new Scheduler();
		scheduler.setTimeZone(TimeZone.getTimeZone(ZONE));
		schedule("45 11,23 * * *", () -> warn(WarningStage.FAR));
		schedule("50 11,23 * * *", () -> warn(WarningStage.NORMAL));
		schedule("55 11,23 * * *", () -> warn(WarningStage.CLOSE));
		schedule("0 0,12 * * *", this::enableRandomModifiers);
		schedule("0 11,23 * * *", this::disableModifiers);
		scheduler.start();
	}

	public void stop() {
		if (scheduler == null) return;

		scheduler.stop();
		scheduler = null;
	}

	private void schedule(String pattern, Runnable job) {
		Scheduler current = scheduler;
		current.schedule(pattern, () -> Tasks.sync(() -> {
			if (scheduler == current)
				job.run();
		}));
	}

	private void warn(WarningStage stage) {
		if (Christmas26.get().isEventActive())
			stage.announce();
	}

	private void enableRandomModifiers() {
		if (!Christmas26.get().isEventActive()) return;

		var user = SERVICE.get0();
		var active = user.getActiveModifiers();
		var lastRollDays = user.getModifierLastRollDays();
		long today = LocalDate.now(ZONE).toEpochDay();
		long latestEligibleRoll = today - REPEAT_COOLDOWN_DAYS;
		var candidates = new ArrayList<>(Arrays.stream(Christmas26Modifier.values())
			.filter(Christmas26Modifier::isEnabled)
			.filter(modifier -> !active.contains(modifier))
			.filter(modifier -> lastRollDays.getOrDefault(modifier, Long.MIN_VALUE) <= latestEligibleRoll)
			.toList());
		if (candidates.isEmpty()) return;

		var random = ThreadLocalRandom.current();
		Collections.shuffle(candidates, random);
		int count = candidates.size() >= 2 && RandomUtils.chanceOf(60) ? 2 : 1;
		var selected = candidates.subList(0, count);
		SERVICE.edit(user, data -> {
			data.getActiveModifiers().addAll(selected);
			selected.forEach(modifier -> data.getModifierLastRollDays().put(modifier, today));
		});
		selected.forEach(Christmas26Modifier::start);

		Scheduler current = scheduler;
		var first = new ModifierAnnouncement(selected.getFirst(), null, count == 1);
		if (count == 2) {
			var second = selected.getLast();
			first.getCompletion().thenRun(() -> {
				if (scheduler == current && SERVICE.get0().getActiveModifiers().contains(second))
					new ModifierAnnouncement(second, null);
			});
		}
	}

	private void disableModifiers() {
		var active = List.copyOf(SERVICE.get0().getActiveModifiers());
		if (active.isEmpty()) return;

		SERVICE.edit0(user -> user.getActiveModifiers().clear());
		active.stream().distinct().forEach(Christmas26Modifier::deactivate);

		JsonBuilder json = new JsonBuilder().line().next("&7&oThe chaos retreats for now...").line();
		Christmas26.get().getOnlinePlayers().forEach(player -> {
			json.send(player);
			player.playSound(player.getLocation().clone().add(0, 10, 0), Sound.ITEM_GOAT_HORN_SOUND_5, 3f, .7f);
		});
	}
}
