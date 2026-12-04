package com.maliopt.mixin;

import net.minecraft.src.GameSettings;
import net.minecraft.src.GuiScreen;
import net.minecraft.src.GuiVideoSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GuiVideoSettings.class)
public interface GuiVideoSettingsAccessor {
    @Accessor("parentGuiScreen")
    GuiScreen maliopt$getParentGuiScreen();

    @Accessor("guiGameSettings")
    GameSettings maliopt$getGuiGameSettings();
}
