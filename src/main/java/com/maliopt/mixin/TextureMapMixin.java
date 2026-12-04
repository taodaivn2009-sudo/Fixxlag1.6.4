package com.maliopt.mixin;

import com.maliopt.util.MaliOptRuntime;
import com.maliopt.util.SmartAnimationController;
import net.minecraft.src.TextureAtlasSprite;
import net.minecraft.src.TextureMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(TextureMap.class)
public class TextureMapMixin {
    @Redirect(
            method = "updateAnimations",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/src/TextureAtlasSprite;updateAnimation()V")
    )
    private void maliopt$throttleSpriteAnimation(TextureAtlasSprite sprite) {
        try {
            if (SmartAnimationController.shouldUpdateSprite(sprite)) {
                sprite.updateAnimation();
            }
        } catch (Throwable t) {
            MaliOptRuntime.logOnceError("TextureMapMixin.updateAnimations", t);
            sprite.updateAnimation();
        }
    }
}
