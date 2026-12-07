package ru.givler.betterthanboats;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.data.registry.Registries;
import net.minecraft.core.data.registry.recipe.RecipeRegistry;
import net.minecraft.core.data.registry.recipe.RecipeSymbol;
import net.minecraft.core.data.registry.recipe.entry.RecipeEntryCraftingShapeless;
import net.minecraft.core.entity.EntityDispatcher;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import net.minecraft.core.net.entity.NetEntityHandler;
import net.minecraft.core.net.packet.Packet;
import net.minecraft.core.util.collection.NamespaceID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.givler.betterthanboats.entity.BoatNetEntry;
import ru.givler.betterthanboats.entity.EntityBTBBoat;
import ru.givler.betterthanboats.entity.EntityBTBBoatSeat;
import ru.givler.betterthanboats.entity.EntityBTBChestBoat;
import ru.givler.betterthanboats.entity.SeatNetEntry;
import ru.givler.betterthanboats.item.ItemBTBBoat;

import java.util.List;
import java.util.function.Consumer;

public final class BetterThanBoats implements ModInitializer {
    public static final String ID = "betterthanboats";
    public static final Logger LOGGER = LoggerFactory.getLogger(ID);

    /** Network type ids for {@link net.minecraft.core.net.packet.PacketAddEntity}. Vanilla uses 1..30. */
    public static final int NET_BOAT = 120;
    public static final int NET_SEAT = 121;

    /** Painted boats; metadata is the boat type 1..16. Oak boats use the vanilla item. */
    public static Item paintedBoat;
    /** Chest boats; metadata is the boat type 0..16. */
    public static Item chestBoat;

    /** Sends a packet from the client to the server. Set by the client entry point. */
    public static Consumer<Packet> clientSender = packet -> {};

    @Override
    public void onInitialize() {
        LOGGER.info("Initializing {}", ID);
    }

    public static void registerItems() {
        paintedBoat = new ItemBTBBoat("betterthanboats.boat", ID + ":boat", 28300, false);
        chestBoat = new ItemBTBBoat("betterthanboats.chest_boat", ID + ":chest_boat", 28301, true);
    }

    public static void registerEntities(EntityDispatcher dispatcher) {
        dispatcher.addMapping(EntityBTBBoat.class, NamespaceID.getPermanent(ID, "boat"), EntityBTBBoat::new);
        dispatcher.addMapping(EntityBTBChestBoat.class, NamespaceID.getPermanent(ID, "chest_boat"), EntityBTBChestBoat::new);
        dispatcher.addMapping(EntityBTBBoatSeat.class, NamespaceID.getPermanent(ID, "boat_seat"), EntityBTBBoatSeat::new);
        NetEntityHandler.registerNetworkEntry(new BoatNetEntry(), NET_BOAT);
        NetEntityHandler.registerNetworkEntry(new SeatNetEntry(), NET_SEAT);
    }

    public static ItemStack boatStack(int type, boolean chest) {
        type = BoatWood.clamp(type);
        if (chest) return new ItemStack(chestBoat, 1, type);
        return type == BoatWood.OAK ? new ItemStack(Items.BOAT) : new ItemStack(paintedBoat, 1, type);
    }

    /** Called after the vanilla workbench recipes are loaded, on both the client and the server. */
    public static void registerRecipes() {
        RecipeRegistry recipes = Registries.RECIPES;
        // The vanilla recipe accepts any planks, so mixed painted planks would still make an oak boat.
        recipes.WORKBENCH.unregister("boat");
        recipes.invalidateCaches();
        for (int type = 0; type < BoatWood.COUNT; type++) {
            String name = BoatWood.key(type).replace('.', '_');
            RecipeSymbol planks = new RecipeSymbol('P', BoatWood.planks(type));
            recipes.addCustomRecipe(ID + ":workbench/" + name + "_boat",
                RecipeRegistry.parseRecipe(List.of("P P", "PPP"), List.of(planks), boatStack(type, false), false, false));
            recipes.addCustomRecipe(ID + ":workbench/" + name + "_chest_boat", new RecipeEntryCraftingShapeless(
                List.of(new RecipeSymbol(boatStack(type, false)), new RecipeSymbol(BoatWood.chest(BoatWood.OAK))),
                boatStack(type, true)));
            if (BoatWood.isPainted(type)) {
                recipes.addCustomRecipe(ID + ":workbench/" + name + "_chest_boat_painted_chest", new RecipeEntryCraftingShapeless(
                    List.of(new RecipeSymbol(boatStack(type, false)), new RecipeSymbol(BoatWood.chest(type))),
                    boatStack(type, true)));
            }
        }
    }
}
