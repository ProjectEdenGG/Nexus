package gg.projecteden.nexus.models.christmas26;

import dev.morphia.annotations.Converters;
import dev.morphia.annotations.Entity;
import dev.morphia.annotations.Id;
import gg.projecteden.api.mongodb.serializers.LocalDateTimeConverter;
import gg.projecteden.api.mongodb.serializers.UUIDConverter;
import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26Stage;
import gg.projecteden.nexus.features.events.y2026.christmas26.challenges.Christmas26Challenge;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.Christmas26Modifier;
import gg.projecteden.nexus.features.resourcepack.decoration.DecorationType;
import gg.projecteden.nexus.framework.interfaces.PlayerOwnedObject;
import gg.projecteden.nexus.framework.persistence.serializer.mongodb.LocationConverter;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Data
@Entity(value = "christmas26_user", noClassnameStored = true)
@NoArgsConstructor
@RequiredArgsConstructor
@Converters({UUIDConverter.class, LocationConverter.class, LocalDateTimeConverter.class})
public class Christmas26User implements PlayerOwnedObject {
	@Id
	@NonNull
	private UUID uuid;

	// 0
	private boolean paused = true;
	private ChallengeProgress[] activeChallenges = { new ChallengeProgress(Christmas26Challenge.SPRUCE_LOGS), null, null, null, null };
	private List<CompletedChallenge> completedChallenges = new ArrayList<>();
	private Map<DecorationType, InputTradeItem> decorTrades= new HashMap<>();
	private List<Christmas26Modifier> activeModifiers = new ArrayList<>();
	private Map<Christmas26Modifier, Long> modifierLastRollDays = new HashMap<>();
	private Map<String, String> modifierStates = new HashMap<>();
	private Map<String, Double> markedHealthLoss = new HashMap<>();
	private Christmas26Stage stage = Christmas26Stage.DONATIONS;

	// user
	private Location lastLocation;
	private LocalDateTime lastUseWarpStone;
	private boolean givenWarpStone;
	private Map<Christmas26Challenge, Integer> personalDonations = new HashMap<>();
	private boolean modifierImmune;
	private boolean seenSantasLetterCutscene;

	@NoArgsConstructor
	@RequiredArgsConstructor
	@Getter
	public static class ChallengeProgress {
		@NonNull
		private Christmas26Challenge challenge;
		@Setter
		private int gatheredAmount = 0;
		private final Set<Material> gatheredMaterials = new HashSet<>();

		public int collect(int amount) {
			int remaining = Math.max(0, challenge.getTotalAmount() - gatheredAmount);
			int collected = Math.min(amount, remaining);
			gatheredAmount += collected;
			return collected;
		}

		public int collect(ItemStack item) {
			if (isComplete() || !gatheredMaterials.add(item.getType()))
				return 0;

			gatheredAmount = gatheredMaterials.size();
			return 1;
		}

		public boolean isComplete() {
			return gatheredAmount >= challenge.getTotalAmount();
		}
	}

	@Getter
	@AllArgsConstructor
	@NoArgsConstructor
	public static class CompletedChallenge {
		private Christmas26Challenge challenge;
		private LocalDateTime completedTime;
	}

	@Data
	@AllArgsConstructor
	@NoArgsConstructor
	public static class InputTradeItem {
		private Material material;
		private int amount;
	}

}
