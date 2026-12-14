package gg.projecteden.nexus.features.dialogue;

import gg.projecteden.nexus.utils.SoundBuilder;
import net.kyori.adventure.text.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.ObjIntConsumer;

final class DialogueSession {
	private static final double CHARACTERS_PER_STEP = 1.5;

	private final List<DialoguePage> pages;
	private final boolean preview;
	private final boolean usePack;
	private final ObjIntConsumer<Component> display;
	private final Consumer<SoundBuilder> playSound;

	private int index;
	private int length;
	private int visible;
	private int revealSteps;
	private int elapsed;
	private int refresh;
	private Component panel;
	private Component frame;

	DialogueSession(List<DialoguePage> pages, boolean preview, boolean usePack,
	                ObjIntConsumer<Component> display, Consumer<SoundBuilder> playSound) {
		this.pages = pages;
		this.preview = preview;
		this.usePack = usePack;
		this.display = display;
		this.playSound = playSound;
	}

	private DialoguePage page() {
		return pages.get(index);
	}

	void start() {
		var page = page();
		length = page.rows().stream().mapToInt(row -> row.codePointCount(0, row.length())).sum();
		visible = preview ? length : 0;
		revealSteps = 0;
		elapsed = 0;
		panel = usePack && page.registry().theme(page.theme(), DialogueRegistry.ThemePart.BACKGROUND) != null
			? DialogueRenderer.render(page, List.of(), "to skip") : null;
		if (!preview) {
			var sound = page.startSound();
			if (sound != null)
				playSound.accept(sound);
		}
		draw();
	}

	void tick() {
		if (visible < length && ++elapsed >= page().typingSpeed()) {
			elapsed = 0;
			revealSteps++;
			visible = Math.min(length, (int) (revealSteps * CHARACTERS_PER_STEP));
			draw();
		} else if (++refresh >= 30) {
			refresh = 0;
			display.accept(frame, panel == null ? -1 : DialogueRenderer.WIDTH);
		}
	}

	/** Only a fresh press on the fully revealed final page completes the script. */
	boolean advance() {
		if (preview)
			return false;
		if (visible < length) {
			visible = length;
			draw();
		} else if (index + 1 < pages.size()) {
			index++;
			start();
		} else {
			return true;
		}
		return false;
	}

	private void draw() {
		boolean typing = visible < length;
		String prompt = typing ? "to skip" : !preview && index == pages.size() - 1 ? "to finish" : "to continue";
		var rows = typing ? visibleRows() : page().rows();
		if (panel == null)
			frame = DialogueRenderer.plain(page(), rows, prompt);
		else if (typing)
			frame = DialogueRenderer.overlay(panel, page(), rows);
		else
			frame = DialogueRenderer.render(page(), rows, prompt);
		refresh = 0;
		display.accept(frame, panel == null ? -1 : DialogueRenderer.WIDTH);
	}

	private List<String> visibleRows() {
		List<String> rows = new ArrayList<>();
		int remaining = visible;
		for (String row : page().rows()) {
			if (remaining == 0)
				break;
			int count = Math.min(remaining, row.codePointCount(0, row.length()));
			rows.add(row.substring(0, row.offsetByCodePoints(0, count)));
			remaining -= count;
		}
		return rows;
	}
}
