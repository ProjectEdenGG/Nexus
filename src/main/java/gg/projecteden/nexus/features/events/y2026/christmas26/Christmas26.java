package gg.projecteden.nexus.features.events.y2026.christmas26;

import gg.projecteden.api.common.utils.TimeUtils.TickTime;
import gg.projecteden.nexus.Nexus;
import gg.projecteden.nexus.features.events.EdenEvent;
import gg.projecteden.nexus.features.events.y2026.christmas26.challenges.ChallengeHologram;
import gg.projecteden.nexus.features.events.y2026.christmas26.challenges.Christmas26Challenge;
import gg.projecteden.nexus.features.events.y2026.christmas26.cutscenes.CutsceneTriggerListener;
import gg.projecteden.nexus.features.events.y2026.christmas26.event.Christmas26Effects;
import gg.projecteden.nexus.features.events.y2026.christmas26.event.Christmas26Entities;
import gg.projecteden.nexus.features.events.y2026.christmas26.event.Christmas26Items;
import gg.projecteden.nexus.features.events.y2026.christmas26.event.Christmas26NPCs;
import gg.projecteden.nexus.features.events.y2026.christmas26.event.Christmas26Quests;
import gg.projecteden.nexus.features.events.y2026.christmas26.event.Christmas26Rewards;
import gg.projecteden.nexus.features.events.y2026.christmas26.event.Christmas26Tasks;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.Christmas26Modifier;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.ModifierRotation;
import gg.projecteden.nexus.features.events.y2026.christmas26.sidebar.Christmas26Sidebar;
import gg.projecteden.nexus.features.quests.QuestConfig;
import gg.projecteden.nexus.features.resourcepack.models.ItemModelType;
import gg.projecteden.nexus.framework.annotations.Date;
import gg.projecteden.nexus.models.christmas26.Christmas26User;
import gg.projecteden.nexus.models.christmas26.Christmas26User.ChallengeProgress;
import gg.projecteden.nexus.models.christmas26.Christmas26User.CompletedChallenge;
import gg.projecteden.nexus.models.christmas26.Christmas26UserService;
import gg.projecteden.nexus.models.warps.WarpType;
import gg.projecteden.nexus.utils.ItemBuilder;
import gg.projecteden.nexus.utils.JsonBuilder;
import gg.projecteden.nexus.utils.PlayerUtils.Dev;
import gg.projecteden.nexus.utils.PlayerUtils.OnlinePlayers;
import gg.projecteden.nexus.utils.Tasks;
import gg.projecteden.nexus.utils.worldgroup.WorldGroup;
import gg.projecteden.parchment.HasLocation;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import tech.blastmc.holograms.api.HologramsAPI;
import tech.blastmc.holograms.api.events.HologramLineSpawnEvent;
import tech.blastmc.holograms.api.events.HologramSpawnEvent;
import tech.blastmc.holograms.api.models.Hologram;

import java.util.ArrayList;
import java.util.List;

@QuestConfig(
	quests = Christmas26Quests.class,
	tasks = Christmas26Tasks.class,
	npcs = Christmas26NPCs.class,
	entities = Christmas26Entities.class,
	items = Christmas26Items.class,
	rewards = Christmas26Rewards.class,
	effects = Christmas26Effects.class,
	start = @Date(m = 11, d = 30, y = 2026),
	end = @Date(m = 1, d = 1, y = 2027),
	world = "christmas_chaos",
	region = "christmas_tree",
	warpType = WarpType.PUGMAS25
)
public class Christmas26 extends EdenEvent {

	private static Christmas26 instance;
	private static final Christmas26UserService SERVICE = new Christmas26UserService();

	@Getter
	private final List<ChallengeHologram> holograms = new ArrayList<>();
	private final ModifierRotation modifierRotation = new ModifierRotation();
	private final LanternSnowMeltListener lanternSnowMeltListener = new LanternSnowMeltListener();
	@Getter
	private final Location spawn = location(22.50, 64.00, -85.50, 90.00F, .00F);
	@Getter
	private final Location treePaste = location(-4.50, 60.00, -100.50, .00F, .00F);
	@Getter
	private final Christmas26Sidebar sidebar = new Christmas26Sidebar();

	public static Christmas26 get() {
		return instance;
	}

	public Christmas26() { instance = this; }

	@Override
	public String getName() {
		return "Christmas Chaos";
	}

	@Override
	public boolean isAtEvent(PlayerInteractEvent event) {
		return WorldGroup.of(event.getPlayer()) == WorldGroup.CHRISTMAS_26;
	}

	@Override
	public OnlinePlayers getOnlinePlayers() {
		return OnlinePlayers.where(p -> WorldGroup.of(p) == WorldGroup.CHRISTMAS_26);
	}

	@Override
	public boolean isInEventWorld(HasLocation hasLocation) {
		final Location location = hasLocation.getLocation();
		return WorldGroup.of(location) == WorldGroup.CHRISTMAS_26;
	}

	@Override
	public boolean allowsTeleportRequests() {
		return false;
	}

	@Override
	public String getMotd() {
		return "&b❄ ❄ &cChristmas &fChaos &cEvent &b❄ ❄";
	}

	public Christmas26UserService getUserService() {
		return SERVICE;
	}

	@Override
	public String getTabLine() {
		String base = "&b❄ &cChristmas &fChaos &cEvent &b❄\n&c/christmaschaos";
		Christmas26User user = SERVICE.get0();
		if (user.getActiveModifiers().isEmpty())
			return base;
		else {
			base += "\n\n&6Chaos\n";
			for (Christmas26Modifier mod : user.getActiveModifiers())
				base += "&7" + mod.getTitle() + "\n";
			base = base.substring(0, base.length() - 1);

			return base;
		}
	}

	@Override
	public ItemStack getWarpMenuItem() {
		return new ItemBuilder(ItemModelType.CHRISTMAS_TREE_COLORED)
			.name("&eCurrent Event: &c&lChristmas &f&lChaos")
			.build();
	}

	@EventHandler
	public void onJoin(PlayerJoinEvent event) {
		if (!isEventActive()) return;
		Tasks.wait(20, () -> {
			event.getPlayer().sendMessage(" ");
			new JsonBuilder("&6&lOur &c&lChristmas &f&lChaos &6&levent is now active! Use &c/christmaschaos &6&lto participate")
				.send(event.getPlayer());
			event.getPlayer().sendMessage(" ");
		});
	}

	public World getOverworld() {
		return Bukkit.getWorld("christmas_chaos");
	}

	public World getNetherWorld() {
		return Bukkit.getWorld("christmas_chaos_nether");
	}

	public World getEndWorld() {
		return Bukkit.getWorld("christmas_chaos_the_end");
	}

	@Override
	public void onStart() {
		super.onStart();

		for (ChallengeProgress activeChallenge : SERVICE.get0().getActiveChallenges())
			if (activeChallenge != null && activeChallenge.getChallenge() == Christmas26Challenge.DISCS) {
				activeChallenge.getGatheredMaterials().remove(Material.NOTE_BLOCK);
				activeChallenge.setGatheredAmount(activeChallenge.getGatheredMaterials().size());
			}
		SERVICE.save(SERVICE.get0());

		Nexus.registerListener(new Christmas26Listener());
		Nexus.registerListener(new CutsceneTriggerListener());
		Nexus.registerListener(lanternSnowMeltListener);

		this.updateHolograms();

		for (CompletedChallenge challenge : SERVICE.get0().getCompletedChallenges())
			challenge.getChallenge().startReward();

		Tasks.wait(TickTime.SECOND, () -> getPlayers().forEach(p -> getSidebar().handleJoin(p)));

		enableActiveModifiers();
		modifierRotation.start();
	}

	@Override
	public void onStop() {
		Nexus.unregisterListener(lanternSnowMeltListener);
		modifierRotation.stop();
		for (Christmas26Modifier modifier : Christmas26Modifier.values())
			modifier.shutdown();

		super.onStop();

		for (int i = 0; i < 5; i++)
			HologramsAPI.byId(getOverworld(), "christmas_chaos_" + i).getLines().forEach(line -> line.setClickListener(null));

		for (Christmas26Challenge challenge : Christmas26Challenge.values())
			challenge.stopReward();

		this.sidebar.handleEnd();
	}

	public void updateHolograms() {
		Christmas26User user = SERVICE.get0();
		this.holograms.clear();

		for (int i = 0; i < user.getActiveChallenges().length; i++) {
			if (user.getActiveChallenges()[i] != null || (user.isPaused() && i > 0)) {
				ChallengeProgress progress = user.getActiveChallenges()[i];
				holograms.add(new ChallengeHologram(i, progress == null ? null : progress.getChallenge()));
			}
			else {
				Hologram hologram = HologramsAPI.byId(getOverworld(), "christmas_chaos_" + i);
				while (!hologram.getLines().isEmpty())
					hologram.removeLine(hologram.getLines().size() - 1);
			}
		}

		for (ChallengeHologram hologram : this.holograms)
			hologram.setup();
	}

	private void enableActiveModifiers() {
		for (Christmas26Modifier value : Christmas26Modifier.values())
			value.activate();

		Christmas26User user = SERVICE.get0();
		user.getActiveModifiers().forEach(Christmas26Modifier::start);
	}

	public boolean hasCompleted(Christmas26Challenge challenge) {
		Christmas26User user = SERVICE.get0();
		for (CompletedChallenge completedChallenge : user.getCompletedChallenges())
			if (completedChallenge.getChallenge().equals(challenge))
				return true;
		return false;
	}
}
