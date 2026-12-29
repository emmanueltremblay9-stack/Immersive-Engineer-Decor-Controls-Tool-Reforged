package com.oblixorprime.engineersdecorreforged.gametest;

import blusunrize.immersiveengineering.api.IEProperties;
import blusunrize.immersiveengineering.api.multiblocks.MultiblockHandler;
import blusunrize.immersiveengineering.api.multiblocks.TemplateMultiblock;
import blusunrize.immersiveengineering.common.blocks.metal.FluidPumpBlockEntity;
import com.oblixorprime.engineersdecorreforged.EngineersDecorReforged;
import com.oblixorprime.engineersdecorreforged.tank.IndustrialTanks.Variant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(EngineersDecorReforged.MOD_ID)
@PrefixGameTestTemplate(false)
public final class IndustrialTankGameTests {
    private IndustrialTankGameTests() {}

    @GameTest(template = "empty")
    public static void industrial_tank_small_hammer_and_both_ports(GameTestHelper h) {
        checkPorts(h, build(h, Variant.SMALL, Direction.NORTH, true));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void industrial_tank_large_rejects_incomplete_structure_and_keeps_fluid(GameTestHelper h) {
        Assembly tank = build(h, Variant.LARGE, Direction.EAST, true);
        checkPorts(h, tank);
        var level = h.getLevel();
        IFluidHandler fluid = handler(h, tank.top(), Direction.UP);
        fluid.drain(Integer.MAX_VALUE, FluidAction.EXECUTE);
        fluid.fill(new FluidStack(Fluids.WATER, 12_345), FluidAction.EXECUTE);

        BlockPos master = tank.bottom();
        BlockEntity old = level.getBlockEntity(master);
        h.assertTrue(old != null, "formed master exists before save");
        var tag = old.saveWithFullMetadata(level.registryAccess());
        var reloaded = BlockEntity.loadStatic(master, level.getBlockState(master), tag, level.registryAccess());
        h.assertTrue(reloaded != null && reloaded != old, "master reloaded from the real block entity codec");
        level.removeBlockEntity(master);
        level.setBlockEntity(reloaded);
        h.assertValueEqual(handler(h, tank.top(), Direction.UP).getFluidInTank(0).getAmount(), 12_345,
            "dummy roof routes to the reloaded master without loss");
        h.assertValueEqual(handler(h, master, Direction.DOWN).getTankCapacity(0), 2_048_000,
            "reloaded Large keeps the registered capacity");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void industrial_tank_heavy_forms_with_its_own_capacity_and_rotated_ports(GameTestHelper h) {
        checkPorts(h, build(h, Variant.HEAVY, Direction.WEST, true));
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void industrial_tank_redstone_controls_only_bottom_ejection(GameTestHelper h) {
        Assembly tank = build(h, Variant.SMALL, Direction.SOUTH, false);
        var level = h.getLevel();
        BlockPos receiver = tank.bottom().below();
        level.setBlockAndUpdate(receiver, ieBlock("wooden_barrel").defaultBlockState());
        IFluidHandler top = handler(h, tank.top(), Direction.UP);
        top.fill(new FluidStack(Fluids.WATER, 7_000), FluidAction.EXECUTE);
        h.runAfterDelay(4, () -> {
            h.assertValueEqual(handler(h, receiver, Direction.UP).getFluidInTank(0).getAmount(), 0,
                "unpowered lower port does not eject automatically");
            h.assertValueEqual(top.drain(200, FluidAction.EXECUTE).getAmount(), 200,
                "unpowered roof remains available for external extraction");
            var control = tank.position(tank.variant.redstone()).relative(tank.facing.getClockWise());
            level.setBlockAndUpdate(control, Blocks.REDSTONE_BLOCK.defaultBlockState());
            h.runAfterDelay(3, () -> {
                int received = handler(h, receiver, Direction.UP).getFluidInTank(0).getAmount();
                h.assertTrue(received > 0 && received <= 3_000, "powered bottom ejects at the IE bucket rate");
                h.assertValueEqual(top.getFluidInTank(0).getAmount() + received, 6_800,
                    "ejection conserves fluid without depressing external capability");
                level.setBlockAndUpdate(control, Blocks.AIR.defaultBlockState());
                h.runAfterDelay(3, () -> {
                    h.assertValueEqual(handler(h, receiver, Direction.UP).getFluidInTank(0).getAmount(), received,
                        "loss of redstone stops automatic ejection");
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void industrial_tank_roof_is_a_real_ie_pump_intake(GameTestHelper h) {
        Assembly tank = build(h, Variant.SMALL, Direction.NORTH, false);
        var level = h.getLevel();
        BlockPos roof = tank.top();
        BlockPos pumpPos = roof.above();
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        var pumpStack = new ItemStack(ieBlock("fluid_pump"));
        player.setItemInHand(InteractionHand.MAIN_HAND, pumpStack);
        var placement = new BlockPlaceContext(new UseOnContext(player, InteractionHand.MAIN_HAND, hit(roof, Direction.UP)));
        h.assertTrue(((BlockItem)pumpStack.getItem()).place(placement).consumesAction(),
            "IE pump block item places directly on the roof");
        h.assertTrue(level.getBlockEntity(pumpPos) instanceof FluidPumpBlockEntity pump && !pump.isDummy(),
            "native pump's base directly touches the top port");
        h.assertTrue(level.getBlockEntity(pumpPos.above()) instanceof FluidPumpBlockEntity dummy && dummy.isDummy(),
            "native pump's second block was placed by its own block item");

        // Configure the east exhaust with the actual hammer handler.
        for (int i = 0; i < 2; i++) {
            hammer(player, pumpPos, Direction.EAST);
        }
        var pump = (FluidPumpBlockEntity)level.getBlockEntity(pumpPos);
        h.assertTrue(pump.getSideConfig(Direction.DOWN).name().equals("INPUT")
            && pump.getSideConfig(Direction.EAST).name().equals("OUTPUT"),
            "IE pump is configured for down intake and east exhaust");
        BlockPos firstPipe = pumpPos.east();
        BlockPos secondPipe = firstPipe.east();
        BlockPos receiver = secondPipe.below();
        level.setBlockAndUpdate(receiver, ieBlock("wooden_barrel").defaultBlockState());
        level.setBlockAndUpdate(secondPipe, ieBlock("fluid_pipe").defaultBlockState());
        level.setBlockAndUpdate(firstPipe, ieBlock("fluid_pipe").defaultBlockState());
        IFluidHandler roofFluid = handler(h, roof, Direction.UP);
        roofFluid.fill(new FluidStack(Fluids.WATER, 4_000), FluidAction.EXECUTE);
        level.setBlockAndUpdate(pumpPos.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        h.runAfterDelay(10, () -> {
            int output = handler(h, receiver, Direction.UP).getFluidInTank(0).getAmount();
            h.assertTrue(output > 0, "the powered IE pump tick extracts and delivers water");
            h.assertValueEqual(output + roofFluid.getFluidInTank(0).getAmount(), 4_000,
                "the real pump moves exactly the water removed from the roof");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void industrial_tank_v2_heavy_disassembly_restores_materials(GameTestHelper h) {
        Assembly tank = build(h, Variant.HEAVY, Direction.SOUTH, false);
        var template = MultiblockHandler.getByUniqueName(Variant.HEAVY.templateId());
        h.assertTrue(template != null, "Heavy V2 is registered");
        template.disassemble(h.getLevel(), tank.origin(), false, tank.facing());
        for (var cell : template.getStructure(h.getLevel())) {
            var actual = h.getLevel().getBlockState(tank.position(cell.pos()));
            h.assertTrue(actual.getBlock() == cell.state().getBlock(), "original material restored once");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void industrial_tank_v2_small_north_ports_and_states(GameTestHelper h) {
        checkRotationAndRestoration(h, Variant.SMALL, Direction.NORTH);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void industrial_tank_v2_small_east_ports_and_states(GameTestHelper h) {
        checkRotationAndRestoration(h, Variant.SMALL, Direction.EAST);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void industrial_tank_v2_small_south_ports_and_states(GameTestHelper h) {
        checkRotationAndRestoration(h, Variant.SMALL, Direction.SOUTH);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void industrial_tank_v2_small_west_ports_and_states(GameTestHelper h) {
        checkRotationAndRestoration(h, Variant.SMALL, Direction.WEST);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void industrial_tank_v2_large_north_ports_and_states(GameTestHelper h) {
        checkRotationAndRestoration(h, Variant.LARGE, Direction.NORTH);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void industrial_tank_v2_large_east_ports_and_states(GameTestHelper h) {
        checkRotationAndRestoration(h, Variant.LARGE, Direction.EAST);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void industrial_tank_v2_large_south_ports_and_states(GameTestHelper h) {
        checkRotationAndRestoration(h, Variant.LARGE, Direction.SOUTH);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void industrial_tank_v2_large_west_ports_and_states(GameTestHelper h) {
        checkRotationAndRestoration(h, Variant.LARGE, Direction.WEST);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void industrial_tank_v2_heavy_north_ports_and_states(GameTestHelper h) {
        checkRotationAndRestoration(h, Variant.HEAVY, Direction.NORTH);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void industrial_tank_v2_heavy_east_ports_and_states(GameTestHelper h) {
        checkRotationAndRestoration(h, Variant.HEAVY, Direction.EAST);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void industrial_tank_v2_heavy_south_ports_and_states(GameTestHelper h) {
        checkRotationAndRestoration(h, Variant.HEAVY, Direction.SOUTH);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void industrial_tank_v2_heavy_west_ports_and_states(GameTestHelper h) {
        checkRotationAndRestoration(h, Variant.HEAVY, Direction.WEST);
        h.succeed();
    }

    private static void checkRotationAndRestoration(GameTestHelper h, Variant variant, Direction facing) {
        Assembly tank = build(h, variant, facing, false);
        var level = h.getLevel();
        for (var side : new Direction[]{Direction.DOWN, Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
            var port = handler(h, tank.bottom(), side);
            h.assertValueEqual(port.getTankCapacity(0), variant.capacity, "manifold face capacity");
            h.assertValueEqual(port.fill(new FluidStack(Fluids.WATER, 100), FluidAction.EXECUTE), 100,
                "each external manifold face accepts fluid");
        }
        h.assertValueEqual(handler(h, tank.top(), Direction.UP).getFluidInTank(0).getAmount(), 500,
            "all five faces share the roof tank");
        h.assertTrue(level.getCapability(Capabilities.FluidHandler.BLOCK, tank.bottom(), Direction.UP) == null,
            "manifold internal face remains closed");
        var template = MultiblockHandler.getByUniqueName(variant.templateId());
        template.disassemble(level, tank.origin(), false, facing);
        for (var entry : tank.originals().entrySet()) {
            h.assertTrue(level.getBlockState(entry.getKey()) == entry.getValue(),
                "exact original block state restored at " + entry.getKey());
        }
    }

    @GameTest(template = "empty")
    public static void industrial_tank_v36_registrations_are_not_formable(GameTestHelper h) {
        for (var variant : Variant.values()) {
            var template = MultiblockHandler.getByUniqueName(variant.legacyTemplateId());
            h.assertTrue(template != null, "legacy registration remains available");
            var id = ResourceLocation.fromNamespaceAndPath(EngineersDecorReforged.MOD_ID, variant.id);
            h.assertTrue(BuiltInRegistries.BLOCK.containsKey(id), "legacy formed block remains registered");
            h.assertTrue(template.getStructure(h.getLevel()).stream().anyMatch(
                cell -> cell.pos().equals(variant.legacyBottom())), "legacy master remains at y1");
            h.assertTrue(!template.createStructure(h.getLevel(), h.absolutePos(new BlockPos(1, 1, 1)),
                Direction.NORTH, null), "legacy template cannot form new tanks");
        }
        h.succeed();
    }

    private static void checkPorts(GameTestHelper h, Assembly tank) {
        var level = h.getLevel();
        IFluidHandler top = handler(h, tank.top(), Direction.UP);
        IFluidHandler bottom = handler(h, tank.bottom(), Direction.DOWN);
        h.assertValueEqual(top.getTankCapacity(0), tank.variant.capacity, "formed variant has the approved capacity");
        h.assertTrue(level.getCapability(Capabilities.FluidHandler.BLOCK, tank.top(), Direction.DOWN) == null,
            "roof exposes a port upwards only");
        h.assertTrue(level.getCapability(Capabilities.FluidHandler.BLOCK, tank.bottom(), Direction.UP) == null,
            "internal manifold face is not a port");
        h.assertTrue(level.getCapability(Capabilities.FluidHandler.BLOCK, tank.position(tank.variant.redstone()), Direction.UP) == null,
            "redstone hatch is not a fluid port");
        var fluid = new FluidStack(Fluids.WATER, tank.variant.capacity + 1);
        h.assertValueEqual(top.fill(fluid, FluidAction.SIMULATE), tank.variant.capacity, "simulate clamps at capacity");
        h.assertValueEqual(bottom.getFluidInTank(0).getAmount(), 0, "simulation does not change shared storage");
        h.assertValueEqual(top.fill(fluid, FluidAction.EXECUTE), tank.variant.capacity, "roof fills the shared tank");
        h.assertValueEqual(bottom.drain(2_000, FluidAction.EXECUTE).getAmount(), 2_000, "lower port drains the same fluid");
        h.assertValueEqual(bottom.fill(new FluidStack(Fluids.WATER, 1_000), FluidAction.EXECUTE), 1_000,
            "bottom is also an inlet");
        h.assertValueEqual(top.drain(1_000, FluidAction.EXECUTE).getAmount(), 1_000, "roof is also an outlet");
    }

    private static Assembly build(GameTestHelper h, Variant variant, Direction facing, boolean negative) {
        var level = h.getLevel();
        var origin = h.absolutePos(new BlockPos(facing == Direction.EAST || facing == Direction.SOUTH ? 6 : 1, 1,
            facing == Direction.WEST || facing == Direction.SOUTH ? 6 : 1));
        var assembly = new Assembly(origin, variant, facing, new java.util.LinkedHashMap<>());
        var template = MultiblockHandler.getByUniqueName(variant.templateId());
        h.assertTrue(template != null, "variant registered with the real IE hammer");
        for (var cell : template.getStructure(level)) {
            boolean foot = cell.pos().getY() == 0
                && (cell.pos().getX() == 0 || cell.pos().getX() == variant.width - 1)
                && (cell.pos().getZ() == 0 || cell.pos().getZ() == variant.width - 1);
            h.assertTrue(cell.state().is(ieBlock(foot ? "treated_fence" : "sheetmetal_steel")),
                "each construction cell has its specified IE block");
            level.setBlockAndUpdate(assembly.position(cell.pos()), cell.state());
        }
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        var trigger = assembly.position(variant.trigger());
        player.setPos(Vec3.atCenterOf(trigger.relative(facing.getOpposite(), 2)));
        if (negative) {
            var top = assembly.top();
            level.setBlockAndUpdate(top, ieBlock("sheetmetal_iron").defaultBlockState());
            hammer(player, trigger, facing.getOpposite());
            h.assertTrue(level.getBlockState(trigger).is(ieBlock("sheetmetal_steel")),
                "a wrong roof block cannot form any tank variant");
            level.setBlockAndUpdate(top, ieBlock("sheetmetal_steel").defaultBlockState());
        }
        var hollow = assembly.position(new BlockPos(variant.width / 2, 1, variant.width / 2));
        level.setBlockAndUpdate(hollow, Blocks.STONE.defaultBlockState());
        hammer(player, trigger, facing.getOpposite());
        h.assertTrue(level.getBlockState(trigger).is(ieBlock("sheetmetal_steel")), "blocked core rejects formation");
        level.setBlockAndUpdate(hollow, Blocks.AIR.defaultBlockState());
        for (var cell : template.getStructure(level)) {
            var pos = assembly.position(cell.pos());
            assembly.originals().put(pos, level.getBlockState(pos));
        }
        h.assertTrue(hammer(player, trigger, facing.getOpposite()), "native hammer accepts the complete hollow shell");
        Block expected = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(EngineersDecorReforged.MOD_ID, variant.formedId()));
        for (var cell : template.getStructure(level)) {
            var state = level.getBlockState(assembly.position(cell.pos()));
            h.assertTrue(state.is(expected), "no substitution by another size or the vanilla IE tank");
            h.assertValueEqual(state.getValue(IEProperties.FACING_HORIZONTAL), facing, "formed facing matches the rotation");
        }
        h.assertTrue(level.getBlockState(assembly.bottom().below()).isAir(), "the volume directly below the manifold is open");
        return assembly;
    }

    private static boolean hammer(Player player, BlockPos position, Direction side) {
        var stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("immersiveengineering", "hammer")));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return stack.onItemUseFirst(new UseOnContext(player, InteractionHand.MAIN_HAND, hit(position, side))).consumesAction();
    }

    private static BlockHitResult hit(BlockPos position, Direction side) {
        return new BlockHitResult(Vec3.atCenterOf(position).add(Vec3.atLowerCornerOf(side.getNormal()).scale(0.5)),
            side, position, false);
    }

    private static Block ieBlock(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("immersiveengineering", id));
    }

    private static IFluidHandler handler(GameTestHelper h, BlockPos position, Direction side) {
        var handler = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, position, side);
        h.assertTrue(handler != null, "sided fluid capability at " + position + " " + side);
        return handler;
    }

    private record Assembly(BlockPos origin, Variant variant, Direction facing,
            java.util.Map<BlockPos, net.minecraft.world.level.block.state.BlockState> originals) {
        BlockPos position(BlockPos local) {
            return TemplateMultiblock.withSettingsAndOffset(origin, local, false, facing);
        }

        BlockPos top() {
            return position(variant.top());
        }

        BlockPos bottom() {
            return position(variant.bottom());
        }
    }
}
