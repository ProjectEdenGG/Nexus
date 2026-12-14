package gg.projecteden.nexus.features.events.y2026.christmas26.challenges;

import gg.projecteden.nexus.Nexus;
import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26;
import gg.projecteden.nexus.features.listeners.common.TemporaryListener;
import gg.projecteden.nexus.features.menus.api.ClickableItem;
import gg.projecteden.nexus.features.menus.api.annotations.Rows;
import gg.projecteden.nexus.features.menus.api.annotations.Title;
import gg.projecteden.nexus.features.menus.api.content.InventoryProvider;
import gg.projecteden.nexus.models.christmas26.Christmas26User;
import gg.projecteden.nexus.models.christmas26.Christmas26User.ChallengeProgress;
import gg.projecteden.nexus.models.christmas26.Christmas26UserService;
import gg.projecteden.nexus.models.nerd.Nerd;
import gg.projecteden.nexus.utils.ItemBuilder;
import gg.projecteden.nexus.utils.JsonBuilder;
import gg.projecteden.nexus.utils.Nullables;
import gg.projecteden.nexus.utils.PlayerUtils;
import gg.projecteden.nexus.utils.PlayerUtils.OnlinePlayers;
import gg.projecteden.nexus.utils.StringUtils;
import gg.projecteden.nexus.utils.StringUtils.ProgressBar.SummaryStyle;
import gg.projecteden.nexus.utils.worldgroup.WorldGroup;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import tech.blastmc.holograms.api.HologramsAPI;
import tech.blastmc.holograms.api.models.Hologram;
import tech.blastmc.holograms.api.models.line.HologramLine;
import tech.blastmc.holograms.api.models.line.Offset;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

@Getter
@RequiredArgsConstructor
public class ChallengeHologram {
	private final int index;
	private final Christmas26Challenge challenge;
	private Hologram hologram;

	public void setup() {
		this.hologram = HologramsAPI.byId(Christmas26.get().getOverworld(), "christmas_chaos_" + index);
		if (hologram == null)
			throw new NullPointerException("Could not find hologram for christmas_chaos_" + index);

		while (!hologram.getLines().isEmpty())
			hologram.removeLine(hologram.getLines().size() - 1);

		List<Object> lines = new ArrayList<>();
		Location loc = hologram.getLocation().clone();
		loc.setY(65.3);

		if (challenge == null) {
			lines.add("&6&lSanta is appeased for now");
			lines.add("&f&oNew donation goals will appear soon");
			loc.add(0, .2f, 0);
			loc.add(0, Offset.text().getValue() * 2, 0);
		}
		else {
			lines.add("&f❄ &c&l" + challenge.getTitle() + " &f❄");
			lines.add(Offset.of(.1f));
			lines.add(challenge.getDisplayItem());
			lines.add(Offset.of(.1f));

			Christmas26User user = new Christmas26UserService().get0();
			ChallengeProgress activeChallenge = user.getActiveChallenges()[index];

			int collected = activeChallenge.getGatheredAmount();
			int target = challenge.getTotalAmount();

			lines.add(StringUtils.ProgressBar.builder().length(30).summaryStyle(SummaryStyle.PERCENT).goal(target).progress(collected).build());
			lines.add("&7%s/%s%s".formatted(collected, target, challenge.getAmount() == 0 ? "" : " (%sstx)".formatted(target / challenge.getMaterial().getMaxStackSize())));

			double textHeight = Offset.text().getValue();
			if (challenge.getAmount() == 0) {
				lines.add("&7&o[Shift Click to View Missing]");
				loc.subtract(0, textHeight, 0);
			}

			if (challenge.hasReward()) {
				Offset rewardGap = Offset.of(.1f);
				lines.add(rewardGap);
				lines.add("&f⭐ &6Reward &f⭐");
				lines.add("&f" + challenge.getRewardTitle());
				loc.subtract(0, textHeight * 2 + rewardGap.getValue(), 0);
			}
		}

		this.hologram.setLines(lines);
		this.hologram.setInteractable(true);
		this.hologram.setLocation(loc);

		if (challenge != null) {
			Consumer<Player> onClick = player -> {
				if (challenge.getAmount() == 0 && player.isSneaking())
					new ViewMissingMenu(index).open(player);
				else
					new ChallengeDonationMenu(index, player);
			};

			for (HologramLine hologramLine : hologram.getLines())
				hologramLine.setClickListener(onClick);
		}

		hologram.update();
	}

	private static class ChallengeDonationMenu implements TemporaryListener {

		static final Christmas26UserService SERVICE = new Christmas26UserService();

		final int index;
		@Getter
		final Player player;
		final ChallengeProgress challengeProgress;
		final Inventory inventory;

		public ChallengeDonationMenu(int index, Player player) {
			this.index = index;
			this.player = player;

			this.challengeProgress = SERVICE.get0().getActiveChallenges()[index];
			this.inventory = Bukkit.createInventory(player, 27, new JsonBuilder("&8Donate Items").build());

			Nexus.registerTemporaryListener(this);
			player.openInventory(inventory);
		}

		@EventHandler
		public void onClick(InventoryClickEvent event) {
			if (!(event.getWhoClicked() instanceof Player player)) return;
			if (!player.getUniqueId().equals(this.player.getUniqueId())) return;
			if (event.getClickedInventory() == null) return;

			ItemStack item = event.getClickedInventory().getItem(event.getSlot());
			if (Nullables.isNullOrAir(item)) return;
			if (challengeProgress.getChallenge().applies(item)) return;

			event.setCancelled(true);
		}

		@EventHandler
		public void onClose(InventoryCloseEvent event) {
			if (!event.getPlayer().getUniqueId().equals(this.player.getUniqueId())) return;
			if (!event.getInventory().equals(this.inventory)) return;

			Nexus.unregisterTemporaryListener(this);

			Christmas26User user = SERVICE.get0();
			boolean active = user.getActiveChallenges()[index] == challengeProgress;
			Christmas26Challenge challenge = challengeProgress.getChallenge();
			int totalCollected = 0;
			List<ItemStack> leftover = new ArrayList<>();
			for (ItemStack item : inventory.getContents()) {
				if (Nullables.isNullOrAir(item)) continue;

				int collected = 0;
				if (active && challenge.applies(item))
					collected = challenge.getAmount() == 0 ? challengeProgress.collect(item) : challengeProgress.collect(item.getAmount());

				totalCollected += collected;
				int remaining = item.getAmount() - collected;
				if (remaining > 0) {
					ItemStack refund = item.clone();
					refund.setAmount(remaining);
					leftover.add(refund);
				}
			}
			inventory.clear();

			if (!leftover.isEmpty()) {
				PlayerUtils.giveItemsAndMailExcess(player, leftover, WorldGroup.CHRISTMAS_26);
				new JsonBuilder(StringUtils.getPrefix("Christmas Chaos")).next("&cSome items were not needed for donation, they have been given back to you").send(player);
			}

			if (totalCollected == 0) return;

			if (challengeProgress.isComplete())
				challenge.onComplete(player, index);
			else {
				JsonBuilder json = new JsonBuilder(StringUtils.getPrefix("Christmas Chaos"))
					.next(Nerd.of(player).getColoredName() + " &ehas donated " + totalCollected + " items to the " + challenge.getTitle() + " challenge!")
					.next(" &7(%s/%s)".formatted(challengeProgress.getGatheredAmount(), challenge.getTotalAmount()));
				OnlinePlayers.where().worldGroup(WorldGroup.CHRISTMAS_26).forEach(json::send);
			}

			int finalTotalCollected = totalCollected;
			SERVICE.edit(player, p -> p.getPersonalDonations().put(challenge, p.getPersonalDonations().getOrDefault(challenge,0) + finalTotalCollected));

			SERVICE.save(user);
			Christmas26.get().updateHolograms();
		}
	}

	@Rows(5)
	@Title("Missing Items")
	@AllArgsConstructor
	private static class ViewMissingMenu extends InventoryProvider {

		private static final Christmas26UserService SERVICE = new Christmas26UserService();
		private int index;

		@Override
		public void init() {
			addCloseItem();

			ChallengeProgress progress = SERVICE.get0().getActiveChallenges()[index];

			int i = 9;

			for (Material material : progress.getChallenge().getMaterials())
				if (!progress.getGatheredMaterials().contains(material))
					contents.set(i++, ClickableItem.empty(new ItemBuilder(material).build()));
		}
	}

}
