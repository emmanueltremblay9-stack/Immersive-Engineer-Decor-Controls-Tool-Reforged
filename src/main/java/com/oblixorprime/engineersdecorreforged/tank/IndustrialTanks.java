package com.oblixorprime.engineersdecorreforged.tank;

import blusunrize.immersiveengineering.api.multiblocks.MultiblockHandler;
import blusunrize.immersiveengineering.api.multiblocks.blocks.MultiblockRegistration;
import blusunrize.immersiveengineering.api.multiblocks.blocks.MultiblockRegistrationBuilder;
import blusunrize.immersiveengineering.api.multiblocks.blocks.component.RedstoneControl;
import blusunrize.immersiveengineering.api.utils.DirectionUtils;
import blusunrize.immersiveengineering.common.blocks.multiblocks.IETemplateMultiblock;
import com.oblixorprime.engineersdecorreforged.EngineersDecorReforged;
import com.oblixorprime.engineersdecorreforged.ModBlockEntities;
import com.oblixorprime.engineersdecorreforged.ModBlocks;
import com.oblixorprime.engineersdecorreforged.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;

public final class IndustrialTanks {
    public enum Variant {
        SMALL("small_industrial_tank", 3, 5, 1_024_000),
        LARGE("large_industrial_tank", 3, 7, 2_048_000),
        HEAVY("heavy_industrial_tank", 5, 8, 8_192_000);

        public final String id;
        public final int width;
        public final int height;
        public final int capacity;

        Variant(String id, int width, int height, int capacity) {
            this.id = id;
            this.width = width;
            this.height = height;
            this.capacity = capacity;
        }

        public BlockPos size() {
            return new BlockPos(width, height, width);
        }

        public BlockPos bottom() {
            return new BlockPos(width / 2, 1, width / 2);
        }

        public BlockPos top() {
            return new BlockPos(width / 2, height - 1, width / 2);
        }

        public BlockPos redstone() {
            return new BlockPos(width - 1, 2, width / 2);
        }

        public BlockPos trigger() {
            return new BlockPos(width / 2, 2, width - 1);
        }

        public ResourceLocation templateId() {
            return id("multiblocks/" + id);
        }
    }

    private IndustrialTanks() {}

    public static void init(IEventBus bus) {
        // Check the taller template first on their shared footprint.
        register(bus, Variant.HEAVY);
        register(bus, Variant.LARGE);
        register(bus, Variant.SMALL);
    }

    public static boolean isTank(String id) {
        for (Variant variant : Variant.values()) {
            if (variant.id.equals(id)) {
                return true;
            }
        }
        return false;
    }

    static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(EngineersDecorReforged.MOD_ID, path);
    }

    private static void register(IEventBus bus, Variant variant) {
        TankTemplate[] template = new TankTemplate[1];
        var registration = new Builder(new IndustrialTankLogic(variant), id(variant.id))
            .notMirrored()
            .redstoneAware()
            .selfWrappingComponent(new RedstoneControl<>(state -> state.redstone, false, variant.redstone()))
            .defaultBEs(ModBlockEntities.BLOCK_ENTITY_TYPES)
            .defaultBlock(ModBlocks::register, ModItems::registerItem,
                BlockBehaviour.Properties.of().sound(SoundType.METAL).strength(3.0F, 10.0F)
                    .requiresCorrectToolForDrops().noOcclusion())
            .structure(() -> template[0])
            .build(bind -> bind.accept(bus));
        template[0] = new TankTemplate(variant, registration);
        MultiblockHandler.registerMultiblock(template[0]);
    }

    private static final class Builder extends MultiblockRegistrationBuilder<IndustrialTankLogic.State, Builder> {
        Builder(IndustrialTankLogic logic, ResourceLocation id) {
            super(logic, id);
        }

        @Override
        protected Builder self() {
            return this;
        }
    }

    private static final class TankTemplate extends IETemplateMultiblock {
        private final Variant variant;

        TankTemplate(Variant variant, MultiblockRegistration<?> registration) {
            super(variant.templateId(), variant.bottom(), variant.trigger(), variant.size(), registration);
            this.variant = variant;
        }

        @Override
        public boolean canBeMirrored() {
            return false;
        }

        @Override
        public float getManualScale() {
            return 64.0F / variant.height;
        }

        @Override
        public boolean createStructure(Level level, BlockPos clicked, Direction side, Player player) {
            var rotation = DirectionUtils.getRotationBetweenFacings(Direction.NORTH, side.getOpposite());
            if (rotation == null) {
                return false;
            }
            BlockPos origin = clicked.subtract(getAbsoluteOffset(variant.trigger(), Mirror.NONE, rotation));
            // A partially loaded structure must never force a chunk load or form a smaller tank.
            for (var part : getStructure(level)) {
                var position = withSettingsAndOffset(origin, part.pos(), Mirror.NONE, rotation);
                if (!level.isLoaded(position) || (player != null && !level.mayInteract(player, position))) {
                    return false;
                }
            }
            // Do not form Small inside an incomplete Large construction. Pipes and pumps on
            // a finished roof are allowed because only construction sheetmetal is checked.
            if (variant == Variant.SMALL) {
                for (int x = 0; x < variant.width; x++) {
                    for (int z = 0; z < variant.width; z++) {
                        for (int y = variant.height; y < Variant.LARGE.height; y++) {
                            var above = withSettingsAndOffset(origin, new BlockPos(x, y, z), Mirror.NONE, rotation);
                            if (!level.isLoaded(above) || level.getBlockState(above).is(IndustrialTankLogic.steelSheetmetal())) {
                                return false;
                            }
                        }
                    }
                }
            }
            return super.createStructure(level, clicked, side, player);
        }
    }
}
