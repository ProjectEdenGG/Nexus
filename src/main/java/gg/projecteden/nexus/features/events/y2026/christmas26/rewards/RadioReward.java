package gg.projecteden.nexus.features.events.y2026.christmas26.rewards;

import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26;
import gg.projecteden.nexus.features.events.y2026.christmas26.rewards.models.RewardListener;
import gg.projecteden.nexus.features.radio.RadioUtils;
import gg.projecteden.nexus.models.radio.RadioConfig.Radio;
import gg.projecteden.nexus.models.radio.RadioConfigService;
import gg.projecteden.nexus.utils.PlayerUtils.OnlinePlayers;

public class RadioReward extends RewardListener {
	@Override
	public void onStart() {
		new RadioConfigService().edit0(config -> {
			Radio radio = config.getById("christmas26");
			if (!radio.isEnabled()) {
				radio.setEnabled(true);

				OnlinePlayers.where(p -> p.getWorld().equals(Christmas26.get().getOverworld()) && p.getLocation().distanceSquared(radio.getRadiusLocation()) > Math.pow(radio.getRadius(), 2))
					.forEach(p -> RadioUtils.addPlayer(p, radio));
			}
		});
	}

	@Override
	public void onStop() {

	}

	@Override
	public void onReset() {
		new RadioConfigService().edit0(config -> {
			Radio radio = config.getById("christmas26");
			radio.setEnabled(false);
		});
	}
}
