package gg.projecteden.nexus.utils;

import gg.projecteden.nexus.features.resourcepack.decoration.common.DecorationConfig;
import gg.projecteden.nexus.features.resourcepack.models.ItemModelType;
import gg.projecteden.nexus.models.emoji.EmojiUser.Emoji;
import gg.projecteden.nexus.utils.ItemUtils.PotionWrapper;
import gg.projecteden.parchment.HasLocation;
import gg.projecteden.parchment.HasPlayer;
import lombok.Builder;
import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import net.md_5.bungee.api.ChatColor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.awt.*;
import java.text.DecimalFormat;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static gg.projecteden.nexus.utils.Extensions.isNullOrEmpty;

public class StringUtils extends gg.projecteden.api.common.utils.StringUtils {
	@Getter
	private static final String colorChar = "§";
	@Getter
	private static final String altColorChar = "&";
	@Getter
	private static final String colorCharsRegex = "[" + colorChar + altColorChar + "]";
	@Getter
	private static final Pattern colorPattern = Pattern.compile(colorCharsRegex + "[\\da-fA-F]");
	@Getter
	private static final Pattern formatPattern = Pattern.compile(colorCharsRegex + "[k-orK-OR]");
	@Getter
	private static final Pattern hexPattern = Pattern.compile(colorCharsRegex + "#[a-fA-F\\d]{6}");
	@Getter
	private static final Pattern hexColorizedPattern = Pattern.compile(colorCharsRegex + "x(" + colorCharsRegex + "[a-fA-F\\d]){6}");
	@Getter
	private static final Pattern colorGroupPattern = Pattern.compile("(" + colorPattern + "|(" + hexPattern + "|" + hexColorizedPattern + "))((" + formatPattern + ")+)?");

	public static final String CHECK = "&a✔";
	public static final String X = "&c✗";
	public static final String COMMA_SPLIT_REGEX = ",(?=[^}]*(?:\\{|$))";
	public static final String NAMESPACED_KEY_REGEX = "[a-z0-9._-]+";

	public static String getPrefix(Class<?> clazz) {
		return getPrefix(clazz.getSimpleName());
	}

	public static String getPrefix(String prefix) {
		return colorize("&8&l[&e" + prefix + "&8&l]&3 ");
	}

	public static List<String> colorize(List<String> input) {
		return input.stream().map(StringUtils::colorize).collect(Collectors.toList());
	}

	public static String colorize(String input) {
		if (input == null)
			return null;

		while (true) {
			Matcher matcher = hexPattern.matcher(input);
			if (!matcher.find()) break;

			String color = matcher.group();
			input = input.replace(color, ChatColor.of(color.replaceFirst(colorCharsRegex, "")).toString());
		}

		return ChatColor.translateAlternateColorCodes(altColorChar.charAt(0), input);
	}

	// Replaces § with & and unformats hex, does NOT strip colors
	public static String decolorize(String input) {
		if (input == null)
			return null;

		input = colorize(input);

		while (true) {
			Matcher matcher = hexColorizedPattern.matcher(input);
			if (!matcher.find()) break;

			String color = matcher.group();
			input = input.replace(color, color.replace(colorChar + "x", "&#").replaceAll(colorChar, ""));
		}

		return input.replaceAll(colorChar, altColorChar);
	}

	public static int hexToInt(ChatColor color) {
		return hexToInt(toHex(color));
	}

	public static int hexToInt(String hexColor) {
		if (hexColor.startsWith("#")) {
			hexColor = hexColor.substring(1);
		}

		try {
			if (hexColor.length() == 6) {
				return 0xFF000000 | Integer.parseInt(hexColor, 16);
			} else if (hexColor.length() == 8) {
				return (int) Long.parseLong(hexColor, 16);
			} else {
				throw new IllegalArgumentException("Invalid hex color format: " + hexColor);
			}
		} catch (NumberFormatException e) {
			throw new IllegalArgumentException("Invalid hex color format: " + hexColor, e);
		}
	}

	public static String toHex(ChatColor color) {
		return "#" + Integer.toHexString(color.getColor().getRGB()).substring(2);
	}

	public static String toHex(org.bukkit.Color color) {
		String hex = Integer.toHexString(color.asRGB());

		hex = org.apache.commons.lang.StringUtils.leftPad(hex, 6, "0");

		return "#" + hex;
	}

	public static String colorLabel(ColorType labelColor, String label) {
		return "&" + toHex(labelColor.getBukkitColor()) + label;
	}

	public static String stripColor(String input) {
		return ChatColor.stripColor(colorize(input));
	}

	public static String stripFormat(String input) {
		return formatPattern.matcher(colorize(input)).replaceAll("");
	}

	public static String decolorizeEmojis(String input) {
		if (isNullOrEmpty(input))
			return null;

		for (Emoji emoji : Emoji.EMOJIS)
			input = input.replaceAll(emoji.getEmoji(), "&f" + emoji.getEmoji());
		return colorize(input);
	}

	private static final int APPROX_LORE_LINE_LENGTH = 40;

	public static List<String> loreize(String string) {
		return loreize(string, APPROX_LORE_LINE_LENGTH);
	}

	public static List<String> loreize(String string, int length) {
		return new ArrayList<>() {{
			final String[] split = string.split(" ");
			StringBuilder line = new StringBuilder();
			for (String word : split) {
				final int oldLength = stripColor(line.toString()).length();
				final int newLength = oldLength + stripColor(word).length();

				boolean append = Math.abs(length - oldLength) >= Math.abs(length - newLength);
				if (!append) {
					String newline = line.toString().trim();
					add(line.toString().trim());
					line = new StringBuilder(getLastColor(newline));
				}

				line.append(word).append(" ");
			}

			add(line.toString().trim());
		}};
	}

	public static String getLastColor(String text) {
		Matcher matcher = colorGroupPattern.matcher(text);
		String last = "";
		while (matcher.find())
			last = matcher.group();
		return last.toLowerCase();
	}

	public static String applyFormattingToAll(String input, boolean bold, boolean strikethrough, boolean underline, boolean italic, boolean magic) {
		if (input == null)
			return null;

		if (bold) input = applyFormattingToAll(input, ChatColor.BOLD);
		if (strikethrough) input = applyFormattingToAll(input, ChatColor.STRIKETHROUGH);
		if (underline) input = applyFormattingToAll(input, ChatColor.UNDERLINE);
		if (italic) input = applyFormattingToAll(input, ChatColor.ITALIC);
		if (magic) input = applyFormattingToAll(input, ChatColor.MAGIC);
		return input;
	}

	public static String applyFormattingToAll(String input, ChatColor formatting) {
		return StringUtils.getColorGroupPattern().matcher(input).replaceAll(result -> result.group() + formatting);
	}

	public static String camelToSnake(String input) {
		return input.replaceAll("(?<!^)([A-Z])", "_$1").toLowerCase();
	}

	public static String formatPotionData(ItemStack item) {
		if (!(item.getItemMeta() instanceof PotionMeta))
			return null;

		return PotionWrapper.of(item).getEffects().stream().map(StringUtils::formatPotionData).collect(Collectors.joining(", "));
	}

	public static String formatPotionData(PotionEffect effect) {
		return formatPotionData(effect.getType().getKey().getKey(), effect.getAmplifier(), effect.getDuration());
	}

	public static String formatPotionData(MobEffectInstance effect) {
		return formatPotionData(StringUtils.listLast(effect.getDescriptionId(), "."), effect.getAmplifier(), effect.getDuration());
	}

	public static String formatPotionData(String name, int amplifier, int duration) {
		amplifier = amplifier + 1;
		duration = duration / 20;

		final String amplifierString = amplifier == 1 ? "" : " " + amplifier;
		final String durationString = (duration / 60) + ":" + new DecimalFormat("00").format((duration % 60));

		return camelCase(name) + amplifierString + " (" + durationString + ")";
	}

	public static String pretty(ItemStack item) {
		return pretty(item, 1);
	}

	/**
	 * Get a human-readable description of an item
	 * @param item
	 * @param amount
	 * @return <amount> <description of item>
	 */
	public static String pretty(ItemStack item, int amount) {
		if (item == null)
			return "null";

		if (ItemBuilder.Model.hasModel(item)) {
			String displayName = item.getItemMeta().getDisplayName();

			DecorationConfig config = DecorationConfig.of(item);
			if (config != null)
				displayName = config.getName();

			if (displayName == null || displayName.isEmpty()) {
				var model = ItemModelType.of(item);
				if (model != null)
					displayName = camelCase(model);
			}

			return item.getAmount() * amount + " " + displayName;
		}

		String name = camelCase(item.getType().name());

		if (item.getItemMeta() != null) {
			final Map<Enchantment, Integer> enchants = new HashMap<>();
			if (item.getItemMeta() instanceof EnchantmentStorageMeta meta)
				enchants.putAll(meta.getStoredEnchants());
			else if (item.getItemMeta().hasEnchants())
				enchants.putAll(item.getEnchantments());

			if (!enchants.isEmpty())
				name = enchants.keySet().stream().map(enchantment -> {
					int level = enchants.get(enchantment);
					final String key = camelCase(enchantment.getKey().getKey());
					if (level > 1)
						return key + " " + level;
					else
						return key;
				}).collect(Collectors.joining(", ")) + " " + name;

			if (item.getItemMeta() instanceof PotionMeta)
				name = formatPotionData(item) + " " + name;
		}

		return item.getAmount() * amount + " " + name;
	}

	@NotNull
	public static String pretty(FuzzyItemStack item) {
		return pretty(item, ChatColor.RED, ChatColor.YELLOW);
	}

	@NotNull
	public static String pretty(FuzzyItemStack item, ChatColor color, ChatColor delimiterColor) {
		final String delimiter = " %sor %s".formatted(delimiterColor, color);
		final String materials = item.getMaterials().stream().map(StringUtils::camelCase).collect(Collectors.joining(delimiter));
		return materials + (item.getAmount() > 1 ? " %sx %s%d".formatted(delimiterColor, color, item.getAmount()) : "");
	}

	public static String camelCaseClass(Class<?> clazz) {
		return String.join(" ", clazz.getSimpleName().split("(?<=.)(?=\\p{Lu})"));
	}

	public static String bool(boolean b) {
		if (b)
			return "&atrue";
		else
			return "&cfalse";
	}

	public static String randomizeCase(String message) {
		Random rnd = new Random();
		StringBuilder sb = new StringBuilder(message.length());

		for (char c : message.toCharArray())
			sb.append(rnd.nextBoolean() ? Character.toLowerCase(c) : Character.toUpperCase(c));

		return sb.toString();
	}

	@Builder(buildMethodName = "_build")
	public static class ProgressBar {
		private int progress;
		private int goal;
		private int length;
		private SummaryStyle summaryStyle;
		private ChatColor color;
		private boolean seamless;

		public enum SummaryStyle {
			NONE,
			COUNT,
			PERCENT
		}

		public static class ProgressBarBuilder {
			private int progress;
			private int goal;
			private int length;
			private SummaryStyle summaryStyle;
			private ChatColor color;
			private boolean seamless;

			public String build() {
				double percent = Math.min((double) progress / goal, 1);
				if (color == null) {
					color = ChatColor.RED;
					if (percent == 1)
						color = ChatColor.GREEN;
					else if (percent >= 2d / 3d)
						color = ChatColor.YELLOW;
					else if (percent >= 1d / 3d)
						color = ChatColor.GOLD;
				}

				int splitIndex = (int) Math.floor(percent * length);

				String bar = ("|" + (seamless ? "ꈂ" : "")).repeat(length - 1); // TODO: replace 'ꈁ' with CustomTexture
				String first = left(bar, splitIndex);
				String last = splitIndex == length ? "" : right(bar, length - splitIndex);
				String result = color + first + "&8" + last;

				if (summaryStyle == SummaryStyle.COUNT)
					result += " &f" + progress + "/" + goal;
				if (summaryStyle == SummaryStyle.PERCENT)
					result += " &f" + (int) Math.floor(percent * 100) + "%";

				return result;
			}
		}
	}

	@NotNull
	public static String an(@NotNull String text) {
		return an(text, null);
	}

	@NotNull
	public static String an(@NotNull String text, String color) {
		return "a" + (text.matches("(?i)^[AEIOU].*") ? "n" : "") + " " + (color == null ? "" : color) + text;
	}

	private static final String[] compassParts = {"[S]","SW","[W]","NW","[N]","NE","[E]","SE"};

	public static String compass(HasPlayer player) {
		return compass(player, 8);
	}

	public static String compass(HasPlayer player, int extra) {
		return compass(player, extra, 4);
	}

	public static String compass(HasPlayer player, int extra, int separators) {
		String compass = "";
		for (String compassPart : compassParts)
			compass += compassPart + " " + String.join("", Collections.nCopies(separators, "-")) + " ";

		float yaw = Location.normalizeYaw(player.getPlayer().getLocation().getYaw());
		if (yaw < 0) yaw = 360 + yaw;

		int center = (int) Math.round(yaw / (360D / compass.length())) + 1;

		String instance;
		if (center - extra < 0) {
			center += compass.length();
			instance = (compass + compass).substring(center - extra, center + extra + 1);
		} else if (center + extra + 1 > compass.length())
			instance = (compass + compass).substring(center - extra, center + extra + 1);
		else
			instance = compass.substring(center - extra, center + extra + 1);

		instance = instance.replaceAll("\\[", "&2[&f");
		instance = instance.replaceAll("]", "&2]&f");
		return colorize(instance);
	}

	public static String compassTarget(HasPlayer hasPlayer, int extra, int separators, Location target) {
		Player player = hasPlayer.getPlayer();
		Vector direction = player.getPlayer().getEyeLocation().toVector().subtract(target.clone().add(0.5, 0.5, 0.5).toVector()).normalize();
		double heading = 180 - Math.toDegrees(Math.atan2(direction.getX(), direction.getZ()));
		char arrow = '▲';

		String compass = "";
		for (String compassPart : compassParts)
			compass += compassPart + " " + String.join("", Collections.nCopies(separators, "-")) + " ";

		float yaw = Location.normalizeYaw(player.getLocation().getYaw());
		if (yaw < 0) yaw = 360 + yaw;

		int center = (int) Math.round(yaw / (360D / compass.length())) + 1;
		int head = (int) Math.round(heading / (360D / compass.length())) + 1;

		StringBuilder compassBuilder = new StringBuilder(compass);
		try {
			compassBuilder.setCharAt(head, arrow);
		} catch (Exception ignored) {
		}
		compass = compassBuilder.toString();

		String instance;
		if (center - extra < 0) {
			center += compass.length();
			instance = (compass + compass).substring(center - extra, center + extra + 1);
		} else if (center + extra + 1 > compass.length()) {
			instance = (compass + compass).substring(center - extra, center + extra + 1);
		} else {
			instance = compass.substring(center - extra, center + extra + 1);
		}

		instance = instance.replaceAll("▲", "&d▲&f");
		instance = instance.replaceAll("\\[", "&2[&f");
		instance = instance.replaceAll("]", "&2]&f");
		return colorize(instance);
	}

	public static String getWorldDisplayName(Location location, String world) {
		if (world.contains("oneblock"))
			world = world.replace("oneblock_world", "one_block");
		else if (world.contains("bskyblock"))
			world = world.replace("bskyblock_world", "skyblock");
		else if ("bearfair21".equals(world))
			return "Bear Fair 21";
		else if ("uhc".equals(world))
			return "UHC";
		else if ("server".equals(world)) {
			if (location != null)
				if (new WorldGuardUtils(location).getRegionNamesAt(location).contains("hub"))
					return "Hub";
		}
		return camelCase(world);
	}

	public static String getWorldDisplayName(Location location, World world) {
		return getWorldDisplayName(location, world.getName());
	}

	public static String getWorldDisplayName(World world) {
		return getWorldDisplayName(null, world.getName());
	}

	public static String getWorldDisplayName(String world) {
		return getWorldDisplayName(null, world);
	}

	public static String getFullLocationString(Location loc) {
		return
			"&3World: &e" + loc.getWorld().getName() +
				" &3x: &e" + df.format(loc.getX()) +
				" &3y: &e" + df.format(loc.getY()) +
				" &3z: &e" + df.format(loc.getZ()) +
				" &3yaw: &e" + df.format(loc.getYaw()) +
				" &3pitch: &e" + df.format(loc.getPitch())
			;
	}

	public static String getLocationString(Location loc) {
		if (loc == null)
			return "&cnull";

		String worldName = "&cnull";
		World world = loc.getWorld();
		if (world != null)
			worldName = loc.getWorld().getName();

		return "&3World: &e" + worldName + " &3x: &e" + df.format(loc.getX()) + " &3y: &e" +
			df.format(loc.getY()) + " &3z: &e" + df.format(loc.getZ());
	}

	public static String xyzw(HasLocation location) {
		if (location == null) return null;
		var loc = location.getLocation();
		return (int) loc.getX() + " " + (int) loc.getY() + " " + (int) loc.getZ() + " " + loc.getWorld().getName();
	}

	public static String xyzpyw(HasLocation location) {
		if (location == null) return null;
		var loc = location.getLocation();
		String coords = (int) loc.getX() + " " + (int) loc.getY() + " " + (int) loc.getZ();
		if (loc.getYaw() != 0 || loc.getPitch() != 0)
			coords += " " + df.format(loc.getYaw()) + " " + df.format(loc.getPitch());
		return coords + " " + loc.getWorld().getName();
	}

	public static String xyzDecimal(HasLocation location, int decimalPlaces) {
		if (location == null) return null;
		var loc = location.getLocation();
		return MathUtils.round(loc.getX(), decimalPlaces) + " " + MathUtils.round(loc.getY(), decimalPlaces) + " " + MathUtils.round(loc.getZ(), decimalPlaces);
	}

	public static String xyz(HasLocation location) {
		var loc = location.getLocation();
		return (int) loc.getX() + " " + (int) loc.getY() + " " + (int) loc.getZ();
	}

	public static String xyzFloored(HasLocation location) {
		var loc = location.getLocation();
		return (int) Math.floor(loc.getX()) + " " + (int) Math.floor(loc.getY()) + " " + (int) Math.floor(loc.getZ());
	}

	public static String xyzFloored(BlockPos loc) {
		return (int) Math.floor(loc.getX()) + " " + (int) Math.floor(loc.getY()) + " " + (int) Math.floor(loc.getZ());
	}

	/**
	 * Sends a message to the player with the input message as a teleportation link.
	 *
	 * @param message  message to display
	 * @param location location to set as a teleport destination on click
	 * @param player   any player handled by {@link PlayerUtils#send(Object, Object, Object...)}
	 */
	public static void sendJsonLocation(String message, Location location, Object player) {
		getJsonLocation(message, location).send(player);
	}

	public static JsonBuilder getJsonLocation(String message, Location location) {
		return new JsonBuilder().next(message).command(tppos(location));
	}

	public static String tppos(Location location) {
		return "/tppos " + df.format(location.getX()) + " " + df.format(location.getY()) + " " + df.format(location.getZ()) +
			" " + df.format(location.getYaw()) + " " + df.format(location.getPitch()) + " " + location.getWorld().getName();
	}

	public static String getTeleportCommandFloored(Location location) {
		return "/tppos " + (int) location.getX() + " " + (int) location.getY() + " " + (int) location.getZ() +
			" " + (int) location.getYaw() + " " + (int) location.getPitch() + " " + location.getWorld().getName();
	}

	public static String getTimeFormat(Duration duration) {
		StringBuilder sb = new StringBuilder();
		if (duration.toHoursPart() > 0)
			sb.append(duration.toHoursPart()).append("h ");

		if (duration.toMinutesPart() > 0)
			sb.append(duration.toMinutesPart()).append("m ");

		sb.append(String.format("%.2fs", duration.toSecondsPart() + (duration.toNanosPart() / 1000000000.0)));

		return sb.toString();
	}

	@RequiredArgsConstructor
	public static class Gradient {
		@NonNull
		private final List<ChatColor> colors;

		public static Gradient of(List<ChatColor> colors) {
			return new Gradient(colors);
		}

		public static Gradient ofTypes(List<ColorType> colorTypes) {
			List<ChatColor> colors = new ArrayList<>();
			for (ColorType colorType : colorTypes) {
				colors.add(colorType.getChatColor());
			}

			return new Gradient(colors);
		}

		public String apply(String text) {
			int count = colors.size();
			if (count == 0)
				return text;
			if (count == 1)
				return colors.get(0) + text;

			int groups = count - 1;
			int groupLength = text.length() / groups;
			List<String> parts = new ArrayList<>();
			for (int i = 0; i < groups; i++) {
				int start = i * groupLength;
				int end = start + groupLength;
				if (i == groups - 1)
					end = text.length();
				parts.add(text.substring(start, end));
			}

			Iterator<ChatColor> iterator = colors.iterator();
			ChatColor color1;
			ChatColor color2 = iterator.next();

			StringBuilder builder = new StringBuilder();

			for (int i = 0; i < groups; i++) {
				color1 = color2;
				color2 = iterator.next();

				String part = parts.get(i);

				int l = part.length();
				for (int j = 0; j < l; j++) {
					builder.append(ChatColor.of(new Color(
							(color1.getColor().getRed() + (j * (1F / l) * (color2.getColor().getRed() - color1.getColor().getRed()))) / 255,
							(color1.getColor().getGreen() + (j * (1F / l) * (color2.getColor().getGreen() - color1.getColor().getGreen()))) / 255,
							(color1.getColor().getBlue() + (j * (1F / l) * (color2.getColor().getBlue() - color1.getColor().getBlue()))) / 255
					)));
					builder.append(part.charAt(j));
				}
			}

			return builder.toString();
		}
	}

	public static class Rainbow {
		public static String apply(String text) {
			StringBuilder builder = new StringBuilder();
			int l = text.length();
			for (int i = 0; i < l; i++) {
				builder.append(ChatColor.of(Color.getHSBColor(((float) i / l) * .75F, .9F, .9F)));
				builder.append(text.charAt(i));
			}
			return builder.toString();
		}
	}

	public enum DefaultFontInfo {
		A('A', 5),
		a('a', 5),
		B('B', 5),
		b('b', 5),
		C('C', 5),
		c('c', 5),
		D('D', 5),
		d('d', 5),
		E('E', 5),
		e('e', 5),
		F('F', 5),
		f('f', 4),
		G('G', 5),
		g('g', 5),
		H('H', 5),
		h('h', 5),
		I('I', 3),
		i('i', 1),
		J('J', 5),
		j('j', 5),
		K('K', 5),
		k('k', 4),
		L('L', 5),
		l('l', 1),
		M('M', 5),
		m('m', 5),
		N('N', 5),
		n('n', 5),
		O('O', 5),
		o('o', 5),
		P('P', 5),
		p('p', 5),
		Q('Q', 5),
		q('q', 5),
		R('R', 5),
		r('r', 5),
		S('S', 5),
		s('s', 5),
		T('T', 5),
		t('t', 4),
		U('U', 5),
		u('u', 5),
		V('V', 5),
		v('v', 5),
		W('W', 5),
		w('w', 5),
		X('X', 5),
		x('x', 5),
		Y('Y', 5),
		y('y', 5),
		Z('Z', 5),
		z('z', 5),
		NUM_1('1', 5),
		NUM_2('2', 5),
		NUM_3('3', 5),
		NUM_4('4', 5),
		NUM_5('5', 5),
		NUM_6('6', 5),
		NUM_7('7', 5),
		NUM_8('8', 5),
		NUM_9('9', 5),
		NUM_0('0', 5),
		EXCLAMATION_POINT('!', 1),
		AT_SYMBOL('@', 6),
		NUM_SIGN('#', 5),
		DOLLAR_SIGN('$', 5),
		PERCENT('%', 5),
		UP_ARROW('^', 5),
		AMPERSAND('&', 5),
		ASTERISK('*', 5),
		LEFT_PARENTHESIS('(', 4),
		RIGHT_PERENTHESIS(')', 4),
		MINUS('-', 5),
		UNDERSCORE('_', 5),
		PLUS_SIGN('+', 5),
		EQUALS_SIGN('=', 5),
		LEFT_CURL_BRACE('{', 4),
		RIGHT_CURL_BRACE('}', 4),
		LEFT_BRACKET('[', 3),
		RIGHT_BRACKET(']', 3),
		COLON(':', 1),
		SEMI_COLON(';', 1),
		DOUBLE_QUOTE('"', 3),
		SINGLE_QUOTE('\'', 1),
		LEFT_ARROW('<', 4),
		RIGHT_ARROW('>', 4),
		QUESTION_MARK('?', 5),
		SLASH('/', 5),
		BACK_SLASH('\\', 5),
		LINE('|', 1),
		TILDE('~', 5),
		TICK('`', 2),
		PERIOD('.', 1),
		COMMA(',', 1),
		SPACE(' ', 3),
		DEFAULT('a', 4);

		private char character;
		private int length;

		DefaultFontInfo(char character, int length) {
			this.character = character;
			this.length = length;
		}

		public char getCharacter() {
			return this.character;
		}

		public int getLength() {
			return this.length;
		}

		public int getBoldLength() {
			if (this == DefaultFontInfo.SPACE)
				return this.getLength();
			return this.length + 1;
		}

		public static DefaultFontInfo getDefaultFontInfo(char c) {
			for (DefaultFontInfo dFI : DefaultFontInfo.values())
				if (dFI.getCharacter() == c)
					return dFI;
			return DefaultFontInfo.DEFAULT;
		}

		public static int getLength(String string) {
			int length = 0;
			for (char ch : string.toCharArray()) {
				length += getDefaultFontInfo(ch).getLength();
			}

			return length;
		}
	}

	public static void sendCenteredMessage(@NonNull Player player, @NonNull String message) {
		if (message.equals(""))
			player.sendMessage("");

		message = colorize(message);

		int CENTER_PX = 154;
		int messagePxSize = 0;
		boolean previousCode = false;
		boolean isBold = false;

		for (char c : message.toCharArray()) {
			if (c == '§') {
				previousCode = true;
				continue;
			} else if (previousCode == true) {
				previousCode = false;
				if (c == 'l' || c == 'L') {
					isBold = true;
					continue;
				} else
					isBold = false;
			} else {
				DefaultFontInfo dFI = DefaultFontInfo.getDefaultFontInfo(c);
				messagePxSize += isBold ? dFI.getBoldLength() : dFI.getLength();
				messagePxSize++;
			}
		}

		int halvedMessageSize = messagePxSize / 2;
		int toCompensate = CENTER_PX - halvedMessageSize;
		int spaceLength = DefaultFontInfo.SPACE.getLength() + 1;
		int compensated = 0;

		StringBuilder sb = new StringBuilder();
		while (compensated < toCompensate) {
			sb.append(" ");
			compensated += spaceLength;
		}
		player.sendMessage(sb + message);
	}

	// Number Displays

	public static NumberDisplay getNumberDisplay(int number) {
		return new NumberDisplay(number);
	}

	public static class NumberDisplay {
		int number;

		public NumberDisplay(int number) {
			this.number = number;
		}

		public String asWords() {
			return toWords(number);
		}

		public String asRoman() {
			return toRoman(number);
		}
	}

	private final static TreeMap<Integer, String> romanNumerals = new TreeMap<>();

	static {
		romanNumerals.put(1000, "M");
		romanNumerals.put(900, "CM");
		romanNumerals.put(500, "D");
		romanNumerals.put(400, "CD");
		romanNumerals.put(100, "C");
		romanNumerals.put(90, "XC");
		romanNumerals.put(50, "L");
		romanNumerals.put(40, "XL");
		romanNumerals.put(10, "X");
		romanNumerals.put(9, "IX");
		romanNumerals.put(5, "V");
		romanNumerals.put(4, "IV");
		romanNumerals.put(1, "I");
	}

	public static String toRoman(int number) {
		int l = romanNumerals.floorKey(number);
		if (number == l)
			return romanNumerals.get(number);
		return romanNumerals.get(l) + toRoman(number - l);
	}

	public static int fromRoman(String number) {
		if (number.isEmpty()) return 0;
		if (number.startsWith("M")) return 1000 + fromRoman(number.substring(1));
		if (number.startsWith("CM")) return 900 + fromRoman(number.substring(2));
		if (number.startsWith("D")) return 500 + fromRoman(number.substring(1));
		if (number.startsWith("CD")) return 400 + fromRoman(number.substring(2));
		if (number.startsWith("C")) return 100 + fromRoman(number.substring(1));
		if (number.startsWith("XC")) return 90 + fromRoman(number.substring(2));
		if (number.startsWith("L")) return 50 + fromRoman(number.substring(1));
		if (number.startsWith("XL")) return 40 + fromRoman(number.substring(2));
		if (number.startsWith("X")) return 10 + fromRoman(number.substring(1));
		if (number.startsWith("IX")) return 9 + fromRoman(number.substring(2));
		if (number.startsWith("V")) return 5 + fromRoman(number.substring(1));
		if (number.startsWith("IV")) return 4 + fromRoman(number.substring(2));
		if (number.startsWith("I")) return 1 + fromRoman(number.substring(1));
		throw new IllegalArgumentException(String.format("Could not process roman numeral of '%s'", number));
	}

	private static final String[] tensNames = {
		"",
		" ten",
		" twenty",
		" thirty",
		" forty",
		" fifty",
		" sixty",
		" seventy",
		" eighty",
		" ninety"
	};

	private static final String[] numNames = {
		"",
		" one",
		" two",
		" three",
		" four",
		" five",
		" six",
		" seven",
		" eight",
		" nine",
		" ten",
		" eleven",
		" twelve",
		" thirteen",
		" fourteen",
		" fifteen",
		" sixteen",
		" seventeen",
		" eighteen",
		" nineteen"
	};

	private static String convertLessThanOneThousand(int number) {
		String soFar;

		if (number % 100 < 20) {
			soFar = numNames[number % 100];
			number /= 100;
		} else {
			soFar = numNames[number % 10];
			number /= 10;

			soFar = tensNames[number % 10] + soFar;
			number /= 10;
		}
		if (number == 0)
			return soFar;

		return numNames[number] + " hundred" + soFar;
	}

	public static String toWords(long number) {
		// 0 to 999 999 999 999
		if (number == 0) {
			return "zero";
		}

		String snumber = Long.toString(number);

		// pad with "0"
		String mask = "000000000000";
		DecimalFormat df = new DecimalFormat(mask);
		snumber = df.format(number);

		int billions = Integer.parseInt(snumber.substring(0, 3));            // XXXnnnnnnnnn
		int millions = Integer.parseInt(snumber.substring(3, 6));            // nnnXXXnnnnnn
		int hundredThousands = Integer.parseInt(snumber.substring(6, 9));    // nnnnnnXXXnnn
		int thousands = Integer.parseInt(snumber.substring(9, 12));            // nnnnnnnnnXXX

		String result = switch (billions) {
			case 0 -> "";
			default -> convertLessThanOneThousand(billions) + " billion ";
		};

		String tradMillions = switch (millions) {
			case 0 -> "";
			default -> convertLessThanOneThousand(millions) + " million ";
		};
		result = result + tradMillions;

		String tradHundredThousands = switch (hundredThousands) {
			case 0 -> "";
			case 1 -> "one thousand ";
			default -> convertLessThanOneThousand(hundredThousands) + " thousand ";
		};
		result = result + tradHundredThousands;

		String tradThousand;
		tradThousand = convertLessThanOneThousand(thousands);
		result = result + tradThousand;

		// remove extra spaces!
		return result.replaceAll("^\\s+", "").replaceAll("\\b\\s{2,}\\b", " ");
	}

}
