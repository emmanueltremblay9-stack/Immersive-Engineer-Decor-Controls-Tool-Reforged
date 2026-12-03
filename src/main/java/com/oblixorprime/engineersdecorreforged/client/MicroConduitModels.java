package com.oblixorprime.engineersdecorreforged.client;

import com.oblixorprime.engineersdecorreforged.EngineersDecorReforged;
import com.oblixorprime.engineersdecorreforged.ModBlocks;
import com.oblixorprime.engineersdecorreforged.block.MicroConduitBlock;
import com.oblixorprime.engineersdecorreforged.block.MicroConduitChannels;
import com.oblixorprime.engineersdecorreforged.block.MicroConnectorGeometry;
import com.oblixorprime.engineersdecorreforged.block.MicroMachineConnectorBlock;
import java.util.ArrayList;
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
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.Nullable;

/** Fits the original R3 models to the west end and north side of an X-axis C01. */
@EventBusSubscriber(modid = EngineersDecorReforged.MOD_ID, value = Dist.CLIENT)
public final class MicroConduitModels {
   private static final ModelProperty<Boolean> WEST_END = new ModelProperty<>();
   private static final ModelProperty<Integer> NORTH_TAP = new ModelProperty<>();
   private static final double SOCKET_START = 1 - MicroConnectorGeometry.SOCKET_LENGTH;
   private static final double BAKE_EPSILON = 1e-6;

   private MicroConduitModels() { }

   @SubscribeEvent public static void wrap(ModelEvent.ModifyBakingResult event) {
      var connectors = ModBlocks.MICRO_MACHINE_CONNECTOR.get();
      var models = event.getModels();
      // The authored Y=270 bake points the machine face north, with the open tube at Z=1.
      BlockState northBake = connectors.defaultBlockState().setValue(MicroMachineConnectorBlock.FACING, Direction.SOUTH);
      List<List<BakedQuad>> taps = IntStream.range(0, MicroConduitChannels.COUNT)
         .mapToObj(channel -> northTap(model(models, northBake.setValue(MicroMachineConnectorBlock.CHANNEL, channel))))
         .toList();
      Map<BakedModel, BakedModel> westModels = new IdentityHashMap<>();
      for (BlockState state : connectors.getStateDefinition().getPossibleStates()) {
         Direction facing = state.getValue(MicroMachineConnectorBlock.FACING);
         ModelResourceLocation key = BlockModelShaper.stateToModelLocation(state);
         if (facing == Direction.NORTH) {
            models.put(key, model(models, state.setValue(MicroMachineConnectorBlock.FACING, Direction.SOUTH)));
         } else if (facing == Direction.WEST) {
            models.put(key, westModels.computeIfAbsent(model(models, state), WestEndModel::new));
         }
      }
      Map<BakedModel, BakedModel> conduitModels = new IdentityHashMap<>();
      for (BlockState state : ModBlocks.MICROCONDUIT_9LV.get().getStateDefinition().getPossibleStates()) {
         if (state.getValue(MicroConduitBlock.AXIS) == Direction.Axis.X) {
            models.put(BlockModelShaper.stateToModelLocation(state),
               conduitModels.computeIfAbsent(model(models, state), base -> new NorthTapModel(base, taps)));
         }
      }
   }

   private static BakedModel model(Map<ModelResourceLocation, BakedModel> models, BlockState state) {
      ModelResourceLocation key = BlockModelShaper.stateToModelLocation(state);
      BakedModel model = models.get(key);
      if (model == null) throw new IllegalStateException("Missing R3 conduit model " + key);
      return model;
   }

   private static List<BakedQuad> northTap(BakedModel connector) {
      // Copy only the axial walls of the open socket, in the receiving C01 cell.
      return sourceQuads(connector).stream().filter(MicroConduitModels::isSocketWall)
         .map(quad -> moveZ(quad, z -> (z - SOCKET_START) / MicroConnectorGeometry.SOCKET_LENGTH * MicroConnectorGeometry.WALL_TRACK))
         .toList();
   }

   private static boolean isSocketWall(BakedQuad quad) {
      int[] vertices = quad.getVertices();
      int stride = vertices.length / 4;
      double min = Double.POSITIVE_INFINITY;
      double max = Double.NEGATIVE_INFINITY;
      for (int offset = 2; offset < vertices.length; offset += stride) {
         double z = Float.intBitsToFloat(vertices[offset]);
         min = Math.min(min, z);
         max = Math.max(max, z);
      }
      return Math.abs(min - SOCKET_START) < BAKE_EPSILON && Math.abs(max - 1) < BAKE_EPSILON;
   }

   private static List<BakedQuad> sourceQuads(BakedModel model) {
      // The R3 OBJ definitions disable automatic face culling.
      return model.getQuads(null, null, RandomSource.create(0), ModelData.EMPTY, null);
   }

   private static BakedQuad moveZ(BakedQuad quad, DoubleUnaryOperator position) {
      int[] vertices = quad.getVertices().clone();
      int stride = vertices.length / 4;
      for (int offset = 2; offset < vertices.length; offset += stride) {
         double z = Float.intBitsToFloat(vertices[offset]);
         vertices[offset] = Float.floatToRawIntBits((float) position.applyAsDouble(z));
      }
      return new BakedQuad(vertices, quad.getTintIndex(), quad.getDirection(), quad.getSprite(), quad.isShade(), quad.hasAmbientOcclusion());
   }

   private static final class WestEndModel extends BakedModelWrapper<BakedModel> {
      private final List<BakedQuad> joined;

      private WestEndModel(BakedModel model) {
         super(model);
         joined = sourceQuads(model).stream()
            .map(quad -> moveZ(quad, z -> z + MicroConnectorGeometry.WEST_SHIFT_Z)).toList();
      }

      @Override public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
         return originalModel.getModelData(level, pos, state, data).derive()
            .with(WEST_END, MicroConnectorGeometry.joinsWestEnd(level, pos, state)).build();
      }

      @Override public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
            RandomSource random, ModelData data, @Nullable RenderType type) {
         return side == null && Boolean.TRUE.equals(data.get(WEST_END))
            ? joined : originalModel.getQuads(state, side, random, data, type);
      }
   }

   private static final class NorthTapModel extends BakedModelWrapper<BakedModel> {
      private final List<List<BakedQuad>> taps;

      private NorthTapModel(BakedModel model, List<List<BakedQuad>> taps) {
         super(model);
         this.taps = taps;
      }

      @Override public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
         int channel = MicroConnectorGeometry.northTapChannel(level, pos, state);
         return originalModel.getModelData(level, pos, state, data).derive()
            .with(NORTH_TAP, channel < 0 ? null : channel).build();
      }

      @Override public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
            RandomSource random, ModelData data, @Nullable RenderType type) {
         List<BakedQuad> base = originalModel.getQuads(state, side, random, data, type);
         Integer channel = data.get(NORTH_TAP);
         if (side != null || channel == null) return base;
         List<BakedQuad> result = new ArrayList<>(base.size() + taps.get(channel).size());
         result.addAll(base);
         result.addAll(taps.get(channel));
         return result;
      }
   }
}
