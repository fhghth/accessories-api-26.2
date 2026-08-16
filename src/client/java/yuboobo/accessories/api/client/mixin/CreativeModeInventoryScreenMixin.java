package yuboobo.accessories.api.client.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;

import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.Slot;

import yuboobo.accessories.common.network.client.CPacketDestroy;

@Mixin(AbstractContainerScreen.class)
public abstract class CreativeModeInventoryScreenMixin {

	@Inject(method = "mouseClicked", at = @At("HEAD"))
	private void accessories$creativeDestroy(MouseButtonEvent event, boolean bl,
											 CallbackInfoReturnable<Boolean> cir) {

		if (!((Object) this instanceof CreativeModeInventoryScreen gui) || !gui.isInventoryOpen()) {
			return;
		}
		Window window = Minecraft.getInstance().getWindow();
		boolean isLeftShiftDown = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_LEFT_SHIFT);
		boolean isRightShiftDown = InputConstants.isKeyDown(window, GLFW.GLFW_KEY_RIGHT_SHIFT);

		if (!isLeftShiftDown && !isRightShiftDown) {
			return;
		}
		Slot destroyItemSlot = ((CreativeModeInventoryScreen) (Object) this).destroyItemSlot;
		Slot hoveredSlot = ((AbstractContainerScreen<?>) (Object) this).hoveredSlot;

		if (destroyItemSlot != null && hoveredSlot == destroyItemSlot) {
			ClientPlayNetworking.send(new CPacketDestroy());
		}
	}
}
