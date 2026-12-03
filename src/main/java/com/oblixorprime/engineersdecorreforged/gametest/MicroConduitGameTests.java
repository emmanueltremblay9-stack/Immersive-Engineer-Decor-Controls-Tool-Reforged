package com.oblixorprime.engineersdecorreforged.gametest;

import blusunrize.immersiveengineering.api.IEEnums.IOSideConfig;
import blusunrize.immersiveengineering.common.blocks.metal.CapacitorBlockEntity;
import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import com.oblixorprime.engineersdecorreforged.EngineersDecorReforged;
import com.oblixorprime.engineersdecorreforged.ModBlocks;
import com.oblixorprime.engineersdecorreforged.ModItems;
import com.oblixorprime.engineersdecorreforged.block.MicroConduitBlock;
import com.oblixorprime.engineersdecorreforged.block.MicroConduitChannels;
import com.oblixorprime.engineersdecorreforged.block.MicroConduitNetwork;
import com.oblixorprime.engineersdecorreforged.block.MicroConnectorBlockEntity;
import com.oblixorprime.engineersdecorreforged.block.MicroMachineConnectorBlock;
import com.oblixorprime.engineersdecorreforged.block.NativeFluidloggedBlock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

@GameTestHolder(EngineersDecorReforged.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MicroConduitGameTests {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final int SETUP_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
   private static final TicketType<ChunkPos> FIXTURE_TICKET =
      TicketType.create("iedctr_microconduit_test", Comparator.comparingLong(ChunkPos::toLong), 240);

   private MicroConduitGameTests() {}

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void microconduit_nine_lanes_transfer_only_to_their_matching_caps(GameTestHelper h) {
      var level = h.getLevel();
      var lanes = new ArrayList<Lane>();
      int count = MicroConduitChannels.COUNT;
      for (int lane = 0; lane < count; lane++) {
         BlockPos root = h.absolutePos(new BlockPos(3, 2, 2 + lane));
         BlockState bundle = conduit(Direction.Axis.Z);
         if (lane == 4) {
            bundle = NativeFluidloggedBlock.placement(bundle.setValue(MicroConduitBlock.SUPPORTED, true),
               Fluids.WATER.getSource(false));
         }
         level.setBlock(root, bundle, SETUP_FLAGS);
         var source = connector(h, root.west(), Direction.WEST, lane, true);
         capacitor(h, root.west(2), Direction.EAST, IOSideConfig.OUTPUT);
         var power = capability(h, root.west(2), Direction.UP);

         // Every pair is separated along the trunk. An implementation that only sees one C01 fails.
         BlockPos sinkRoot = h.absolutePos(new BlockPos(3, 2, 2 + (lane + 4) % count));
         connector(h, sinkRoot.east(), Direction.EAST, lane, false);
         var load = capacitor(h, sinkRoot.east(2), Direction.WEST, IOSideConfig.INPUT);
         lanes.add(new Lane(power, load, source, 300 + 19 * lane));
      }

      // An adjoining C01 with a different axis and a matching C03 must never receive lane 5.
      BlockPos perpendicular = h.absolutePos(new BlockPos(3, 2, 11));
      level.setBlock(perpendicular, conduit(Direction.Axis.X), SETUP_FLAGS);
      connector(h, perpendicular.south(), Direction.SOUTH, 4, false);
      var offAxis = capacitor(h, perpendicular.south(2), Direction.NORTH, IOSideConfig.INPUT);

      var sequence = h.startSequence();
      for (int active = 0; active < lanes.size(); active++) {
         int selected = active;
         Lane lane = lanes.get(selected);
         sequence.thenExecute(() -> charge(h, lane.power(), lane.amount()));
         sequence.thenExecuteAfter(1, () -> {
            int received = lane.load().getEnergyStored();
            h.assertTrue(received > 0 && received <= MicroConduitNetwork.MAX_TRANSFER_PER_TICK,
               "one real server tick transfers positive FE within budget on lane " + (selected + 1));
            h.assertValueEqual(lane.power().getEnergyStored() + received + lane.source().pendingEnergy(selected),
               lane.amount(), "first tick conserves energy on lane " + (selected + 1));
         });
         sequence.thenExecuteAfter(3, () -> {
            for (int i = 0; i < lanes.size(); i++) {
               Lane witness = lanes.get(i);
               h.assertValueEqual(witness.load().getEnergyStored(), i <= selected ? witness.amount() : 0,
                  "energizing lane " + (selected + 1) + " changes no other receiving lane (" + (i + 1) + ")");
               h.assertValueEqual(witness.power().getEnergyStored(), 0, "known source is empty after delivery");
               h.assertValueEqual(witness.source().pendingEnergy(i), 0, "accepted FE leaves no pending balance");
            }
            h.assertValueEqual(offAxis.getEnergyStored(), 0, "perpendicular C01 remains electrically separate");
         });
      }
      sequence.thenExecute(() -> LOGGER.info("IEDCTR_MICRO_9LV_ISOLATION_PASS receiverFE={} crossLaneFE=0 perpendicularFE=0",
         lanes.stream().map(lane -> lane.load().getEnergyStored()).toList())).thenSucceed();
   }

   @GameTest(template = "empty")
   public static void microconduit_native_buckets_preserve_support_facing_lane_and_energy(GameTestHelper h) {
      var level = h.getLevel();
      BlockPos tube = h.absolutePos(new BlockPos(3, 2, 3));
      BlockPos port = tube.east(2);
      level.setBlock(tube.below(), Blocks.STONE.defaultBlockState(), SETUP_FLAGS);
      level.setBlock(port.below(), Blocks.STONE.defaultBlockState(), SETUP_FLAGS);
      level.setBlock(tube, conduit(Direction.Axis.X), SETUP_FLAGS);
      var source = connector(h, port, Direction.SOUTH, 7, true);
      source.setPendingEnergy(7, 37);
      source.setPendingEnergy(2, 59);

      FakePlayer player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "MicroConduitTest"));
      player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
      player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.MICROCONDUIT_SUPPORT.get()));
      BlockHitResult supportHit = aimDown(h, player, tube, 0.5, 0.21);
      h.assertTrue(player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND,
         supportHit).consumesAction(), "actual S01 attachment uses one paid item");
      h.assertTrue(player.getMainHandItem().isEmpty(), "one S01 consumed in survival");

      for (BlockPos pos : List.of(tube, port)) {
         double aimX = pos.equals(tube) ? 0.5 : 0.796875;
         double aimZ = pos.equals(tube) ? 0.21 : 0.5;
         BlockState dry = level.getBlockState(pos);
         var selection = dry.getShape(level, pos).toAabbs();
         var collision = dry.getCollisionShape(level, pos).toAabbs();

         for (var fluid : List.of(Fluids.WATER, Fluids.LAVA, NativeFluidloggedBlock.creosote())) {
            h.assertTrue(fluid instanceof FlowingFluid, "the IE creosote source is registered");
            useBucket(h, player, pos, aimX, aimZ, new ItemStack(fluid.getBucket()));
            BlockState wet = level.getBlockState(pos);
            h.assertTrue(wet.getFluidState().getType() == fluid && wet.getFluidState().isSource(),
               "real bucket sets the exact source");
            h.assertValueEqual(NativeFluidloggedBlock.dry(wet), dry, "fluid source preserves every non-fluid property");
            h.assertValueEqual(wet.getShape(level, pos).toAabbs(), selection, "unchanged selection shape when wet");
            h.assertValueEqual(wet.getCollisionShape(level, pos).toAabbs(), collision, "unchanged collision when wet");
            h.assertValueEqual(wet.getLightEmission(level, pos), fluid == Fluids.LAVA ? 15 : 0, "source light");
            h.assertTrue(player.getMainHandItem().is(Items.BUCKET), "one empty bucket returned in survival");
            useBucket(h, player, pos, aimX, aimZ, new ItemStack(Items.BUCKET));
            h.assertTrue(player.getMainHandItem().is(fluid.getBucket()), "exact source returned in survival");
            h.assertValueEqual(level.getBlockState(pos), dry, "draining restores the dry state");
            h.assertTrue(level.getBlockEntity(port) == source && source.isSource(), "C03 keeps its entity and source mode");
            h.assertValueEqual(source.pendingEnergy(7), 37, "selected lane's pending FE survives the fluid cycle");
            h.assertValueEqual(source.pendingEnergy(2), 59, "other lane's pending FE survives the fluid cycle");
         }
      }
      h.assertTrue(level.getBlockState(tube).getValue(MicroConduitBlock.SUPPORTED), "S01 stays attached");
      LOGGER.info("IEDCTR_MICRO_NATIVE_CELLS_PASS blocks=2 sources=3 survivalCycles=6");
      h.succeed();
   }

   @GameTest(template = "empty")
   public static void microconduit_shapes_follow_loaded_r3_joints_and_the_selected_lane(GameTestHelper h) {
      var level = h.getLevel();
      BlockPos tube = h.absolutePos(new BlockPos(4, 2, 4));
      BlockState supported = conduit(Direction.Axis.X).setValue(MicroConduitBlock.SUPPORTED, true);
      level.setBlock(tube, supported, Block.UPDATE_ALL);
      BlockPos west = tube.west();
      BlockPos east = tube.east();
      BlockPos north = tube.north();
      BlockPos south = tube.south();

      for (int lane = 0; lane < MicroConduitChannels.COUNT; lane++) {
         double y = 0.1525 + lane * 0.086875;
         connector(h, west, Direction.WEST, lane, false);
         connector(h, east, Direction.EAST, lane, false);
         connector(h, north, Direction.NORTH, lane, false);
         connector(h, south, Direction.SOUTH, lane, false);
         assertMicroShape(h, west, 0.98, y, 0.203125, true, "west socket follows the wall track");
         assertMicroShape(h, west, 0.98, y, 0.796875, false, "old west socket position is clear");
         assertMicroShape(h, east, 0.02, y, 0.203125, true, "east socket stays on the wall track");
         assertMicroShape(h, east, 0.95, y, 0.203125, false, "space behind the east housing stays clear");
         assertMicroShape(h, east, 0.44, y, 0.203125, true, "the east housing still blocks and selects");
         assertMicroShape(h, north, 0.203125, y, 0.98, true, "north connector presents its tube to C01");
         assertMicroShape(h, north, 0.796875, y, 0.02, false, "old north socket position is clear");
         assertMicroShape(h, tube, 0.203125, y, 0.06, true, "north tap reaches the selected tube");
         assertMicroShape(h, south, 0.796875, y, 0.02, true, "south socket faces the bundle");
         assertMicroShape(h, south, 0.203125, y, 0.98, false, "old south socket points into empty space");
         assertMicroShape(h, tube, 0.796875, y, 0.96, true, "opposite south tap reaches the selected tube");
         double adjacent = y + (lane == MicroConduitChannels.COUNT - 1 ? -0.086875 : 0.086875);
         assertMicroShape(h, tube, 0.203125, adjacent, 0.06, false, "adjacent north tap lane stays clear");
         assertMicroShape(h, tube, 0.796875, adjacent, 0.96, false, "adjacent south tap lane stays clear");
      }

      double lastLane = 0.8475;
      connector(h, north, Direction.SOUTH, MicroConduitChannels.COUNT - 1, false);
      assertMicroShape(h, tube, 0.203125, lastLane, 0.06, false, "a connector facing away adds no tap");
      connector(h, north, Direction.NORTH, MicroConduitChannels.COUNT - 1, false);
      level.setBlock(north, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
      assertMicroShape(h, tube, 0.203125, lastLane, 0.06, false, "removing the connector clears the tap");
      h.assertValueEqual(level.getBlockState(tube), supported, "S01 and the conduit state remain intact");
      level.setBlock(tube, conduit(Direction.Axis.Z), Block.UPDATE_ALL);
      assertMicroShape(h, west, 0.98, lastLane, 0.203125, false, "a perpendicular neighbor does not align the west port");
      level.setBlock(tube, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
      assertMicroShape(h, west, 0.98, lastLane, 0.796875, true, "the standalone west socket keeps its profile");

      BlockState rotated = supported.setValue(MicroConduitBlock.AXIS, Direction.Axis.Z);
      level.setBlock(tube, rotated, Block.UPDATE_ALL);
      for (int lane = 0; lane < MicroConduitChannels.COUNT; lane++) {
         double y = 0.1525 + lane * 0.086875;
         connector(h, north, Direction.NORTH, lane, false);
         connector(h, south, Direction.SOUTH, lane, false);
         connector(h, west, Direction.WEST, lane, false);
         connector(h, east, Direction.EAST, lane, false);
         assertMicroShape(h, tube, 0.796875, y, 0.5, true, "Z conduit shape follows its baked wall track");
         assertMicroShape(h, tube, 0.203125, y, 0.5, false, "old Z shape no longer blocks empty space");
         assertMicroShape(h, north, 0.796875, y, 0.98, true, "north end matches the Z conduit");
         assertMicroShape(h, north, 0.203125, y, 0.98, false, "old north end offset is empty");
         assertMicroShape(h, south, 0.796875, y, 0.02, true, "south end matches the Z conduit");
         assertMicroShape(h, tube, 0.06, y, 0.796875, true, "west-side Z tap reaches the selected tube");
         assertMicroShape(h, tube, 0.96, y, 0.203125, true, "east-side Z tap reaches the selected tube");
         double adjacent = y + (lane == MicroConduitChannels.COUNT - 1 ? -0.086875 : 0.086875);
         assertMicroShape(h, tube, 0.06, adjacent, 0.796875, false, "adjacent Z tap lane stays clear");
      }
      level.setBlock(west, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
      assertMicroShape(h, tube, 0.06, lastLane, 0.796875, false, "removing one Z tap clears only that tap");
      assertMicroShape(h, tube, 0.96, lastLane, 0.203125, true, "opposite Z tap remains in place");
      h.assertValueEqual(level.getBlockState(tube), rotated, "Z conduit retains axis and S01");
      LOGGER.info("IEDCTR_MICRO_R3_JOINT_SHAPES_PASS lanes=9 axes=X,Z axialEnds=4 horizontalTaps=4 staleTap=false");
      h.succeed();
   }

   private static void assertMicroShape(GameTestHelper h, BlockPos pos, double x, double y, double z,
         boolean expected, String message) {
      var level = h.getLevel();
      var state = level.getBlockState(pos);
      VoxelShape probe = Shapes.box(x - 0.002, y - 0.002, z - 0.002, x + 0.002, y + 0.002, z + 0.002);
      for (VoxelShape shape : List.of(state.getShape(level, pos, CollisionContext.empty()), state.getCollisionShape(level, pos))) {
         h.assertValueEqual(Shapes.joinIsNotEmpty(shape, probe, BooleanOp.AND), expected, message);
      }
   }

   @GameTest(template = "empty", timeoutTicks = 180)
   public static void microconduit_unloaded_border_and_second_save_keep_lane_balances(GameTestHelper h) {
      var level = h.getLevel();
      var arena = new ChunkPos(h.absolutePos(new BlockPos(3, 2, 3)));
      var left = new ChunkPos(arena.x + (arena.x > 0 ? -128 : 128), arena.z);
      var right = new ChunkPos(left.x + 1, left.z);
      BlockPos edge = new BlockPos(left.getMaxBlockX(), level.getMaxBuildHeight() - 8, left.getMinBlockZ() + 8);
      BlockPos port = edge.west();
      BlockPos across = edge.east();
      BlockPos selectedLoad = across.east(2);
      BlockPos otherLoad = across.north(2);
      h.assertFalse(level.hasChunkAt(edge) || level.hasChunkAt(across), "test chooses two initially absent chunks");

      load(level, left);
      load(level, right);
      level.setBlock(edge, conduit(Direction.Axis.X), SETUP_FLAGS);
      level.setBlock(across, conduit(Direction.Axis.X), SETUP_FLAGS);
      var source = connector(h, port, Direction.WEST, 8, true);
      var wet = NativeFluidloggedBlock.placement(level.getBlockState(port), Fluids.WATER.getSource(false));
      level.setBlock(port, wet, SETUP_FLAGS);
      // Seed a pending balance as a fixture. The transfer and both saves below use production code.
      source.setPendingEnergy(8, 41);
      source.setPendingEnergy(2, 53);
      capacitor(h, port.west(), Direction.EAST, IOSideConfig.OUTPUT);
      var power = capability(h, port.west(), Direction.UP);
      charge(h, power, 109);
      var sink = connector(h, across.east(), Direction.EAST, 8, false);
      capacitor(h, selectedLoad, Direction.WEST, IOSideConfig.INPUT);
      connector(h, across.north(), Direction.NORTH, 2, false);
      capacitor(h, otherLoad, Direction.SOUTH, IOSideConfig.INPUT);

      var firstReload = new AtomicReference<Connectors>();
      h.startSequence()
         .thenExecute(() -> unload(level, right))
         .thenWaitUntil(() -> {
            // The left ticket can retain a lower-status holder to its east. It cannot retain a FULL chunk.
            h.assertTrue(level.hasChunkAt(port), "source chunk stays available");
            h.assertFalse(level.hasChunkAt(across), "destination loses FULL status");
            h.assertTrue(level.getChunkSource().getChunkNow(right.x, right.z) == null,
               "no destination LevelChunk is available to the ticker");
         })
         .thenExecuteFor(3, () -> {
            int loaded = level.getChunkSource().getLoadedChunksCount();
            var forced = level.getForcedChunks();
            h.assertFalse(forced.contains(right.toLong()), "the unloaded destination starts unforced");
            tickConnector(level, source);
            h.assertFalse(level.hasChunkAt(across), "source ticker does not load the destination chunk");
            h.assertFalse(level.getForcedChunks().contains(right.toLong()), "source ticker does not force the destination");
            h.assertValueEqual(level.getChunkSource().getLoadedChunksCount(), loaded, "ticker loads no other chunks");
            h.assertValueEqual(power.getEnergyStored(), 109, "no extraction into an unavailable chunk");
            h.assertValueEqual(source.pendingEnergy(8), 41, "unavailable sink cannot debit pending FE");
         })
         .thenExecute(() -> unload(level, left))
         .thenWaitUntil(() -> {
            assertUnloaded(h, source);
            assertUnloaded(h, sink);
         })
         .thenExecute(() -> {
            load(level, left);
            load(level, right);
            var reopened = connectorAt(h, port);
            var reopenedSink = connectorAt(h, across.east());
            firstReload.set(new Connectors(reopened, reopenedSink));
            h.assertTrue(reopened != source && reopened.isSource(), "source is reconstructed from the saved chunk");
            h.assertTrue(reopenedSink != sink && !reopenedSink.isSource(), "sink is reconstructed from the saved chunk");
            h.assertValueEqual(level.getBlockState(port), wet, "reloaded source retains facing, lane and water");
            h.assertValueEqual(reopened.pendingEnergy(8), 41, "selected balance survives the first save");
            h.assertValueEqual(reopened.pendingEnergy(2), 53, "other balance survives the first save");
            tickConnector(level, reopened);
            h.assertValueEqual(capability(h, selectedLoad, Direction.WEST).getEnergyStored(), 150,
               "matching sink gets 109 extracted FE plus the 41 saved FE");
            h.assertValueEqual(capability(h, otherLoad, Direction.SOUTH).getEnergyStored(), 0,
               "nonmatching sink stays idle after reload");
            h.assertValueEqual(reopened.pendingEnergy(8), 0, "delivery debits the saved balance");
            h.assertValueEqual(reopened.pendingEnergy(2), 53, "transfer on lane 9 leaves lane 3 unchanged");
            level.setBlock(port, wet.setValue(MicroMachineConnectorBlock.CHANNEL, 2), SETUP_FLAGS);
            tickConnector(level, reopened);
            h.assertValueEqual(capability(h, otherLoad, Direction.SOUTH).getEnergyStored(), 53,
               "lane 3 gets only its own residue after the selector changes");
            h.assertValueEqual(capability(h, selectedLoad, Direction.WEST).getEnergyStored(), 150,
               "selecting a different lane cannot replay the first delivery");

            unload(level, right);
            unload(level, left);
         })
         .thenWaitUntil(() -> {
            assertUnloaded(h, firstReload.get().source());
            assertUnloaded(h, firstReload.get().sink());
         })
         .thenExecute(() -> {
            load(level, left);
            load(level, right);
            var reopened = connectorAt(h, port);
            h.assertTrue(reopened != firstReload.get().source(), "second reload reconstructs the source again");
            h.assertTrue(connectorAt(h, across.east()) != firstReload.get().sink(),
               "second reload reconstructs the sink again");
            h.assertValueEqual(level.getBlockState(port), wet.setValue(MicroMachineConnectorBlock.CHANNEL, 2),
               "changed selector state survives the second save");
            h.assertValueEqual(reopened.pendingEnergy(8) + reopened.pendingEnergy(2), 0,
               "both balances remain spent after the second save");
            tickConnector(level, reopened);
            h.assertValueEqual(capability(h, selectedLoad, Direction.WEST).getEnergyStored(), 150, "no replay on lane 9");
            h.assertValueEqual(capability(h, otherLoad, Direction.SOUTH).getEnergyStored(), 53, "no replay on lane 3");
            h.assertValueEqual(capability(h, port.west(), Direction.EAST).getEnergyStored(), 0, "source remains spent");
            unload(level, right);
            unload(level, left);
            LOGGER.info("IEDCTR_MICRO_CHUNKS_PASS outputFE=[150,53] pendingFE=0 noLoadOnThreeTicks=true");
         }).thenSucceed();
   }

   private record Lane(IEnergyStorage power, IEnergyStorage load, MicroConnectorBlockEntity source, int amount) {}

   private record Connectors(MicroConnectorBlockEntity source, MicroConnectorBlockEntity sink) {}

   private static BlockState conduit(Direction.Axis axis) {
      return ModBlocks.MICROCONDUIT_9LV.get().defaultBlockState().setValue(MicroConduitBlock.AXIS, axis);
   }

   private static MicroConnectorBlockEntity connector(GameTestHelper h, BlockPos pos, Direction facing, int lane, boolean source) {
      var state = ModBlocks.MICRO_MACHINE_CONNECTOR.get().defaultBlockState()
         .setValue(MicroMachineConnectorBlock.FACING, facing).setValue(MicroMachineConnectorBlock.CHANNEL, lane);
      h.getLevel().setBlock(pos, state, SETUP_FLAGS);
      var entity = connectorAt(h, pos);
      if (source) entity.toggleSource();
      return entity;
   }

   private static MicroConnectorBlockEntity connectorAt(GameTestHelper h, BlockPos pos) {
      var entity = h.getLevel().getBlockEntity(pos);
      h.assertTrue(entity instanceof MicroConnectorBlockEntity, "C03 entity is loaded at " + pos);
      return (MicroConnectorBlockEntity) entity;
   }

   private static IEnergyStorage capacitor(GameTestHelper h, BlockPos pos, Direction side, IOSideConfig mode) {
      var level = h.getLevel();
      var block = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("immersiveengineering", "capacitor_lv"));
      level.setBlock(pos, block.defaultBlockState(), SETUP_FLAGS);
      h.assertTrue(level.getBlockEntity(pos) instanceof CapacitorBlockEntity, "pinned IE LV capacitor entity is present");
      var entity = (CapacitorBlockEntity) level.getBlockEntity(pos);
      entity.sideConfig.put(side, mode);
      entity.setChanged();
      level.invalidateCapabilities(pos);
      IEnergyStorage cap = capability(h, pos, side);
      h.assertTrue(mode == IOSideConfig.OUTPUT ? cap.canExtract() : cap.canReceive(), "matching directional FE capability");
      return cap;
   }

   private static IEnergyStorage capability(GameTestHelper h, BlockPos pos, Direction side) {
      var cap = h.getLevel().getCapability(EnergyStorage.BLOCK, pos, side);
      h.assertTrue(cap != null, "FE capability at " + pos + " on " + side);
      return cap;
   }

   private static void charge(GameTestHelper h, IEnergyStorage cap, int amount) {
      // The caller already obtained the capacitor through NeoForge. Its seed side is the stock top input.
      h.assertTrue(cap.getEnergyStored() == 0, "fixture starts with an empty capacitor before charging");
      for (int remaining = amount; remaining > 0; ) {
         int accepted = cap.receiveEnergy(remaining, false);
         h.assertTrue(accepted > 0, "fixture charge is accepted");
         remaining -= accepted;
      }
   }

   private static BlockHitResult aimDown(GameTestHelper h, FakePlayer player, BlockPos pos, double x, double z) {
      player.setPos(pos.getX() + x, pos.getY() + 2, pos.getZ() + z);
      player.setXRot(90);
      player.setYRot(0);
      var eye = player.getEyePosition();
      BlockHitResult hit = h.getLevel().clip(new ClipContext(eye, eye.add(0, -5, 0), ClipContext.Block.OUTLINE,
         ClipContext.Fluid.NONE, player));
      h.assertTrue(hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(pos),
         "the ray from above must reach the actual support or connector shape");
      return hit;
   }

   private static void useBucket(GameTestHelper h, FakePlayer player, BlockPos pos, double x, double z, ItemStack stack) {
      player.setItemInHand(InteractionHand.MAIN_HAND, stack);
      BlockHitResult hit = aimDown(h, player, pos, x, z);
      var blockUse = player.gameMode.useItemOn(player, h.getLevel(), stack, InteractionHand.MAIN_HAND, hit);
      h.assertFalse(blockUse.consumesAction(), "block interaction must leave the bucket action available");
      h.assertTrue(player.gameMode.useItem(player, h.getLevel(), stack, InteractionHand.MAIN_HAND).consumesAction(),
         "real survival bucket action succeeds");
   }

   private static void load(ServerLevel level, ChunkPos chunk) {
      level.getChunkSource().addRegionTicket(FIXTURE_TICKET, chunk, 0, chunk);
      level.getChunk(chunk.x, chunk.z);
   }

   private static void unload(ServerLevel level, ChunkPos chunk) {
      level.getChunkSource().removeRegionTicket(FIXTURE_TICKET, chunk, 0, chunk);
   }

   private static void assertUnloaded(GameTestHelper h, MicroConnectorBlockEntity saved) {
      BlockPos pos = saved.getBlockPos();
      h.assertFalse(h.getLevel().hasChunkAt(pos), "chunk is no longer available at " + pos);
      h.assertTrue(saved.isRemoved(), "previous C03 entity was removed by the real chunk unload at " + pos);
   }

   private static void tickConnector(ServerLevel level, MicroConnectorBlockEntity connector) {
      BlockPos pos = connector.getBlockPos();
      MicroConnectorBlockEntity.serverTick(level, pos, level.getBlockState(pos), connector);
   }
}
