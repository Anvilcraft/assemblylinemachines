package me.haydenb.assemblylinemachines.block.helpers;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.resources.ResourceLocation;

public class TextureCache {

    protected static ResourceLocation current = null;

    public static void setTexture(int i, ResourceLocation rl) {
        current = rl;
        RenderSystem.setShaderTexture(i, rl);
    }
    
}
