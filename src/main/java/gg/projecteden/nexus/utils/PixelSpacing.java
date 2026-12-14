package gg.projecteden.nexus.utils;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;

public final class PixelSpacing {
	private static final Key FONT = Key.key("minecraft:spacing");
	private static final int MAX_UNITS = (1 << 15) - 1;
	public static final int UNITS_PER_PIXEL = 16;

	private PixelSpacing() {}

	/** Moves the cursor by the requested pixels, rounded to the nearest 1/16 pixel. */
	public static Component of(double pixels) {
		if (!Double.isFinite(pixels))
			throw new IllegalArgumentException("Spacing must be finite");

		long units = Math.round(pixels * UNITS_PER_PIXEL);
		if (units < -MAX_UNITS || units > MAX_UNITS)
			throw new IllegalArgumentException("Spacing exceeds the font's supported range");
		return ofUnits((int) units);
	}

	/** Saturn maps bits 0–14 to advances of 1/16 through 1024 pixels in each direction. */
	public static Component ofUnits(int units) {
		if (units < -MAX_UNITS || units > MAX_UNITS)
			throw new IllegalArgumentException("Spacing exceeds the font's supported range");

		int base = units < 0 ? 0xe010 : 0xe000;
		StringBuilder glyphs = new StringBuilder();
		for (int bit = 0, magnitude = Math.abs(units); magnitude != 0; ++bit, magnitude >>>= 1)
			if ((magnitude & 1) != 0)
				glyphs.append((char) (base + bit));

		return Component.text(glyphs.toString()).font(FONT);
	}
}
