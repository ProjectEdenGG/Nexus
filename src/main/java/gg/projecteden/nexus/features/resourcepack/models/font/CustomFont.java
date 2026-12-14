package gg.projecteden.nexus.features.resourcepack.models.font;

import lombok.AllArgsConstructor;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.format.Style;

@AllArgsConstructor
public enum CustomFont {
	DEFAULT("minecraft:default"),
	ACTION_BAR_LINE_1("minecraft:actionbar_line1"),
	DIALOGUE_NAME("minecraft:dialogue/name"),
	DIALOGUE_LINE_1("minecraft:dialogue/line_1"),
	DIALOGUE_LINE_2("minecraft:dialogue/line_2"),
	DIALOGUE_LINE_3("minecraft:dialogue/line_3"),
	DIALOGUE_LINE_4("minecraft:dialogue/line_4"),
	DIALOGUE_PROMPT("minecraft:dialogue/prompt_text"),
	BLOCKY("minecraft:blocky"),
	DAYDREAM("minecraft:daydream"),
	DIGITAL("minecraft:digital"),
	COTTONTAIL("minecraft:cottontail"),
	;

	private final String key;

	public Key getFont() {
		return Key.key(this.key);
	}

	public Style getStyle() {
		return Style.style().font(this.getFont()).build();
	}
}
