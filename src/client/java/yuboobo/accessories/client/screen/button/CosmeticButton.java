package yuboobo.accessories.client.screen.button;

import javax.annotation.Nonnull;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import yuboobo.accessories.api.AccessoriesResources;
import yuboobo.accessories.client.screen.CuriosScreen;
import yuboobo.accessories.common.network.client.CPacketToggleCosmetics;

public class CosmeticButton extends ImageButton implements ICuriosWidget {

	public static final WidgetSprites OFF =
		new WidgetSprites(AccessoriesResources.resource("cosmetic_off"),
			AccessoriesResources.resource("cosmetic_off_highlighted"));
	public static final WidgetSprites ON =
		new WidgetSprites(AccessoriesResources.resource("cosmetic_on"),
			AccessoriesResources.resource("cosmetic_on_highlighted"));

	private final CuriosScreen parentGui;

	public CosmeticButton(CuriosScreen parentGui, int xIn, int yIn, int widthIn, int heightIn) {
		super(xIn, yIn, widthIn, heightIn, OFF,
			(button) -> {
				parentGui.getMenu().toggleCosmetics();
				ClientPlayNetworking.send(
					new CPacketToggleCosmetics(parentGui.getMenu().containerId));
			});
		this.parentGui = parentGui;
		this.setTooltip(Tooltip.create(Component.translatable("gui.curios.toggle.cosmetics")));
	}

	@Override
	public void extractContents(@Nonnull GuiGraphicsExtractor guiGraphics, int x, int y,
								float partialTicks) {
		WidgetSprites sprites1;

		if (this.parentGui.getMenu().isViewingCosmetics) {
			sprites1 = ON;
		} else {
			sprites1 = OFF;
		}
		this.setX(this.parentGui.leftPos - 27);
		this.setY(this.parentGui.topPos - 18);
		Identifier resourcelocation = sprites1.get(this.isActive(), this.isHoveredOrFocused());
		guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, resourcelocation, this.getX(), this.getY(),
			this.width, this.height);
	}
}
