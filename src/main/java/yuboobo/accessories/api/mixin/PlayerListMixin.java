package yuboobo.accessories.api.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.Entity;

import yuboobo.accessories.api.AccessoriesEntityExtras;
import yuboobo.accessories.api.type.capability.ICuriosItemHandler;

@Mixin(PlayerList.class)
public abstract class PlayerListMixin {

	@Inject(method = "respawn", at = @At("TAIL"))
	private static void accessories$respawn(ServerPlayer oldPlayer, boolean alive,
											Entity.RemovalReason removalReason,
											CallbackInfoReturnable<ServerPlayer> cir) {

		if (oldPlayer instanceof AccessoriesEntityExtras extras) {
			ICuriosItemHandler oldHandler = extras.accessories$getCuriosInventory();

			if (oldHandler != null) {
				ServerPlayer newPlayer = cir.getReturnValue();

				if (newPlayer instanceof AccessoriesEntityExtras newExtras) {
					ICuriosItemHandler newHandler = newExtras.accessories$getCuriosInventory();

					if (newHandler != null) {
						newHandler.deserializeNBT(newPlayer.registryAccess(),
							oldHandler.serializeNBT(newPlayer.registryAccess()));
					}
				}
			}
		}
	}
}
