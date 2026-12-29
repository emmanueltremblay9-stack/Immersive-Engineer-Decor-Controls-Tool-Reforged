package com.oblixorprime.engineersdecorreforged.tank;

import blusunrize.immersiveengineering.api.multiblocks.blocks.component.IServerTickableComponent;
import blusunrize.immersiveengineering.common.blocks.multiblocks.logic.interfaces.MBMemorizeStructure;
import net.minecraft.world.level.block.state.BlockState;
import blusunrize.immersiveengineering.api.multiblocks.blocks.component.RedstoneControl.RSState;
import blusunrize.immersiveengineering.api.multiblocks.blocks.env.IInitialMultiblockContext;
import blusunrize.immersiveengineering.api.multiblocks.blocks.env.IMultiblockContext;
import blusunrize.immersiveengineering.api.multiblocks.blocks.logic.IMultiblockLogic;
import blusunrize.immersiveengineering.api.multiblocks.blocks.logic.IMultiblockState;
import blusunrize.immersiveengineering.api.multiblocks.blocks.util.RelativeBlockFace;
import blusunrize.immersiveengineering.api.multiblocks.blocks.util.ShapeType;
import com.google.gson.JsonParser;
import com.oblixorprime.engineersdecorreforged.EngineersDecorReforged;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

final class IndustrialTankLogic implements IMultiblockLogic<IndustrialTankLogic.State>,
        IServerTickableComponent<IndustrialTankLogic.State>, MBMemorizeStructure<IndustrialTankLogic.State> {
    private final IndustrialTanks.Variant variant;
    private final Map<BlockPos, VoxelShape> shapes;
    private final boolean legacy;

    private BlockPos bottom() { return legacy ? variant.legacyBottom() : variant.bottom(); }

    IndustrialTankLogic(IndustrialTanks.Variant variant, boolean legacy) {
        this.variant = variant;
        this.legacy = legacy;
        this.shapes = loadShapes(variant, legacy);
    }

    static Block steelSheetmetal() {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("immersiveengineering", "sheetmetal_steel"));
    }

    @Override
    public State createInitialState(IInitialMultiblockContext<State> context) {
        return new State(variant, bottom(), context);
    }

    @Override
    public Function<BlockPos, VoxelShape> shapeGetter(ShapeType type) {
        return position -> shapes.getOrDefault(position, Shapes.empty());
    }

    @Override
    public void registerCapabilities(CapabilityRegistrar<State> registrar) {
        registrar.register(Capabilities.FluidHandler.BLOCK, (state, position) -> {
            var side = position.side();
            if (variant.top().equals(position.posInMultiblock()) && (side == RelativeBlockFace.UP || side == null)) {
                return state.tank;
            }
            if (bottom().equals(position.posInMultiblock()) && side != RelativeBlockFace.UP) {
                return state.tank;
            }
            return null;
        });
    }

    @Override
    public void tickServer(IMultiblockContext<State> context) {
        var state = context.getState();
        if (state.tank.isEmpty() || !state.redstone.isEnabled(context)) {
            return;
        }
        for (var neighbor : state.bottomNeighbors.values()) {
            IFluidHandler handler = neighbor.get();
            if (handler == null || handler == state.tank) {
                continue;
            }
            var available = state.tank.drain(FluidType.BUCKET_VOLUME, FluidAction.SIMULATE);
            if (available.isEmpty()) {
                break;
            }
            int accepted = handler.fill(available, FluidAction.EXECUTE);
            state.tank.drain(accepted, FluidAction.EXECUTE);
        }
    }

    private static Map<BlockPos, VoxelShape> loadShapes(IndustrialTanks.Variant variant, boolean legacy) {
        String name = "/assets/" + EngineersDecorReforged.MOD_ID
            + "/industrial_tanks/" + (legacy ? variant.id : variant.formedId()) + "_shapes.json";
        try (var input = IndustrialTankLogic.class.getResourceAsStream(name)) {
            if (input == null) {
                throw new IllegalStateException("Missing tank shapes: " + name);
            }
            var cells = JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonArray();
            var result = new java.util.HashMap<BlockPos, VoxelShape>();
            for (var cellElement : cells) {
                var cell = cellElement.getAsJsonObject();
                var position = cell.getAsJsonArray("pos");
                VoxelShape shape = Shapes.empty();
                for (var boxElement : cell.getAsJsonArray("boxes")) {
                    var box = boxElement.getAsJsonArray();
                    shape = Shapes.or(shape, Shapes.box(box.get(0).getAsDouble(), box.get(1).getAsDouble(),
                        box.get(2).getAsDouble(), box.get(3).getAsDouble(),
                        box.get(4).getAsDouble(), box.get(5).getAsDouble()));
                }
                result.put(new BlockPos(position.get(0).getAsInt(), position.get(1).getAsInt(),
                    position.get(2).getAsInt()), shape.optimize());
            }
            return Map.copyOf(result);
        } catch (IOException error) {
            throw new IllegalStateException("Could not read tank shapes: " + name, error);
        }
    }

    @Override
    public void setMemorizedBlockState(State state, BlockPos pos, BlockState blockState) {
        state.memo.put(pos, blockState);
    }

    @Override
    public BlockState getMemorizedBlockState(State state, BlockPos pos) {
        return state.memo.get(pos);
    }

    static final class State implements IMultiblockState {
        final RSState redstone = RSState.disabledByDefault();
        final FluidTank tank;
        final MBMemorizeStructure.StructureMemo memo = new MBMemorizeStructure.StructureMemo();
        final Map<RelativeBlockFace, Supplier<IFluidHandler>> bottomNeighbors = new EnumMap<>(RelativeBlockFace.class);

        State(IndustrialTanks.Variant variant, BlockPos bottom, IInitialMultiblockContext<State> context) {
            this.tank = new FluidTank(variant.capacity) {
                @Override
                protected void onContentsChanged() {
                    context.getMarkDirtyRunnable().run();
                    context.getSyncRunnable().run();
                }
            };
            for (var face : RelativeBlockFace.values()) {
                if (face != RelativeBlockFace.UP) {
                    bottomNeighbors.put(face, context.getCapabilityAt(Capabilities.FluidHandler.BLOCK,
                        face.offsetRelative(bottom, 1), face.getOpposite()));
                }
            }
        }

        @Override
        public void writeSaveNBT(CompoundTag tag, HolderLookup.Provider registries) {
            tag.put("fluid", tank.writeToNBT(registries, new CompoundTag()));
            memo.writeSaveNBT(tag, registries);
        }

        @Override
        public void readSaveNBT(CompoundTag tag, HolderLookup.Provider registries) {
            tank.readFromNBT(registries, tag.getCompound("fluid"));
            memo.clear();
            memo.readSaveNBT(tag, registries);
        }

        @Override
        public void writeSyncNBT(CompoundTag tag, HolderLookup.Provider registries) {
            writeSaveNBT(tag, registries);
        }

        @Override
        public void readSyncNBT(CompoundTag tag, HolderLookup.Provider registries) {
            readSaveNBT(tag, registries);
        }
    }
}
