package yuboobo.accessories.api.config;

import java.util.List;

import yuboobo.accessories.api.AccessoriesConstants;

/**
 * Client-only settings, mostly related to rendering and the GUI.
 *
 * <p>Written to {@code config/accessories-api/client.json}.
 */
public final class AccessoriesClientConfig {

	/**
	 * Whether accessories are rendered on entities.
	 */
	public static final ConfigValue<Boolean> RENDER_ACCESSORIES;

	/**
	 * Whether the accessories GUI button is shown in the inventory screen.
	 */
	public static final ConfigValue<Boolean> ENABLE_BUTTON;

	/**
	 * X-Offset for the accessories GUI button in the survival inventory.
	 */
	public static final ConfigValue<Integer> BUTTON_X_OFFSET;

	/**
	 * Y-Offset for the accessories GUI button in the survival inventory.
	 */
	public static final ConfigValue<Integer> BUTTON_Y_OFFSET;

	/**
	 * X-Offset for the accessories GUI button in the creative inventory.
	 */
	public static final ConfigValue<Integer> CREATIVE_BUTTON_X_OFFSET;

	/**
	 * Y-Offset for the accessories GUI button in the creative inventory.
	 */
	public static final ConfigValue<Integer> CREATIVE_BUTTON_Y_OFFSET;

	/**
	 * Corner of the inventory screen the accessories GUI button is pinned to.
	 */
	public static final ConfigValue<String> BUTTON_CORNER;

	static {
		ConfigFile file = ConfigFile.of("client");

		RENDER_ACCESSORIES = file.bool("renderAccessories", true);
		ENABLE_BUTTON = file.bool("enableButton", true);
		BUTTON_X_OFFSET = file.integer("buttonXOffset", 0, -100, 100);
		BUTTON_Y_OFFSET = file.integer("buttonYOffset", 0, -100, 100);
		CREATIVE_BUTTON_X_OFFSET = file.integer("creativeButtonXOffset", 0, -100, 100);
		CREATIVE_BUTTON_Y_OFFSET = file.integer("creativeButtonYOffset", 0, -100, 100);
		BUTTON_CORNER = file.string("buttonCorner", "TOP_LEFT",
			List.of("TOP_LEFT", "TOP_RIGHT", "BOTTOM_LEFT", "BOTTOM_RIGHT"));
		file.save();
	}

	private AccessoriesClientConfig() {
	}

	/**
	 * Forces the configuration declaration to load and register its handle.
	 */
	public static void init() {
		AccessoriesConstants.LOGGER.debug("Loaded client config");
	}
}
