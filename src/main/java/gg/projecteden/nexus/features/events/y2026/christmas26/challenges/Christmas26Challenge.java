package gg.projecteden.nexus.features.events.y2026.christmas26.challenges;

import com.destroystokyo.paper.MaterialTags;
import gg.projecteden.api.common.utils.TimeUtils.TickTime;
import gg.projecteden.nexus.Nexus;
import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26;
import gg.projecteden.nexus.features.events.y2026.christmas26.rewards.DecorReward;
import gg.projecteden.nexus.features.events.y2026.christmas26.rewards.RadioReward;
import gg.projecteden.nexus.features.events.y2026.christmas26.rewards.TrainReward;
import gg.projecteden.nexus.features.events.y2026.christmas26.rewards.WarpStoneReward;
import gg.projecteden.nexus.features.events.y2026.christmas26.rewards.models.ListenerReward;
import gg.projecteden.nexus.features.events.y2026.christmas26.rewards.models.RewardListener;
import gg.projecteden.nexus.features.events.y2026.christmas26.rewards.models.RewardTitle;
import gg.projecteden.nexus.features.events.y2026.christmas26.rewards.models.SchematicReward;
import gg.projecteden.nexus.models.christmas26.Christmas26User;
import gg.projecteden.nexus.models.christmas26.Christmas26User.ChallengeProgress;
import gg.projecteden.nexus.models.christmas26.Christmas26User.CompletedChallenge;
import gg.projecteden.nexus.models.christmas26.Christmas26UserService;
import gg.projecteden.nexus.models.nerd.Nerd;
import gg.projecteden.nexus.utils.JsonBuilder;
import gg.projecteden.nexus.utils.MaterialTag;
import gg.projecteden.nexus.utils.MaterialTag.MatchMode;
import gg.projecteden.nexus.utils.Nullables;
import gg.projecteden.nexus.utils.PlayerUtils.OnlinePlayers;
import gg.projecteden.nexus.utils.StringUtils;
import gg.projecteden.nexus.utils.WorldEditUtils;
import gg.projecteden.nexus.utils.WorldEditUtils.Paster;
import gg.projecteden.nexus.utils.WorldEditUtils.Paster.BuildMode;
import gg.projecteden.nexus.utils.worldgroup.WorldGroup;
import lombok.Getter;
import lombok.SneakyThrows;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;

@Getter
public enum Christmas26Challenge {
	@RewardTitle("Build the Tree")
	@SchematicReward("tree")
	SPRUCE_LOGS("Spruce Logs", 27 * 64, Material.SPRUCE_LOG) {
		@Override
		public void onComplete(Player player, int index) {
			CompletedChallenge completedChallenge = new CompletedChallenge(this, LocalDateTime.now());
			Christmas26User user = new Christmas26UserService().get0();
			user.getCompletedChallenges().add(completedChallenge);
			user.setActiveChallenges(new ChallengeProgress[] { null, new ChallengeProgress(GLOWSTONE), new ChallengeProgress(PACKED_ICE), new ChallengeProgress(GLASS), new ChallengeProgress(EMERALDS) });

			JsonBuilder json = new JsonBuilder(StringUtils.getPrefix("Christmas Chaos")).next(Nerd.of(player).getColoredName() + " &ehas completed the &c&l" + getTitle() + " &echallenge!");
			json.next(" &e4 new challenges have spawned in it's place!");
			OnlinePlayers.where().worldGroup(WorldGroup.CHRISTMAS_26).forEach(json::send);

			giveReward();
		}

		@Override
		protected void pasteSchematic(boolean build) {
			OnlinePlayers.where().world("christmas_chaos").region("christmas_tree")
				.forEach(p -> p.teleport(Christmas26.get().getSpawn()));

			super.pasteSchematic(true);
		}
	},
	@RewardTitle("Wrap the Tree in Lights")
	@SchematicReward("lights")
	GLOWSTONE("Glowstone Dust",27 * 64, Material.GLOWSTONE_DUST),
	PACKED_ICE("Packed Ice", 27 * 64, Material.PACKED_ICE),
	@RewardTitle("Hang Ornaments on the Tree")
	@SchematicReward("ornaments")
	GLASS("Glass Blocks", 18 * 64, Material.GLASS),
	@RewardTitle("Unlock the Decoration Trader")
	@SchematicReward("decor")
	@ListenerReward(DecorReward.class)
	EMERALDS("Emeralds", 10 * 64, Material.EMERALD),
	@RewardTitle("Train beneath the Tree")
	@SchematicReward("train")
	@ListenerReward(TrainReward.class)
	RAILS("Rails", 54 * 64, Material.RAIL),
	SNOW_BLOCKS("Snow Blocks", 108 * 64, Material.SNOW_BLOCK),
	@RewardTitle("Presents!!!!")
	@SchematicReward("presents")
	ARMOR_TRIMS("1x Each Armor Trim", MaterialTag.ARMOR_TRIM.getValues()),
	BOOKS("Books", 27 * 64, Material.BOOK),
	@RewardTitle("Warp item to Tree")
	@ListenerReward(WarpStoneReward.class)
	ENDER_PEARLS("Ender Pearls", 27 * 16, Material.ENDER_PEARL),
	FLOWERS("1x Each Flower", MaterialTag.ALL_FLOWERS.exclude("LEAVE", MatchMode.CONTAINS).getValues()),
	@RewardTitle("Music around the Tree")
	@SchematicReward("radio")
	@ListenerReward(RadioReward.class)
	DISCS("1x Each Music Disc", new MaterialTag("disc", MatchMode.CONTAINS).getValues()),
	GOLDEN_CARROTS("Golden Carrots", 27 * 64, Material.GOLDEN_CARROT),
	PUMPKIN_PIE("Pumpkin Pie", 27 * 64, Material.PUMPKIN_PIE),
	@RewardTitle("Wrap the Tree in Tinsel")
	@SchematicReward("garland")
	RED_WOOL("Red Wool", 27 * 64, Material.RED_WOOL),
	COPPER_LANTERN("Copper Lantern", 27 * 32, Material.COPPER_LANTERN),
	QUARTZ("Quartz", 27 * 64, Material.QUARTZ),
	REDSTONE("Redstone", 27 * 64, Material.REDSTONE),
	HONEY_BLOCKS("Honey Blocks", 27 * 64, Material.HONEY_BLOCK),
	@RewardTitle("Santa Visits the Town")
	COOKIES("Cookies", 27 * 64, Material.COOKIE),
	@RewardTitle("Santa Visits the Town")
	MILK("Milk Buckets", 300, Material.MILK_BUCKET),
	@RewardTitle("Santa Visits the Town")
	BERRIES("Sweet Berries", 27 * 64, Material.SWEET_BERRIES),
	@RewardTitle("Santa Visits the Town")
	SHULKER_SHELLS("Shulker Shells", 18 * 64, Material.SHULKER_SHELL),
	@RewardTitle("Tree Topper")
	@SchematicReward("star")
	NETHER_STARS("Nether Stars", 16, Material.NETHER_STAR);

	Christmas26Challenge(String title, int amount, Material material) {
		this.title = title;
		this.amount = amount;
		this.material = material;
	}

	Christmas26Challenge(String title, EnumSet<Material> materials) {
		this.title = title;
		this.materials = materials.stream().toList();
	}

	final String title;
	int amount;
	Material material;
	List<Material> materials;
	RewardListener rewardListenerInstance;

	public ItemStack getDisplayItem() {
		Material mat = this.material == null ? materials.getFirst() : this.material;
		return new ItemStack(mat);
	}

	public int getTotalAmount() {
		return this.amount == 0 ? this.materials.size() : this.amount;
	}

	public boolean applies(ItemStack item) {
		if (Nullables.isNullOrAir(item)) return false;
		if (material != null)
			return material == item.getType();
		else return materials.contains(item.getType());
	}

	public void onComplete(Player player, int index) {
		CompletedChallenge completedChallenge = new CompletedChallenge(this, LocalDateTime.now());
		Christmas26User user = new Christmas26UserService().get0();
		user.getCompletedChallenges().add(completedChallenge);
		user.getActiveChallenges()[index] = null;

		Christmas26Challenge replacement = getReplacement(user);
		user.getActiveChallenges()[index] = replacement == null ? null : new ChallengeProgress(replacement);

		JsonBuilder json = new JsonBuilder(StringUtils.getPrefix("Christmas Chaos")).next(Nerd.of(player).getColoredName() + " &ehas completed the &c&l" + getTitle() + " &echallenge!");
		if (replacement != null)
			json.next(" &eA new challenge has spawned in it's place!");
		OnlinePlayers.where().worldGroup(WorldGroup.CHRISTMAS_26).forEach(json::send);

		if (hasReward())
			giveReward();
	}

	private static Christmas26Challenge getReplacement(Christmas26User user) {
		if (user.isPaused()) return null;

		var unavailable = EnumSet.noneOf(Christmas26Challenge.class);

		for (ChallengeProgress progress : user.getActiveChallenges()) {
			if (progress != null)
				unavailable.add(progress.getChallenge());
		}

		for (CompletedChallenge completed : user.getCompletedChallenges())
			unavailable.add(completed.getChallenge());

		for (Christmas26Challenge challenge : Christmas26Challenge.values()) {
			if (!unavailable.contains(challenge))
				return challenge;
		}

		return null;
	}

	public void giveReward() {
		startReward();
		pasteSchematic(false);
	}

	@SneakyThrows
	public boolean hasReward() {
		Field field = this.getDeclaringClass().getField(name());
		return field.isAnnotationPresent(RewardTitle.class);
	}

	@SneakyThrows
	public String getRewardTitle() {
		Field field = this.getDeclaringClass().getField(name());
		if (field.isAnnotationPresent(RewardTitle.class))
			return field.getAnnotation(RewardTitle.class).value();
		return null;
	}

	@SneakyThrows
	private RewardListener getRewardListener() {
		Field field = this.getDeclaringClass().getField(name());
		if (!field.isAnnotationPresent(ListenerReward.class)) return null;
		Class<? extends RewardListener> listenerReward = field.getAnnotation(ListenerReward.class).value();
		return listenerReward.getConstructor().newInstance();
	}

	@SneakyThrows
	private String getSchematicReward() {
		Field field = this.getDeclaringClass().getField(name());
		if (!field.isAnnotationPresent(SchematicReward.class)) return null;
		return field.getAnnotation(SchematicReward.class).value();
	}

	public void startReward() {
		if (this.rewardListenerInstance != null)
			return;

		RewardListener rewardListener = getRewardListener();
		if (rewardListener != null) {
			this.rewardListenerInstance = rewardListener;
			Nexus.registerListener(this.rewardListenerInstance);
			this.rewardListenerInstance.onStart();
		}
	}

	public void stopReward() {
		if (this.rewardListenerInstance == null)
			return;

		this.rewardListenerInstance.onStop();
		Nexus.unregisterListener(this.rewardListenerInstance);
		this.rewardListenerInstance = null;
	}

	public void resetReward() {
		if (this.rewardListenerInstance == null)
			return;

		this.rewardListenerInstance.onStop();
		Nexus.unregisterListener(this.rewardListenerInstance);

		this.rewardListenerInstance.onReset();
		this.rewardListenerInstance = null;
	}

	@SneakyThrows
	protected void pasteSchematic(boolean build) {
		String schematic = getSchematicReward();
		if (schematic == null) return;

		Paster paster = new WorldEditUtils(Christmas26.get().getOverworld()).paster()
			.at(Christmas26.get().getTreePaste())
			.file("christmas26/" + schematic)
			.air(false)
			.biomes(false)
			.entities(true)
			.buildMode(BuildMode.BOTTOM_TO_TOP)
			.duration(TickTime.SECOND.x(10));
		if (build)
			paster.buildQueue();
		else
			paster.pasteAsync();
	}

}
