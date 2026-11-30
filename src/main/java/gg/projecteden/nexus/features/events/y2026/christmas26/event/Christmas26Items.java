package gg.projecteden.nexus.features.events.y2026.christmas26.event;

import gg.projecteden.nexus.features.quests.QuestItem;
import gg.projecteden.nexus.utils.ItemBuilder;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.bukkit.inventory.ItemStack;

@Getter
@AllArgsConstructor
public enum Christmas26Items implements QuestItem {
	;

	private final ItemBuilder itemBuilder;

	@Override
	public ItemStack get() {
		return getItemBuilder().build();
	}
}
