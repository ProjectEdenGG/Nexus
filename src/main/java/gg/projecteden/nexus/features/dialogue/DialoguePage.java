package gg.projecteden.nexus.features.dialogue;

import gg.projecteden.nexus.utils.SoundBuilder;
import net.kyori.adventure.text.format.TextColor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public record DialoguePage(DialogueRegistry registry, ScriptLine line, int lineIndex, boolean firstPageOfLine,
                           List<String> rows, String theme, @Nullable DialogueGlyph portrait, @Nullable DialogueGlyph border,
                           TextColor color, int typingSpeed, @Nullable Double progress) {
	public DialoguePage {
		rows = List.copyOf(rows);
	}

	@Nullable
	public SoundBuilder startSound() {
		return firstPageOfLine ? line.getSound() : null;
	}
}
