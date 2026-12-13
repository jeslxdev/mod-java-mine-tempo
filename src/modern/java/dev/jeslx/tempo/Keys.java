package dev.jeslx.tempo;

import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

final class Keys {
    static KeyMapping register() {
        return KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.tempo.rewind", GLFW.GLFW_KEY_R, KeyMapping.Category.MISC));
    }
}
