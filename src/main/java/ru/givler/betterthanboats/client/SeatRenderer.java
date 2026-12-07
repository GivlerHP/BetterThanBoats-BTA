package ru.givler.betterthanboats.client;

import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import org.jetbrains.annotations.NotNull;
import ru.givler.betterthanboats.entity.EntityBTBBoatSeat;

/** The back seat is invisible. */
public final class SeatRenderer extends EntityRenderer<EntityBTBBoatSeat> {
    @Override
    public void render(@NotNull TessellatorGeneral tessellator, @NotNull EntityBTBBoatSeat seat, double x, double y, double z,
                       float yaw, float partial) {}
}
