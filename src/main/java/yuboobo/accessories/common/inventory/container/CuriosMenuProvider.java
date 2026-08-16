package yuboobo.accessories.common.inventory.container;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;

public class CuriosMenuProvider implements ExtendedMenuProvider<Unit> {

	@Nonnull
	@Override
	public Component getDisplayName() {
		return Component.translatable("container.crafting");
	}

	@Nonnull
	@Override
	public Unit getScreenOpeningData(@Nonnull ServerPlayer player) {
		return Unit.INSTANCE;
	}

	@Nullable
	@Override
	public AbstractContainerMenu createMenu(int i, @Nonnull Inventory playerInventory,
											@Nonnull Player playerEntity) {
		return new CuriosMenu(i, playerInventory);
	}
}
