package yuboobo.accessories.api.type;

/**
 * Used for Accessories menu implementations as identification for third-party mods without
 * referencing the implementation directly.
 */
public interface ICuriosMenu {

	/**
	 * Resets the containing slots to reflect updated data.
	 */
	void resetSlots();
}
