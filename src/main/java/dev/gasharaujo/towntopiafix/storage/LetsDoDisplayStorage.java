package dev.gasharaujo.towntopiafix.storage;

import com.alex.test.village.building.StorageInventory;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class LetsDoDisplayStorage implements StorageInventory {
    public static final TagKey<Block> BLOCKS = TagKey.create(
        Registries.BLOCK, ResourceLocation.parse("gashs_towntopia_fix:lets_do_displays"));

    // Public inventory methods are shared by several releases of Let's Do, including
    // versions that bundle their storage classes and versions that use Foundation.
    private static final ClassValue<Optional<DisplayMethods>> DISPLAYS = new ClassValue<>() {
        @Override
        protected Optional<DisplayMethods> computeValue(Class<?> type) {
            try {
                var getter = type.getMethod("getInventory");
                var setter = type.getMethod("setStack", int.class, ItemStack.class);
                return List.class.isAssignableFrom(getter.getReturnType()) && setter.getReturnType() == void.class
                    ? Optional.of(new DisplayMethods(getter, setter)) : Optional.empty();
            } catch (NoSuchMethodException | LinkageError unavailable) {
                return Optional.empty();
            }
        }
    };

    private static final ClassValue<Optional<DisplayRules>> RULES = new ClassValue<>() {
        @Override
        protected Optional<DisplayRules> computeValue(Class<?> type) {
            try {
                var filter = type.getMethod("canInsertStack", ItemStack.class);
                return filter.getReturnType() == boolean.class
                    ? Optional.of(new DisplayRules(filter, slotLimit(type))) : Optional.empty();
            } catch (NoSuchMethodException | LinkageError unavailable) {
                return Optional.empty();
            }
        }
    };

    private final BlockEntity entity;
    private final List<?> items;
    private final Method setter;
    private final DisplayRules rules;

    private LetsDoDisplayStorage(BlockEntity entity, List<?> items, Method setter, DisplayRules rules) {
        this.entity = entity;
        this.items = items;
        this.setter = setter;
        this.rules = rules;
    }

    public static StorageInventory at(Level level, BlockPos pos, BlockState state) {
        var entity = level.getBlockEntity(pos);
        if (entity == null) {
            return null;
        }
        var methods = DISPLAYS.get(entity.getClass()).orElse(null);
        var block = state.getBlock();
        var id = BuiltInRegistries.BLOCK.getKey(block);
        boolean wardrobe = id.getPath().endsWith("_wardrobe");
        var rules = wardrobe ? new DisplayRules(null, 1) : RULES.get(block.getClass()).orElse(null);
        if (methods == null || rules == null) {
            return null;
        }
        try {
            var items = (List<?>) methods.getter().invoke(entity);
            return items == null || items.isEmpty() ? null
                : new LetsDoDisplayStorage(entity, items, methods.setter(), rules);
        } catch (ReflectiveOperationException | LinkageError unavailable) {
            return null;
        }
    }

    @Override
    public int size() {
        return items.size();
    }

    @Override
    public ItemStack peek(int slot) {
        return stackAt(slot).copy();
    }

    @Override
    public ItemStack take(int slot, int amount) {
        var current = stackAt(slot);
        if (amount <= 0 || current.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int taken = Math.min(current.getCount(), amount);
        var result = current.copyWithCount(taken);
        setStack(slot, current.copyWithCount(current.getCount() - taken));
        return result;
    }

    @Override
    public ItemStack insert(ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !rules.accepts(entity.getBlockState().getBlock(), stack)) {
            return stack.copy();
        }
        int left = stack.getCount();
        int limit = Math.min(rules.slotLimit(), stack.getMaxStackSize());
        for (int slot = 0; slot < size() && left > 0; slot++) {
            var current = stackAt(slot);
            if (!rules.allowsSlot(slot, stack)
                || (!current.isEmpty() && !ItemStack.isSameItemSameComponents(current, stack))) {
                continue;
            }
            int moved = Math.min(left, limit - current.getCount());
            if (moved > 0) {
                if (!simulate) {
                    setStack(slot, stack.copyWithCount(current.getCount() + moved));
                }
                left -= moved;
            }
        }
        return stack.copyWithCount(left);
    }

    @Override
    public Object key() {
        return entity.getBlockPos();
    }

    private ItemStack stackAt(int slot) {
        if (slot >= 0 && slot < size() && items.get(slot) instanceof ItemStack stack) {
            return stack;
        }
        return ItemStack.EMPTY;
    }

    private void setStack(int slot, ItemStack stack) {
        try {
            setter.invoke(entity, slot, stack);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Could not update Let's Do storage at " + key(), failure);
        }
    }

    private static int slotLimit(Class<?> type) {
        try {
            return type.getField("MAX_STACK").getInt(null);
        } catch (ReflectiveOperationException unavailable) {
            return 1;
        }
    }

    private record DisplayMethods(Method getter, Method setter) {
    }

    private record DisplayRules(Method filter, int slotLimit) {
        boolean accepts(Block block, ItemStack stack) {
            try {
                return filter == null ? stack.getItem() instanceof ArmorItem : (boolean) filter.invoke(block, stack);
            } catch (ReflectiveOperationException | LinkageError unavailable) {
                return false;
            }
        }

        boolean allowsSlot(int slot, ItemStack stack) {
            if (filter != null) {
                return true;
            }
            if (!(stack.getItem() instanceof ArmorItem armor)) {
                return false;
            }
            return slot == switch (armor.getEquipmentSlot()) {
                case HEAD -> 0;
                case CHEST -> 1;
                case LEGS -> 2;
                case FEET -> 3;
                default -> -1;
            };
        }
    }
}
