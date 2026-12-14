package gg.projecteden.nexus.features.dialogue;

import gg.projecteden.nexus.Nexus;
import gg.projecteden.nexus.features.resourcepack.models.files.FontFile;
import gg.projecteden.nexus.utils.ImageUtils;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import static gg.projecteden.nexus.features.dialogue.DialogueFont.*;

public final class DialogueFontGenerator {
	private final Path textures;
	private final Path fonts;
	private final Consumer<String> warn;
	private final Map<DialogueFont, Set<String>> assets = new EnumMap<>(DialogueFont.class);

	DialogueFontGenerator(Path saturn, Consumer<String> warn) {
		Path minecraft = saturn.resolve("assets/minecraft");
		textures = minecraft.resolve("textures");
		fonts = minecraft.resolve("font/dialogue");
		this.warn = warn;
	}

	public static void generate(Path saturn) throws IOException {
		new DialogueFontGenerator(saturn, Nexus::warn).generate();
	}

	void generate() throws IOException {
		Path source = textures.resolve(SOURCE);
		if (!Files.isDirectory(source)) {
			warn.accept("[Dialogue] Missing " + source + ", skipping generation");
			return;
		}

		Files.createDirectories(fonts);
		for (var font : values())
			assets.put(font, new TreeSet<>());

		var ascii = ImageIO.read(textures.resolve("font/ascii.png").toFile());
		if (ascii == null || ascii.getWidth() != 256 || ascii.getHeight() != 256)
			throw new IOException("Expected a 256x256 dialogue ASCII atlas");
		writeSheet("ascii.png", ascii, 16, 128, 0);

		try (var files = Files.walk(source)) {
			for (Path path : files.filter(Files::isRegularFile).toList()) {
				String id = source.relativize(path).toString().replace('\\', '/');
				if (id.endsWith(".png"))
					addTexture(id, path);
			}
		}

		for (var font : values())
			writeFont(font);
	}

	private void addTexture(String id, Path path) throws IOException {
		var font = Arrays.stream(values()).filter(type -> type.matches(id)).findFirst().orElse(null);
		if (font == null || !id.matches("[a-z0-9_./-]+") || id.endsWith("/.png")) {
			warn.accept("[Dialogue] Unknown texture path " + id);
			return;
		}

		BufferedImage image;
		try {
			image = ImageIO.read(path.toFile());
		} catch (javax.imageio.IIOException ex) {
			warn.accept("[Dialogue] Cannot decode " + id + ": " + ex.getMessage());
			return;
		}
		if (image == null || image.getWidth() != font.width || image.getHeight() != font.height) {
			warn.accept("[Dialogue] Skipping " + id + ", expected " + font.width + "x" + font.height);
			return;
		}
		if (DialogueGlyph.advance(image, 0.5f) == 0) {
			warn.accept("[Dialogue] Skipping blank texture " + id);
			return;
		}

		if (font.padded())
			writeSheet(id, image, 1, font.fontHeight() * 2, font == CHARACTERS ? 1 : 0);
		assets.get(font).add(id);
	}

	// Taller cells allow higher ascents. The portrait inset centers the 9 px frame at 2x scale.
	private void writeSheet(String id, BufferedImage image, int rows, int cellHeight, int inset) throws IOException {
		int width = image.getWidth();
		int height = image.getHeight() / rows;
		var sheet = new BufferedImage(width + 2 * inset, rows * cellHeight, BufferedImage.TYPE_INT_ARGB);
		for (int row = 0; row < rows; row++)
			sheet.setRGB(inset, row * cellHeight + inset, width, height,
				image.getRGB(0, row * height, width, height, null, 0, width), 0, width);
		Path output = textures.resolve(GENERATED).resolve(id);
		Files.createDirectories(output.getParent());
		ImageUtils.write(sheet, output.toFile());
	}

	private void writeFont(DialogueFont font) throws IOException {
		Path path = fonts.resolve(font.id + ".json");
		var assignments = new LinkedHashMap<String, String>();
		Set<Integer> used = new HashSet<>();
		Set<String> obsolete = new HashSet<>();
		String prefix = "minecraft:" + (font.padded() ? GENERATED : SOURCE);

		// Reserve surviving assignments before allocating any new glyphs, even for earlier-sorting files.
		if (Files.exists(path)) {
			for (var provider : FontFile.of(path).getProviders()) {
				String file = provider.getFile();
				if (file == null || !file.startsWith(prefix))
					continue;
				String id = file.substring(prefix.length());
				if (!assets.get(font).contains(id)) {
					if (font.padded() && font.matches(id) && id.endsWith(".png"))
						obsolete.add(id);
					continue;
				}
				if (provider.getChars() == null || provider.getChars().size() != 1 || assignments.containsKey(id))
					continue;
				String row = provider.getChar();
				if (row != null && row.matches("[\\uE000-\\uF8FF]+") && row.length() == font.columns()
					&& row.codePoints().distinct().count() == font.columns() && row.codePoints().noneMatch(used::contains)) {
					assignments.put(id, row);
					row.codePoints().forEach(used::add);
				}
			}
		}

		int next = 0xE000;
		for (String id : assets.get(font)) {
			if (assignments.containsKey(id))
				continue;
			StringBuilder row = new StringBuilder();
			for (int i = 0; i < font.columns(); i++) {
				while (used.contains(next))
					next++;
				if (next > 0xF8FF)
					throw new IOException("No private-use glyphs left in " + path);
				row.appendCodePoint(next++);
			}
			assignments.put(id, row.toString());
		}

		String providers = assignments.entrySet().stream().map(entry -> {
			String codes = entry.getValue().chars().mapToObj(code -> "\\u%04X".formatted(code)).collect(Collectors.joining());
			return """
				    {
				      "type": "bitmap",
				      "file": "%s",
				      "height": %d,
				      "ascent": %d,
				      "chars": ["%s"]
				    }""".formatted(prefix + entry.getKey(), font.fontHeight(), font.ascent, codes);
		}).collect(Collectors.joining(",\n")).indent(4).stripTrailing();
		Files.writeString(path, "{\n  \"providers\": [\n" + providers + "\n  ]\n}\n");
		// Only remove generated files previously owned by this font, never paths taken directly from JSON.
		Path output = textures.resolve(GENERATED);
		if (!obsolete.isEmpty() && Files.isDirectory(output)) {
			try (var paths = Files.walk(output)) {
				for (Path file : paths.filter(Files::isRegularFile).toList())
					if (obsolete.contains(output.relativize(file).toString().replace('\\', '/')))
						Files.delete(file);
			}
		}
	}
}
