package gg.projecteden.nexus.features.events.y2026.christmas26.rewards.models;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ListenerReward {
	Class<? extends RewardListener> value();
}
