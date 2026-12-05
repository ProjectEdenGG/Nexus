package gg.projecteden.nexus.features.events.y2026.christmas26.modifier;

import gg.projecteden.api.common.annotations.Disabled;
import gg.projecteden.nexus.Nexus;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers.BloodMoonHandler;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers.BorrowedTimeHandler;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers.ChorusCurseHandler;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers.ColdHandsHandler;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers.DeepFreezeHandler;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers.GrowingPainsHandler;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers.HeavyLoadHandler;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers.HotPotatoHandler;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers.HighNoonHandler;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers.LastLightHandler;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers.MarkedForDeathHandler;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers.SharedLifelineHandler;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers.SnowStormHandler;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers.SunBurnHandler;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers.UnderSiegeHandler;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers.VampiricHandler;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.models.ModifierListener;
import gg.projecteden.nexus.models.christmas26.Christmas26UserService;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;

@Getter
@RequiredArgsConstructor
public enum Christmas26Modifier {
	SUN_BURN(SunBurnHandler.class, "Sun Damage", "Take damage while standing in direct sunlight",
		"Stay in direct sunlight too long and you'll start to burn. Seek shade or get into water to cool off."),
	SNOW_STORM(SnowStormHandler.class, "Snow Storm", "Falling snow gradually piles into solid blocks",
		"Snow stacks into solid blocks during storms. Hold a lantern to melt nearby snow."),
	DEEP_FREEZE(DeepFreezeHandler.class, "Deep Freeze", "Cold slows your movement and mining outdoors",
		"Staying outside builds up cold, and swimming chills you faster. Warm up under cover or near a heat source."),
	HEAVY_LOAD(HeavyLoadHandler.class, "Heavy Load", "Move slower as your inventory slots fill up",
		"The more inventory spaces you use, the slower you move. Consolidate stacks or travel light."),
	VAMPIRIC(VampiricHandler.class, "Vampiric", "Regain hearts only by killing hostile mobs",
		"Normal healing is disabled. Finish off hostile mobs to recover lost hearts."),
	UNDER_SIEGE(UnderSiegeHandler.class, "Under Siege", "Defend against recurring waves of zombies",
		"Zombie raids strike periodically. Listen for the horn and get somewhere you can defend."),
	SHARED_LIFELINE(SharedLifelineHandler.class, "Shared Lifeline", "Share a single health pool with every player",
		"Damage and healing change the same health pool for everyone. If it runs out, everyone sharing it dies."),
	MARKED_FOR_DEATH(MarkedForDeathHandler.class, "Marked for Death", "Lose maximum health when hurt while marked",
		"Everyone gets extra hearts, but the mark passes from player to player. Getting hurt while marked lowers your maximum health for the rest of the modifier."),
	BLOOD_MOON(BloodMoonHandler.class, "Blood Moon", "Kill enough hostile mobs to bring back daylight",
		"At sunset, everyone works toward a shared hostile mob kill quota. Dawn waits until you meet it."),
	CHORUS_CURSE(ChorusCurseHandler.class, "Chorus Curse", "Eating any food teleports you like chorus fruit"),
	GROWING_PAINS(GrowingPainsHandler.class, "Growing Pains", "Grow whenever you eat, then shrink over time"),
	BORROWED_TIME(BorrowedTimeHandler.class, "Borrowed Time", "Collect XP to refill your survival countdown",
		"Collect XP to keep your countdown topped up. If you run out of time, you'll start losing hearts."),
	HIGH_NOON(HighNoonHandler.class, "High Noon", "Rise briefly into the air outdoors at noon",
		"A horn warns you before noon. Stay under a roof to avoid the lift, or steer while you're in the air."),
	COLD_HANDS(ColdHandsHandler.class, "Cold Hands", "Taking damage shuffles your inventory and hotbar"),
	LAST_LIGHT(LastLightHandler.class, "Last Light", "Claim the beacon to heal all and stop the drain",
		"An unclaimed beacon slowly drains everyone's health. Reach it to heal the group and buy some time before it reappears elsewhere."),
	HOT_POTATO(HotPotatoHandler.class, "Hot Potato", "Land a melee hit to pass the potato",
		"With enough players around, someone gets the potato. Hold it too long and it starts eating away at your maximum hearts. Land a melee hit to pass it, but you can't give it straight back."),
	;

	final Class<? extends ModifierListener> clazz;
	final String title, subtitle, description;

	Christmas26Modifier(Class<? extends ModifierListener> clazz, String title, String subtitle) {
		this(clazz, title, subtitle, subtitle);
	}
	private ModifierListener listener;
	private boolean started;

	public static Christmas26Modifier of(ModifierListener modifierListener) {
		for (Christmas26Modifier modifier : values())
			if (modifier.clazz.equals(modifierListener.getClass()))
				return modifier;
		return null;
	}

	@SneakyThrows
	public void activate() {
		if (listener != null) return;

		Constructor<? extends ModifierListener> constructor = clazz.getConstructor();
		constructor.setAccessible(true);
		listener = constructor.newInstance();

		Nexus.registerListener(listener);
	}

	public void start() {
		if (started) return;

		if (this.listener == null)
			activate();

		this.listener.onStart();
		this.started = true;
	}

	public void deactivate() {
		new Christmas26UserService().edit0(user -> user.getModifierStates().remove(name()));
		if (listener == null) return;
		Nexus.unregisterListener(listener);
		if (started)
			listener.onReset();

		started = false;
		listener = null;
	}

	public void shutdown() {
		if (listener == null) return;
		Nexus.unregisterListener(listener);
		if (started)
			listener.onStop();
		started = false;
		listener = null;
	}

	@SneakyThrows
	public boolean isEnabled() {
		Field field = this.getDeclaringClass().getField(name());
		return !field.isAnnotationPresent(Disabled.class);
	}

}
