package dev.jeslx.tempo;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public final class TempoClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        var rewind = Keys.register();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (rewind.consumeClick()) {
                if (client.screen != null || client.player == null || client.getConnection() == null) continue;
                var connection = client.getConnection();
                if (connection.getCommands().getRoot().getChild("voltar") != null) {
                    connection.sendCommand(client.options.keyShift.isDown() ? "voltar 10" : "voltar 5");
                }
            }
        });
    }
}
