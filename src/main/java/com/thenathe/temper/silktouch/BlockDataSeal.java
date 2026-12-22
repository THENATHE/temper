package com.thenathe.temper.silktouch;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.thenathe.temper.Temper;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Marks block data as made by this world, with a secret that is saved with the world and never sent to anyone. */
final class BlockDataSeal extends SavedData {
    private static final String ALGORITHM = "HmacSHA256";
    private static final int SECRET_BYTES = 32;

    private static final Codec<BlockDataSeal> CODEC = RecordCodecBuilder.create(fields -> fields.group(
            Codec.STRING.fieldOf("secret").forGetter(data -> data.secret)
    ).apply(fields, BlockDataSeal::new));

    // Saved data has to name one of the game's own kinds for upgrades between game versions; this one never needed any.
    private static final SavedDataType<BlockDataSeal> TYPE = new SavedDataType<>(Temper.id("block_data_seal"), BlockDataSeal::create, CODEC,
            DataFixTypes.SAVED_DATA_WEATHER);

    private final String secret;

    private BlockDataSeal(String secret) {
        this.secret = secret;
    }

    private static BlockDataSeal create() {
        byte[] secret = new byte[SECRET_BYTES];
        new SecureRandom().nextBytes(secret);
        BlockDataSeal seal = new BlockDataSeal(HexFormat.of().formatHex(secret));
        seal.setDirty();
        return seal;
    }

    static BlockDataSeal of(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    String seal(String data) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHM));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException impossible) {
            throw new IllegalStateException("every Java has " + ALGORITHM, impossible);
        }
    }

    boolean matches(String seal, String data) {
        return MessageDigest.isEqual(seal.getBytes(StandardCharsets.UTF_8), seal(data).getBytes(StandardCharsets.UTF_8));
    }
}
