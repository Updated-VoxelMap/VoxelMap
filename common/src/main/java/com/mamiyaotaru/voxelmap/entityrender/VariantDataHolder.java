package com.mamiyaotaru.voxelmap.entityrender;


import java.util.Objects;
import net.minecraft.resources.ResourceLocation;

public class VariantDataHolder {
    private final String name;
    private final ResourceLocation tex0;
    private final int col0;
    private final ResourceLocation tex1;
    private final int col1;
    private final ResourceLocation tex2;
    private final int col2;
    private final ResourceLocation tex3;
    private final int col3;

    public VariantDataHolder(String name, ResourceLocation tex0, int col0, ResourceLocation tex1, int col1, ResourceLocation tex2, int col2, ResourceLocation tex3, int col3) {
        this.name = name;
        this.tex0 = tex0;
        this.col0 = col0;
        this.tex1 = tex1;
        this.col1 = col1;
        this.tex2 = tex2;
        this.col2 = col2;
        this.tex3 = tex3;
        this.col3 = col3;
    }

    public String name() {
        return name;
    }

    public ResourceLocation tex0() {
        return tex0;
    }

    public int col0() {
        return col0;
    }

    public ResourceLocation tex1() {
        return tex1;
    }

    public int col1() {
        return col1;
    }

    public ResourceLocation tex2() {
        return tex2;
    }

    public int col2() {
        return col2;
    }

    public ResourceLocation tex3() {
        return tex3;
    }

    public int col3() {
        return col3;
    }

    @Override
    public boolean equals(Object obj) {
        if (obj == this) {
            return true;
        }
        if (obj == null || obj.getClass() != getClass()) {
            return false;
        }
        VariantDataHolder other = (VariantDataHolder) obj;
        return name.equals(other.name)
                && Objects.equals(tex0, other.tex0)
                && col0 == other.col0
                && Objects.equals(tex1, other.tex1)
                && col1 == other.col1
                && Objects.equals(tex2, other.tex2)
                && col2 == other.col2
                && Objects.equals(tex3, other.tex3)
                && col3 == other.col3;
    }

    @Override
    public int hashCode() {
        int code = Objects.hashCode(name);
        code = code * 31 + Objects.hashCode(tex0);
        code = code * 31 + col0;
        code = code * 31 + Objects.hashCode(tex1);
        code = code * 31 + col1;
        code = code * 31 + Objects.hashCode(tex2);
        code = code * 31 + col2;
        code = code * 31 + Objects.hashCode(tex3);
        code = code * 31 + col3;
        return code;
    }
}
