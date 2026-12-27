package dev.lull.optsupport;

import com.mojang.blaze3d.vertex.VertexFormat;
import net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter;
import net.caffeinemc.mods.sodium.api.vertex.format.VertexFormatDescription;
import net.caffeinemc.mods.sodium.api.vertex.format.VertexFormatRegistry;
import net.caffeinemc.mods.sodium.api.vertex.serializer.VertexSerializerRegistry;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/** A {@link RecordingBuilder} that takes whole runs of vertices, as Embium's BufferBuilder does. */
final class EmbiumRecordingBuilder extends RecordingBuilder implements VertexBufferWriter {
    private final VertexFormatDescription description;

    EmbiumRecordingBuilder(VertexFormat format, VertexFormat.Mode mode) {
        super(format, mode);
        this.description = VertexFormatRegistry.instance().get(format);
    }

    @Override
    public boolean canUseIntrinsics() {
        // lines double each vertex, a default colour and a shaderpack's ids are applied by the call for one vertex
        return description.isSimpleFormat() && !lines() && !defaultColorSet && !dev.lull.shaders.ShaderIds.on;
    }

    @Override
    public void push(MemoryStack stack, long src, int count, VertexFormatDescription from) {
        if (count == 0) return;
        long dst = appendRaw(count);
        if (from == description) MemoryUtil.memCopy(src, dst, (long) count * vertexSize);
        else VertexSerializerRegistry.instance().get(from, description).serialize(src, dst, count);
    }
}
