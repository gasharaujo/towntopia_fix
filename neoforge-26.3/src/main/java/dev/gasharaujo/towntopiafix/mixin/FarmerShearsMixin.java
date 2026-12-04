package dev.gasharaujo.towntopiafix.mixin;

import com.alex.test.village.villagers.farmer.FarmerShearsUtils;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.gasharaujo.towntopiafix.CompatibleTools;
import java.util.Set;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = FarmerShearsUtils.class, remap = false)
abstract class FarmerShearsMixin {
    @ModifyExpressionValue(method = {"findUsableShearsSlot", "findBestUsableShearsSlot"}, at = @At(value = "FIELD",
        target = "Lcom/alex/test/village/villagers/farmer/FarmerShearsUtils;ALLOWED_SHEARS:Ljava/util/Set;"))
    private static Set<Item> useTaggedShears(Set<Item> allowedShears) {
        return CompatibleTools.extendTag(allowedShears, FarmerShearsUtils.FARMER_SHEARS);
    }
}
