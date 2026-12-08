package dev.rippanda12.skyemi.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;
import org.jetbrains.annotations.Nullable;

/** Implemented on {@link CustomData} by a mixin: the tag without copying, and its repo id, cached. */
public interface SkyIdHolder {
    CompoundTag skyemi$tag();

    @Nullable String skyemi$id();

    static @Nullable String idOf(@Nullable CustomData data) {
        return data == null ? null : ((SkyIdHolder) (Object) data).skyemi$id();
    }

    static @Nullable CompoundTag tagOf(@Nullable CustomData data) {
        return data == null ? null : ((SkyIdHolder) (Object) data).skyemi$tag();
    }
}
