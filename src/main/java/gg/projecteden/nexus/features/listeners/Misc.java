package gg.projecteden.nexus.features.listeners;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import com.destroystokyo.paper.event.player.PlayerArmorChangeEvent;
import com.destroystokyo.paper.event.player.PlayerArmorChangeEvent.SlotType;
import de.tr7zw.nbtapi.NBTTileEntity;
import gg.projecteden.nexus.Nexus;
import gg.projecteden.nexus.features.commands.teleport.TeleportCommand;
import gg.projecteden.nexus.features.events.y2025.halloween25.Halloween25;
import gg.projecteden.nexus.features.hub.Hub;
import gg.projecteden.nexus.features.listeners.events.PlayerDamageByPlayerEvent;
import gg.projecteden.nexus.features.listeners.events.WorldGroupChangedEvent;
import gg.projecteden.nexus.features.listeners.events.fake.FakePlayerInteractEvent;
import gg.projecteden.nexus.features.minigames.Minigames;
import gg.projecteden.nexus.features.minigames.models.Minigamer;
import gg.projecteden.nexus.features.resourcepack.customblocks.CustomBlockUtils;
import gg.projecteden.nexus.features.resourcepack.decoration.DecorationUtils;
import gg.projecteden.nexus.features.resourcepack.models.ItemModelType;
import gg.projecteden.nexus.features.vanish.Vanish;
import gg.projecteden.nexus.features.vanish.events.VanishToggleEvent;
import gg.projecteden.nexus.framework.commands.Commands;
import gg.projecteden.nexus.hooks.Hook;
import gg.projecteden.nexus.models.nerd.Rank;
import gg.projecteden.nexus.models.nickname.Nickname;
import gg.projecteden.nexus.models.tip.Tip;
import gg.projecteden.nexus.models.tip.Tip.TipType;
import gg.projecteden.nexus.models.tip.TipService;
import gg.projecteden.nexus.utils.ColorType;
import gg.projecteden.nexus.utils.Enchant;
import gg.projecteden.nexus.utils.FireworkLauncher;
import gg.projecteden.nexus.utils.IOUtils;
import gg.projecteden.nexus.utils.ItemBuilder;
import gg.projecteden.nexus.utils.ItemUtils;
import gg.projecteden.nexus.utils.MaterialTag;
import gg.projecteden.nexus.utils.PlayerUtils;
import gg.projecteden.nexus.utils.StringUtils;
import gg.projecteden.nexus.utils.Tasks;
import gg.projecteden.nexus.utils.Utils.ActionGroup;
import gg.projecteden.nexus.utils.WorldGuardUtils;
import gg.projecteden.nexus.utils.worldgroup.WorldGroup;
import gg.projecteden.nexus.utils.worldgroup.WorldGroup.SpawnType;
import io.papermc.paper.event.player.PlayerTradeEvent;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameMode;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.World.Environment;
import org.bukkit.WorldBorder;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.boss.BarColor;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.entity.AbstractHorse;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Fox;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntitySpawnEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.material.Colorable;
import org.bukkit.metadata.MetadataValue;

import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import static gg.projecteden.nexus.features.listeners.Restrictions.isPerkAllowedAt;
import static gg.projecteden.nexus.utils.Nullables.isNullOrAir;

@SuppressWarnings("SwitchStatementWithTooFewBranches")
public class Misc implements Listener {

	static {
		for (World world : Bukkit.getWorlds()) {
			// Skip main world
			if (!world.equals(Bukkit.getWorlds().get(0)))
				world.setKeepSpawnInMemory(false);

			world.setGameRule(GameRule.COMMAND_BLOCK_OUTPUT, false);
			if (WorldGroup.of(world) == WorldGroup.SURVIVAL)
				world.setDifficulty(Difficulty.HARD);

			// disable TIME_SINCE_SLEEP (used to determine when to spawn phantoms) outside the survival worlds
			WorldGroup worldGroup = WorldGroup.of(world);
			((CraftWorld) world).getHandle().paperConfig().entities.behavior.tickTimeSinceSleep = worldGroup == WorldGroup.SURVIVAL || worldGroup == WorldGroup.SKYBLOCK;
		}
	}

	@EventHandler
	public void on(PlayerTeleportEvent event) {
		final WorldBorder border = event.getTo().getWorld().getWorldBorder();
		if (border.isInside(event.getTo()))
			return;

		if (Minigamer.of(event.getPlayer()).isPlaying())
			// Trust mechanics know what they are doing
			return;

		event.setCancelled(true);
		PlayerUtils.send(event.getPlayer(), Commands.getPrefix(TeleportCommand.class) + "&cYou cannot teleport outside of the border");
	}

	@EventHandler
	public void onLightEndPortal(PlayerInteractEvent event) {
		if (event.getAction() != Action.RIGHT_CLICK_BLOCK)
			return;

		final ItemStack item = event.getItem();
		final Block block = event.getClickedBlock();
		if (isNullOrAir(item) || isNullOrAir(block))
			return;

		if (item.getType() != Material.ENDER_EYE)
			return;

		if (block.getType() != Material.END_PORTAL_FRAME)
			return;

		if (Arrays.asList(WorldGroup.SURVIVAL, WorldGroup.CHRISTMAS_26).contains(WorldGroup.of(block)))
			return;

		event.setCancelled(true);
	}

	@EventHandler
	public void onPlaceOnLight(BlockPlaceEvent event) {
		if (event.isCancelled())
			return;

		Block block = event.getBlock();
		BlockState oldBlockState = event.getBlockReplacedState();
		if (oldBlockState.getType() != Material.LIGHT)
			return;

		if (block.getType() == Material.LIGHT)
			return;

		// replace lantern light
		if (CustomBlockUtils.removeLight(event.getBlock(), oldBlockState.getBlockData()))
			return;

		event.setCancelled(true);
		PlayerUtils.send(event.getPlayer(), "&c&lHey! &7There's a light block there.");
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onLightInteract(PlayerInteractEvent event) {
		if (event.getAction() != Action.LEFT_CLICK_BLOCK)
			return;

		if (event.getPlayer().getGameMode() != GameMode.SURVIVAL)
			return;

		final Block block = event.getClickedBlock();
		if (isNullOrAir(block) || block.getType() != Material.LIGHT)
			return;

		final ItemStack item = event.getItem();
		if (isNullOrAir(item) || item.getType() != Material.LIGHT)
			return;

		if (!new BlockBreakEvent(block, event.getPlayer()).callEvent())
			return;

		block.setType(Material.AIR);
		block.getWorld().dropItemNaturally(block.getLocation().toCenterLocation(), new ItemStack(Material.LIGHT));
	}

	@EventHandler
	public void onVanishToggleEvent(VanishToggleEvent event) {
		Nexus.getOpenInv().setSilentContainerStatus(event.getPlayer(), event.getUser().isVanished());
	}

	@EventHandler
	public void onHangingBreakByEntity(HangingBreakByEntityEvent event) {
		if (event.getRemover() instanceof Projectile)
			event.setCancelled(true);
	}

	@EventHandler
	public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
		if (event.getEntity() instanceof ItemFrame)
			if (event.getDamager() instanceof Projectile)
				event.setCancelled(true);
	}

	@EventHandler
	public void onDamageArmorStand(EntityDamageByEntityEvent event) {
		if (!event.getEntityType().equals(EntityType.ARMOR_STAND))
			return;

		if (!event.getCause().equals(DamageCause.ENTITY_EXPLOSION))
			return;

		if (event.getDamager() instanceof Player)
			return;

		if (WorldGroup.of(event.getEntity()) != WorldGroup.SURVIVAL)
			return;

		event.setCancelled(true);
	}

	private static final Map<EquipmentSlot, MaterialTag> slots = Map.of(
		EquipmentSlot.HEAD, MaterialTag.ALL_HELMETS,
		EquipmentSlot.CHEST, new MaterialTag(MaterialTag.ALL_CHESTPLATES).append(Material.ELYTRA),
		EquipmentSlot.LEGS, MaterialTag.ALL_LEGGINGS,
		EquipmentSlot.FEET, MaterialTag.ALL_BOOTS
	);

	private static final List<Material> ARMOR_SWAP_IGNORE = List.of(
		Material.IRON_BLOCK,
		Material.GOLD_BLOCK,
		Material.CAULDRON
	);

	@EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
	public void onPlayerInteract(PlayerInteractEvent event) {
		if (event instanceof FakePlayerInteractEvent)
			return;

		if (!ActionGroup.RIGHT_CLICK.applies(event))
			return;

		if (event.getClickedBlock() != null)
			if (ARMOR_SWAP_IGNORE.contains(event.getClickedBlock().getType()))
				return;

		if (event.getHand() != EquipmentSlot.HAND)
			return;

		final ItemStack item = event.getItem();
		final PlayerInventory inventory = event.getPlayer().getInventory();

		for (EquipmentSlot slot : slots.keySet()) {
			final MaterialTag tag = slots.get(slot);
			if (!tag.isTagged(item))
				continue;

			final ItemStack existing = ItemUtils.clone(inventory.getItem(slot));
			if (!isNullOrAir(existing) && existing.getItemMeta().hasEnchant(Enchant.BINDING_CURSE))
				continue;

			final PlayerArmorChangeEvent armorChangeEvent = new PlayerArmorChangeEvent(event.getPlayer(), SlotType.valueOf(slot.name()), existing, item);
			if (!armorChangeEvent.callEvent())
				continue;

			inventory.setItem(EquipmentSlot.HAND, existing);
			inventory.setItem(slot, ItemUtils.clone(item));
			event.getPlayer().playSound(event.getPlayer().getLocation(), Sound.ITEM_ARMOR_EQUIP_GENERIC, 1f, 1f);
			return;
		}
	}

	@EventHandler
	public void onCoralDeath(BlockFadeEvent event) {
		Block block = event.getBlock();
		if (MaterialTag.ALL_CORALS.isTagged(block.getType())) {
			WorldGroup worldGroup = WorldGroup.of(block.getWorld());
			if (WorldGroup.CREATIVE == worldGroup || WorldGroup.ADVENTURE == worldGroup || WorldGroup.MINIGAMES == worldGroup)
				event.setCancelled(true);
		}
	}

	@EventHandler
	public void onEntityTarget(EntityTargetEvent event) {
		if (event.getTarget() == null)
			return;

		final EntityType attackerType = event.getEntity().getType();
		final EntityType targetType = event.getTarget().getType();

		if (attackerType != EntityType.AXOLOTL && attackerType != EntityType.FOX)
			return;

		if (targetType != EntityType.TROPICAL_FISH && targetType != EntityType.SALMON)
			return;

		event.setCancelled(true);
	}

	@EventHandler
	public void onDamage(EntityDamageEvent event) {
		if (event.getEntity() instanceof AbstractHorse)
			if (event.getCause().equals(DamageCause.SUFFOCATION))
				event.setCancelled(true);

		if (event.getEntity() instanceof Fox)
			if (event.getCause().equals(DamageCause.DROWNING))
				event.setCancelled(true);

		if (event.getEntity() instanceof Player player)
			if (event.getCause() == DamageCause.VOID)
				if (player.getGameMode() == GameMode.SPECTATOR)
					event.setCancelled(true);
	}

	@EventHandler
	public void onWanderingTraderSpawn(EntitySpawnEvent event) {
		List<EntityType> types = Arrays.asList(EntityType.WANDERING_TRADER, EntityType.TRADER_LLAMA);
		List<WorldGroup> worlds = Arrays.asList(WorldGroup.SURVIVAL, WorldGroup.SKYBLOCK);

		if (!types.contains(event.getEntity().getType()))
			return;

		if (worlds.contains(WorldGroup.of(event.getLocation().getWorld())))
			return;

		event.setCancelled(true);
	}

	@EventHandler
	public void onVoidDamage(EntityDamageEvent event) {
		if (event.isCancelled())
			return;

		if (!(event.getEntity() instanceof Player player))
			return;

		if (event.getCause() != DamageCause.VOID)
			return;

		if (player.getWorld().getEnvironment() == Environment.THE_END)
			return;

		if (Minigamer.of(player).isPlaying())
			return;

		SpawnType spawnType = WorldGroup.of(player).getSpawnType();
		if (spawnType == null)
			return;

		spawnType.teleport(player);
	}

	@EventHandler
	public void onPlayerDamageByPlayer(PlayerDamageByPlayerEvent event) {
		if (event.getPlayer().getUniqueId().equals(event.getAttacker().getUniqueId()))
			event.getOriginalEvent().setCancelled(true);
	}

	@EventHandler
	public void onFireworkDamage(EntityDamageByEntityEvent event) {
		if (!(event.getDamager() instanceof Firework firework))
			return;

		if (!firework.hasMetadata(FireworkLauncher.METADATA_KEY_DAMAGE))
			return;

		for (MetadataValue value : firework.getMetadata(FireworkLauncher.METADATA_KEY_DAMAGE))
			if (!value.asBoolean())
				event.setCancelled(true);
	}

	@EventHandler
	public void onBreakEmptyShulkerBox(BlockBreakEvent event) {
		if (!MaterialTag.SHULKER_BOXES.isTagged(event.getBlock().getType()))
			return;

		if (!event.getPlayer().getGameMode().equals(GameMode.CREATIVE))
			return;

		NBTTileEntity tileEntityNBT = new NBTTileEntity(event.getBlock().getState());
		if (!tileEntityNBT.asNBTString().contains("Items:[")) {
			event.setCancelled(true);
			event.getBlock().setType(Material.AIR);
		}
	}

	@EventHandler
	public void on(WorldGroupChangedEvent event) {
		final Player player = event.getPlayer();

		switch (event.getNewWorldGroup()) {
			case MINIGAMES -> {
				if (Hook.LIBSDISGUISES.isDisguised(player))
					if (event.getOldWorldGroup() != WorldGroup.MINIGAMES)
						Hook.LIBSDISGUISES.undisguiseToAll(player);
			}
		}
	}

	@EventHandler
	public void resetPlayerTime(WorldGroupChangedEvent event) {
		Tasks.wait(10, () -> {
			if (Halloween25.isEventActive(event.getPlayer())) // TODO If in time-lock region, return
				if (Minigames.isInMinigameLobby(event.getPlayer()) || Hub.isAtHub(event.getPlayer()))
					return;
			event.getPlayer().resetPlayerTime();
		});
	}

	// ImageOnMap rotating frames on placement; rotate back one before placement to offset
	@EventHandler
	public void onMapHang(PlayerInteractEntityEvent event) {
		if (event.getHand() != EquipmentSlot.HAND)
			return;

		Entity entity = event.getRightClicked();
		if (!(entity instanceof ItemFrame itemFrame))
			return;

		ItemStack tool = ItemUtils.getTool(event.getPlayer());
		if (tool == null)
			return;

		if (tool.getType() != Material.FILLED_MAP)
			return;

		int mapId = ((MapMeta) tool.getItemMeta()).getMapId();
		if (!Paths.get("plugins/ImageOnMap/images/map" + mapId + ".png").toFile().exists())
			return;

		if (!isNullOrAir(itemFrame.getItem()))
			return;

		itemFrame.setRotation(itemFrame.getRotation().rotateCounterClockwise());
	}

	@EventHandler
	public void onBlockPlace(BlockPlaceEvent event) {
		if (WorldGroup.of(event.getPlayer()) != WorldGroup.SURVIVAL)
			return;

		if (!MaterialTag.CONCRETE_POWDERS.isTagged(event.getBlock().getType()))
			return;

		TipService tipService = new TipService();
		Tip tip = tipService.get(event.getPlayer());
		if (tip.show(TipType.CONCRETE))
			PlayerUtils.send(event.getPlayer(), "&3Did you know? &e- &3You can craft powdered concrete into concrete using a water bucket. &c/customrecipes");
	}

	@EventHandler
	public void on(EntityAddToWorldEvent event) {
		if (!(event.getEntity() instanceof EnderDragon dragon))
			return;

		var start = Bukkit.getCurrentTick();
		AtomicInteger taskId = new AtomicInteger();
		taskId.set(Tasks.repeat(0, 1, () -> {
			if (dragon.getBossBar() == null)
				return;

			var ticks = Bukkit.getCurrentTick() - start;
			Nexus.log("[Dragon] Found boss bar after " + ticks + " ticks, setting color to purple");
			dragon.getBossBar().setColor(BarColor.PURPLE);
			Tasks.cancel(taskId.get());
		}));
	}

	@EventHandler
	public void on(EntityDamageByEntityEvent event) {
		if (!event.getCause().equals(DamageCause.ENTITY_EXPLOSION)) return;
		if (!(event.getDamager() instanceof Creeper)) return;
		if (!(event.getEntity() instanceof Creeper creeper)) return;
		
		double health = creeper.getHealth() - event.getFinalDamage();
		if (health <= 0)
			event.setCancelled(true);

		creeper.ignite();
	}

	@EventHandler
	public void on(PlayerJoinEvent event) {
		final Player player = event.getPlayer();
		final Location location = player.getLocation();
		if (location.getWorld() != Bukkit.getWorlds().get(0))
			return;

		if (Rank.of(player).isAdmin())
			return;

		final WorldGuardUtils worldguard = new WorldGuardUtils(player);
		if (worldguard.getRegionsAt(location).size() != 0)
			return;

		SpawnType.HUB.teleport(player);
	}

	@EventHandler
	public void onShulkerDye(PlayerInteractEntityEvent event) {
		if (!(event.getRightClicked() instanceof Colorable colorable))
			return;

		var player = event.getPlayer();
		if (!isPerkAllowedAt(player, event.getRightClicked().getLocation()))
			return;

		if (Vanish.isVanished(player))
			return;

		var tool = player.getInventory().getItem(event.getHand());
		if (isNullOrAir(tool))
			return;

		boolean isDye = MaterialTag.DYES.isTagged(tool.getType());
		boolean isPaintbrush = ItemModelType.PAINTBRUSH.is(tool);
		if (!(isDye || isPaintbrush))
			return;

		ColorType color;
		if (isDye)
			color = ColorType.of(tool.getType());
		else
			color = ColorType.ofClosest(new ItemBuilder(tool).dyeColor());

		if (color == null)
			return;

		var dyeColor = color.getSimilarDyeColor();

		colorable.setColor(dyeColor);
		if (player.getGameMode() != GameMode.CREATIVE)
			if (isDye)
				tool.subtract();
			else
				DecorationUtils.usePaintbrush(player, tool);
	}

	@EventHandler
	public void on(PlayerTradeEvent event) {
		IOUtils.fileAppend("trades", "[%s] %s traded %s for %s at %s".formatted(LocalDateTime.now(), Nickname.of(event.getPlayer()), event.getTrade().getIngredients().stream().map(StringUtils::pretty).collect(Collectors.joining(", ")), StringUtils.pretty(event.getTrade().getResult()), StringUtils.xyzw(event.getVillager())));
	}

}
