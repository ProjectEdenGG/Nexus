package gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers;

import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.models.ModifierListener;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityExhaustionEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;

public class VampiricHandler extends ModifierListener {

	@Override
	public void onStart() { }

	@Override
	public void onStop() { }

	@EventHandler(ignoreCancelled = true)
	public void onHeal(EntityRegainHealthEvent event) {
		if (event.getEntity() instanceof Player player && appliesTo(player))
			event.setCancelled(true);
	}

	@EventHandler(ignoreCancelled = true)
	public void onExhaustion(EntityExhaustionEvent event) {
		if (event.getExhaustionReason() == EntityExhaustionEvent.ExhaustionReason.REGEN &&
			event.getEntity() instanceof Player player && appliesTo(player))
			event.setCancelled(true);
	}

	@EventHandler
	public void onKill(EntityDeathEvent event) {
		if (!(event.getEntity() instanceof Enemy)) return;

		var player = event.getEntity().getKiller();
		if (player == null || !appliesTo(player)) return;

		player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + 2));
	}
}
