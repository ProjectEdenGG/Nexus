package gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers;

import gg.projecteden.api.common.utils.TimeUtils.TickTime;
import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.models.AttributeModifierListener;
import gg.projecteden.nexus.utils.Tasks;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class HeavyLoadHandler extends AttributeModifierListener {

	private int taskId;

	public HeavyLoadHandler() {
		super("heavy_load", Attribute.MOVEMENT_SPEED);
	}

	@Override
	public void onStart() {
		taskId = Tasks.repeat(0, TickTime.SECOND, () -> Christmas26.get().getOnlinePlayers().forEach(this::update));
	}

	@Override
	public void onStop() {
		Tasks.cancel(taskId);
		super.onStop();
	}

	@Override
	public void onReset() {
		Tasks.cancel(taskId);
		super.onReset();
	}

	private void update(Player player) {
		ItemStack[] items = player.getInventory().getStorageContents();
		int occupied = 0;
		for (ItemStack item : items)
			if (item != null && !item.getType().isAir())
				++occupied;

		double penalty = isParticipating(player) ? -0.30 * occupied / items.length : 0;
		setModifier(player, Attribute.MOVEMENT_SPEED, penalty, Operation.MULTIPLY_SCALAR_1);
	}
}
