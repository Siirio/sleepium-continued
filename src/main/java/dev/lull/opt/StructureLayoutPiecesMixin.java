package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.lull.merged.structurelayout.BoxOctree;
import dev.lull.merged.structurelayout.TrojanVoxelShape;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** StructureLayoutPlacerMixin's start: the free space around the first piece as a tree of boxes. (TelepathicGrunt, MIT.) */
@Mixin(JigsawPlacement.class)
public abstract class StructureLayoutPiecesMixin {
    @WrapOperation(method = "lambda$addPieces$1(Lnet/minecraft/world/level/levelgen/structure/PoolElementStructurePiece;IIIIILnet/minecraft/world/level/levelgen/structure/BoundingBox;Lnet/minecraft/world/level/levelgen/structure/Structure$GenerationContext;ZLnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplateManager;Lnet/minecraft/world/level/LevelHeightAccessor;Lnet/minecraft/world/level/levelgen/WorldgenRandom;Lnet/minecraft/core/Registry;Lnet/minecraft/world/level/levelgen/structure/pieces/StructurePiecesBuilder;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/shapes/Shapes;join(Lnet/minecraft/world/phys/shapes/VoxelShape;Lnet/minecraft/world/phys/shapes/VoxelShape;Lnet/minecraft/world/phys/shapes/BooleanOp;)Lnet/minecraft/world/phys/shapes/VoxelShape;"))
    private static VoxelShape sleep$boxes(VoxelShape outer, VoxelShape piece, BooleanOp op, Operation<VoxelShape> original,
                                          @Local(ordinal = 0) AABB area, @Local(ordinal = 0, argsOnly = true) BoundingBox pieceBounds) {
        TrojanVoxelShape shape = new TrojanVoxelShape(new BoxOctree(area));
        shape.boxOctree.addBox(AABB.of(pieceBounds));
        return shape;
    }
}
