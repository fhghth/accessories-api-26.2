package yuboobo.accessories.client.screen.button;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nonnull;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import yuboobo.accessories.api.AccessoriesConstants;
import yuboobo.accessories.client.screen.CuriosScreen;
import yuboobo.accessories.common.network.client.CPacketPage;

public class PageButton extends Button implements ICuriosWidget {

	private final CuriosScreen parentGui;
	private final Type type;
	private static final Identifier CURIO_INVENTORY =
		Identifier.fromNamespaceAndPath(AccessoriesConstants.MOD_ID,
			"textures/gui/curios/inventory.png");

	public PageButton(CuriosScreen parentGui, int xIn, int yIn, int widthIn, int heightIn,
					  Type type) {
		super(xIn, yIn, widthIn, heightIn, CommonComponents.EMPTY,
			(button) -> ClientPlayNetworking.send(
				new CPacketPage(parentGui.getMenu().containerId, type == Type.NEXT)),
			DEFAULT_NARRATION);
		this.parentGui = parentGui;
		this.type = type;
	}

	@Override
	public void extractContents(@Nonnull GuiGraphicsExtractor guiGraphics, int x, int y,
								float partialTicks) {
		int xText = type == Type.NEXT ? 43 : 32;
		int yText = 25;

		if (type == Type.NEXT) {
			this.setX(this.parentGui.leftPos - 17);
			this.active = this.parentGui.getMenu().currentPage + 1 < this.parentGui.getMenu().totalPages;
		} else {
			this.setX(this.parentGui.leftPos - 28);
			this.active = this.parentGui.getMenu().currentPage > 0;
		}

		if (!this.isActive()) {
			yText += 12;
		} else if (this.isHoveredOrFocused()) {
			xText += 22;
		}

		if (this.isHovered()) {
			List<ClientTooltipComponent> tooltip = new ArrayList<>();
			int currentPage = this.parentGui.getMenu().currentPage + 1;
			int totalPages = this.parentGui.getMenu().totalPages;
			tooltip.add(
				ClientTooltipComponent.create(
					Component.translatable("gui.curios.page", currentPage, totalPages)
						.getVisualOrderText()));
			guiGraphics.tooltip(Minecraft.getInstance().font, tooltip, x, y,
				DefaultTooltipPositioner.INSTANCE, null);
		}
		guiGraphics.blit(RenderPipelines.GUI_TEXTURED, CURIO_INVENTORY, this.getX(), this.getY(), xText,
			yText, this.width, this.height, 256, 256);
	}

	public enum Type {
		NEXT,
		PREVIOUS
	}
}
