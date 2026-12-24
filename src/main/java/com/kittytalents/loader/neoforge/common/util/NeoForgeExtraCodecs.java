package com.kittytalents.loader.neoforge.common.util;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

public final class NeoForgeExtraCodecs {
    private NeoForgeExtraCodecs() {}

    /** A field that may have either name; written with the first. */
    public static <T> MapCodec<T> aliasedFieldOf(Codec<T> codec, String name, String alias) {
        return Codec.mapEither(codec.fieldOf(name), codec.fieldOf(alias)).xmap(Either::unwrap, Either::left);
    }
}
