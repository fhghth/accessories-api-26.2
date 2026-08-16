package yuboobo.accessories.client.screen.button;

import com.mojang.datafixers.util.Pair;

import javax.annotation.Nonnull;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.world.item.ItemStack;

import yuboobo.accessories.api.AccessoriesResources;
import yuboobo.accessories.client.screen.CuriosScreen;import yuboobo.accessories.common.network.client.CPacketOpenAccessories;
import yuboobo.accessories.common.network.client.CPacketOpenVanilla;

public class CuriosButton extends ImageButton {

	public static final WidgetSprites BIG =
		new WidgetSprites(AccessoriesResources.resource("button"),
			AccessoriesResources.resource("button_highlighted"));
	public static final WidgetSprites SMALL =
		new WidgetSprites(AccessoriesResources.resource("button_small"),
			AccessoriesResources.resource("button_small_highlighted"));
	private final AbstractContainerScreen<?> parentGui;

	public CuriosButton(AbstractContainerScreen<?> parentGui, int xIn, int yIn, int widthIn,
						int heightIn,
						WidgetSprites sprites) {
		super(xIn, yIn, widthIn, heightIn, sprites,
			(button) -> {
				Minecraft mc = Minecraft.getInstance();

				if (mc.player != null) {
					ItemStack stack = mc.player.containerMenu.getCarried();
					mc.player.containerMenu.setCarried(ItemStack.EMPTY);

					if (parentGui instanceof CuriosScreen curiosScreen) {
						mc.mouseHandler.mouseGrabbed = true;
						mc.player.clientSideCloseContainer();
						InventoryScreen inventoryScreen = new InventoryScreen(mc.player);
						mc.mouseHandler.mouseGrabbed = false;
						mc.gui.setScreen(inventoryScreen);
						inventoryScreen.xMouse = curiosScreen.oldMouseX;
						inventoryScreen.yMouse = curiosScreen.oldMouseY;
						mc.player.inventoryMenu.setCarried(stack);
						ClientPlayNetworking.send(new CPacketOpenVanilla(stack));
					} else {

						if (parentGui instanceof InventoryScreen inventory
							&& inventory.recipeBookComponent.isVisible()) {
							RecipeBookComponent<?> recipeBookGui = inventory.recipeBookComponent;
							recipeBookGui.toggleVisibility();
						}
						ClientPlayNetworking.send(new CPacketOpenAccessories(stack));
					}
				}
			});
		this.parentGui = parentGui;
	}

	@Override
	public void extractContents(@Nonnull GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY,
								float partialTicks) {
		Pair<Integer, Integer> offsets =
			CuriosScreen.getButtonOffset(parentGui instanceof CreativeModeInventoryScreen);
		this.setX(parentGui.leftPos + offsets.getFirst() + 2);
		int yOffset = parentGui instanceof CreativeModeInventoryScreen ? 70 : 85;
		this.setY(parentGui.topPos + offsets.getSecond() + yOffset);

		if (parentGui instanceof CreativeModeInventoryScreen gui) {
			boolean isInventoryTab = gui.isInventoryOpen();
			this.active = isInventoryTab;

			if (!isInventoryTab) {
				return;
			}
		}
		super.extractContents(guiGraphics, mouseX, mouseY, partialTicks);
	}
}
