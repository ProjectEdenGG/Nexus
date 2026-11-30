package gg.projecteden.nexus.models.christmas26;

import gg.projecteden.api.mongodb.annotations.ObjectClass;
import gg.projecteden.nexus.framework.persistence.mongodb.MongoPlayerService;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@ObjectClass(Christmas26User.class)
public class Christmas26UserService extends MongoPlayerService<Christmas26User> {
	private final static Map<UUID, Christmas26User> cache = new ConcurrentHashMap<>();

	public Map<UUID, Christmas26User> getCache() {
		return cache;
	}

}
