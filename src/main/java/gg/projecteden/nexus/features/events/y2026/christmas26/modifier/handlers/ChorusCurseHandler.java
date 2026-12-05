package gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers;

import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.models.ModifierListener;
import gg.projecteden.nexus.utils.Tasks;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.minecraft.world.item.consume_effects.TeleportRandomlyConsumeEffect;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class ChorusCurseHandler extends ModifierListener {

	private record PendingTeleport(UUID world, byte[] item) { }
	private record State(Map<UUID, PendingTeleport> pending) { }

	private static final TeleportRandomlyConsumeEffect TELEPORT = new TeleportRandomlyConsumeEffect(16);
	private final Map<UUID, PendingTeleport> pending = new HashMap<>();

	@Override
	public void onStart() {
		State state = loadState(State.class);
		if (state == null) return;

		pending.putAll(state.pending());
		if (!pending.isEmpty())
			Tasks.wait(1, () -> Set.copyOf(pending.keySet()).forEach(this::teleport));
	}

	@Override
	public void onStop() {
		saveState(new State(pending));
	}

	@Override
	public void onReset() {
		pending.clear();
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onEat(PlayerItemConsumeEvent event) {
		var player = event.getPlayer();
		var item = event.getItem();
		if (!appliesTo(player) || item.getType() == Material.CHORUS_FRUIT || !item.hasData(DataComponentTypes.FOOD)) return;

		UUID id = player.getUniqueId();
		pending.put(id, new PendingTeleport(player.getWorld().getUID(), item.serializeAsBytes()));
		Tasks.wait(1, () -> teleport(id));
	}

	private void teleport(UUID id) {
		PendingTeleport teleport = pending.remove(id);
		if (teleport == null) return;

		Player player = Bukkit.getPlayer(id);
		if (player == null || !player.getWorld().getUID().equals(teleport.world()) || !appliesTo(player)) return;

		var handle = ((CraftPlayer) player).getHandle();
		var item = ItemStack.deserializeBytes(teleport.item());
		TELEPORT.apply(handle.level(), CraftItemStack.asNMSCopy(item), handle);
	}
}
