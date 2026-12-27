package dev.lull.optsupport;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * -Dlab.opt.ChunkUnpack=true: a chunk packet's sections are decoded on the network thread, and the client thread puts
 * them into the new chunk instead of decoding there. The sections are read by LevelChunkSection.read itself, so what
 * other mods add to it runs too. The idea is Uranium's (dev.uranium.client.chunk.UnpackedChunk, LGPL-3.0); the code is
 * this project's.
 */
public final class ChunkUnpack {
    /** A chunk packet's data with its decoded sections. */
    public interface Holder {
        LevelChunkSection[] sleep$sections();

        void sleep$sections(LevelChunkSection[] sections);
    }

    /** client thread: the sections of the packet being applied, or null */
    public static LevelChunkSection[] applying;
    private static boolean failed;

    private ChunkUnpack() {}

    /** Network thread. Null when anything goes wrong: the client thread then decodes the packet as before. */
    public static LevelChunkSection[] decode(FriendlyByteBuf buffer, int count, net.minecraft.core.RegistryAccess registries) {
        try {
            Registry<Biome> biomes = registries.registryOrThrow(Registries.BIOME);
            LevelChunkSection[] sections = new LevelChunkSection[count];
            for (int i = 0; i < count; i++) {
                sections[i] = new LevelChunkSection(biomes);
                sections[i].read(buffer);
            }
            return sections;
        } catch (RuntimeException e) {
            if (!failed) {
                failed = true;
                System.out.println("[sleep/opt] chunk unpack: a packet could not be decoded off the client thread, it is decoded there: " + e);
            }
            return null;
        }
    }

    /** Client thread: moves the decoded sections into a chunk that is still empty. True: the chunk must not decode. */
    public static boolean put(LevelChunkSection[] into) {
        LevelChunkSection[] from = applying;
        applying = null;
        if (from == null || from.length != into.length) return false;
        for (LevelChunkSection section : into)
            if (!section.hasOnlyAir()) return false;
        System.arraycopy(from, 0, into, 0, into.length);
        return true;
    }
}
