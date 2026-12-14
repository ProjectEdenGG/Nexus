package gg.projecteden.nexus.features.dialogue;

import gg.projecteden.nexus.features.resourcepack.models.files.FontFile.CustomCharacter;
import gg.projecteden.nexus.utils.PixelSpacing;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public record DialogueGlyph(Key font, String character, int width, int height, int ascent, int advance, Component component) {

	static DialogueGlyph read(Key font, CustomCharacter provider, Path texture) throws IOException {
		try (var input = Files.newInputStream(texture)) {
			var image = ImageIO.read(input);
			if (image == null)
				throw new IOException("Unreadable image");

			int height = provider.getHeight();
			float scale = (float) height / image.getHeight();
			int width = Math.round(image.getWidth() * scale);
			int[] chars = provider.getChar().codePoints().toArray();
			int cell = image.getWidth() / chars.length;
			if (image.getWidth() % chars.length != 0 || cell > 256 || image.getHeight() > 256)
				throw new IOException("Expected equal bitmap cells no larger than 256x256");

			// A wide panel is one row of glyphs. Undo each cell's trailing spacing before the next.
			var result = Component.text();
			int cursor = 0;
			for (int i = 0; i < chars.length; i++) {
				int next = Math.round(i * cell * scale);
				int step = advance(image.getSubimage(i * cell, 0, cell, image.getHeight()), scale);
				if (step == 0)
					continue;
				if (next != cursor)
					result.append(PixelSpacing.of(next - cursor));
				result.append(Component.text(Character.toString(chars[i])).font(font));
				cursor = next + step;
			}
			if (cursor == 0)
				throw new IOException("Fully transparent image");
			Component component = chars.length == 1 ? Component.text(provider.getChar()).font(font) : result.build();
			return new DialogueGlyph(font, provider.getChar(), width, height, provider.getAscent(), cursor, component);
		}
	}

	// Minecraft trims trailing transparent columns before scaling and adds one pixel of spacing.
	static int advance(BufferedImage image, float scale) {
		for (int x = image.getWidth() - 1; x >= 0; x--)
			for (int y = 0; y < image.getHeight(); y++)
				if ((image.getRGB(x, y) >>> 24) != 0)
					return Math.round((x + 1) * scale) + 1;
		return 0;
	}

}
