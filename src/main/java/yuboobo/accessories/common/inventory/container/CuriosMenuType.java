package yuboobo.accessories.common.inventory.container;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Unit;
import net.minecraft.world.inventory.MenuType;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;

import yuboobo.accessories.api.AccessoriesResources;

/**
 * Holds the registered {@link MenuType} for the accessories screen.
 */
public final class CuriosMenuType {

	public static final MenuType<CuriosMenu> CURIO_MENU = Registry.register(
		BuiltInRegistries.MENU,
		AccessoriesResources.resource("curios_container"),
		new ExtendedMenuType<>(
			(windowId, inventory, unit) -> new CuriosMenu(windowId, inventory),
			StreamCodec.unit(Unit.INSTANCE)));

	private CuriosMenuType() {
	}

	/**
	 * Forces the menu type to be registered at mod initialization time.
	 */
	public static void init() {
	}
}
