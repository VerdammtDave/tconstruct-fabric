package slimeknights.tconstruct.world.worldgen.islands;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import net.minecraft.util.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.feature.Feature;
import slimeknights.tconstruct.world.worldgen.WorldgenRegistry;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import slimeknights.neo.neoforge.registries.DeferredHolder;
import slimeknights.tconstruct.TConstruct;

import slimeknights.tconstruct.world.TinkerWorld;
import slimeknights.tconstruct.world.block.FoliageType;

import javax.annotation.Nullable;
import java.util.Optional;

/** Base logic for all island variants */
public class IslandStructure extends Structure {
  public static final MapCodec<IslandStructure> CODEC = RecordCodecBuilder.mapCodec(inst ->
    inst.group(settingsCodec(inst)).and(inst.group(
          IslandPlacement.CODEC.fieldOf("placement").forGetter(s -> s.placement),
          WeightedList.codec(Identifier.CODEC).fieldOf("templates").forGetter(s -> s.templates),
          WeightedList.codec(Feature.CODEC).fieldOf("trees").forGetter(s -> s.trees),
          BuiltInRegistries.BLOCK.byNameCodec().optionalFieldOf("vines").forGetter(s -> s.vines),
          WeightedList.codec(BuiltInRegistries.BLOCK.byNameCodec()).fieldOf("grasses").forGetter(s -> s.grasses)))
        .apply(inst, IslandStructure::new));

  @Getter
  private final IslandPlacement placement;
  private final WeightedList<Identifier> templates;
  private final WeightedList<Holder<Feature>> trees;
  private final Optional<Block> vines;
  @Getter
  private final WeightedList<Block> grasses;

  public IslandStructure(StructureSettings settings, IslandPlacement placement, WeightedList<Identifier> templates, WeightedList<Holder<Feature>> trees, Optional<Block> vines, WeightedList<Block> grasses) {
    super(settings);
    this.placement = placement;
    this.templates = templates;
    this.trees = trees;
    this.vines = vines;
    this.grasses = grasses;
  }

  @Override
  public StructureType<?> type() {
    return WorldgenRegistry.ISLAND_STRUCTURE;
  }

  /** Gets the vines for this island */
  @Nullable
  public Block getVines() {
    return vines.orElse(null);
  }

  @Override
  public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
    // get height
    // biome check
//    BlockPos targetPos = context.chunkPos().getMiddleBlockPosition(height);
//    if (!context.validBiome().test(generator.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(targetPos.getX()), QuartPos.fromBlock(targetPos.getY()), QuartPos.fromBlock(targetPos.getZ()), context.randomState().sampler()))) {
//      return Optional.empty();
//    }

    // sea islands need free space around and above them, otherwise they end up buried in cave walls (nether) or cliffs
    if (placement == IslandPlacement.SEA && !hasFreeSpace(context)) {
      return Optional.empty();
    }
    // find variant
    return onTopOfChunkCenter(context, Types.WORLD_SURFACE, builder -> this.generatePieces(builder, context));
  }

  private void generatePieces(StructurePiecesBuilder builder, Structure.GenerationContext context) {
    RandomSource random = context.random();
    Optional<Identifier> template = templates.getRandom(random);
    if (template.isPresent()) {
      Rotation rotation = Rotation.getRandom(random);
      int height = placement.getHeight(context.chunkPos(), context.chunkGenerator(), context.heightAccessor(), rotation, random, context.randomState());
      BlockPos targetPos = context.chunkPos().getMiddleBlockPosition(height);
      Mirror mirror = Mirror.values()[random.nextInt(Mirror.values().length)];
      builder.addPiece(new IslandPiece(context.structureTemplateManager(), this, template.get(), targetPos, trees.getRandom(random).map(Holder::value).orElse(null), rotation, mirror));
        }

  }

  /** Checks that the columns around the island center hold only air or fluid in the height range of the island and its trees */
  private boolean hasFreeSpace(Structure.GenerationContext context) {
    var generator = context.chunkGenerator();
    int height = placement.getHeight(context.chunkPos(), generator, context.heightAccessor(), Rotation.NONE, context.random(), context.randomState());
    BlockPos center = context.chunkPos().getMiddleBlockPosition(height);
    for (int dx = -12; dx <= 12; dx += 6) {
      for (int dz = -12; dz <= 12; dz += 6) {
        var column = generator.getBaseColumn(center.getX() + dx, center.getZ() + dz, context.heightAccessor(), context.randomState());
        for (int y = height + 1; y <= height + 16 && y < generator.getMinY() + generator.getGenDepth(); y++) {
          var state = column.getBlock(y);
          // 26.4: the column returns null above its top, that is open space
          if (state != null && !state.isAir() && state.getFluidState().isEmpty()) {
            return false;
          }
        }
      }
    }
    return true;
  }
}
