package gg.projecteden.nexus.features.events.y2026.christmas26.rewards;

import gg.projecteden.nexus.Nexus;
import gg.projecteden.nexus.features.events.y2026.christmas26.rewards.models.RewardListener;
import gg.projecteden.nexus.hooks.Hook;
import net.citizensnpcs.api.npc.NPC;

public class DecorReward extends RewardListener {

	private static final int NPC_ID = 5723;

	@Override
	public void onStart() {
		NPC npc = Hook.CITIZENS.getNPC(NPC_ID);
		if (npc != null)
			npc.spawn(npc.getStoredLocation());
	}

	@Override
	public void onStop() {

	}

	@Override
	public void onReset() {
		NPC npc = Hook.CITIZENS.getNPC(NPC_ID);
		if (npc != null)
			npc.despawn();
		else
			Nexus.log("Could not despawn decor NPC at christmas chaos");
	}
}
