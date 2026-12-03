package com.oblixorprime.engineersdecorreforged.block;

import com.oblixorprime.engineersdecorreforged.ModBlocks;
import java.util.EnumMap;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Local coordinates measured from the unchanged C01 and C03 R3 meshes. */
public final class MicroConnectorGeometry {
   public static final double WALL_TRACK = 3.25 / 16.0;
   public static final double WEST_SHIFT_Z = 2 * WALL_TRACK - 1;
   public static final double SOCKET_LENGTH = 0.19125;
   private static final double SOCKET_RADIUS = 0.03125;
   private static final EnumMap<Direction, List<VoxelShape>> CONNECTORS = new EnumMap<>(Direction.class);
   private static final List<VoxelShape> WEST_ENDS;
   private static final List<VoxelShape> NORTH_TAPS = IntStream.range(0, MicroConduitChannels.COUNT)
      .mapToObj(channel -> Shapes.box(WALL_TRACK - SOCKET_RADIUS, laneY(channel) - SOCKET_RADIUS, 0,
         WALL_TRACK + SOCKET_RADIUS, laneY(channel) + SOCKET_RADIUS, WALL_TRACK))
      .toList();

   static {
      for (Direction facing : Direction.values()) {
         CONNECTORS.put(facing, IntStream.range(0, MicroConduitChannels.COUNT)
            .mapToObj(channel -> connector(facing, laneY(channel))).toList());
      }
      WEST_ENDS = CONNECTORS.get(Direction.WEST).stream().map(shape -> shape.move(0, 0, WEST_SHIFT_Z)).toList();
   }

   private MicroConnectorGeometry() { }

   public static VoxelShape connectorShape(BlockGetter level, BlockPos pos, BlockState state) {
      Direction facing = state.getValue(MicroMachineConnectorBlock.FACING);
      int channel = state.getValue(MicroMachineConnectorBlock.CHANNEL);
      return (joinsWestEnd(level, pos, state) ? WEST_ENDS : CONNECTORS.get(facing)).get(channel);
   }

   public static boolean joinsWestEnd(BlockGetter level, BlockPos pos, BlockState state) {
      return state.getValue(MicroMachineConnectorBlock.FACING) == Direction.WEST && isXConduit(neighbor(level, pos.east()));
   }

   public static int northTapChannel(BlockGetter level, BlockPos pos, BlockState state) {
      if (state.getValue(MicroConduitBlock.AXIS) != Direction.Axis.X) return -1;
      BlockState tap = neighbor(level, pos.north());
      return tap.is(ModBlocks.MICRO_MACHINE_CONNECTOR.get()) && tap.getValue(MicroMachineConnectorBlock.FACING) == Direction.NORTH
         ? tap.getValue(MicroMachineConnectorBlock.CHANNEL) : -1;
   }

   public static VoxelShape northTapShape(int channel) {
      return NORTH_TAPS.get(channel);
   }

   private static BlockState neighbor(BlockGetter level, BlockPos pos) {
      return level instanceof LevelReader reader && !reader.hasChunkAt(pos)
         ? Blocks.AIR.defaultBlockState() : level.getBlockState(pos);
   }

   private static boolean isXConduit(BlockState state) {
      return state.is(ModBlocks.MICROCONDUIT_9LV.get()) && state.getValue(MicroConduitBlock.AXIS) == Direction.Axis.X;
   }

   private static double laneY(int channel) {
      return 0.1525 + channel * 0.086875;
   }

   private static VoxelShape connector(Direction facing, double y) {
      // Separate envelopes for the tube, gland, coupler, housing and machine flange.
      return Shapes.or(
         box(facing, 0, y - SOCKET_RADIUS, WALL_TRACK - SOCKET_RADIUS,
            SOCKET_LENGTH, y + SOCKET_RADIUS, WALL_TRACK + SOCKET_RADIUS),
         box(facing, 0.166875, y - 0.045, 0.158125, 0.22, y + 0.045, 0.248125),
         box(facing, 0.218125, y - 0.056875, 0.15387, 0.29625, y + 0.056875, 0.25238),
         box(facing, 0.290625, y - 0.1025, 0.110937, 0.563125, y + 0.1025, 0.30875),
         box(facing, 0.5575, y - 0.138125, 0.081875, 0.598063, y + 0.138125, 0.324375));
   }

   private static VoxelShape box(Direction facing, double x0, double y0, double z0, double x1, double y1, double z1) {
      Vec3 a = rotate(facing, x0, y0, z0);
      Vec3 b = rotate(facing, x1, y1, z1);
      return Shapes.box(Math.min(a.x, b.x), Math.min(a.y, b.y), Math.min(a.z, b.z),
         Math.max(a.x, b.x), Math.max(a.y, b.y), Math.max(a.z, b.z));
   }

   private static Vec3 rotate(Direction facing, double x, double y, double z) {
      // The client reuses the authored Y=270 model for the north-facing connector.
      return switch (facing) {
         case EAST -> new Vec3(x, y, z);
         case WEST -> new Vec3(1 - x, y, 1 - z);
         case NORTH, SOUTH -> new Vec3(z, y, 1 - x);
         case UP -> new Vec3(y, z, x);
         case DOWN -> new Vec3(1 - y, 1 - z, x);
      };
   }
}
