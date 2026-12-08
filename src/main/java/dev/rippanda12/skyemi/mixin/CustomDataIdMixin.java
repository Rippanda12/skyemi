package dev.rippanda12.skyemi.mixin;

import dev.rippanda12.skyemi.data.SkyIdHolder;
import dev.rippanda12.skyemi.data.SkyIds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** CustomData is immutable, so its SkyBlock id can be worked out once and kept. */
@Mixin(CustomData.class)
public class CustomDataIdMixin implements SkyIdHolder {
    @Shadow @Final private CompoundTag tag;

    @Unique private boolean skyemi$resolved;
    @Unique private String skyemi$cachedId;

    @Override
    public CompoundTag skyemi$tag() {
        return tag;
    }

    @Override
    public String skyemi$id() {
        if (!skyemi$resolved) {
            skyemi$cachedId = SkyIds.of(tag);
            skyemi$resolved = true;
        }
        return skyemi$cachedId;
    }
}
