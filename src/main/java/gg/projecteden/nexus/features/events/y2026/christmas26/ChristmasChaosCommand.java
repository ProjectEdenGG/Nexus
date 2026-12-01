package gg.projecteden.nexus.features.events.y2026.christmas26;

import gg.projecteden.nexus.features.events.y2026.christmas26.challenges.Christmas26Challenge;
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
import gg.projecteden.nexus.utils.Tasks;
import gg.projecteden.nexus.utils.WorldEditUtils;
import gg.projecteden.nexus.utils.WorldGuardUtils;
import lombok.NonNull;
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

}
