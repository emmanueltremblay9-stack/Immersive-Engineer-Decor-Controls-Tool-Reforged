package com.oblixorprime.engineersdecorreforged.client;

import com.oblixorprime.engineersdecorreforged.EngineersDecorReforged;
import com.oblixorprime.engineersdecorreforged.ModBlocks;
import com.oblixorprime.engineersdecorreforged.block.MicroConduitBlock;
import com.oblixorprime.engineersdecorreforged.block.MicroConduitChannels;
import com.oblixorprime.engineersdecorreforged.block.MicroConnectorGeometry;
import com.oblixorprime.engineersdecorreforged.block.MicroMachineConnectorBlock;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleUnaryOperator;
import java.util.stream.IntStream;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.Nullable;

/** Fits the original R3 models to both horizontal runs and their side taps. */
@EventBusSubscriber(modid = EngineersDecorReforged.MOD_ID, value = Dist.CLIENT)
public final class MicroConduitModels {
   private static final ModelProperty<Boolean> OFFSET_END = new ModelProperty<>();
   private static final ModelProperty<TapLanes> TAP_LANES = new ModelProperty<>();
   private static final double BAKE_EPSILON = 1e-6;

   private MicroConduitModels() { }

   @SubscribeEvent public static void wrap(ModelEvent.ModifyBakingResult event) {
      var connectors = ModBlocks.MICRO_MACHINE_CONNECTOR.get();
      var models = event.getModels();
      Map<BlockState, BakedModel> authored = new HashMap<>();
      for (BlockState state : connectors.getStateDefinition().getPossibleStates()) {
         authored.put(state, model(models, state));
      }
      Map<Direction, List<List<BakedQuad>>> tapQuads = new EnumMap<>(Direction.class);
      for (Direction side : Direction.Plane.HORIZONTAL) {
         BlockState bake = sourceBake(connectors.defaultBlockState().setValue(MicroMachineConnectorBlock.FACING, side));
         tapQuads.put(side, IntStream.range(0, MicroConduitChannels.COUNT)
            .mapToObj(channel -> tap(authored.get(bake.setValue(MicroMachineConnectorBlock.CHANNEL, channel)), side))
            .toList());
      }
      Map<BakedModel, BakedModel> offsetModels = new IdentityHashMap<>();
      for (BlockState state : connectors.getStateDefinition().getPossibleStates()) {
         Direction facing = state.getValue(MicroMachineConnectorBlock.FACING);
         if (!facing.getAxis().isHorizontal()) continue;
         BakedModel oriented = authored.get(sourceBake(state));
         if (facing == Direction.WEST || facing == Direction.NORTH) {
            oriented = offsetModels.computeIfAbsent(oriented, base -> new OffsetEndModel(base, facing));
         }
         models.put(BlockModelShaper.stateToModelLocation(state), oriented);
      }
      Map<BakedModel, BakedModel> conduitModels = new IdentityHashMap<>();
      for (BlockState state : ModBlocks.MICROCONDUIT_9LV.get().getStateDefinition().getPossibleStates()) {
         List<Direction> sides = MicroConnectorGeometry.tapSides(state.getValue(MicroConduitBlock.AXIS));
         if (!sides.isEmpty()) {
            models.put(BlockModelShaper.stateToModelLocation(state),
               conduitModels.computeIfAbsent(model(models, state), base -> new TapModel(base, sides, tapQuads)));
         }
      }
   }

   private static BlockState sourceBake(BlockState state) {
      Direction facing = state.getValue(MicroMachineConnectorBlock.FACING);
      // Authored Y=90 points the machine face south; authored Y=270 points it north.
      return facing.getAxis() == Direction.Axis.Z ? state.setValue(MicroMachineConnectorBlock.FACING, facing.getOpposite()) : state;
   }

   private static BakedModel model(Map<ModelResourceLocation, BakedModel> models, BlockState state) {
      ModelResourceLocation key = BlockModelShaper.stateToModelLocation(state);
      BakedModel model = models.get(key);
      if (model == null) throw new IllegalStateException("Missing R3 conduit model " + key);
      return model;
   }

   private static List<BakedQuad> tap(BakedModel connector, Direction side) {
      // Copy only the axial walls of the open socket, in the receiving C01 cell.
      int coordinate = side.getAxis() == Direction.Axis.X ? 0 : 2;
      double depth = MicroConnectorGeometry.tapDepth(side);
      boolean positive = side.getAxisDirection() == Direction.AxisDirection.POSITIVE;
      double socketStart = positive ? 0 : 1 - MicroConnectorGeometry.SOCKET_LENGTH;
      double tapStart = positive ? 1 - depth : 0;
      return sourceQuads(connector).stream()
         .filter(quad -> isSocketWall(quad, coordinate, socketStart))
         .map(quad -> move(quad, coordinate, position -> tapStart + (position - socketStart) / MicroConnectorGeometry.SOCKET_LENGTH * depth))
         .toList();
   }

   private static boolean isSocketWall(BakedQuad quad, int coordinate, double socketStart) {
      int[] vertices = quad.getVertices();
      int stride = vertices.length / 4;
      double min = Double.POSITIVE_INFINITY;
      double max = Double.NEGATIVE_INFINITY;
      for (int offset = coordinate; offset < vertices.length; offset += stride) {
         double position = Float.intBitsToFloat(vertices[offset]);
         min = Math.min(min, position);
         max = Math.max(max, position);
      }
      return Math.abs(min - socketStart) < BAKE_EPSILON
         && Math.abs(max - (socketStart + MicroConnectorGeometry.SOCKET_LENGTH)) < BAKE_EPSILON;
   }

   private static List<BakedQuad> sourceQuads(BakedModel model) {
      // The R3 OBJ definitions disable automatic face culling.
      return model.getQuads(null, null, RandomSource.create(0), ModelData.EMPTY, null);
   }

   private static BakedQuad move(BakedQuad quad, int coordinate, DoubleUnaryOperator transform) {
      int[] vertices = quad.getVertices().clone();
      int stride = vertices.length / 4;
      for (int offset = coordinate; offset < vertices.length; offset += stride) {
         double position = Float.intBitsToFloat(vertices[offset]);
         vertices[offset] = Float.floatToRawIntBits((float) transform.applyAsDouble(position));
      }
      return new BakedQuad(vertices, quad.getTintIndex(), quad.getDirection(), quad.getSprite(), quad.isShade(), quad.hasAmbientOcclusion());
   }

   private static final class OffsetEndModel extends BakedModelWrapper<BakedModel> {
      private final List<BakedQuad> joined;

      private OffsetEndModel(BakedModel model, Direction facing) {
         super(model);
         Vec3 offset = MicroConnectorGeometry.axialOffset(facing);
         int coordinate = facing == Direction.NORTH ? 0 : 2;
         double shift = facing == Direction.NORTH ? offset.x : offset.z;
         joined = sourceQuads(model).stream().map(quad -> move(quad, coordinate, position -> position + shift)).toList();
      }

      @Override public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
         return originalModel.getModelData(level, pos, state, data).derive()
            .with(OFFSET_END, MicroConnectorGeometry.joinsOffsetEnd(level, pos, state)).build();
      }

      @Override public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
            RandomSource random, ModelData data, @Nullable RenderType type) {
         return side == null && Boolean.TRUE.equals(data.get(OFFSET_END))
            ? joined : originalModel.getQuads(state, side, random, data, type);
      }
   }

   private record TapLanes(int first, int second) { }

   private static final class TapModel extends BakedModelWrapper<BakedModel> {
      private final List<Direction> sides;
      private final Map<Direction, List<List<BakedQuad>>> taps;

      private TapModel(BakedModel model, List<Direction> sides, Map<Direction, List<List<BakedQuad>>> taps) {
         super(model);
         this.sides = sides;
         this.taps = taps;
      }

      @Override public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
         int first = MicroConnectorGeometry.tapChannel(level, pos, sides.get(0));
         int second = MicroConnectorGeometry.tapChannel(level, pos, sides.get(1));
         return originalModel.getModelData(level, pos, state, data).derive()
            .with(TAP_LANES, first < 0 && second < 0 ? null : new TapLanes(first, second)).build();
      }

      @Override public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
            RandomSource random, ModelData data, @Nullable RenderType type) {
         List<BakedQuad> base = originalModel.getQuads(state, side, random, data, type);
         TapLanes lanes = data.get(TAP_LANES);
         if (side != null || lanes == null) return base;
         List<BakedQuad> result = new ArrayList<>(base);
         if (lanes.first() >= 0) result.addAll(taps.get(sides.get(0)).get(lanes.first()));
         if (lanes.second() >= 0) result.addAll(taps.get(sides.get(1)).get(lanes.second()));
         return result;
      }
   }
}
