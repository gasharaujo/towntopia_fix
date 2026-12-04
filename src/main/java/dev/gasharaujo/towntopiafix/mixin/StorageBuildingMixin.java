package dev.gasharaujo.towntopiafix.mixin;

import com.alex.test.village.building.StorageBuilding;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.gasharaujo.towntopiafix.storage.NetworkStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = StorageBuilding.class, remap = false)
abstract class StorageBuildingMixin {
    @ModifyExpressionValue(method = "settingsEntity", at = @At(value = "INVOKE",
        target = "Lcom/alex/test/village/building/StorageContainers;isStorageBlock(Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean recognizeInterfacePart(boolean recognized, ServerLevel level, BlockPos pos) {
        return recognized || NetworkStorage.isInterfacePart(level, pos, level.getBlockState(pos).getBlock());
    }
}
