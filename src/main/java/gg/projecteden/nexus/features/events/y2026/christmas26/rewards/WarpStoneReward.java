package gg.projecteden.nexus.features.events.y2026.christmas26.rewards;

import gg.projecteden.nexus.utils.ActionBarUtils;
import gg.projecteden.api.common.utils.TimeUtils.TickTime;
import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26;
import gg.projecteden.nexus.features.events.y2026.christmas26.rewards.models.RewardListener;
import gg.projecteden.nexus.features.resourcepack.models.ItemModelType;
import gg.projecteden.nexus.models.christmas26.Christmas26User;
import gg.projecteden.nexus.models.christmas26.Christmas26UserService;
import gg.projecteden.nexus.models.cooldown.CooldownService;
import gg.projecteden.nexus.utils.Enchant;
import gg.projecteden.nexus.utils.ItemBuilder;
import gg.projecteden.nexus.utils.JsonBuilder;
import gg.projecteden.nexus.utils.PlayerUtils;
import gg.projecteden.nexus.utils.StringUtils;
import gg.projecteden.nexus.utils.Tasks;
import gg.projecteden.nexus.utils.worldgroup.WorldGroup;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Consumable;
import io.papermc.paper.datacomponent.item.UseCooldown;
import io.papermc.paper.datacomponent.item.consumable.ItemUseAnimation;
import io.papermc.paper.registry.keys.SoundEventKeys;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.UUID;

public class WarpStoneReward extends RewardListener {

	public static final Christmas26UserService SERVICE = new Christmas26UserService();
	private static final int CHARGE_TICKS = 60;
	public static final NamespacedKey KEY = new NamespacedKey("nexus", "warp_stone");

	private final Set<UUID> charging = new HashSet<>();
	private int particleTaskId;

	public static ItemStack ITEM = new ItemBuilder(ItemModelType.GEM_TANZANITE)
		.material(Material.PAPER)
		.name("&dWarp Stone")
		.pdc(pdc -> pdc.set(KEY, PersistentDataType.BOOLEAN, true))
		.component(DataComponentTypes.CONSUMABLE, Consumable.consumable()
			.consumeSeconds(CHARGE_TICKS / 20f)
			.animation(ItemUseAnimation.BOW)
			.sound(SoundEventKeys.INTENTIONALLY_EMPTY)
			.hasConsumeParticles(false)
			.build())
		.component(DataComponentTypes.USE_COOLDOWN, UseCooldown.useCooldown(3600.0f)
			.cooldownGroup(KEY)
			.build())
		.build();

	@Override
	public void onStart() {
		this.particleTaskId = startParticleTask();

		Christmas26.get().getOnlinePlayers().forEach(this::give);
	}

	@Override
	public void onStop() {
		Tasks.cancel(this.particleTaskId);
	}

	@Override
	public void onReset() {
	}

	private boolean isWarpStone(ItemStack item) {
		return item != null && item.hasItemMeta() &&
			item.getItemMeta().getPersistentDataContainer().has(KEY);
	}

	@EventHandler
	public void onConsume(PlayerItemConsumeEvent event) {
		if (!isWarpStone(event.getItem()))
			return;

		event.setCancelled(true);

		Player player = event.getPlayer();
		teleport(player);
		player.setCooldown(KEY, (int) TickTime.HOUR.x(1));
	}

	@EventHandler
	public void onJoin(PlayerJoinEvent event) {
		Christmas26User user = SERVICE.get(event.getPlayer());

		LocalDateTime expiration = user.getLastUseWarpStone();
		if (expiration == null) return;
		expiration = expiration.plusHours(1);

		long remaining = Duration.between(LocalDateTime.now(), expiration).toMillis();

		if (remaining <= 0)
			return;

		event.getPlayer().setCooldown(KEY, (int) Math.ceil(remaining / 50.0));
	}

	private void teleport(Player player) {
		Location spawn = Christmas26.get().getSpawn();

		player.getWorld().spawnParticle(Particle.REVERSE_PORTAL, player.getLocation().add(0, 1, 0), 60, 0.5, 1, 0.5, 0.1);
		player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1f);

		player.teleport(spawn);

		player.getWorld().spawnParticle(Particle.REVERSE_PORTAL, spawn.clone().add(0, 1, 0), 60, 0.5, 1, 0.5, 0.1);
		player.getWorld().playSound(spawn, Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1.2f);
		player.getWorld().playSound(spawn, Sound.BLOCK_BEACON_ACTIVATE, 1f, 1.2f);

		SERVICE.edit(player, user -> user.setLastUseWarpStone(LocalDateTime.now()));
	}

	public int startParticleTask() {
		return Tasks.repeat(0, 1, () -> {
			Christmas26.get().getOnlinePlayers().forEach(player -> {
				ItemStack item = player.getActiveItem();

				if (!player.isHandRaised() || !isWarpStone(item)) {
					charging.remove(player.getUniqueId());
					return;
				}

				int usedTicks = player.getActiveItemUsedTime();
				boolean firstTick = charging.add(player.getUniqueId());

				boolean playPulse = firstTick || switch (usedTicks) {
					case 15, 27, 37, 45, 51, 55, 58 -> true;
					default -> false;
				};

				if (playPulse) {
					float progress = Math.min(1f, usedTicks / (float) CHARGE_TICKS);
					float pitch = 0.55f + 1.35f * progress;
					player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDER_EYE_DEATH, 0.7f, pitch);
				}

				spawnChargeParticles(player);
			});
		});
	}

	private void spawnChargeParticles(Player player) {
		Location location = player.getLocation().add(0, 1, 0);
		double time = player.getTicksLived() * 0.2;

		for (int i = 0; i < 3; i++) {
			double angle = time + i * (Math.PI * 2 / 3);
			double radius = 0.8;

			double x = Math.cos(angle) * radius;
			double z = Math.sin(angle) * radius;

			player.getWorld().spawnParticle(
				Particle.DUST,
				location.clone().add(x, Math.sin(time + i) * 0.4, z),
				1,
				new Particle.DustOptions(Color.fromRGB(160, 80, 255), 1.2f)
			);
		}
	}

	@EventHandler
	public void onClickOnCooldown(PlayerInteractEvent event) {
		if (!isWarpStone(event.getItem())) return;
		Christmas26User user = SERVICE.get(event.getPlayer());

		LocalDateTime expiration = user.getLastUseWarpStone();
		if (expiration == null) return;

		expiration = expiration.plusHours(1);
		long remaining = Duration.between(LocalDateTime.now(), expiration).toMillis();

		if (remaining <= 0) return;

		event.setCancelled(true);

		long minutes = 1 + (remaining - 1) / 60_000;
		String unit = minutes == 60 ? "hour" : StringUtils.plural("min", minutes);
		if (minutes == 60)
			minutes = 1;

		ActionBarUtils.sendActionBar(event.getPlayer(), new JsonBuilder("&cThe warp stone is still on cooldown (" + minutes + " " + unit + ")").build());
	}

	@EventHandler
	public void onJoinGive(PlayerJoinEvent event) {
		handleGive(event.getPlayer());
	}

	@EventHandler
	public void onSwapWorld(PlayerChangedWorldEvent event) {
		handleGive(event.getPlayer());
	}

	public void handleGive(Player player) {
		if (WorldGroup.of(player) != WorldGroup.CHRISTMAS_26) return;
		Christmas26User user = SERVICE.get(player.getPlayer());
		if (user.isGivenWarpStone()) return;
		give(player);
	}

	public void give(Player player) {
		if (SERVICE.get(player.getPlayer()).isGivenWarpStone()) return;
		PlayerUtils.giveItemAndMailExcess(player, ITEM.clone(), WorldGroup.CHRISTMAS_26);
		new JsonBuilder(StringUtils.getPrefix("Christmas Chaos"))
			.next("You were given a &dWarp Stone &ebecause the Ender Pearl goal was met");

		SERVICE.edit(player, user -> user.setGivenWarpStone(true));
	}

	@EventHandler
	public void onDeath(PlayerDeathEvent event) {
		final Iterator<ItemStack> drops = event.getDrops().iterator();
		while (drops.hasNext()) {
			ItemStack drop = drops.next();
			if (!isWarpStone(drop))
				continue;

			drops.remove();
			event.getItemsToKeep().add(drop);
		}
	}

}
