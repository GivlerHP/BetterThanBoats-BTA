package ru.givler.betterthanboats.mixin;

import net.minecraft.core.block.entity.TileEntityActivator;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemBoat;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.Direction;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePosc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.givler.betterthanboats.BoatPlacement;
import ru.givler.betterthanboats.BoatWood;

import java.util.Random;

/** The vanilla boat item is the oak boat and places the new boat. */
@Mixin(ItemBoat.class)
abstract class ItemBoatMixin {
    @Inject(method = "onUseOnBlock", at = @At("HEAD"), cancellable = true)
    private void betterthanboats$place(ItemStack stack, World world, Player player, TilePosc blockPos, Side side,
                                       double xHit, double yHit, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(BoatPlacement.place(stack, world, player, blockPos, BoatWood.OAK, false));
    }

    @Inject(method = "onUseByActivator", at = @At("HEAD"), cancellable = true)
    private void betterthanboats$dispense(ItemStack stack, World world, TileEntityActivator activator, Random random,
                                          TilePosc blockPos, Direction direction, double offX, double offY, double offZ,
                                          CallbackInfo ci) {
        BoatPlacement.dispense(stack, world, blockPos, direction, offX, offY, offZ, BoatWood.OAK, false);
        ci.cancel();
    }
}
