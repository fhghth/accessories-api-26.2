package yuboobo.accessories.api.config;

import java.util.List;

import yuboobo.accessories.api.AccessoriesConstants;

/**
 * Side-independent settings, loaded on both the client and the server.
 *
 * <p>Written to {@code config/accessories-api/common.json}.
 */
public final class AccessoriesConfig {

	/**
	 * List of slots to create or modify, following the slot configuration syntax.
	 */
	public static final ConfigValue<List<String>> SLOTS;

	static {
		ConfigFile file = ConfigFile.of("common");

		SLOTS = file.stringList("slots", List.of());
		file.save();
	}

	private AccessoriesConfig() {
	}

	/**
	 * Forces the configuration declaration to load and register its handle.
	 */
	public static void init() {
		AccessoriesConstants.LOGGER.debug("Loaded common config");
	}
}
