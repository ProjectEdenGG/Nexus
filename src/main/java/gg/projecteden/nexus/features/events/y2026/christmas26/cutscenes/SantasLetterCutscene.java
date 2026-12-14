package gg.projecteden.nexus.features.events.y2026.christmas26.cutscenes;

import gg.projecteden.nexus.features.dialogue.Script;
import gg.projecteden.nexus.features.dialogue.ScriptLine;
import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26;
import gg.projecteden.nexus.utils.Tasks;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

public class SantasLetterCutscene {

	private static final Script script = Script.builder()
		.theme("christmas")
	.line(ScriptLine.builder()
		.character("christmas26/elf")
		.sound(Sound.ENTITY_VILLAGER_YES, 0.35, 1.65)
		.text("Oh! You're just in time! We've received a letter from Santa himself!"))
		.line(ScriptLine.builder()
		.character("christmas26/elf")
		.emotion("default_letter")
		.sound(Sound.ENTITY_VILLAGER_AMBIENT, 0.3, 1.55)
		.text("Let's see what he has to say, shall we?"))
		.line(ScriptLine.builder()
		.character("christmas26/elf")
		.emotion("default_letter")
		.sound(Sound.ENTITY_VILLAGER_AMBIENT, 0.25, 1.35)
		.text("\"Dear friends, thank you so very much for all of your generous donations!\""))
		.line(ScriptLine.builder()
		.character("christmas26/elf")
		.emotion("default_letter")
		.sound(Sound.ENTITY_VILLAGER_YES, 0.3, 1.5)
		.text("\"You've been working so hard this Christmas, I've decided I'd like to pay your lovely little town a visit!\""))
		.line(ScriptLine.builder()
		.character("christmas26/elf")
		.emotion("default_letter")
		.sound(Sound.ENTITY_VILLAGER_AMBIENT, 0.25, 1.3)
		.text("\"Before I arrive, however, there are a few things I'll need you to gather for me.\""))
		.line(ScriptLine.builder()
		.character("christmas26/elf")
		.emotion("default_letter")
		.sound(Sound.ENTITY_VILLAGER_YES, 0.25, 1.45)
		.text("\"First, plenty of Cookies and Milk! I've got quite the appetite, and I'd hate to go hungry during my stay.\""))
		.line(ScriptLine.builder()
		.character("christmas26/elf")
		.emotion("default_letter")
		.sound(Sound.ENTITY_VILLAGER_AMBIENT, 0.25, 1.6)
		.text("\"Some Sweet Berries would be lovely, too. There's nothing quite like the smell of fresh berries at Christmas!\""))
		.line(ScriptLine.builder()
		.character("christmas26/elf")
		.emotion("default_letter")
		.typingSpeed(2)
		.sound(Sound.ENTITY_VILLAGER_AMBIENT, 0.25, 1.25)
		.text("\"And lastly, I'll need a generous supply of...\""))
		.line(ScriptLine.builder()
		.character("christmas26/elf")
		.emotion("confused_letter")
		.typingSpeed(2)
		.sound(Sound.ENTITY_VILLAGER_NO, 0.35, 1.65)
		.text("\"...Shulker Shells?\""))
		.line(ScriptLine.builder()
		.character("christmas26/elf")
		.emotion("confused_letter")
		.typingSpeed(2)
		.sound(Sound.ENTITY_VILLAGER_AMBIENT, 0.3, 1.2)
		.text("\"You see, the reindeer don't actually fly on their own. They need a little help from levitation.\""))
		.line(ScriptLine.builder()
		.character("christmas26/elf")
		.emotion("confused_letter")
		.typingSpeed(2)
		.text("..."))
		.line(ScriptLine.builder()
		.character("christmas26/elf")
		.emotion("confused")
		.sound(Sound.ENTITY_VILLAGER_AMBIENT, 0.3, 1.1)
		.text("Well... that's certainly an interesting request."))
		.line(ScriptLine.builder()
		.character("christmas26/elf")
		.sound(Sound.ENTITY_VILLAGER_YES, 0.3, 1.55)
		.text("Anyway! I've set up some new donation goals around the Christmas tree for everything Santa needs."))
		.line(ScriptLine.builder()
		.character("christmas26/elf")
		.sound(Sound.ENTITY_VILLAGER_YES, 0.35, 1.75)
		.text("Let's get collecting! We wouldn't want to keep Santa waiting, would we?"))
		.onComplete(p -> {
			Christmas26.get().getUserService().edit(p, u -> {
				u.setSeenSantasLetterCutscene(true);
				u.setModifierImmune(false);
			});
			Tasks.wait(5, () -> Christmas26.get().updateHolograms());
		})
		.build();

	public static void play(Player player) {
		script.play(player);
		Christmas26.get().getUserService().edit(player, u -> u.setModifierImmune(true));
	}

}
