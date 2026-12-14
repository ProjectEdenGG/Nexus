package gg.projecteden.nexus.features.dialogue;

import gg.projecteden.nexus.utils.SoundBuilder;
import gg.projecteden.nexus.utils.StringUtils;
import lombok.Builder;
import lombok.Getter;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Sound;
import org.jetbrains.annotations.Nullable;

@Getter
public final class ScriptLine {
	private final String text;
	private final String character;
	private final String emotion;
	private final String name;
	private final String theme;
	private final String border;
	private final Integer typingSpeed;
	private final TextColor color;
	private final SoundBuilder sound;

	@Builder
	private ScriptLine(String text, String character, String emotion, String name, String theme, String border,
	                   Integer typingSpeed, TextColor color, SoundBuilder sound) {
		if (text == null || text.isBlank())
			throw new IllegalArgumentException("Dialogue lines require text");
		if (typingSpeed != null && typingSpeed < 1)
			throw new IllegalArgumentException("Typing speed must be at least one tick per reveal step");

		this.text = text;
		this.character = character;
		this.emotion = emotion;
		this.name = name;
		this.theme = theme;
		this.border = border;
		this.typingSpeed = typingSpeed;
		this.color = color;
		this.sound = sound == null ? null : sound.clone();
		if (this.sound != null)
			this.sound.getReceivers().clear();
	}

	@Nullable
	public String displayName() {
		if (name != null)
			return name.isBlank() ? null : name;
		if (character == null)
			return null;
		return StringUtils.camelCase(StringUtils.listLast(character, "/").replaceAll("_+", " ").strip());
	}

	@Nullable
	public SoundBuilder getSound() {
		return sound == null ? null : sound.clone();
	}

	public static class ScriptLineBuilder {
		public ScriptLineBuilder sound(SoundBuilder sound) {
			this.sound = sound;
			return this;
		}

		public ScriptLineBuilder sound(Sound sound, double volume, double pitch) {
			return sound(new SoundBuilder(sound).volume(volume).pitch(pitch));
		}

		public ScriptLineBuilder sound(String sound, double volume, double pitch) {
			return sound(new SoundBuilder(sound).volume(volume).pitch(pitch));
		}
	}
}
