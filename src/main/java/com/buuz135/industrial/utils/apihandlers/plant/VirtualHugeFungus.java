package com.buuz135.industrial.utils.apihandlers.plant;

import com.buuz135.industrial.mixin.FungusBlockAccessor;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.FungusBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.HugeFungusConfiguration;
import net.minecraft.world.level.levelgen.feature.HugeFungusFeature;
import net.minecraft.world.level.storage.loot.LootParams;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Computes what a huge fungus would drop without placing it in the world.
 * Follows the shape of a planted fungus from {@link HugeFungusFeature}; weeping vines are left out.
 */
public class VirtualHugeFungus {

    private static final int MAX_RADIUS = 3;

    /**
     * @return the huge fungus this block grows into, or null if it grows into something else
     */
    @Nullable
    public static HugeFungusConfiguration getConfiguration(ServerLevel level, FungusBlock fungus) {
        var feature = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(((FungusBlockAccessor) fungus).getFeatureKey());
        return feature != null && feature.config() instanceof HugeFungusConfiguration config ? config : null;
    }

    public static List<ItemStack> getDrops(HugeFungusConfiguration config, RandomSource random, LootParams.Builder builder) {
        int height = Mth.nextInt(random, 4, 13);
        if (random.nextInt(12) == 0) {
            height *= 2;
        }

        int hat = 0;
        int decor = 0;
        int hatHeight = Math.min(random.nextInt(1 + height / 3) + 5, height);
        int hatStart = height - hatHeight;
        int size = MAX_RADIUS * 2 + 1;
        boolean[][] below = new boolean[size][size];
        for (int y = hatStart; y <= height; y++) {
            int radius = y < height - random.nextInt(3) ? 2 : 1;
            if (hatHeight > 8 && y < hatStart + 4) {
                radius = 3;
            }
            boolean[][] layer = new boolean[size][size];
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    if (x == 0 && z == 0 && y < height) continue; // Occupied by the stem
                    boolean edgeX = Math.abs(x) == radius;
                    boolean edgeZ = Math.abs(z) == radius;
                    boolean inside = !edgeX && !edgeZ && y != height;
                    boolean placed = false;
                    if (y < hatStart + 3) {
                        // The lower rim hangs down from the hat and is hollow
                        placed = !inside && (below[x + MAX_RADIUS][z + MAX_RADIUS] || random.nextFloat() < 0.15F);
                    } else {
                        float decorChance = inside ? 0.1F : edgeX && edgeZ ? 0.01F : 5.0E-4F;
                        float hatChance = inside ? 0.2F : edgeX && edgeZ ? 0.7F : 0.98F;
                        if (random.nextFloat() < decorChance) {
                            decor++;
                        } else {
                            placed = random.nextFloat() < hatChance;
                        }
                    }
                    if (placed) {
                        hat++;
                        layer[x + MAX_RADIUS][z + MAX_RADIUS] = true;
                    }
                }
            }
            below = layer;
        }

        List<ItemStack> drops = new ArrayList<>();
        addBlockDrops(drops, config.stemState, height, builder);
        addBlockDrops(drops, config.hatState, hat, builder);
        addBlockDrops(drops, config.decorState, decor, builder);
        return drops;
    }

    private static void addBlockDrops(List<ItemStack> drops, BlockState state, int blocks, LootParams.Builder builder) {
        for (int i = 0; i < blocks; i++) {
            for (ItemStack stack : state.getDrops(builder)) {
                for (ItemStack drop : drops) {
                    if (stack.isEmpty()) break;
                    if (ItemStack.isSameItemSameComponents(drop, stack)) {
                        int moved = Math.min(stack.getCount(), drop.getMaxStackSize() - drop.getCount());
                        drop.grow(moved);
                        stack.shrink(moved);
                    }
                }
                if (!stack.isEmpty()) drops.add(stack);
            }
        }
    }
}
