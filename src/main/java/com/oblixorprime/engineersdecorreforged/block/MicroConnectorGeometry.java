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
   public static final double SOCKET_LENGTH = 0.19125;
   private static final double SOCKET_RADIUS = 0.03125;
   private static final EnumMap<Direction, List<VoxelShape>> CONNECTORS = new EnumMap<>(Direction.class);
   private static final EnumMap<Direction, List<VoxelShape>> OFFSET_ENDS = new EnumMap<>(Direction.class);
   private static final EnumMap<Direction, List<VoxelShape>> TAPS = new EnumMap<>(Direction.class);
   private static final List<Direction> X_TAP_SIDES = List.of(Direction.NORTH, Direction.SOUTH);
   private static final List<Direction> Z_TAP_SIDES = List.of(Direction.WEST, Direction.EAST);

   static {
      for (Direction facing : Direction.values()) {
         CONNECTORS.put(facing, IntStream.range(0, MicroConduitChannels.COUNT)
            .mapToObj(channel -> connector(facing, laneY(channel))).toList());
      }
      for (Direction facing : List.of(Direction.WEST, Direction.NORTH)) {
         Vec3 offset = axialOffset(facing);
         OFFSET_ENDS.put(facing, CONNECTORS.get(facing).stream()
            .map(shape -> shape.move(offset.x, offset.y, offset.z)).toList());
      }
      for (Direction facing : Direction.Plane.HORIZONTAL) {
         TAPS.put(facing, IntStream.range(0, MicroConduitChannels.COUNT)
            .mapToObj(channel -> box(facing, 1 - tapDepth(facing), laneY(channel) - SOCKET_RADIUS, WALL_TRACK - SOCKET_RADIUS,
               1, laneY(channel) + SOCKET_RADIUS, WALL_TRACK + SOCKET_RADIUS)).toList());
      }
   }

   private MicroConnectorGeometry() { }

   public static VoxelShape connectorShape(BlockGetter level, BlockPos pos, BlockState state) {
      Direction facing = state.getValue(MicroMachineConnectorBlock.FACING);
      int channel = state.getValue(MicroMachineConnectorBlock.CHANNEL);
      return (joinsOffsetEnd(level, pos, state) ? OFFSET_ENDS : CONNECTORS).get(facing).get(channel);
   }

   public static boolean joinsOffsetEnd(BlockGetter level, BlockPos pos, BlockState state) {
      Direction facing = state.getValue(MicroMachineConnectorBlock.FACING);
      if (facing != Direction.WEST && facing != Direction.NORTH) return false;
      BlockState conduit = neighbor(level, pos.relative(facing.getOpposite()));
      return conduit.is(ModBlocks.MICROCONDUIT_9LV.get()) && conduit.getValue(MicroConduitBlock.AXIS) == facing.getAxis();
   }

   public static Vec3 axialOffset(Direction facing) {
      double offset = 1 - 2 * WALL_TRACK;
      return switch (facing) {
         case WEST -> new Vec3(0, 0, -offset);
         case NORTH -> new Vec3(offset, 0, 0);
         default -> Vec3.ZERO;
      };
   }

   public static List<Direction> tapSides(Direction.Axis axis) {
      return switch (axis) {
         case X -> X_TAP_SIDES;
         case Z -> Z_TAP_SIDES;
         case Y -> List.of();
      };
   }

   public static int tapChannel(BlockGetter level, BlockPos pos, Direction side) {
      BlockState tap = neighbor(level, pos.relative(side));
      return tap.is(ModBlocks.MICRO_MACHINE_CONNECTOR.get()) && tap.getValue(MicroMachineConnectorBlock.FACING) == side
         ? tap.getValue(MicroMachineConnectorBlock.CHANNEL) : -1;
   }

   public static double tapDepth(Direction side) {
      // X conduits sit near north; Z conduits are the same profile rotated toward east.
      return side == Direction.NORTH || side == Direction.EAST ? WALL_TRACK : 1 - WALL_TRACK;
   }

   public static VoxelShape tapShape(Direction side, int channel) {
      return TAPS.get(side).get(channel);
   }

   private static BlockState neighbor(BlockGetter level, BlockPos pos) {
      return level instanceof LevelReader reader && !reader.hasChunkAt(pos)
         ? Blocks.AIR.defaultBlockState() : level.getBlockState(pos);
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
      // These are the baked horizontal rotations. The vertical variants retain their authored rotations.
      return switch (facing) {
         case EAST -> new Vec3(x, y, z);
         case WEST -> new Vec3(1 - x, y, 1 - z);
         case NORTH -> new Vec3(z, y, 1 - x);
         case SOUTH -> new Vec3(1 - z, y, x);
         case UP -> new Vec3(y, z, x);
         case DOWN -> new Vec3(1 - y, 1 - z, x);
      };
   }
}
