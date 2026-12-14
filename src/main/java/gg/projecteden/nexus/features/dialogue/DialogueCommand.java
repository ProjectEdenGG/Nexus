package gg.projecteden.nexus.features.dialogue;

import gg.projecteden.nexus.framework.commands.models.CustomCommand;
import gg.projecteden.nexus.framework.commands.models.annotations.Arg;
import gg.projecteden.nexus.framework.commands.models.annotations.HideFromWiki;
import gg.projecteden.nexus.framework.commands.models.annotations.Path;
import gg.projecteden.nexus.framework.commands.models.annotations.Permission;
import gg.projecteden.nexus.framework.commands.models.annotations.Permission.Group;
import gg.projecteden.nexus.framework.commands.models.annotations.TabCompleterFor;
import gg.projecteden.nexus.framework.commands.models.events.CommandEvent;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import org.bukkit.Sound;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Permission(Group.SENIOR_STAFF)
@HideFromWiki
@NoArgsConstructor
public class DialogueCommand extends CustomCommand {
	private static final String SAMPLE = "Welcome to the workshop!\n" +
		"Can you see the portrait?\n" +
		"The bar below is half full.\n" +
		"Use /dialogue stop to close.";

	public DialogueCommand(@NonNull CommandEvent event) {
		super(event);
	}

	@Path("test <character> [emotion] [border] [theme] [page]")
	void test(@Arg(tabCompleter = CharacterId.class) String character,
	          @Arg(value = "default", tabCompleter = Emotion.class, context = 1) String emotion,
	          @Arg(tabCompleter = Border.class) String border,
	          @Arg(value = "default", tabCompleter = Theme.class) String theme,
	          @Arg(value = "1", min = 1) int page) {
		var registry = DialogueRegistry.getCurrent();
		if (registry.getThemes().isEmpty())
			error("No dialogue themes loaded. Check the server resource pack.");

		var pages = Script.builder().theme(theme)
			.line(ScriptLine.builder().character(character).emotion(emotion).border(border).text(SAMPLE))
			.line("The workshop falls silent.\nUse /dialogue stop to close.")
			.build().pages(registry);
		if (page < 1 || page > pages.size())
			error("Choose a page from 1 to " + pages.size());
		Dialogue.preview(player(), pages.get(page - 1));
	}

	@Path("play [character] [emotion] [border] [theme]")
	void play(@Arg(value = "test", tabCompleter = CharacterId.class) String character,
	          @Arg(value = "default", tabCompleter = Emotion.class, context = 1) String emotion,
	          @Arg(tabCompleter = Border.class) String border,
	          @Arg(value = "default", tabCompleter = Theme.class) String theme) {
		var registry = DialogueRegistry.getCurrent();
		String second = registry.getCharacters().keySet().stream()
			.filter(id -> !id.equals(character) && registry.getCharacters().get(id).containsKey("default"))
			.sorted().findFirst().orElse(character);
		String reply = registry.getCharacters().getOrDefault(second, Map.of()).containsKey("angry") ? "angry" : "default";

		Script.builder().theme(theme).border(border)
			.line(ScriptLine.builder().character(character).emotion(emotion)
				.text("Welcome to the workshop! Press Shift to reveal the rest, then press it again to continue.")
				.sound(Sound.ENTITY_VILLAGER_YES, 0.6, 1.2))
			.line(ScriptLine.builder().character(second).emotion(reply).typingSpeed(2)
				.text("Wait!\nThe lights went out.\nThe machines stopped.\nAnd then...\nSomeone knocked on the door.")
				.sound(Sound.ENTITY_VILLAGER_NO, 0.6, 0.9))
			.line("The workshop falls silent.")
			.onComplete(player -> send(PREFIX + "Dialogue finished."))
			.onCancel(player -> {
				if (player.isOnline())
					send(PREFIX + "Dialogue cancelled.");
			})
			.build().play(player());
	}

	@Path("stop")
	void stop() {
		Dialogue.cancel(player());
	}

	@Path("characters")
	void characters() {
		list("Characters", DialogueRegistry.getCurrent().getCharacters().keySet());
	}

	@Path("borders")
	void borders() {
		list("Borders", DialogueRegistry.getCurrent().getBorders().keySet());
	}

	@Path("themes")
	void themes() {
		list("Themes", DialogueRegistry.getCurrent().getThemes().keySet());
	}

	private void list(String label, Set<String> values) {
		send(PREFIX + label + " &e" + (values.isEmpty() ? "None loaded" : String.join(", ", matches(values, ""))));
	}

	private static List<String> matches(Set<String> values, String filter) {
		return values.stream().filter(value -> value.startsWith(filter)).sorted().toList();
	}

	private interface CharacterId {}
	private interface Emotion {}
	private interface Border {}
	private interface Theme {}

	@TabCompleterFor(CharacterId.class)
	List<String> characters(String filter) {
		return matches(DialogueRegistry.getCurrent().getCharacters().keySet(), filter);
	}

	@TabCompleterFor(Emotion.class)
	List<String> emotions(String filter, String character) {
		if (character == null)
			return List.of();
		return matches(DialogueRegistry.getCurrent().getCharacters().getOrDefault(character, Map.of()).keySet(), filter);
	}

	@TabCompleterFor(Border.class)
	List<String> borders(String filter) {
		return matches(DialogueRegistry.getCurrent().getBorders().keySet(), filter);
	}

	@TabCompleterFor(Theme.class)
	List<String> themes(String filter) {
		return matches(DialogueRegistry.getCurrent().getThemes().keySet(), filter);
	}
}
