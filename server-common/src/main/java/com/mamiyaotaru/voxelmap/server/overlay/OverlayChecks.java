package com.mamiyaotaru.voxelmap.server.overlay;

import java.util.Objects;

final class OverlayChecks {
    static final int MAX_ID_LENGTH = 128;
    static final int MAX_STRING_LENGTH = 32767;
    static final int HASH_LENGTH = 64;

    private OverlayChecks() {
    }

    static String requireId(String id, String what) {
        Objects.requireNonNull(id, what);
        if (id.isEmpty() || id.length() > MAX_ID_LENGTH) {
            throw new IllegalArgumentException(what + " must be 1.." + MAX_ID_LENGTH + " characters");
        }
        return id;
    }

    static String requireCategoryRef(String categoryId) {
        Objects.requireNonNull(categoryId, "categoryId");
        if (categoryId.length() > MAX_ID_LENGTH) {
            throw new IllegalArgumentException("categoryId must be at most " + MAX_ID_LENGTH + " characters");
        }
        return categoryId;
    }

    static String requireText(String text, String what) {
        Objects.requireNonNull(text, what);
        if (text.length() > MAX_STRING_LENGTH) {
            throw new IllegalArgumentException(what + " must be at most " + MAX_STRING_LENGTH + " characters");
        }
        return text;
    }

    static String requireIconHash(String hash, boolean allowEmpty) {
        Objects.requireNonNull(hash, "iconHash");
        if (allowEmpty && hash.isEmpty()) {
            return hash;
        }
        if (hash.length() != HASH_LENGTH || !hash.chars().allMatch(c -> c >= '0' && c <= '9' || c >= 'a' && c <= 'f')) {
            throw new IllegalArgumentException("iconHash must be 64 lowercase hex characters");
        }
        return hash;
    }
}
