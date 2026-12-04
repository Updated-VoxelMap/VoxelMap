package com.mamiyaotaru.voxelmap.packets;

import com.github.bsideup.jabel.Desugar;
import net.minecraft.resources.ResourceLocation;

public interface CustomPacketPayload {
    Type<? extends CustomPacketPayload> type();

    @Desugar
    record Type<T extends CustomPacketPayload>(ResourceLocation id) {
    }
}
