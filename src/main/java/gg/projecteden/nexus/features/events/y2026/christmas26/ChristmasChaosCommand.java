package gg.projecteden.nexus.features.events.y2026.christmas26;

import gg.projecteden.nexus.features.events.y2026.christmas26.challenges.Christmas26Challenge;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.Christmas26Modifier;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.ModifierAnnouncement;
import gg.projecteden.nexus.features.events.y2026.christmas26.rewards.DecorReward;
import gg.projecteden.nexus.features.events.y2026.christmas26.rewards.WarpStoneReward;
import gg.projecteden.nexus.framework.commands.models.CustomCommand;
import gg.projecteden.nexus.framework.commands.models.annotations.Arg;
import gg.projecteden.nexus.framework.commands.models.annotations.Path;
import gg.projecteden.nexus.framework.commands.models.annotations.Permission;
import gg.projecteden.nexus.framework.commands.models.annotations.Permission.Group;
import gg.projecteden.nexus.framework.commands.models.annotations.Switch;
import gg.projecteden.nexus.framework.commands.models.events.CommandEvent;
import gg.projecteden.nexus.models.christmas26.Christmas26User;
import gg.projecteden.nexus.models.christmas26.Christmas26UserService;
import gg.projecteden.nexus.utils.JsonBuilder;
import gg.projecteden.nexus.utils.PlayerUtils.Dev;
import gg.projecteden.nexus.utils.Tasks;
import gg.projecteden.nexus.utils.WorldEditUtils;
import gg.projecteden.nexus.utils.WorldGuardUtils;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NonNull;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;

import java.util.Arrays;

public class ChristmasChaosCommand extends CustomCommand {

	private static final Christmas26UserService SERVICE = new Christmas26UserService();

	public ChristmasChaosCommand(@NonNull CommandEvent event) {
		super(event);
		if (isPlayerCommandEvent())
			if (!Christmas26.get().isEventActive(player()))
				error("This event is not currently active");
	}

	@Path
	void christmas26() {
		Christmas26User user = SERVICE.get(player());
		if (user.getLastLocation() == null)
			player().teleport(Christmas26.get().getSpawn());
		else
			player().teleport(user.getLastLocation());
	}

	@Path("reset")
	@Permission(Group.ADMIN)
	void reset() {
		Arrays.stream(Christmas26Challenge.values()).forEach(Christmas26Challenge::resetReward);

		new WorldEditUtils(Christmas26.get().getOverworld()).paster("Christmas Chaos")
			.at(Christmas26.get().getTreePaste())
			.file("christmas26/base")
			.air(true)
			.entities(true)
			.pasteAsync();

		send(PREFIX + "Pasted");

		new WorldGuardUtils(Christmas26.get().getOverworld())
			.getEntitiesInRegion("christmas_tree")
			.stream()
			.filter(e -> e instanceof ItemFrame)
			.forEach(Entity::remove);

		send(PREFIX + "Reset tree and DB");

		SERVICE.deleteAll();
		Tasks.wait(10, () -> Christmas26.get().updateHolograms());
	}

	@Path("testReward <challenge>")
	@Permission(Group.ADMIN)
	void testReward(Christmas26Challenge challenge) {
		challenge.giveReward();
	}

	@Path("warpStone")
	@Permission(Group.ADMIN)
	void warpStone() {
		giveItem(WarpStoneReward.ITEM);
	}

	@Path("warpStone reset [player]")
	@Permission(Group.ADMIN)
	void warpStoneReset(@Arg("self") Player player) {
		player.setCooldown(WarpStoneReward.KEY, 1);
		SERVICE.edit(player, user -> user.setLastUseWarpStone(null));
	}

	@Path("decor")
	@Permission(Group.ADMIN)
	void decor() {
		DecorReward.open(player());
	}

	@Path("decor rotate [--silent]")
	@Permission(Group.ADMIN)
	void decorRotate(@Switch boolean silent) {
		if (Christmas26Challenge.EMERALDS.getRewardListenerInstance() instanceof DecorReward decorReward)
			decorReward.changeStock(!silent);
	}

	@Path("modifiers warn <stage>")
	@Permission(Group.ADMIN)
	void modifiersWarn(WarningStage stage) {
		JsonBuilder json = new JsonBuilder().line().next("&7&o" + stage.getMessage()).line();
		Christmas26.get().getOnlinePlayers().forEach(player -> {
			json.send(player);
			player.playSound(player.getLocation().clone().add(0, 10, 0), Sound.ITEM_GOAT_HORN_SOUND_5, 3f, .6f);
		});
	}

	@Getter
	@AllArgsConstructor
	public enum WarningStage {
		FAR("The horns of chaos echo in the distance..."),
		NORMAL("The horns of chaos draw closer..."),
		CLOSE("The horns of chaos are approaching...");

		String message;
	}

	@Path("modifiers remove <modifier> [--silent]")
	@Permission(Group.ADMIN)
	void modifiersRemove(Christmas26Modifier modifier, @Switch boolean silent) {
		SERVICE.edit0(user -> user.getActiveModifiers().remove(modifier));
		modifier.deactivate();
		if (!silent) {
			JsonBuilder json = new JsonBuilder().line().next("&7&oThe chaos retreats for now...").line();
			Christmas26.get().getOnlinePlayers().forEach(player -> {
				json.send(player);
				player.playSound(player.getLocation().clone().add(0, 10, 0), Sound.ITEM_GOAT_HORN_SOUND_5, 3f, .7f);
			});
		}
	}

	@Path("modifiers add <modifier> [--silent]")
	@Permission(Group.ADMIN)
	void modifiersAdd(Christmas26Modifier modifier, @Switch boolean silent) {
		SERVICE.edit0(user -> user.getActiveModifiers().add(modifier));
		modifier.start();
		if (!silent)
			new ModifierAnnouncement(modifier, null);
	}

	@Path("modifiers list")
	@Permission(Group.ADMIN)
	void modifiersList() {
		send(PREFIX + "Active modifiers:");
		if (SERVICE.get0().getActiveModifiers().isEmpty())
			error("None");
		SERVICE.get0().getActiveModifiers().forEach(mod -> send(" &3- &e" + mod.getTitle()));
	}

	@Path("modifiers announcementTest <modifier>")
	@Permission(Group.ADMIN)
	void modifiersAnnouncementTest(Christmas26Modifier modifier) {
		new ModifierAnnouncement(modifier, p -> p.getUniqueId().equals(uuid()));
	}

}
