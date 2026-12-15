package com.buuz135.industrial.mixin;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.FungusBlock;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(FungusBlock.class)
public interface FungusBlockAccessor {
    @Accessor("feature")
    ResourceKey<ConfiguredFeature<?, ?>> getFeatureKey();
}
