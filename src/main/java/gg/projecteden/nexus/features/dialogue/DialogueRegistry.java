package gg.projecteden.nexus.features.dialogue;

import gg.projecteden.nexus.Nexus;
import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public final class DialogueRegistry {
	@Getter
	private static volatile DialogueRegistry current = new DialogueRegistry(Map.of(), Map.of(), Map.of(), Nexus::warn, DialogueText.DEFAULT);

	public enum ThemePart {
		BACKGROUND, NAMEPLATE, PROMPT, PROGRESS_EMPTY, PROGRESS_FILL, SHIFT
	}

	@Getter
	private final Map<String, Map<String, DialogueGlyph>> characters;
	@Getter
	private final Map<String, DialogueGlyph> borders;
	@Getter
	private final Map<String, Map<ThemePart, DialogueGlyph>> themes;
	private final Set<String> warnings = ConcurrentHashMap.newKeySet();
	private final Consumer<String> logger;
	@Getter
	private final DialogueText text;

	DialogueRegistry(Map<String, Map<String, DialogueGlyph>> characters, Map<String, DialogueGlyph> borders,
	                 Map<String, Map<ThemePart, DialogueGlyph>> themes, Consumer<String> logger, DialogueText text) {
		this.text = text;
		this.characters = snapshot(characters);
		this.borders = Map.copyOf(borders);
		this.themes = snapshot(themes);
		this.logger = logger;
	}

	private static <K> Map<String, Map<K, DialogueGlyph>> snapshot(Map<String, Map<K, DialogueGlyph>> source) {
		return source.entrySet().stream().collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, entry -> Map.copyOf(entry.getValue())));
	}

	public static void reload(Path minecraft) {
		try {
			current = new DialogueLoader(Nexus::warn).load(minecraft);
		} catch (Exception ex) {
			Nexus.warn("[Dialogue] Could not reload assets: " + ex.getMessage());
		}
	}

	public static void clear() {
		current = new DialogueRegistry(Map.of(), Map.of(), Map.of(), Nexus::warn, DialogueText.DEFAULT);
	}

	@Nullable
	public DialogueGlyph portrait(@Nullable String character, @Nullable String emotion) {
		if (character == null)
			return null;

		var emotions = characters.get(character);
		if (emotions == null) {
			warn("Unknown character '" + character + "'");
			return null;
		}

		String variant = emotion == null ? "default" : emotion;
		var glyph = emotions.get(variant);
		if (glyph == null)
			warn("Unknown emotion '" + variant + "' for '" + character + "'");
		return glyph;
	}

	@Nullable
	public DialogueGlyph border(@Nullable String border, String theme) {
		if (border == null)
			return borders.getOrDefault(theme, borders.get("default"));

		if (!borders.containsKey(border))
			warn("Unknown border '" + border + "'");
		return borders.getOrDefault(border, borders.get("default"));
	}

	@Nullable
	public DialogueGlyph theme(String theme, ThemePart part) {
		if (!themes.containsKey(theme))
			warn("Unknown theme '" + theme + "'");
		var glyph = themes.getOrDefault(theme, Map.of()).get(part);
		if (glyph == null)
			glyph = themes.getOrDefault("default", Map.of()).get(part);
		if (glyph == null)
			warn("Missing default theme asset " + part);
		return glyph;
	}

	private void warn(String message) {
		if (warnings.add(message))
			logger.accept("[Dialogue] " + message);
	}
}
