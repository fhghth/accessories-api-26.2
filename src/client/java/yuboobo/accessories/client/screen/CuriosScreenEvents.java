package yuboobo.accessories.client.screen;

import com.mojang.datafixers.util.Pair;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

import yuboobo.accessories.api.config.AccessoriesClientConfig;
import yuboobo.accessories.client.screen.button.CuriosButton;

public class CuriosScreenEvents {

	public static void register() {
		ScreenEvents.AFTER_INIT.register(CuriosScreenEvents::onScreenInit);
	}

	private static void onScreenInit(Minecraft client, Screen screen, int scaledWidth,
									 int scaledHeight) {

		if (!AccessoriesClientConfig.ENABLE_BUTTON.get()) {
			return;
		}

		if (screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen) {
			AbstractContainerScreen<?> gui = (AbstractContainerScreen<?>) screen;
			boolean isCreative = screen instanceof CreativeModeInventoryScreen;
			Pair<Integer, Integer> offsets = CuriosScreen.getButtonOffset(isCreative);
			int x = offsets.getFirst();
			int y = offsets.getSecond();
			int size = isCreative ? 8 : 10;
			int yOffset = isCreative ? 67 : 81;
			gui.addRenderableWidget(
				new CuriosButton(gui, gui.leftPos + x - 2, gui.topPos + y + yOffset, size, size,
					isCreative ? CuriosButton.SMALL : CuriosButton.BIG));
		}
	}
}
