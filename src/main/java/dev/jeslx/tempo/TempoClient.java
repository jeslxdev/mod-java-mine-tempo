package dev.jeslx.tempo;

import org.lwjgl.glfw.GLFW;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public final class TempoClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        var rewind = Keys.register("key.tempo.rewind", GLFW.GLFW_KEY_R);
        var point = Keys.register("key.tempo.point", GLFW.GLFW_KEY_V);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (rewind.consumeClick()) {
                if (client.player == null || client.getConnection() == null) continue;
                var connection = client.getConnection();
                connection.sendCommand(client.options.keyShift.isDown() ? "voltar 10" : "voltar 5");
            }
            while (point.consumeClick()) {
                if (client.player == null || client.getConnection() == null) continue;
                client.getConnection().sendCommand(client.options.keyShift.isDown() ? "voltar marcar" : "voltar ponto");
            }
        });
    }
}
