package gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers;

import gg.projecteden.nexus.utils.ActionBarUtils;
import gg.projecteden.api.common.utils.TimeUtils.TickTime;
import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.models.AttributeModifierListener;
import gg.projecteden.nexus.models.nerd.Nerd;
import gg.projecteden.nexus.utils.JsonBuilder;
import gg.projecteden.nexus.utils.Tasks;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class HotPotatoHandler extends AttributeModifierListener {

	private record State(UUID holder, UUID previousHolder, int remaining, int drainDelay, int lostHealth) { }

	private static final int MIN_PLAYERS = 3;
	private static final int HOLD_SECONDS = 5 * 60;
	private static final int DRAIN_INTERVAL = 10;
	private static final int MIN_HEALTH = 2;
	private static final int MAX_LOSS = 18;

	private UUID holder;
	private UUID previousHolder;
	private int remaining;
	private int drainDelay;
	private int lostHealth;
	private int taskId;

	public HotPotatoHandler() {
		super("hot_potato", Attribute.MAX_HEALTH);
	}

	@Override
	public void onStart() {
		State state = loadState(State.class);
		if (state != null) {
			holder = state.holder();
			previousHolder = state.previousHolder();
			remaining = state.remaining();
			drainDelay = state.drainDelay();
			lostHealth = state.lostHealth();
		}
		taskId = repeat(TickTime.SECOND, TickTime.SECOND, this::tick);
	}

	@Override
	public void onStop() {
		Tasks.cancel(taskId);
		saveState(new State(holder, previousHolder, remaining, drainDelay, lostHealth));
	}

	@Override
	public void onReset() {
		Tasks.cancel(taskId);
		super.onReset();
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onMeleeHit(EntityDamageByEntityEvent event) {
		if (event.getCause() != DamageCause.ENTITY_ATTACK && event.getCause() != DamageCause.ENTITY_SWEEP_ATTACK) return;
		if (event.getFinalDamage() <= 0) return;
		if (!(event.getDamager() instanceof Player from) || !from.getUniqueId().equals(holder)) return;
		if (!(event.getEntity() instanceof Player to) || !appliesTo(from) || !isParticipating(to)) return;
		if (to.getUniqueId().equals(previousHolder)) return;
		if (participants().size() < MIN_PLAYERS) return;

		// Let the hit resolve first so a lethal hit doesn't pass the potato.
		Tasks.wait(1, () -> {
			if (!from.getUniqueId().equals(holder) || !from.isOnline() || !to.isOnline()) return;
			if (!appliesTo(from) || !isParticipating(to) || participants().size() < MIN_PLAYERS) return;

			givePotato(to, from);
		});
	}

	private void tick() {
		var players = participants();
		Player current = holder == null ? null : Bukkit.getPlayer(holder);
		if (players.size() < MIN_PLAYERS) {
			if (current != null) {
				clearPenalty(current);
				if (isParticipating(current))
					ActionBarUtils.sendActionBar(current, new JsonBuilder("&7Hot Potato is paused until three players are in the event."));
			}
			return;
		}

		if (current == null || !players.contains(current)) {
			givePotato(players.get(ThreadLocalRandom.current().nextInt(players.size())), current);
			return;
		}

		if (remaining > 0)
			--remaining;
		if (remaining == 0 && --drainDelay <= 0) {
			lostHealth = Math.min(MAX_LOSS, lostHealth + 2);
			drainDelay = DRAIN_INTERVAL;
		}
		applyPenalty(current);

		String timer = "%d:%02d".formatted(remaining / 60, remaining % 60);
		if (isParticipating(current))
			ActionBarUtils.sendActionBar(current, new JsonBuilder(remaining > 0 ? "&6Hot Potato &e" + timer : "&cHot Potato is draining your hearts!"));
	}

	private List<? extends Player> participants() {
		return Christmas26.get().getOnlinePlayers().get().stream().filter(this::isParticipating).toList();
	}

	private void givePotato(Player player, Player from) {
		if (from != null)
			clearPenalty(from);

		previousHolder = holder;
		holder = player.getUniqueId();
		remaining = HOLD_SECONDS;
		drainDelay = 0;
		lostHealth = 0;
		player.showTitle(Title.title(
			new JsonBuilder("&c&lHOT POTATO!").asComponent(),
			new JsonBuilder("&6You've got it. Hit someone to pass it on!").asComponent(),
			Title.Times.times(Duration.ZERO, Duration.ofSeconds(2), Duration.ofMillis(400))
		));
		player.playSound(player.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, .7f, .7f);
		player.playSound(player.getLocation(), Sound.ENTITY_BLAZE_HURT, 1f, 1.4f);
		var center = player.getLocation().add(0, 1, 0);
		var world = player.getWorld();
		world.spawnParticle(Particle.FLAME, center, 40, .45, .55, .45, .08);
		world.spawnParticle(Particle.LARGE_SMOKE, center, 14, .3, .4, .3, .04);
		announce(Nerd.of(player).getColoredName() + " &6has the hot potato!");
	}

	private void applyPenalty(Player player) {
		if (lostHealth == 0) return;

		var health = player.getAttribute(Attribute.MAX_HEALTH);
		clearPenalty(player);
		double normalMaximum = health.getValue();
		double maximum = Math.max(MIN_HEALTH, normalMaximum - lostHealth);
		setModifier(player, Attribute.MAX_HEALTH, maximum / normalMaximum - 1, Operation.MULTIPLY_SCALAR_1);
		if (player.getHealth() > health.getValue())
			player.setHealth(health.getValue());
	}

	private void clearPenalty(Player player) {
		setModifier(player, Attribute.MAX_HEALTH, 0, Operation.ADD_NUMBER);
	}
}
