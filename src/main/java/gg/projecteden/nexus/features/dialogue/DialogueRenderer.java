package gg.projecteden.nexus.features.dialogue;

import gg.projecteden.nexus.features.resourcepack.models.font.CustomFont;
import gg.projecteden.nexus.utils.JsonBuilder;
import gg.projecteden.nexus.utils.PixelSpacing;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

import static gg.projecteden.nexus.features.dialogue.DialogueRegistry.ThemePart.*;
import static gg.projecteden.nexus.features.resourcepack.models.font.CustomFont.*;

public final class DialogueRenderer {
	static final int WIDTH = 256;
	private static final int PADDING = 16;
	private static final int FRAME_LEFT = -7;
	private static final int PORTRAIT_INSET = 4; // The generated sheet supplies the remaining half pixel.
	private static final int TRACK_WIDTH = 192;
	private static final List<CustomFont> ROWS = List.of(DIALOGUE_LINE_1, DIALOGUE_LINE_2, DIALOGUE_LINE_3, DIALOGUE_LINE_4);

	static final int ROW_COUNT = ROWS.size();

	private DialogueRenderer() {}

	private static int textLeft(@Nullable DialogueGlyph portrait) {
		return portrait == null ? 10 : 62;
	}

	static int textWidth(@Nullable DialogueGlyph portrait) {
		return WIDTH - textLeft(portrait) - 10;
	}

	public static Component render(DialoguePage page) {
		return render(page, page.rows(), "to continue");
	}

	static Component render(DialoguePage page, List<String> rows, String prompt) {
		var registry = page.registry();
		String theme = page.theme();
		var background = registry.theme(theme, BACKGROUND);
		if (background == null)
			return plain(page, rows, prompt);

		var frame = new Frame(registry.getText());
		frame.image(-PADDING, background);
		if (page.portrait() != null) {
			frame.image(FRAME_LEFT + PORTRAIT_INSET, page.portrait());
			frame.image(FRAME_LEFT - PADDING, page.border());
		}

		int left = textLeft(page.portrait());
		String name = page.line().displayName();
		if (name != null) {
			frame.image(left - PADDING, registry.theme(theme, NAMEPLATE));
			frame.name(left + 48, name);
		}

		writeRows(frame, page, rows);

		int trackX = page.portrait() == null ? (WIDTH - TRACK_WIDTH) / 2 : WIDTH - TRACK_WIDTH - 4;
		frame.image(trackX - PADDING, registry.theme(theme, PROMPT));
		if (page.progress() != null) {
			frame.image(trackX, registry.theme(theme, PROGRESS_EMPTY));
			var fill = registry.theme(theme, PROGRESS_FILL);
			if (fill != null) {
				int pixels = (int) Math.round(page.progress() * TRACK_WIDTH);
				for (int i = 0; i < pixels; i++)
					frame.image(trackX + i, fill);
			}
		}

		var shift = registry.theme(theme, SHIFT);
		if (shift == null)
			prompt = "SHIFT " + prompt;
		int keyWidth = shift == null ? 0 : shift.width() + 6;
		int start = trackX + TRACK_WIDTH / 2 - (keyWidth + registry.getText().width(prompt)) / 2;
		frame.image(start, shift);
		frame.text(start + keyWidth, DIALOGUE_PROMPT, prompt, NamedTextColor.WHITE);
		return frame.finish();
	}

	static Component plain(DialoguePage page, List<String> rows, String prompt) {
		String name = page.line().displayName();
		return Component.text((name == null ? "" : name + ": ") + String.join(" ", rows), page.color())
			.append(Component.text("  [SHIFT] " + prompt, NamedTextColor.GRAY));
	}

	// The cached panel already advances WIDTH. Overlay just the visible rows with zero net advance.
	static Component overlay(Component panel, DialoguePage page, List<String> rows) {
		var frame = new Frame(page.registry().getText());
		frame.cursor = WIDTH;
		writeRows(frame, page, rows);
		return panel.append(frame.finish());
	}

	private static void writeRows(Frame frame, DialoguePage page, List<String> rows) {
		for (int i = 0; i < rows.size(); i++)
			frame.text(textLeft(page.portrait()), ROWS.get(i), rows.get(i), page.color());
	}

	// Position every layer relative to the visible panel, independent of previous glyph advances.
	private static final class Frame {
		private final JsonBuilder builder = new JsonBuilder();
		private final DialogueText metrics;
		private int cursor;

		Frame(DialogueText metrics) {
			this.metrics = metrics;
		}

		void move(int x) {
			if (x != cursor)
				builder.next(PixelSpacing.of(x - cursor));
			cursor = x;
		}

		void image(int x, @Nullable DialogueGlyph glyph) {
			if (glyph == null)
				return;
			move(x);
			builder.next(glyph.component());
			cursor += glyph.advance();
		}

		void name(int center, String name) {
			if (metrics.width(name) > 84) {
				String prefix = metrics.wrap(name, 84 - metrics.width("...")).getFirst();
				name = prefix + "...";
			}
			text(center - metrics.width(name) / 2, DIALOGUE_NAME, name, NamedTextColor.WHITE);
		}

		void text(int x, CustomFont font, String text, TextColor color) {
			move(x);
			builder.next(Component.text(text, color).font(font.getFont()));
			cursor += metrics.width(text);
		}

		Component finish() {
			// The action bar centers the total advance, including invisible spacing.
			move(WIDTH);
			return builder.build();
		}
	}
}
