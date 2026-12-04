package com.mamiyaotaru.voxelmap.packets;

import com.github.bsideup.jabel.Desugar;
import net.minecraft.util.ResourceLocation;

public interface CustomPacketPayload {
    Type<? extends CustomPacketPayload> type();

    @Desugar
    record Type<T extends CustomPacketPayload>(ResourceLocation id) {
    }
}
