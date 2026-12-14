package gg.projecteden.nexus.features.events.y2026.christmas26.sidebar;

import gg.projecteden.nexus.features.events.y2026.christmas26.Christmas26Stage;
import gg.projecteden.nexus.features.events.y2026.christmas26.challenges.Christmas26Challenge;
import gg.projecteden.nexus.models.christmas26.Christmas26User;
import gg.projecteden.nexus.models.christmas26.Christmas26User.ChallengeProgress;
import gg.projecteden.nexus.models.christmas26.Christmas26UserService;
import gg.projecteden.nexus.utils.StringUtils;
import gg.projecteden.nexus.utils.StringUtils.DefaultFontInfo;
import gg.projecteden.nexus.utils.StringUtils.ProgressBar.SummaryStyle;
import gg.projecteden.nexus.utils.Tasks;
import gg.projecteden.parchment.sidebar.SidebarLayout;
import gg.projecteden.parchment.sidebar.SidebarStage;
import org.bukkit.entity.Player;

public class Christmas25SidebarLayout extends SidebarLayout {
	private static final Christmas26UserService SERVICE = new Christmas26UserService();

	private final Player player;
	private int taskId;

	public Christmas25SidebarLayout(Player player) {
		this.player = player;
	}

	@Override
	protected void setup(SidebarStage stage) {
		String title = "&b❄ &c&lChristmas &fChaos &b❄";
		stage.setTitle(title);

		if (player == null || !player.isOnline())
			return;

		for (int i = 0; i < 15; i++)
			stage.setLine(i, null);

		stage.setLine(0, " ");

		int line = 1;
		Christmas26User user = SERVICE.get0();
		int longestWidth = getLineWidth(title);

		if (shouldShowChallenges(player)) {
			for (ChallengeProgress challenge : user.getActiveChallenges()) {
				if (challenge == null) continue;
				String challengeTitle = "&f⭐ &c&l" + challenge.getChallenge().getTitle();
				stage.setLine(line++, challengeTitle);
				longestWidth = Math.max(longestWidth, getLineWidth(challengeTitle));
				int collected = challenge.getGatheredAmount();
				int target = challenge.getChallenge().getTotalAmount();

				String progress = StringUtils.ProgressBar.builder().length(15).summaryStyle(SummaryStyle.PERCENT).goal(target).progress(collected).build() +
					" &7%s/%s".formatted(collected, target);
				stage.setLine(line++, progress);
				longestWidth = Math.max(longestWidth, getLineWidth(progress));

				stage.setLine(line++, " ");
			}
		}
		else if (user.getStage().getHasSeenCutscene() != null) {
			stage.setLine(line++, "&fSomething is happening");
			stage.setLine(line++, "&fnear the tree. Enter");
			stage.setLine(line++, "&fthe circle to find out!");
			stage.setLine(line++, " ");
		}

		String command = "&7&o/christmaschaos";
		int spaceWidth = DefaultFontInfo.SPACE.getLength() + 1;
		int padding = Math.round(Math.max(0, longestWidth - getLineWidth(command)) / (2.0f * spaceWidth));
		stage.setLine(line, " ".repeat(padding) + command);
	}

	private static int getLineWidth(String line) {
		String text = StringUtils.colorize(line);
		int width = 0;
		boolean bold = false;
		for (int i = 0; i < text.length(); i++) {
			char character = text.charAt(i);
			if (character == '§' && i + 1 < text.length()) {
				char code = Character.toLowerCase(text.charAt(++i));
				if (code == 'l')
					bold = true;
				else if ("0123456789abcdefrx".indexOf(code) >= 0)
					bold = false;
				continue;
			}

			DefaultFontInfo font = DefaultFontInfo.getDefaultFontInfo(character);
			width += (bold ? font.getBoldLength() : font.getLength()) + 1;
		}
		return width;
	}

	private boolean shouldShowChallenges(Player player) {
		Christmas26User zero = SERVICE.get0();
		return zero.getStage().getHasSeenCutscene() != null && zero.getStage().getHasSeenCutscene().test(player);
	}

	@Override
	protected void update(SidebarStage stage) {
		setup(stage);
	}

	public void stop() {
		Tasks.cancel(this.taskId);
	}

	public void start() {
		this.stop();
		this.taskId = Tasks.repeatAsync(1, Christmas26Sidebar.UPDATE_TICK_INTERVAL, this::refresh);
	}
}
