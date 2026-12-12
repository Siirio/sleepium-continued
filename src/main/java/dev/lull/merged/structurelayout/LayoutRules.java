package dev.lull.merged.structurelayout;

import net.minecraft.core.BlockPos;
import net.minecraft.core.FrontAndTop;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.JigsawBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The jigsaw joint test and the trimming of a template to the box being placed. */
public final class LayoutRules {
    private static final Class<?>[] FINALIZE = {ServerLevelAccessor.class, BlockPos.class, BlockPos.class, List.class, List.class, StructurePlaceSettings.class};

    /** whether a processor class has its own finalizeProcessing (found by its signature, so by any naming) */
    private static final ClassValue<Boolean> FINALIZES = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            for (Class<?> c = type; c != null && c != StructureProcessor.class; c = c.getSuperclass()) {
                for (Method m : c.getDeclaredMethods()) {
                    if (m.getReturnType() == List.class && Arrays.equals(m.getParameterTypes(), FINALIZE)) return true;
                }
            }
            return false;
        }
    };

    private LayoutRules() {}

    public static boolean canAttach(StructureTemplate.StructureBlockInfo first, StructureTemplate.StructureBlockInfo second) {
        FrontAndTop a = first.state().getValue(JigsawBlock.ORIENTATION);
        FrontAndTop b = second.state().getValue(JigsawBlock.ORIENTATION);
        return a.front() == b.front().getOpposite()
                && (a.top() == b.top() || rollable(first, a))
                && string(first.nbt(), "target").equals(string(second.nbt(), "name"));
    }

    private static boolean rollable(StructureTemplate.StructureBlockInfo jigsaw, FrontAndTop orientation) {
        String joint = string(jigsaw.nbt(), "joint");
        return !joint.equals("rollable") && !joint.equals("aligned") ? !orientation.front().getAxis().isHorizontal() : joint.equals("rollable");
    }

    private static String string(CompoundTag tag, String key) {
        return tag.get(key) instanceof StringTag value ? value.getAsString() : "";
    }

    /** the template's blocks that fall inside the box being placed (all of them when a processor needs the whole list) */
    public static List<StructureTemplate.StructureBlockInfo> inBounds(StructureTemplate.Palette palette, BlockPos offset, StructurePlaceSettings settings) {
        BoundingBox box = settings.getBoundingBox();
        List<StructureTemplate.StructureBlockInfo> all = palette.blocks();
        if (box == null) return all;
        for (StructureProcessor processor : settings.getProcessors()) {
            if (FINALIZES.get(processor.getClass())) return all;
        }
        Mirror mirror = settings.getMirror();
        Rotation rotation = settings.getRotation();
        BlockPos pivot = settings.getRotationPivot();
        List<StructureTemplate.StructureBlockInfo> inside = new ArrayList<>();
        for (StructureTemplate.StructureBlockInfo info : all) {
            if (box.isInside(StructureTemplate.transform(info.pos(), mirror, rotation, pivot).offset(offset))) inside.add(info);
        }
        // the caller treats an empty list as an empty template
        if (inside.isEmpty() && !all.isEmpty()) inside.add(all.get(0));
        return inside;
    }
}
