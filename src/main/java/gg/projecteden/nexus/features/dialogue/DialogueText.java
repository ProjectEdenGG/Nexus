package gg.projecteden.nexus.features.dialogue;

import gg.projecteden.nexus.features.resourcepack.models.files.FontFile;
import gg.projecteden.nexus.utils.StringUtils.DefaultFontInfo;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public record DialogueText(Map<Integer, Integer> advances) {
	static final DialogueText DEFAULT = new DialogueText(Map.of());

	// Name, prompt and all four rows share Saturn's ASCII atlas at the same scale.
	static DialogueText load(Path minecraft) throws IOException {
		var font = FontFile.of(minecraft.resolve("font/dialogue/line_1.json"));
		var atlas = font.getProviders().stream()
			.filter(provider -> "bitmap".equals(provider.getType())).findFirst().orElseThrow();
		var widths = new HashMap<Integer, Integer>();
		String file = atlas.getFile();
		if (!file.equals("minecraft:font/ascii.png") && !file.equals("minecraft:font/dialogue/ascii.png"))
			throw new IOException("Unexpected dialogue atlas " + file);
		try (var input = Files.newInputStream(minecraft.resolve("textures/" + file.substring("minecraft:".length())))) {
			var image = ImageIO.read(input);
			int height = image.getHeight() / atlas.getChars().size();
			float scale = (float) atlas.getHeight() / height;
			for (int row = 0; row < atlas.getChars().size(); row++) {
				int[] chars = atlas.getChars().get(row).codePoints().toArray();
				int width = image.getWidth() / chars.length;
				for (int column = 0; column < chars.length; column++) {
					if (chars[column] == 0)
						continue;
					var cell = image.getSubimage(column * width, row * height, width, height);
					widths.put(chars[column], DialogueGlyph.advance(cell, scale));
				}
			}
		}
		widths.put((int) ' ', 4);
		widths.put(0x200C, 0);
		return new DialogueText(Map.copyOf(widths));
	}

	private int advance(int codePoint) {
		Integer measured = advances.get(codePoint);
		return measured == null ? DefaultFontInfo.getDefaultFontInfo((char) codePoint).getLength() + 1 : measured;
	}

	public int width(String text) {
		return text.codePoints().map(this::advance).sum();
	}

	public List<String> wrap(String text, int maxWidth) {
		List<String> rows = new ArrayList<>();
		for (String paragraph : text.split("\\R", -1)) {
			String remaining = paragraph.strip();
			while (!remaining.isEmpty()) {
				int end = 0, space = -1, width = 0;
				while (end < remaining.length()) {
					int cp = remaining.codePointAt(end);
					if (cp == ' ')
						space = end;
					width += advance(cp);
					if (width > maxWidth)
						break;
					end += Character.charCount(cp);
				}
				if (end == remaining.length())
					break;
				if (end == 0)
					throw new IllegalArgumentException("A glyph exceeds the available text width");
				int split = space > 0 ? space : end;
				rows.add(remaining.substring(0, split).stripTrailing());
				remaining = remaining.substring(split).stripLeading();
			}
			rows.add(remaining);
		}
		return rows;
	}
}
