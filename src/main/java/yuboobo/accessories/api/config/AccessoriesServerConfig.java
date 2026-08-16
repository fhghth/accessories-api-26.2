package yuboobo.accessories.api.config;

import java.util.List;

import yuboobo.accessories.api.AccessoriesConstants;

/**
 * Server-authoritative settings that control gameplay behavior.
 *
 * <p>Written to {@code config/accessories-api/server.json}.
 */
public final class AccessoriesServerConfig {

	/**
	 * Behavior for keeping accessories on death.
	 */
	public static final ConfigValue<String> KEEP_CURIOS;

	/**
	 * Minimum number of columns for the accessories menu.
	 */
	public static final ConfigValue<Integer> MINIMUM_COLUMNS;

	/**
	 * Maximum number of slots per page of the accessories menu.
	 */
	public static final ConfigValue<Integer> MAX_SLOTS_PER_PAGE;

	static {
		ConfigFile file = ConfigFile.of("server");

		KEEP_CURIOS = file.string("keepCurios", "DEFAULT", List.of("ON", "DEFAULT", "OFF"));
		MINIMUM_COLUMNS = file.integer("minimumColumns", 1, 1, 8);
		MAX_SLOTS_PER_PAGE = file.integer("maxSlotsPerPage", 48, 1, 48);
		file.save();
	}

	private AccessoriesServerConfig() {
	}

	/**
	 * Forces the configuration declaration to load and register its handle.
	 */
	public static void init() {
		AccessoriesConstants.LOGGER.debug("Loaded server config");
	}
}
