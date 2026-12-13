package dev.jeslx.tempo;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;

final class Keys {
    static KeyMapping register(String name, int key) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyMapping(name, key, KeyMapping.Category.MISC));
    }
}
