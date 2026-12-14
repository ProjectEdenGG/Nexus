package gg.projecteden.nexus.features.godmode;

import gg.projecteden.nexus.features.commands.staff.CheatsCommand;
import gg.projecteden.nexus.features.godmode.events.GodmodeActivatedEvent;
import gg.projecteden.nexus.features.godmode.events.GodmodeDeactivatedEvent;
import gg.projecteden.nexus.features.vanish.Vanish;
import gg.projecteden.nexus.framework.commands.models.CustomCommand;
import gg.projecteden.nexus.framework.commands.models.annotations.*;
import gg.projecteden.nexus.framework.commands.models.annotations.Permission.Group;
import gg.projecteden.nexus.framework.commands.models.annotations.Redirects.Redirect;
import gg.projecteden.nexus.framework.commands.models.events.CommandEvent;
import gg.projecteden.nexus.framework.exceptions.postconfigured.InvalidInputException;
import gg.projecteden.nexus.models.godmode.Godmode;
import gg.projecteden.nexus.models.godmode.GodmodeService;
import gg.projecteden.nexus.models.nerd.Nerd;
import gg.projecteden.nexus.utils.ActionBarPill;
import gg.projecteden.nexus.utils.ActionBarUtils;
import gg.projecteden.nexus.utils.PlayerUtils.OnlinePlayers;
import gg.projecteden.nexus.utils.Tasks;
import gg.projecteden.nexus.utils.worldgroup.WorldGroup;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Aliases("god")
@Redirect(from = "/god", to = "/godmode") // WorldEdit overriding our alias
@NoArgsConstructor
@Permission(Group.STAFF)
public class GodmodeCommand extends CustomCommand implements Listener {
	private static final ActionBarPill PILL = new ActionBarPill(ActionBarPill.Side.LEFT, "GOD",
		NamedTextColor.GOLD, "God mode enabled", -10);

	private final GodmodeService service = new GodmodeService();

	public GodmodeCommand(@NonNull CommandEvent event) {
		super(event);
	}

	private static final Map<UUID, Boolean> lastKnown = new HashMap<>();
	private static final Set<UUID> showing = new HashSet<>();

	@EventHandler
	public void onQuit(PlayerQuitEvent event) {
		lastKnown.remove(event.getPlayer().getUniqueId());
		showing.remove(event.getPlayer().getUniqueId());
	}

	static {
		Tasks.repeat(0, 1, () -> {
			for (Player player : OnlinePlayers.getAll()) {
				final Godmode godmode = Godmode.of(player);

				boolean active = godmode.isActive();
				boolean previous = lastKnown.getOrDefault(player.getUniqueId(), false);
				if (active != previous) {
					if (active)
						new GodmodeActivatedEvent(godmode).callEvent();
					else
						new GodmodeDeactivatedEvent(godmode).callEvent();
					active = godmode.isActive();
				}
				lastKnown.put(player.getUniqueId(), active);

				// Temporary login, respawn and vanish protection alone aren't /god.
				if (active && godmode.isEnabled()) {
					if (showing.add(player.getUniqueId()) || Bukkit.getCurrentTick() % 40 == 0)
						PILL.show(player, "god");
				} else if (showing.remove(player.getUniqueId()))
					ActionBarUtils.clear(player, "god");
			}
		});
	}

	@Path("[enable] [player]")
	@Description("Toggle god mode, preventing damage and mob targeting")
	void run(Boolean enable, @Arg(value = "self", permission = Group.SENIOR_STAFF) Godmode user) {
		Player player = user.getOnlinePlayer();
		if (Godmode.getDisabledWorlds().contains(WorldGroup.of(player)))
			throw new InvalidInputException("You cannot enable god mode in this world");

		if (enable == null)
			enable = !user.isActive();

		if (enable && !CheatsCommand.canEnableCheats(player))
			throw new InvalidInputException("You cannot enable cheats in this world");

		user.setEnabled(enable);
		service.save(user);

		if (enable && player.getHealth() != 0) {
			player.setHealth(player.getMaxHealth());
			player.setFoodLevel(20);
		}

		send(player, PREFIX + (enable ? "&aEnabled" : "&cDisabled"));
		if (!isSelf(player))
			send(PREFIX + "Godmode " + (enable ? "&aenabled" : "&cdisabled") + " &3for &e" + player.getName());
	}

	private boolean hasGodmode(Player player) {
		return new GodmodeService().get(player).isActive();
	}

	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	public void onEntityDamage(final EntityDamageEvent event) {
		if (event.getEntity() instanceof final Player player)
			if (hasGodmode(player)) {
				player.setFireTicks(0);
				player.setRemainingAir(player.getMaximumAir());
				event.setCancelled(true);
			}
	}

	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	public void onEntityCombust(final EntityCombustEvent event) {
		if (event.getEntity() instanceof Player player)
			if (hasGodmode(player))
				event.setCancelled(true);
	}

	@EventHandler(priority = EventPriority.MONITOR)
	public void onEntityCombustByEntity(final EntityCombustByEntityEvent event) {
		if (event.getCombuster() instanceof Arrow combuster && event.getEntity() instanceof Player player)
			if (combuster.getShooter() instanceof Player)
				if (hasGodmode(player))
					event.setCancelled(true);
	}

	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	public void onFoodLevelChange(final FoodLevelChangeEvent event) {
		if (event.getEntity() instanceof Player player)
			if (hasGodmode(player)) {
				player.setFoodLevel(20);
				player.setSaturation(10);
				event.setCancelled(true);
			}
	}

	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	public void onPotionSplashEvent(final PotionSplashEvent event) {
		for (LivingEntity entity : event.getAffectedEntities())
			if (entity instanceof Player player)
				if (hasGodmode(player) || player.getGameMode() == GameMode.CREATIVE || Vanish.isVanished(player))
					event.setIntensity(player, 0f);
	}

	@EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
	public void onEntityTarget(final EntityTargetLivingEntityEvent event) {
		if (event.getEntity().getType() == EntityType.EXPERIENCE_ORB)
			return;

		if (!(event.getTarget() instanceof Player player))
			return;

		if (hasGodmode(player))
			event.setCancelled(true);

		else if (!Nerd.of(player).hasMovedAfterTeleport())
			event.setCancelled(true);
	}

	@EventHandler
	public void on(EntityDamageByEntityEvent event) {
		if (!(event.getEntity() instanceof Player player))
			return;

		if (Nerd.of(player).hasMovedAfterTeleport())
			return;

		event.setCancelled(true);
	}

}
