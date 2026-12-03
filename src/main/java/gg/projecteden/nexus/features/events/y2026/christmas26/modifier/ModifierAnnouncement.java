package gg.projecteden.nexus.features.events.y2026.christmas26.modifier;

import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26;
import gg.projecteden.nexus.utils.JsonBuilder;
import gg.projecteden.nexus.utils.Tasks;
import net.kyori.adventure.title.Title;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;

public class ModifierAnnouncement {

	private final Christmas26Modifier modifier;
	private final Predicate<Player> playerFilter;

	public ModifierAnnouncement(Christmas26Modifier modifier, Predicate<Player> playerFilter) {
		this.modifier = modifier;
		this.playerFilter = playerFilter;
		this.play();
	}

	private void play() {
		List<? extends Player> viewers = Christmas26.get().getOnlinePlayers().filter(p -> playerFilter == null || playerFilter.test(p)).get();

		if (viewers.isEmpty())
			return;

		String title = modifier.getTitle();
		String description = modifier.getDescription();
		int titleLength = title.codePointCount(0, title.length());
		int descriptionLength = description.codePointCount(0, description.length());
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
			int descriptionVisible = Math.clamp(currentFrame - titleLength - pauseFrames, 0, descriptionLength);

			int titleSplit = title.offsetByCodePoints(0, titleVisible);
			int descriptionSplit = description.offsetByCodePoints(0, descriptionVisible);

			JsonBuilder titleLine = new JsonBuilder("&c&l" + title.substring(0, titleSplit) + "&c&k&l" + title.substring(titleSplit));
			JsonBuilder descriptionLine = new JsonBuilder("&7" + description.substring(0, descriptionSplit) + "&7&k" + description.substring(descriptionSplit));

			Title announcement = Title.title(titleLine.asComponent(), descriptionLine.asComponent(), times);

			for (Player player : viewers)
				if (player.isOnline())
					player.showTitle(announcement);

			if (currentFrame >= titleLength + pauseFrames + descriptionLength)
				Tasks.cancel(taskId.get());
		}));
	}
}
