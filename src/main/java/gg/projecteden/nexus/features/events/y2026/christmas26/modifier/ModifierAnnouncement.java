package gg.projecteden.nexus.features.events.y2026.christmas26.modifier;

import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26;
import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26Listener;
import gg.projecteden.nexus.utils.JsonBuilder;
import gg.projecteden.nexus.utils.Tasks;
import gg.projecteden.nexus.utils.worldgroup.WorldGroup;
import lombok.Getter;
import net.kyori.adventure.title.Title;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;

public class ModifierAnnouncement {

	private final Christmas26Modifier modifier;
	private final Predicate<Player> playerFilter;
	@Getter
	private final CompletableFuture<Void> completion = new CompletableFuture<>();

	public ModifierAnnouncement(Christmas26Modifier modifier, Predicate<Player> playerFilter) {
		this(modifier, playerFilter, true);
	}

	ModifierAnnouncement(Christmas26Modifier modifier, Predicate<Player> playerFilter, boolean sendSummary) {
		this.modifier = modifier;
		this.playerFilter = playerFilter;
		this.play(sendSummary);
	}

	private void play(boolean sendSummary) {
		List<? extends Player> viewers = Christmas26.get().getOnlinePlayers().filter(p -> playerFilter == null || playerFilter.test(p)).get();

		if (viewers.isEmpty()) {
			completion.complete(null);
			return;
		}

		String title = modifier.getTitle();
		String subtitle = modifier.getSubtitle();
		int titleLength = title.codePointCount(0, title.length());
		int subtitleLength = subtitle.codePointCount(0, subtitle.length());
		int pauseFrames = 5;

		Title.Times times = Title.Times.times(Duration.ZERO, Duration.ofSeconds(2), Duration.ofMillis(500));

		AtomicInteger frame = new AtomicInteger(-10);
		AtomicInteger taskId = new AtomicInteger();

		viewers.forEach(player -> {
			player.playSound(player.getEyeLocation(), Sound.ENTITY_ENDER_DRAGON_DEATH, .3f, .7f);
			player.playSound(player.getEyeLocation(), Sound.ITEM_GOAT_HORN_SOUND_5, .7f, .9f);
		});

		taskId.set(Tasks.repeat(0L, 2L, () -> {
			int currentFrame = frame.getAndIncrement();
			int titleVisible = Math.clamp(currentFrame, 0, titleLength);
			int subtitleVisible = Math.clamp(currentFrame - titleLength - pauseFrames, 0, subtitleLength);

			int titleSplit = title.offsetByCodePoints(0, titleVisible);
			int subtitleSplit = subtitle.offsetByCodePoints(0, subtitleVisible);

			JsonBuilder titleLine = new JsonBuilder("&c&l" + title.substring(0, titleSplit) + "&c&k&l" + title.substring(titleSplit));
			JsonBuilder subtitleLine = new JsonBuilder("&7" + subtitle.substring(0, subtitleSplit) + "&7&k" + subtitle.substring(subtitleSplit));

			Title announcement = Title.title(titleLine.asComponent(), subtitleLine.asComponent(), times);

			for (Player player : viewers)
				if (player.isOnline())
					player.showTitle(announcement);

			if (currentFrame >= titleLength + pauseFrames + subtitleLength) {
				Tasks.cancel(taskId.get());
				long displayTicks = times.stay().plus(times.fadeOut()).toMillis() / 50;
				Tasks.wait(displayTicks, () -> {
					if (sendSummary)
						viewers.stream()
							.filter(player -> player.isOnline() && WorldGroup.of(player) == WorldGroup.CHRISTMAS_26)
							.forEach(Christmas26Listener::sendModifierSummary);
					completion.complete(null);
				});
			}
		}));
	}
}
