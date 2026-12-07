package ru.givler.betterthanboats.mixin;

import net.minecraft.client.render.item.model.ItemModelDispatcher;
import net.minecraft.core.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.givler.betterthanboats.BetterThanBoats;
import ru.givler.betterthanboats.client.BoatItemModel;

@Mixin(ItemModelDispatcher.class)
abstract class ItemModelsMixin {
    @Inject(method = "reload", at = @At("RETURN"))
    private void betterthanboats$register(CallbackInfo ci) {
        var dispatcher = (ItemModelDispatcher) (Object) this;
        dispatcher.addDispatch(new BoatItemModel(Items.BOAT, false));
        dispatcher.addDispatch(new BoatItemModel(BetterThanBoats.paintedBoat, false));
        dispatcher.addDispatch(new BoatItemModel(BetterThanBoats.chestBoat, true));
    }
}
