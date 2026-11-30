package gg.projecteden.nexus.features.events.y2026.christmas26.rewards.models;

import org.bukkit.event.Listener;

public abstract class RewardListener implements Listener {

	public abstract void onStart();

	public abstract void onStop();

	public abstract void onReset();

}
