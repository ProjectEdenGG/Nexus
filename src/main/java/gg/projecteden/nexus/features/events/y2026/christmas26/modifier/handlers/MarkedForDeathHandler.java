package gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers;

import gg.projecteden.nexus.utils.ActionBarUtils;
import gg.projecteden.api.common.utils.TimeUtils.TickTime;
import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.models.AttributeModifierListener;
import gg.projecteden.nexus.models.christmas26.Christmas26UserService;
import gg.projecteden.nexus.models.nerd.Nerd;
import gg.projecteden.nexus.utils.JsonBuilder;
import gg.projecteden.nexus.utils.Tasks;
import gg.projecteden.nexus.utils.worldgroup.WorldGroup;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;

import java.time.Duration;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class MarkedForDeathHandler extends AttributeModifierListener {

	private record State(UUID marked, int remaining, boolean everyone) { }

	private static final Christmas26UserService SERVICE = new Christmas26UserService();
	private static final int INITIAL_DELAY_SECONDS = 30;
	private static final int MARK_SECONDS = 15 * 60;
	private static final int MARK_EVERYONE_CHANCE_PERCENT = 10; // Set to 10 after testing

	private UUID marked;
	private boolean everyone;
	private final Set<UUID> shown = new HashSet<>();
	private int remaining = INITIAL_DELAY_SECONDS;
	private int taskId;

	public MarkedForDeathHandler() {
		super("marked_for_death", Attribute.MAX_HEALTH);
	}

	@Override
	public void onStart() {
		State state = loadState(State.class);
		if (state != null) {
			marked = state.marked();
			everyone = state.everyone();
			remaining = marked == null && !everyone ? Math.min(state.remaining(), INITIAL_DELAY_SECONDS) : state.remaining();
		}

		taskId = repeat(TickTime.SECOND, TickTime.SECOND, this::tick);
	}

	@Override
	public void onStop() {
		saveState(new State(marked, remaining, everyone));
		Tasks.cancel(taskId);
		clearMark();
		super.onStop();
	}

	@Override
	public void onReset() {
		Tasks.cancel(taskId);
		clearMark();
		super.onReset();
		SERVICE.edit0(user -> user.getMarkedHealthLoss().clear());
	}

	@Override
	@EventHandler
	public void onWorldChange(PlayerChangedWorldEvent event) {
		super.onWorldChange(event);
		Player player = event.getPlayer();
		if (player.getUniqueId().equals(marked) && WorldGroup.of(player) != WorldGroup.CHRISTMAS_26)
			clearMark();
		else if (WorldGroup.of(player) != WorldGroup.CHRISTMAS_26 && shown.remove(player.getUniqueId()))
			player.clearTitle();
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onDamage(EntityDamageEvent event) {
		if (event.getEntity() instanceof Player player)
			recordHealthLoss(player, Math.min(player.getHealth(), event.getFinalDamage()));
	}

	public void recordHealthLoss(Player player, double lost) {
		if (lost <= 0 || !appliesTo(player) || !isMarked(player)) return;

		String id = player.getUniqueId().toString();
		SERVICE.edit0(user -> user.getMarkedHealthLoss().merge(id, lost, Double::sum));
		Tasks.wait(1, () -> {
			if (player.isOnline() && appliesTo(player))
				update(player);
		});
	}

	private void tick() {
		var players = Christmas26.get().getOnlinePlayers().get();
		players.forEach(this::update);
		if (!everyone && marked == null && remaining > 0 && --remaining > 0)
			return;

		var eligible = players.stream().filter(this::isParticipating).toList();
		if (eligible.isEmpty()) {
			clearMark();
			return;
		}

		if ((everyone || marked != null) && --remaining > 0 && eligible.stream().anyMatch(this::isMarked)) {
			shown.removeIf(id -> {
				Player player = Bukkit.getPlayer(id);
				if (player == null) return true;
				if (eligible.contains(player)) return false;
				player.clearTitle();
				return true;
			});
			eligible.stream().filter(this::isMarked).forEach(this::showMark);
			return;
		}

		var candidates = eligible.stream().filter(player -> !player.getUniqueId().equals(marked)).toList();
		if (candidates.isEmpty())
			candidates = eligible;

		clearMark();
		remaining = MARK_SECONDS;
		everyone = ThreadLocalRandom.current().nextInt(100) < MARK_EVERYONE_CHANCE_PERCENT;
		if (everyone) {
			announce("&cEveryone is marked for death!");
			eligible.forEach(this::showMark);
			return;
		}

		var player = candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
		marked = player.getUniqueId();
		showMark(player);
		announce(Nerd.of(player).getColoredName() + " &cis marked for death!");
	}

	private boolean isMarked(Player player) {
		return everyone || player.getUniqueId().equals(marked);
	}

	private void showMark(Player player) {
		if (!shown.add(player.getUniqueId())) return;
		ActionBarUtils.sendActionBar(player, new JsonBuilder("&cTaking damage costs you maximum hearts."));
		player.showTitle(Title.title(Component.empty(), Component.text("Marked", NamedTextColor.DARK_GRAY),
			Title.Times.times(Duration.ZERO, Duration.ofSeconds(remaining), Duration.ZERO)));
	}

	private void clearMark() {
		for (UUID id : shown) {
			Player player = Bukkit.getPlayer(id);
			if (player != null)
				player.clearTitle();
		}
		shown.clear();
		everyone = false;
		marked = null;
		remaining = 0;
	}

	private void update(Player player) {
		var health = player.getAttribute(Attribute.MAX_HEALTH);
		double previous = health.getValue();
		if (!isParticipating(player)) {
			setModifier(player, Attribute.MAX_HEALTH, 0, Operation.ADD_NUMBER);
		} else {
			double lost = SERVICE.get0().getMarkedHealthLoss().getOrDefault(player.getUniqueId().toString(), 0.0);
			double base = health.getBaseValue();
			setModifier(player, Attribute.MAX_HEALTH, Math.max(2 - base, base - lost), Operation.ADD_NUMBER);
		}

		if (player.isDead()) return;
		double maximum = health.getValue();
		if (player.getHealth() > maximum)
			player.setHealth(maximum);
		else if (maximum > previous && player.getHealth() == previous)
			player.setHealth(maximum);
	}
}
