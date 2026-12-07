package ru.givler.betterthanboats.client;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.PlayerLocalMultiplayer;
import ru.givler.betterthanboats.BetterThanBoats;

public final class BetterThanBoatsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BetterThanBoats.clientSender = packet -> {
            if (Minecraft.getMinecraft().thePlayer instanceof PlayerLocalMultiplayer player) {
                player.sendQueue.addToSendQueue(packet);
            }
        };
    }
}
