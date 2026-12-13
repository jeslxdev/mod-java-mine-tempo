package dev.jeslx.tempo;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

final class Keys {
    static KeyMapping register() {
        return KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.tempo.rewind", GLFW.GLFW_KEY_R, KeyMapping.Category.MISC));
    }
}
