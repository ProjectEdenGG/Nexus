package gg.projecteden.nexus.features.dialogue;

import lombok.Builder;
import lombok.Getter;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

@Getter
public final class Script {
	private final List<ScriptLine> lines;
	private final String theme;
	private final String border;
	private final int typingSpeed;
	private final TextColor color;
	private final boolean progressBar;
	private final Consumer<Player> onComplete;
	private final Consumer<Player> onCancel;

	@Builder
	private Script(List<ScriptLine> lines, String theme, String border, Integer typingSpeed, TextColor color,
	               Boolean progressBar, Consumer<Player> onComplete, Consumer<Player> onCancel) {
		if (lines == null || lines.isEmpty())
			throw new IllegalArgumentException("A dialogue script requires at least one line");
		if (typingSpeed != null && typingSpeed < 1)
			throw new IllegalArgumentException("Typing speed must be at least one tick per reveal step");

		this.lines = List.copyOf(lines);
		this.theme = Objects.requireNonNullElse(theme, "default");
		this.border = border;
		this.typingSpeed = Objects.requireNonNullElse(typingSpeed, 1);
		this.color = Objects.requireNonNullElse(color, NamedTextColor.WHITE);
		this.progressBar = Objects.requireNonNullElse(progressBar, true);
		this.onComplete = onComplete;
		this.onCancel = onCancel;
	}

	public static class ScriptBuilder {
		private final List<ScriptLine> lines = new ArrayList<>();

		public ScriptBuilder line(ScriptLine line) {
			lines.add(Objects.requireNonNull(line));
			return this;
		}

		public ScriptBuilder line(ScriptLine.ScriptLineBuilder line) {
			return line(line.build());
		}

		public ScriptBuilder line(String narration) {
			return line(ScriptLine.builder().text(narration));
		}

		public ScriptBuilder lines(List<ScriptLine> lines) {
			lines.forEach(this::line);
			return this;
		}
	}

	public void play(Player player) {
		Dialogue.play(player, this);
	}

	/** Resolve assets at playback time so reusable scripts pick up resource pack reloads. */
	public List<DialoguePage> pages(DialogueRegistry registry) {
		List<DialoguePage> pages = new ArrayList<>();
		for (int index = 0; index < lines.size(); index++) {
			ScriptLine line = lines.get(index);
			String theme = Objects.requireNonNullElse(line.getTheme(), this.theme);
			var portrait = registry.portrait(line.getCharacter(), line.getEmotion());
			String borderId = line.getBorder() == null ? border : line.getBorder();
			var frame = portrait == null ? null : registry.border(borderId, theme);
			var rows = registry.getText().wrap(line.getText(), DialogueRenderer.textWidth(portrait));
			for (int start = 0; start < rows.size(); start += DialogueRenderer.ROW_COUNT) {
				int end = Math.min(start + DialogueRenderer.ROW_COUNT, rows.size());
				pages.add(new DialoguePage(registry, line, index, start == 0, rows.subList(start, end),
					theme, portrait, frame, Objects.requireNonNullElse(line.getColor(), color),
					Objects.requireNonNullElse(line.getTypingSpeed(), typingSpeed),
					progressBar ? (index + 1.0) / lines.size() : null));
			}
		}
		return List.copyOf(pages);
	}
}
