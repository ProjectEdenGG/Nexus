package gg.projecteden.nexus.features.commands.staff.admin;

import gg.projecteden.nexus.framework.commands.models.CustomCommand;
import gg.projecteden.nexus.framework.commands.models.annotations.Description;
import gg.projecteden.nexus.framework.commands.models.annotations.Path;
import gg.projecteden.nexus.framework.commands.models.annotations.Permission;
import gg.projecteden.nexus.framework.commands.models.annotations.Permission.Group;
import gg.projecteden.nexus.framework.commands.models.events.CommandEvent;
import gg.projecteden.nexus.utils.Tasks;
import lombok.NoArgsConstructor;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.LargeFireball;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@NoArgsConstructor
@Permission(Group.ADMIN)
public class HellfireCommand extends CustomCommand implements Listener {
	private static final Map<UUID, Hellfire> active = new HashMap<>();

	public HellfireCommand(CommandEvent event) {
		super(event);
	}

	@Path
	@Description("Rise in flames and hover. Right-click to summon a fireball and sneak to stop")
	public void hellfire() {
		active.computeIfAbsent(uuid(), ignored -> new Hellfire(player()));
	}

	private static class Hellfire {
		private static final int CHARGE = 30;
		private final Player player;
		private final int task;
		private int ticks;
		private Location target;
		private boolean hovering;
		private boolean hadGravity;

		Hellfire(Player player) {
			this.player = player;
			task = Tasks.repeat(0, 1, this::tick);
		}

		void tick() {
			Location feet = player.getLocation();
			if (ticks < CHARGE) {
				if (ticks % 6 == 0)
					player.getWorld().playSound(feet, Sound.ITEM_FIRECHARGE_USE, 0.5f, 0.6f + ticks * 0.05f);

				double radius = 3.0 * (CHARGE - ticks++) / CHARGE;
				flames(feet.add(0, 0.1, 0), radius, 32, 0);
				return;
			}

			if (target == null) {
				target = feet.clone().add(0, 15, 0);
				player.getWorld().playSound(feet, Sound.ENTITY_GENERIC_EXPLODE, 0.8f, 0.7f);
				player.getWorld().playSound(feet, Sound.ENTITY_ENDER_DRAGON_FLAP, 1f, 1.2f);
			}

			if (!hovering) {
				double remaining = target.getY() - feet.getY();
				if (remaining > 0.5) {
					player.getWorld().spawnParticle(Particle.FLAME, feet.subtract(0, 0.3, 0), 12, 0.25, 0.2, 0.25, 0.03);
					player.setVelocity(new Vector(0, Math.min(1.5, remaining), 0));
					return;
				}

				hadGravity = player.hasGravity();
				player.setGravity(false);
				player.setVelocity(new Vector());
				target.setYaw(feet.getYaw());
				target.setPitch(feet.getPitch());
				player.teleport(target);
				hovering = true;
				player.getWorld().playSound(target, Sound.BLOCK_BEACON_POWER_SELECT, 0.7f, 1.4f);
			}

			if (player.getTicksLived() % 40 == 0)
				player.getWorld().playSound(target, Sound.BLOCK_FIRE_AMBIENT, 0.35f, 0.9f);

			flames(target.clone().add(0, 1, 0), 0.8, 3, player.getTicksLived() * 0.2);
		}

		void flames(Location center, double radius, int count, double time) {
			for (int i = 0; i < count; i++) {
				double angle = time + i * Math.TAU / count;
				double y = hovering ? Math.sin(time + i) * 0.4 : 0;
				Location point = center.clone().add(Math.cos(angle) * radius, y, Math.sin(angle) * radius);
				center.getWorld().spawnParticle(hovering ? Particle.SMALL_FLAME : Particle.FLAME, point, 1, 0, 0, 0, 0);
			}
		}
	}

	@EventHandler
	public void onMove(PlayerMoveEvent event) {
		Hellfire effect = active.get(event.getPlayer().getUniqueId());
		if (effect == null || !effect.hovering || !event.hasChangedPosition())
			return;

		Location to = event.getTo();
		to.setX(effect.target.getX());
		to.setY(effect.target.getY());
		to.setZ(effect.target.getZ());
		event.setTo(to);
	}

	@EventHandler
	public void onClick(PlayerInteractEvent event) {
		if (event.getHand() != EquipmentSlot.HAND || !event.getAction().isRightClick())
			return;

		Player player = event.getPlayer();
		Hellfire effect = active.get(player.getUniqueId());
		if (effect == null || !effect.hovering)
			return;

		event.setCancelled(true);
		Location eye = player.getEyeLocation();
		Location spawn = eye.add(eye.getDirection().multiply(2));
		player.getWorld().playSound(spawn, Sound.ENTITY_BLAZE_SHOOT, 0.7f, 0.8f);
		player.getWorld().spawn(spawn, LargeFireball.class, fireball -> {
			fireball.setVelocity(new Vector());
			fireball.setAcceleration(new Vector());
		});
	}

	@EventHandler
	public void onSneak(PlayerToggleSneakEvent event) {
		Player player = event.getPlayer();
		if (event.isSneaking() && active.containsKey(player.getUniqueId())) {
			stop(player);
			player.getWorld().playSound(player.getLocation(), Sound.BLOCK_FIRE_EXTINGUISH, 0.7f, 0.8f);
		}
	}

	@EventHandler
	public void onQuit(PlayerQuitEvent event) {
		stop(event.getPlayer());
	}

	@EventHandler
	public void onDeath(PlayerDeathEvent event) {
		stop(event.getEntity());
	}

	private static void stop(Player player) {
		Hellfire effect = active.remove(player.getUniqueId());
		if (effect == null)
			return;

		Tasks.cancel(effect.task);
		if (effect.hovering)
			player.setGravity(effect.hadGravity);
	}
}
