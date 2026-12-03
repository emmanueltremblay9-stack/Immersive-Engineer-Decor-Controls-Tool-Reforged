package com.oblixorprime.engineersdecorreforged.block;

import com.mojang.serialization.MapCodec;
import com.oblixorprime.engineersdecorreforged.ModBlockEntities;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** One C03 connector connects one selected lane, never all nine. */
public final class MicroMachineConnectorBlock extends BaseEntityBlock implements NativeFluidloggedBlock {
   public static final MapCodec<MicroMachineConnectorBlock> CODEC = simpleCodec(MicroMachineConnectorBlock::new);
   public static final DirectionProperty FACING = BlockStateProperties.FACING;
   public static final IntegerProperty CHANNEL = IntegerProperty.create("channel", 0, MicroConduitChannels.COUNT - 1);

   public MicroMachineConnectorBlock(Properties properties) {
      super(properties);
      registerDefaultState(NativeFluidloggedBlock.dry(defaultBlockState())
         .setValue(FACING, Direction.EAST).setValue(CHANNEL, 4));
   }

   @Override
   protected MapCodec<? extends BaseEntityBlock> codec() {
      return CODEC;
   }

   @Override
   protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
      super.createBlockStateDefinition(builder);
      builder.add(FACING, CHANNEL, BlockStateProperties.WATERLOGGED, FLUID_CELL);
   }

   @Override
   public BlockState getStateForPlacement(BlockPlaceContext context) {
      // FACING points from the terminal toward the adjacent machine or IE energy connector.
      BlockState placed = defaultBlockState().setValue(FACING, context.getClickedFace().getOpposite());
      return NativeFluidloggedBlock.placement(placed, context);
   }

   @Override
   protected FluidState getFluidState(BlockState state) {
      return NativeFluidloggedBlock.fluidState(state);
   }

   @Override
   protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor,
         LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      NativeFluidloggedBlock.schedule(state, level, pos);
      return super.updateShape(state, side, neighbor, level, pos, neighborPos);
   }

   @Override
   public boolean canPlaceLiquid(@Nullable Player player, BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
      return NativeFluidloggedBlock.super.canPlaceLiquid(player, level, pos, state, fluid);
   }

   @Override
   public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
      return NativeFluidloggedBlock.super.placeLiquid(level, pos, state, fluid);
   }

   @Override
   public ItemStack pickupBlock(@Nullable Player player, LevelAccessor level, BlockPos pos, BlockState state) {
      return NativeFluidloggedBlock.super.pickupBlock(player, level, pos, state);
   }

   @Override
   public Optional<SoundEvent> getPickupSound(BlockState state) {
      return NativeFluidloggedBlock.super.getPickupSound(state);
   }

   @Nullable
   @Override
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new MicroConnectorBlockEntity(pos, state);
   }

   @Nullable
   @Override
   public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
      return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.MICRO_CONNECTOR.get(),
         MicroConnectorBlockEntity::serverTick);
   }

   @Override
   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return MicroConnectorGeometry.connectorShape(level, pos, state);
   }

   @Override
   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return getShape(state, level, pos, context);
   }

   @Override
   public RenderShape getRenderShape(BlockState state) {
      return RenderShape.MODEL;
   }

   @Override
   protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
         Player player, InteractionHand hand, BlockHitResult hit) {
      if (stack.getItem() instanceof BucketItem) {
         return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
      }
      return super.useItemOn(stack, state, level, pos, player, hand, hit);
   }

   @Override
   protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
      if (!level.isClientSide) {
         if (player.isShiftKeyDown()) {
            if (level.getBlockEntity(pos) instanceof MicroConnectorBlockEntity entity) {
               entity.toggleSource();
               player.displayClientMessage(Component.literal("LV connector: " + (entity.isSource() ? "SOURCE" : "SINK")), true);
            }
         } else {
            int ch = (state.getValue(CHANNEL) + 1) % MicroConduitChannels.COUNT;
            level.setBlock(pos, state.setValue(CHANNEL, ch), net.minecraft.world.level.block.Block.UPDATE_ALL);
            player.displayClientMessage(Component.literal("LV channel " + (ch + 1) + " / " + MicroConduitChannels.COUNT), true);
         }
      }
      return InteractionResult.SUCCESS;
   }
}
