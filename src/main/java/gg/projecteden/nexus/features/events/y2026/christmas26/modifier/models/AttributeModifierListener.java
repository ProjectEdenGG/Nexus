package gg.projecteden.nexus.features.events.y2026.christmas26.modifier.models;

import gg.projecteden.nexus.Nexus;
import gg.projecteden.nexus.utils.worldgroup.WorldGroup;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Objects;

public abstract class AttributeModifierListener extends ModifierListener {

	private final NamespacedKey key;
	private final Attribute[] attributes;

	protected AttributeModifierListener(String key, Attribute... attributes) {
		this.key = new NamespacedKey(Nexus.getInstance(), "christmas26_" + key);
		this.attributes = attributes;
	}

	protected void setModifier(Player player, Attribute attribute, double amount, Operation operation) {
		var instance = Objects.requireNonNull(player.getAttribute(attribute));
		var previous = instance.getModifier(key);
		if (previous != null && previous.getAmount() == amount) return;

		instance.removeModifier(key);
		if (amount != 0)
			instance.addTransientModifier(new AttributeModifier(key, amount, operation));
	}

	protected void clear(Player player) {
		for (Attribute attribute : attributes) {
			var instance = Objects.requireNonNull(player.getAttribute(attribute));
			if (instance.getModifier(key) == null) continue;

			instance.removeModifier(key);
			if (attribute == Attribute.MAX_HEALTH && !player.isDead() && player.getHealth() > instance.getValue())
				player.setHealth(instance.getValue());
		}
	}

	@Override
	public void onStop() { }

	@Override
	public void onReset() {
		Bukkit.getOnlinePlayers().forEach(this::clear);
	}

	@EventHandler
	public void onWorldChange(PlayerChangedWorldEvent event) {
		if (WorldGroup.of(event.getPlayer()) != WorldGroup.CHRISTMAS_26)
			clear(event.getPlayer());
	}

	@EventHandler
	public void onQuit(PlayerQuitEvent event) {
		clear(event.getPlayer());
	}
}
