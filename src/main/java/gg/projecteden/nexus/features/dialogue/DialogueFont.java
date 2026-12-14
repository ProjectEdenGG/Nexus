package gg.projecteden.nexus.features.dialogue;

import gg.projecteden.nexus.features.dialogue.DialogueRegistry.ThemePart;

import java.util.Locale;

import static gg.projecteden.nexus.features.dialogue.DialogueRegistry.ThemePart.*;

// Source dimensions are in artwork pixels. Ascent is in GUI pixels.
enum DialogueFont {
	CHARACTERS("characters", null, 108, 126, 60),
	BORDERS("borders", null, 190, 208, 80),
	BACKGROUNDS("backgrounds", BACKGROUND, 576, 192, 76),
	NAMEPLATES("nameplates", NAMEPLATE, 256, 96, 84),
	PROMPTS("prompts", PROMPT, 448, 92, 10),
	TRACK("progress_empty", PROGRESS_EMPTY, 384, 4, -4),
	FILL("progress_fill", PROGRESS_FILL, 2, 4, -4),
	KEYS("keys", SHIFT, 56, 20, -7);

	static final String SOURCE = "projecteden/dialogue/";
	static final String GENERATED = "font/dialogue/";
	final String id;
	final ThemePart part;
	final int width;
	final int height;
	final int ascent;

	DialogueFont(String id, ThemePart part, int width, int height, int ascent) {
		this.id = id;
		this.part = part;
		this.width = width;
		this.height = height;
		this.ascent = ascent;
	}

	boolean matches(String path) {
		if (part == null)
			return path.startsWith(id + "/") && (this == BORDERS || path.lastIndexOf('/') > id.length());
		return path.startsWith("themes/") && path.lastIndexOf('/') > "themes".length()
			&& path.endsWith("/" + part.name().toLowerCase(Locale.ROOT) + ".png");
	}

	boolean padded() {
		return this == CHARACTERS || this == NAMEPLATES;
	}

	int fontHeight() {
		return switch (this) {
			case CHARACTERS -> 64;
			case NAMEPLATES -> 84;
			default -> height / 2;
		};
	}

	int columns() {
		int count = 1;
		while (width % count != 0 || width / count > 256)
			count++;
		return count;
	}
}
