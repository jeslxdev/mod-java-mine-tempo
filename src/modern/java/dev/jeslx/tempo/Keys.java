package dev.jeslx.tempo;

import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import com.mojang.blaze3d.platform.InputConstants;

final class Keys {
    static KeyMapping register() {
        return KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.tempo.rewind", InputConstants.KEY_R, KeyMapping.Category.MISC));
    }
}
