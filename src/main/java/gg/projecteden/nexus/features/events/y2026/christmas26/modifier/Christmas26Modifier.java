package gg.projecteden.nexus.features.events.y2026.christmas26.modifier;

import gg.projecteden.nexus.Nexus;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.handlers.SunBurnHandler;
import gg.projecteden.nexus.features.events.y2026.christmas26.modifier.models.ModifierListener;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;

import java.lang.reflect.Constructor;

@Getter
@RequiredArgsConstructor
public enum Christmas26Modifier {
	SUN_BURN(SunBurnHandler.class, "Sun Damage", "Take damage while standing in direct sunlight"),
	;

	final Class<? extends ModifierListener> clazz;
	final String title, description;
	private ModifierListener listener;

	public static Christmas26Modifier of(ModifierListener modifierListener) {
		for (Christmas26Modifier modifier : values())
			if (modifier.clazz.equals(modifierListener.getClass()))
				return modifier;
		return null;
	}

	@SneakyThrows
	public void activate() {
		Constructor<? extends ModifierListener> constructor = clazz.getConstructor();
		constructor.setAccessible(true);
		listener = constructor.newInstance();

		Nexus.registerListener(listener);
	}

	public void start() {
		if (this.listener == null)
			activate();

		this.listener.onStart();
	}

	public void deactivate() {
		if (listener == null) return;
		Nexus.unregisterListener(listener);
		listener.onStop();
		listener.onReset();

		listener = null;
	}

	public void shutdown() {
		if (listener == null) return;
		Nexus.unregisterListener(listener);
		listener.onStop();
		listener = null;
	}

}
