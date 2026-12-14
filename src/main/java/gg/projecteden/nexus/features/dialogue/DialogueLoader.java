package gg.projecteden.nexus.features.dialogue;

import gg.projecteden.nexus.features.dialogue.DialogueRegistry.ThemePart;
import gg.projecteden.nexus.features.resourcepack.models.files.FontFile;
import gg.projecteden.nexus.features.resourcepack.models.files.FontFile.CustomCharacter;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.key.Key;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

@RequiredArgsConstructor
final class DialogueLoader {
	private final Consumer<String> logger;
	private final Map<String, Map<String, DialogueGlyph>> characters = new HashMap<>();
	private final Map<String, DialogueGlyph> borders = new HashMap<>();
	private final Map<String, Map<ThemePart, DialogueGlyph>> themes = new HashMap<>();
	private final Map<String, Path> textures = new HashMap<>();

	DialogueRegistry load(Path minecraft) throws IOException {
		Path root = minecraft.resolve("textures/" + DialogueFont.SOURCE);
		if (Files.isDirectory(root)) {
			try (var paths = Files.walk(root)) {
				paths.filter(Files::isRegularFile).filter(path -> path.toString().endsWith(".png"))
					.forEach(path -> textures.put(root.relativize(path).toString().replace('\\', '/'), path));
			}
		}

		Path fonts = minecraft.resolve("font/dialogue");
		if (Files.isDirectory(fonts) || !textures.isEmpty()) {
			for (DialogueFont font : DialogueFont.values())
				readFont(fonts, font);
			textures.keySet().forEach(file -> warn("Missing font provider for " + file));
		}

		DialogueText text = DialogueText.DEFAULT;
		if (Files.isRegularFile(fonts.resolve("line_1.json"))) {
			try {
				text = DialogueText.load(minecraft);
			} catch (Exception ex) {
				warn("Using default text widths: " + ex.getMessage());
			}
		}
		return new DialogueRegistry(characters, borders, themes, logger, text);
	}

	private void readFont(Path fonts, DialogueFont type) {
		String name = type.id;
		Path path = fonts.resolve(name + ".json");
		Key font = Key.key("minecraft:dialogue/" + name);
		Set<String> glyphs = new HashSet<>();
		try {
			for (CustomCharacter provider : FontFile.of(path).getProviders()) {
				if (provider == null || !"bitmap".equals(provider.getType()))
					continue;

				try {
					String file = provider.getFile();
					if (file.startsWith("minecraft:"))
						file = file.substring("minecraft:".length());
					boolean compiled = file.startsWith(DialogueFont.GENERATED);
					if (!compiled && !file.startsWith(DialogueFont.SOURCE))
						throw new IllegalArgumentException("Expected a dialogue texture");

					String id = file.substring(compiled ? DialogueFont.GENERATED.length() : DialogueFont.SOURCE.length());
					if (!type.matches(id))
						throw new IllegalArgumentException("Unexpected texture path for " + name);
					Path texture = textures.remove(id);
					if (compiled && texture != null)
						texture = fonts.getParent().getParent().resolve("textures").resolve(file);
					if (texture == null)
						throw new IllegalArgumentException("Missing or duplicate texture");

					if (provider.getChars() == null || provider.getChars().size() != 1 || provider.getChar() == null ||
						provider.getChar().isEmpty() || !provider.getChar().codePoints().allMatch(cp -> glyphs.add(Character.toString(cp))))
						throw new IllegalArgumentException("Expected one row of unique glyphs");
					if (provider.getHeight() <= 0 || provider.getAscent() > provider.getHeight())
						throw new IllegalArgumentException("Invalid height or ascent");

					register(type, id.substring(0, id.length() - 4), DialogueGlyph.read(font, provider, texture));
				} catch (Exception ex) {
					warn(font + " (" + provider.getFile() + "): " + ex.getMessage());
				}
			}
		} catch (Exception ex) {
			warn("Could not read " + path + ": " + ex.getMessage());
		}
	}

	private void register(DialogueFont font, String id, DialogueGlyph glyph) {
		if (font == DialogueFont.BORDERS) {
			borders.put(id.substring("borders/".length()), glyph);
			return;
		}

		String key = id.substring(id.indexOf('/') + 1, id.lastIndexOf('/'));
		if (font == DialogueFont.CHARACTERS)
			characters.computeIfAbsent(key, ignored -> new HashMap<>()).put(id.substring(id.lastIndexOf('/') + 1), glyph);
		else
			themes.computeIfAbsent(key, ignored -> new EnumMap<>(ThemePart.class)).put(font.part, glyph);
	}

	private void warn(String message) {
		logger.accept("[Dialogue] " + message);
	}
}
