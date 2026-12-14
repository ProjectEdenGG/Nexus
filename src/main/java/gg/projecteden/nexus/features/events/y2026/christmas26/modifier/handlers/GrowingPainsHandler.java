package gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers;

import gg.projecteden.api.common.utils.TimeUtils.TickTime;
import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.models.AttributeModifierListener;
import gg.projecteden.nexus.utils.Tasks;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerItemConsumeEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class GrowingPainsHandler extends AttributeModifierListener {

	private record State(Map<UUID, Integer> growth) { }

	private static final int MAX_GROWTH = 300;
	private static final int GROWTH_PER_MEAL = 25;
	private final Map<UUID, Integer> growth = new HashMap<>();
	private int taskId;

	public GrowingPainsHandler() {
		super("growing_pains", Attribute.SCALE, Attribute.BLOCK_INTERACTION_RANGE, Attribute.ENTITY_INTERACTION_RANGE);
	}

	@Override
	public void onStart() {
		State state = loadState(State.class);
		if (state != null) {
			growth.putAll(state.growth());
			Christmas26.get().getOnlinePlayers().forEach(player -> {
				if (isParticipating(player))
					update(player, growth.getOrDefault(player.getUniqueId(), 0));
			});
		}

		taskId = repeat(TickTime.SECOND.x(2), TickTime.SECOND.x(2), () -> Christmas26.get().getOnlinePlayers().forEach(this::shrink));
	}

	@Override
	public void onStop() {
		saveState(new State(growth));
		Tasks.cancel(taskId);
		growth.clear();
		super.onStop();
	}

	@Override
	public void onReset() {
		Tasks.cancel(taskId);
		growth.clear();
		super.onReset();
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onEat(PlayerItemConsumeEvent event) {
		var player = event.getPlayer();
		if (!appliesTo(player) || !event.getItem().hasData(DataComponentTypes.FOOD)) return;

		int size = Math.min(MAX_GROWTH, growth.getOrDefault(player.getUniqueId(), 0) + GROWTH_PER_MEAL);
		update(player, size);
	}

	private void shrink(Player player) {
		int size = Math.max(0, growth.getOrDefault(player.getUniqueId(), 0) - 1);
		update(player, isParticipating(player) ? size : 0);
	}

	private void update(Player player, int size) {
		if (size == 0)
			growth.remove(player.getUniqueId());
		else
			growth.put(player.getUniqueId(), size);

		double scale = size / 100.0;
		setModifier(player, Attribute.SCALE, scale, Operation.MULTIPLY_SCALAR_1);
		setModifier(player, Attribute.BLOCK_INTERACTION_RANGE, scale, Operation.MULTIPLY_SCALAR_1);
		setModifier(player, Attribute.ENTITY_INTERACTION_RANGE, scale, Operation.MULTIPLY_SCALAR_1);
	}
}
