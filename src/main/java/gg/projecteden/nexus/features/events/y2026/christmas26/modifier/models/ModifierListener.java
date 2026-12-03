package gg.projecteden.nexus.features.events.y2026.christmas26.modifier.models;

import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.Christmas26Modifier;
import gg.projecteden.nexus.models.christmas26.Christmas26UserService;
import org.bukkit.event.Listener;

public abstract class ModifierListener implements Listener {

	private static final Christmas26UserService SERVICE = new Christmas26UserService();

	public abstract void onStart();

	public abstract void onStop();

	public void onReset() { }

	public boolean isActive() {
		return SERVICE.get0().getActiveModifiers().contains(Christmas26Modifier.of(this));
	}

}
