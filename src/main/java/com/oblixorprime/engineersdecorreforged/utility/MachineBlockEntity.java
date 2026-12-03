package com.oblixorprime.engineersdecorreforged.utility;

import blusunrize.immersiveengineering.api.utils.ItemUtils;
import com.oblixorprime.engineersdecorreforged.ModBlockEntities;
import com.oblixorprime.engineersdecorreforged.ModBlocks;
import com.oblixorprime.engineersdecorreforged.menu.LabeledCrateMenu;
import com.oblixorprime.engineersdecorreforged.menu.MachineMenu;
import com.oblixorprime.engineersdecorreforged.compat.TfcMilkingCompat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage;
import net.neoforged.neoforge.capabilities.Capabilities.FluidHandler;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import net.minecraft.world.Containers;

import net.neoforged.neoforge.capabilities.Capabilities.ItemHandler;

import net.neoforged.neoforge.items.wrapper.InvWrapper;

import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;

public class MachineBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
   private static final int SLOT_COUNT = 27;
   private static final String IE_NAMESPACE = "immersiveengineering";
   private static final TagKey<Item> IE_HAMMERS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("immersiveengineering", "tools/hammers"));
   private static final ResourceLocation IE_FURNACE_HEATER = ResourceLocation.fromNamespaceAndPath("immersiveengineering", "furnace_heater");
   private static final int BUCKET_AMOUNT = 1000;
   private static final int BARREL_CAPACITY = 32000;
   private boolean milkingTransactionActive;
   private MilkingState milkingState = MilkingState.empty();
   // Bounded refusal cache, separate from native recovery and never persisted.
   private final java.util.LinkedHashMap<java.util.UUID, Integer> milkingRetries = new java.util.LinkedHashMap<>();
   private int lastMilkingAttemptId = -1;
   private final ContainerData milkingDataAccess = new ContainerData() {
      public int get(int index) { return MachineBlockEntity.this.milkingState.field(index); }
      public void set(int index, int value) { } // server observation, never a client command
      public int getCount() { return MilkingState.FIELD_COUNT; }
   };
   private boolean labeledCrateDropHandled;
   private boolean labeledCratePlayerBreakPending;
   private ItemEnchantments labeledCrateItemEnchantments = ItemEnchantments.EMPTY;
   private static final int FUNNEL_CAPACITY = 3000;
   private static final int FUNNEL_TRANSFER = 250;
   private static final int SOLAR_CAPACITY = 64000;
   private static final int SOLAR_ITEM_TRANSFER = 256;
   private static final Direction[] SOLAR_OUTPUT_DIRECTIONS = new Direction[]{
      Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
   };
   private static final int METAL_TABLE_HAMMER = 0;
   private static final int METAL_TABLE_GRID_FIRST = 1;
   private static final int METAL_TABLE_GRID_END = 10;
   private static final int METAL_TABLE_OUTPUT = 10;
   private static final int LAB_INPUT = 0;
   private static final int LAB_FUEL = 1;
   private static final int LAB_OUTPUT = 2;
   private static final int LAB_INPUT_FIFO_0 = 3;
   private static final int LAB_INPUT_FIFO_1 = 4;
   private static final int LAB_FUEL_FIFO_0 = 5;
   private static final int LAB_FUEL_FIFO_1 = 6;
   private static final int LAB_OUTPUT_FIFO_0 = 7;
   private static final int LAB_OUTPUT_FIFO_1 = 8;
   private static final int LAB_AUX_0 = 9;
   private static final int LAB_AUX_1 = 10;
   private static final int LAB_ENERGY_SYNC_FIELD = 8;
   private static final int ELECTRIC_INPUT = 0;
   private static final int ELECTRIC_AUX = 1;
   private static final int ELECTRIC_OUTPUT = 2;
   private static final int ELECTRIC_INPUT_FIFO_0 = 3;
   private static final int ELECTRIC_INPUT_FIFO_1 = 4;
   private static final int ELECTRIC_OUTPUT_FIFO_0 = 5;
   private static final int ELECTRIC_OUTPUT_FIFO_1 = 6;
   private static final int DROPPER_INPUT_SLOTS = 12;
   private static final int DROPPER_FILTER_FIRST = 12;
   private static final int DROPPER_FILTER_SLOTS = 3;
   private static final int WASTE_BURN_SLOT = 15;
   private static final int HOPPER_MAX_TRANSFER_COUNT = 32;
   private static final int HOPPER_MAX_COLLECTION_RANGE = 4;
   private static final int HOPPER_PERIOD_OFFSET = 10;
   private static final int LOGIC_NOT_INVERTED = 0;
   private static final int LOGIC_INVERTED = 1;
   private static final int LOGIC_CONTINUOUS = 2;
   private static final int LOGIC_IGNORE_EXT = 4;
   private static final int TRIGGER_LOGIC_MASK = LOGIC_INVERTED | LOGIC_CONTINUOUS | LOGIC_IGNORE_EXT;
   private static final int DROPPER_MAX_DROP_COUNT = 32;
   private static final int DROPPER_PERIOD_OFFSET = 10;
   private static final int DROPPER_LOGIC_FILTER_ANDGATE = 1;
   private static final int DROPPER_LOGIC_EXTERN_ANDGATE = 2;
   private static final int DROPPER_LOGIC_CONTINUOUS = 16;
   private static final int DROPPER_LOGIC_IGNORE_EXT = 32;
   private static final int DROPPER_LOGIC_MASK = DROPPER_LOGIC_FILTER_ANDGATE | DROPPER_LOGIC_EXTERN_ANDGATE | DROPPER_LOGIC_CONTINUOUS | DROPPER_LOGIC_IGNORE_EXT;
   private static final int ELECTRIC_MAX_ENERGY = 32000;
   private static final int BLOCK_BREAKER_ENERGY_CAPACITY = 32000;
   private static final int BLOCK_BREAKER_MAX_ENERGY_INPUT_PER_TICK = 256;
   private static final int BLOCK_BREAKER_BASE_ENERGY_COST = 160;
   private static final int BLOCK_BREAKER_ENERGY_COST_PER_HARDNESS = 160;
   public static final int BLOCK_BREAKER_LUBRICANT_CAPACITY = 4000;
   public static final int BLOCK_BREAKER_LUBRICANT_PER_SUCCESS = 10;
   private static final ResourceLocation BLOCK_BREAKER_LUBRICANT_ID = ResourceLocation.fromNamespaceAndPath("immersivepetroleum", "lubricant");
   private static final int ELECTRIC_HEAT_CAPACITY = 200;
   private static final int ELECTRIC_HEAT_INCREMENT = 20;
   private static final int ELECTRIC_ENERGY_PER_TICK = 16;
   private static final int ELECTRIC_FEEDER_ENERGY = 4;
   private static final int ELECTRIC_MAX_ENERGY_PER_TICK = 64;
   private static final int LAB_HEATER_ENERGY_PER_TICK = 8;
   private static final int MINERAL_SMELTER_ENERGY_PER_TICK = 16;
    // Hybrid candidate balance (PR implementation): 50 s mineral heat, 50 s cooling.
    // Do not silently inherit these as owner-approved balancing constants.
    private static final int MINERAL_SMELTER_PROCESS_TICKS = 100;
    private static final int MINERAL_HEAT_TICK_PERIOD = 10;
    private static final int MINERAL_COOL_TICK_PERIOD = 10;
    private static final int MINERAL_MODE_LAVA = 0;
    private static final int MINERAL_MODE_MAGMA = 1;
    private static final int MINERAL_MODE_OBSIDIAN = 2;
    private static final int MINERAL_LAVA_PER_INPUT = 1000;
    private static final TagKey<Item> MINERAL_INPUT_TAG = TagKey.create(Registries.ITEM,
        ResourceLocation.fromNamespaceAndPath("immersive_engineer_decor_controls_tool_reforged", "mineral_smelter_inputs"));
    public static final int FREEZER_PROCESS_TICKS = 180;
    private static final int FREEZER_BATCH_VERSION = 1;
   public static final int FREEZER_WATER_CAPACITY = 2000;
    public static final int FREEZER_STATUS_IDLE = 0;
    public static final int FREEZER_STATUS_READY = 1;
    public static final int FREEZER_STATUS_PROCESSING = 2;
    public static final int FREEZER_STATUS_REDSTONE_PAUSED = 3;
    public static final int FREEZER_STATUS_WAITING_FOR_ENERGY = 4;
    public static final int FREEZER_STATUS_OUTPUT_BLOCKED = 5;
    public static final int FREEZER_STATUS_INVALID_INPUT = 6;
   public static final int FREEZER_REDSTONE_FLAG = 1 << 8;
      private static final int FREEZER_ENERGY_PER_TICK = 8;
  private static final int FREEZER_BUCKET_ENERGY = 1440;
   private static final int BREAKER_STATUS_NO_TARGET = 0;
   private static final int BREAKER_STATUS_REDSTONE_STOP = 1;
   private static final int BREAKER_STATUS_WAITING_FOR_ENERGY = 2;
   private static final int BREAKER_STATUS_OUTPUT_BLOCKED = 3;
   private static final int BREAKER_STATUS_WORKING = 4;
   private static final int BREAKER_STATUS_COOLDOWN = 5;
   private static final int BREAKER_STATUS_UNBREAKABLE = 6;
   private static final int BREAKER_LEGACY_OUTPUT_SLOT_END = 9;
   public static final int LABEL_LINE_COUNT = 2;
   public static final int LABEL_MAX_LINE_LENGTH = 24;
   public static final int LABEL_MAX_UTF16_UNITS = LABEL_MAX_LINE_LENGTH * 2;
   private NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
   // New entities are already single-output. Only explicitly unversioned saved inventories migrate.
   private int treeInventoryVersion = 1;
   private int tickCounter;
   private int fifoTimer;
   private int machineSlotCursor;
   private int progress;
   private int processTimeNeeded;
   private int cooldown;
   private int burnTicks;
   private int fuelBurnTime;
   private int fluidAmount;
   private boolean freezerFluidProcess;
   private ItemStack freezerBatchInput = ItemStack.EMPTY;
   private int energy;
   private int blockBreakerStatus;
   private int blockBreakerHardnessBits;
   private int blockBreakerPendingItemCount;
   private int blockBreakerEnergyInputTick = Integer.MIN_VALUE;
   private int blockBreakerEnergyInputThisTick;
   private BlockState blockBreakerCycleTarget;
   private BlockPos blockBreakerCyclePosition;
   private boolean blockBreakerCycleAccelerated;
   private int blockBreakerCycleEnergyCost;
   private Tag unreadableBlockBreakerFluid;
   private String fluidType = "";
   private boolean funnelTransferLocked;
   private int funnelCaptureProgress;
   private BlockPos funnelCaptureSource;
   private BlockState funnelCaptureBlock;
   private FluidStack funnelCaptureFluid = FluidStack.EMPTY;
   private Tag unreadableFunnelFluid;
   private int unreadableFunnelLegacyAmount;
   private String unreadableFunnelLegacyType = "";
   private final FluidTank funnelTank = new FluidTank(FUNNEL_CAPACITY) {
      @Override public int fill(FluidStack stack, FluidAction action) {
         return funnelTransferLocked || unreadableFunnelFluid != null ? 0 : super.fill(stack, action);
      }
      @Override public FluidStack drain(int amount, FluidAction action) {
         return funnelTransferLocked || unreadableFunnelFluid != null ? FluidStack.EMPTY : super.drain(amount, action);
      }
      @Override public FluidStack drain(FluidStack stack, FluidAction action) {
         return funnelTransferLocked || unreadableFunnelFluid != null ? FluidStack.EMPTY : super.drain(stack, action);
      }
      @Override public FluidStack getFluidInTank(int tank) { return tank == 0 ? getFluid().copy() : FluidStack.EMPTY; }
      @Override public int getTankCapacity(int tank) { return tank == 0 ? getCapacity() : 0; }
      @Override public boolean isFluidValid(int tank, FluidStack stack) { return tank == 0 && !stack.isEmpty(); }
      @Override protected void onContentsChanged() { syncFunnelTank(); }
   };

   private final FluidTank blockBreakerLubricantTank = new FluidTank(BLOCK_BREAKER_LUBRICANT_CAPACITY) {
      @Override public boolean isFluidValid(int tank, FluidStack stack) {
         return tank == 0 && MachineBlockEntity.isBlockBreakerLubricant(stack);
      }
      @Override public int fill(FluidStack stack, FluidAction action) {
         return MachineBlockEntity.this.kind() == MachineKind.SMALL_BLOCK_BREAKER
            && MachineBlockEntity.this.unreadableBlockBreakerFluid == null
            && MachineBlockEntity.isBlockBreakerLubricant(stack) ? super.fill(stack, action) : 0;
      }
      @Override public FluidStack drain(int amount, FluidAction action) { return FluidStack.EMPTY; }
      @Override public FluidStack drain(FluidStack stack, FluidAction action) { return FluidStack.EMPTY; }
      @Override protected void onContentsChanged() { MachineBlockEntity.this.setChanged(); }
   };

   private static boolean isBlockBreakerLubricant(FluidStack stack) {
      return !stack.isEmpty() && BLOCK_BREAKER_LUBRICANT_ID.equals(BuiltInRegistries.FLUID.getKey(stack.getFluid()));
   }

   private boolean isBlockBreakerLubricantSide(Direction side) {
      if (side == null || this.kind() != MachineKind.SMALL_BLOCK_BREAKER) return false;
      Direction right = switch (this.facing(this.getBlockState())) {
         case NORTH -> Direction.WEST;
         case EAST -> Direction.NORTH;
         case SOUTH -> Direction.EAST;
         case WEST -> Direction.SOUTH;
         default -> null;
      };
      return side == right;
   }

   private IFluidHandler blockBreakerLubricantHandler(Direction side) {
      return new IFluidHandler() {
         private boolean active() { return MachineBlockEntity.this.isBlockBreakerLubricantSide(side); }
         public int getTanks() { return active() && MachineBlockEntity.this.unreadableBlockBreakerFluid == null ? 1 : 0; }
         public FluidStack getFluidInTank(int tank) {
            return active() && MachineBlockEntity.this.unreadableBlockBreakerFluid == null && tank == 0
               ? MachineBlockEntity.this.blockBreakerLubricantTank.getFluid().copy() : FluidStack.EMPTY;
         }
         public int getTankCapacity(int tank) { return active() && tank == 0 ? BLOCK_BREAKER_LUBRICANT_CAPACITY : 0; }
         public boolean isFluidValid(int tank, FluidStack stack) {
            return active() && MachineBlockEntity.this.unreadableBlockBreakerFluid == null
               && tank == 0 && MachineBlockEntity.isBlockBreakerLubricant(stack);
         }
         public int fill(FluidStack stack, FluidAction action) {
            return active() ? MachineBlockEntity.this.blockBreakerLubricantTank.fill(stack, action) : 0;
         }
         public FluidStack drain(FluidStack stack, FluidAction action) { return FluidStack.EMPTY; }
         public FluidStack drain(int amount, FluidAction action) { return FluidStack.EMPTY; }
      };
   }

   private void syncFunnelTank() {
      this.fluidAmount = this.funnelTank.getFluidAmount();
      this.fluidType = this.typeForFluid(this.funnelTank.getFluid().getFluid());
      this.syncFluidLevel(MachineBlocks.LEVEL_0_3, FUNNEL_CAPACITY);
      this.setChanged();
      this.updateComparator();
   }

   private boolean previousPowered;
   private boolean redstoneUpdated;
   private boolean manualTrigger;
   private boolean manualRedstoneTrigger;
   private int guiSignalFlashTicks;
   private boolean mineralCooling;
   private int mineralMode = MINERAL_MODE_LAVA;
   private int mineralBatchMode = MINERAL_MODE_LAVA;
   // One-stage automatic recipes, with a one-time legacy in-flight job migration.
   private int mineralAutoRecipe = -1; // 0 mineral->magma, 1 magma->lava, 2 top lava->obsidian
   private int mineralInputLava; // Top-inserted ingredient credit, not generated lava.
   private boolean mineralLegacyBatch;
   private int mineralQueuedMode = -1;
   private int mineralModeRevision;
   private int mineralTemperature;
   private int mineralHeatTickRemainder;
   private int mineralStatus;
   private int mineralActualFeRate;
   private boolean mineralBatchActive;
   private ItemStack mineralBatchInput = ItemStack.EMPTY;
   // Adapted from Stefan Wilhelm, EdHopper (MIT), commit a561e61e35ce0367088356967e1ea4cad5c1f27d.
   private boolean hopperPlayerBreakPending;
   private boolean hopperDropHandled;
   private int hopperTickTimer;
   private int hopperCollectionTimer;
   private int hopperRange;
   private int hopperTransferCount = 1;
   private int hopperLogic = 3;
   private int hopperPeriod;
   private int dropperSpeed = 10;
   private int dropperXDeviation;
   private int dropperYDeviation;
   private int dropperNoise;
   private int dropperCount = 1;
   private int dropperLogic = 2;
   private int dropperPeriod;
   private int dropperOpenTimer;
   private int[] dropperFilterMatches = new int[3];
   private int placerLogic = 6;
   private int electricalSpeed = 1;
   private int powerConsumptionField;
   private final String[] labelLines = new String[]{"", ""};
   private final IItemHandler itemHandler = new IItemHandler() {
      public int getSlots() {
         MachineKind kind = MachineBlockEntity.this.kind();
         return kind == null ? 0 : MachineBlockEntity.this.visibleSlotCount(kind);
      }

      public ItemStack getStackInSlot(int slot) {
         return !MachineBlockEntity.this.validAutomationSlot(slot) ? ItemStack.EMPTY : ((ItemStack)MachineBlockEntity.this.items.get(slot)).copy();
      }

      public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
         if (MachineBlockEntity.this.validAutomationSlot(slot) && !stack.isEmpty() && MachineBlockEntity.this.canPlaceItem(slot, stack)) {
            ItemStack existing = (ItemStack)MachineBlockEntity.this.items.get(slot);
            int slotLimit = this.getSlotLimit(slot);
            slotLimit = Math.min(slotLimit, Math.min(stack.getMaxStackSize(), MachineBlockEntity.this.getMaxStackSize(stack)));
            if (!existing.isEmpty()) {
               if (!ItemStack.isSameItemSameComponents(existing, stack)) {
                  return stack;
               }

               slotLimit -= existing.getCount();
            }

            int accepted = Math.min(stack.getCount(), slotLimit);
            if (accepted <= 0) {
               return stack;
            }

            if (!simulate) {
               if (existing.isEmpty()) {
                  MachineBlockEntity.this.items.set(slot, stack.copyWithCount(accepted));
               } else {
                  existing.grow(accepted);
               }

               if (MachineBlockEntity.this.kind() == MachineKind.FACTORY_HOPPER)
                  MachineBlockEntity.this.hopperTickTimer = Math.min(MachineBlockEntity.this.hopperTickTimer, 8);
               MachineBlockEntity.this.setChanged();
               MachineBlockEntity.this.updateComparator();
            }

            return stack.getCount() == accepted ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - accepted);
         } else {
            return stack;
         }
      }

      public ItemStack extractItem(int slot, int amount, boolean simulate) {
         if (MachineBlockEntity.this.canAutomationExtract(slot) && amount > 0) {
            ItemStack existing = (ItemStack)MachineBlockEntity.this.items.get(slot);
            if (existing.isEmpty()) {
               return ItemStack.EMPTY;
            }

            int extracted = Math.min(amount, Math.min(existing.getCount(), existing.getMaxStackSize()));
            ItemStack result = existing.copyWithCount(extracted);
            if (!simulate) {
               existing.shrink(extracted);
               if (existing.isEmpty()) {
                  MachineBlockEntity.this.items.set(slot, ItemStack.EMPTY);
               }

               if (MachineBlockEntity.this.kind() == MachineKind.FACTORY_HOPPER)
                  MachineBlockEntity.this.hopperTickTimer = Math.min(MachineBlockEntity.this.hopperTickTimer, 8);
               MachineBlockEntity.this.setChanged();
               MachineBlockEntity.this.updateComparator();
            }

            return result;
         } else {
            return ItemStack.EMPTY;
         }
      }

      public int getSlotLimit(int slot) {
         if (!MachineBlockEntity.this.validAutomationSlot(slot)) {
            return 0;
         }

         ItemStack existing = (ItemStack)MachineBlockEntity.this.items.get(slot);
         return existing.isEmpty()
            ? MachineBlockEntity.this.getMaxStackSize()
            : Math.min(existing.getMaxStackSize(), MachineBlockEntity.this.getMaxStackSize(existing));
      }

      public boolean isItemValid(int slot, ItemStack stack) {
         return MachineBlockEntity.this.validAutomationSlot(slot) && MachineBlockEntity.this.canPlaceItem(slot, stack);
      }
   };
   private final IItemHandler blockBreakerOutputHandler = new IItemHandler() {
      public int getSlots() {
         return MachineBlockEntity.this.kind() == MachineKind.SMALL_BLOCK_BREAKER ? 1 : 0;
      }

      public ItemStack getStackInSlot(int slot) {
         return slot == 0 && MachineBlockEntity.this.kind() == MachineKind.SMALL_BLOCK_BREAKER
            ? MachineBlockEntity.this.items.get(0).copy()
            : ItemStack.EMPTY;
      }

      public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
         return stack;
      }

      public ItemStack extractItem(int slot, int amount, boolean simulate) {
         return slot == 0 && amount > 0 && MachineBlockEntity.this.kind() == MachineKind.SMALL_BLOCK_BREAKER
            ? MachineBlockEntity.this.extractBlockBreakerOutput(amount, simulate)
            : ItemStack.EMPTY;
      }

      public int getSlotLimit(int slot) {
         return slot == 0 && MachineBlockEntity.this.kind() == MachineKind.SMALL_BLOCK_BREAKER
            ? MachineBlockEntity.this.getMaxStackSize((ItemStack)MachineBlockEntity.this.items.get(0))
            : 0;
      }

      public boolean isItemValid(int slot, ItemStack stack) {
         return false;
      }
   };
   // Face-specific capabilities expose exactly one physical slot on each item port.
   private final IItemHandler mineralTopItems = new IItemHandler() {
      public int getSlots() { return 1; }
      public ItemStack getStackInSlot(int slot) {
         return slot == 0 ? MachineBlockEntity.this.items.get(0).copy() : ItemStack.EMPTY;
      }
      public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
         return slot == 0 ? MachineBlockEntity.this.itemHandler.insertItem(0, stack, simulate) : stack;
      }
      public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
      public int getSlotLimit(int slot) { return slot == 0 ? 64 : 0; }
      public boolean isItemValid(int slot, ItemStack stack) {
         return slot == 0 && MachineBlockEntity.this.canPlaceItem(0, stack);
      }
   };
   private final IItemHandler mineralBottomItems = new IItemHandler() {
      public int getSlots() { return 1; }
      public ItemStack getStackInSlot(int slot) {
         return slot == 0 ? MachineBlockEntity.this.items.get(2).copy() : ItemStack.EMPTY;
      }
      public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return stack; }
      public ItemStack extractItem(int slot, int amount, boolean simulate) {
         return slot == 0 ? MachineBlockEntity.this.extractMineralOutput(amount, simulate) : ItemStack.EMPTY;
      }
      public int getSlotLimit(int slot) {
         return slot == 0 ? MachineBlockEntity.this.getMaxStackSize(MachineBlockEntity.this.items.get(2)) : 0;
      }
      public boolean isItemValid(int slot, ItemStack stack) { return false; }
   };
   /** Freezer physical input 0 is accessible to automation only from the rear. */
   private final IItemHandler freezerTopItems = new IItemHandler() {
      public int getSlots() { return 1; }
      public ItemStack getStackInSlot(int slot) { return slot == 0 ? MachineBlockEntity.this.items.get(0).copy() : ItemStack.EMPTY; }
      public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
         return slot == 0 ? MachineBlockEntity.this.itemHandler.insertItem(0, stack, simulate) : stack;
      }
      public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
      public int getSlotLimit(int slot) { return slot == 0 ? MachineBlockEntity.this.itemHandler.getSlotLimit(0) : 0; }
      public boolean isItemValid(int slot, ItemStack stack) { return slot == 0 && MachineBlockEntity.this.canPlaceItem(0, stack); }
   };
   /** Freezer output 2 and returned empty bucket from 0; reserved legacy slot 1 remains hidden. */
   private final IItemHandler freezerBottomItems = new IItemHandler() {
      public int getSlots() { return 2; }
      public ItemStack getStackInSlot(int slot) {
         return slot == 0 ? MachineBlockEntity.this.items.get(2).copy() :
            slot == 1 && MachineBlockEntity.this.items.get(0).is(Items.BUCKET)
               ? MachineBlockEntity.this.items.get(0).copy() : ItemStack.EMPTY;
      }
      public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return stack; }
      public ItemStack extractItem(int slot, int amount, boolean simulate) {
         if (amount <= 0) return ItemStack.EMPTY;
         if (slot == 0) return MachineBlockEntity.this.itemHandler.extractItem(2, amount, simulate);
         return slot == 1 && MachineBlockEntity.this.items.get(0).is(Items.BUCKET)
            ? MachineBlockEntity.this.itemHandler.extractItem(0, amount, simulate) : ItemStack.EMPTY;
      }
      public int getSlotLimit(int slot) {
         return slot == 0 ? MachineBlockEntity.this.itemHandler.getSlotLimit(2)
            : slot == 1 ? MachineBlockEntity.this.itemHandler.getSlotLimit(0) : 0;
      }
      public boolean isItemValid(int slot, ItemStack stack) { return false; }
   };

   private ItemStack extractMineralOutput(int amount, boolean simulate) {
      if (amount <= 0) return ItemStack.EMPTY;
      ItemStack stack = this.items.get(2);
      if (stack.isEmpty()) return ItemStack.EMPTY;
      int taken = Math.min(amount, stack.getCount());
      ItemStack extracted = stack.copyWithCount(taken);
      if (!simulate) {
         stack.shrink(taken);
         if (stack.isEmpty()) this.items.set(2, ItemStack.EMPTY);
         this.setChanged();
         this.updateComparator();
      }
      return extracted;
   }

   private final IFluidHandler fluidHandler = new IFluidHandler() {
      public int getTanks() {
         return MachineBlockEntity.this.canHandleFluids(MachineBlockEntity.this.kind()) ? 1 : 0;
      }

      public FluidStack getFluidInTank(int tank) {
         if (tank == 0 && MachineBlockEntity.this.canHandleFluids(MachineBlockEntity.this.kind()) && MachineBlockEntity.this.fluidAmount > 0) {
            Fluid fluid = MachineBlockEntity.this.fluidForType(MachineBlockEntity.this.fluidType);
            return fluid == Fluids.EMPTY ? FluidStack.EMPTY : new FluidStack(fluid, MachineBlockEntity.this.fluidAmount);
         } else {
            return FluidStack.EMPTY;
         }
      }

      public int getTankCapacity(int tank) {
         MachineKind kind = MachineBlockEntity.this.kind();
         return tank == 0 && MachineBlockEntity.this.canHandleFluids(kind) ? MachineBlockEntity.this.capacityFor(kind) : 0;
      }

      public boolean isFluidValid(int tank, FluidStack stack) {
         MachineKind kind = MachineBlockEntity.this.kind();
         return tank == 0
            && MachineBlockEntity.this.canHandleFluids(kind)
            && !stack.isEmpty()
            && (kind != MachineKind.SMALL_FREEZER || FluidStack.isSameFluidSameComponents(stack, new FluidStack(Fluids.WATER, 1)))
            && MachineBlockEntity.this.canStoreFluidType(kind, MachineBlockEntity.this.typeForFluid(stack.getFluid()));
      }

      public int fill(FluidStack resource, FluidAction action) {
         MachineKind kind = MachineBlockEntity.this.kind();
         if (this.isFluidValid(0, resource)) {
            String type = MachineBlockEntity.this.typeForFluid(resource.getFluid());
            if (MachineBlockEntity.this.canStoreFluidType(kind, type)
               && (MachineBlockEntity.this.fluidType.isEmpty() || MachineBlockEntity.this.fluidType.equals(type))) {
               int capacity = MachineBlockEntity.this.capacityFor(kind);
               int filled = Math.min(resource.getAmount(), Math.max(0, capacity - MachineBlockEntity.this.fluidAmount));
               if (filled > 0 && action.execute()) {
                  MachineBlockEntity.this.fluidType = type;
                  MachineBlockEntity.this.fluidAmount += filled;
                  MachineBlockEntity.this.syncFluidLevel(MachineBlockEntity.this.propertyForFluidLevel(), capacity);
                  MachineBlockEntity.this.syncMilkingFilled();
                  MachineBlockEntity.this.setChanged();
                  MachineBlockEntity.this.updateComparator();
               }

               return filled;
            } else {
               return 0;
            }
         } else {
            return 0;
         }
      }

      public FluidStack drain(FluidStack resource, FluidAction action) {
         if (!resource.isEmpty() && MachineBlockEntity.this.canHandleFluids(MachineBlockEntity.this.kind()) && MachineBlockEntity.this.fluidAmount > 0
               && (MachineBlockEntity.this.kind() != MachineKind.SMALL_FREEZER || this.isFluidValid(0, resource))) {
            Fluid storedFluid = MachineBlockEntity.this.fluidForType(MachineBlockEntity.this.fluidType);
            return storedFluid != Fluids.EMPTY && resource.is(storedFluid) ? this.drain(resource.getAmount(), action) : FluidStack.EMPTY;
         } else {
            return FluidStack.EMPTY;
         }
      }

      public FluidStack drain(int maxDrain, FluidAction action) {
         MachineKind kind = MachineBlockEntity.this.kind();
         if (MachineBlockEntity.this.canHandleFluids(kind) && maxDrain > 0 && MachineBlockEntity.this.fluidAmount > 0) {
            Fluid storedFluid = MachineBlockEntity.this.fluidForType(MachineBlockEntity.this.fluidType);
            if (storedFluid == Fluids.EMPTY) {
               return FluidStack.EMPTY;
            }

            int drained = Math.min(maxDrain, MachineBlockEntity.this.fluidAmount);
            FluidStack result = new FluidStack(storedFluid, drained);
            if (action.execute()) {
               MachineBlockEntity.this.fluidAmount -= drained;
               if (MachineBlockEntity.this.fluidAmount <= 0) {
                  MachineBlockEntity.this.fluidAmount = 0;
                  MachineBlockEntity.this.fluidType = "";
               }
               // Losing the active batch invalidates its work even if a pipe refills before the next tick.
               if (kind == MachineKind.SMALL_FREEZER && MachineBlockEntity.this.freezerFluidProcess
                     && MachineBlockEntity.this.fluidAmount < BUCKET_AMOUNT) {
                  MachineBlockEntity.this.stopFreezerProcess();
               }

               MachineBlockEntity.this.syncFluidLevel(MachineBlockEntity.this.propertyForFluidLevel(), MachineBlockEntity.this.capacityFor(kind));
               MachineBlockEntity.this.syncMilkingFilled();
               MachineBlockEntity.this.setChanged();
               MachineBlockEntity.this.updateComparator();
            }

            return result;
         } else {
            return FluidStack.EMPTY;
         }
      }
   };
   private IFluidHandler mineralPort(boolean input, boolean output) {
      return new IFluidHandler() {
         public int getTanks() { return 1; }
         public FluidStack getFluidInTank(int tank) {
            return MachineBlockEntity.this.fluidHandler.getFluidInTank(tank);
         }
         public int getTankCapacity(int tank) {
            return MachineBlockEntity.this.fluidHandler.getTankCapacity(tank);
         }
         public boolean isFluidValid(int tank, FluidStack stack) {
            return MachineBlockEntity.this.fluidHandler.isFluidValid(tank, stack);
         }
         public int fill(FluidStack resource, FluidAction action) {
            if (!input) return 0;
            int accepted = MachineBlockEntity.this.fluidHandler.fill(resource, action);
            if (accepted > 0 && action.execute() && !output
               && MachineBlockEntity.this.kind() == MachineKind.SMALL_MINERAL_SMELTER
               && resource.is(Fluids.LAVA)) {
               MachineBlockEntity.this.mineralInputLava = Math.min(MachineBlockEntity.this.fluidAmount,
                  MachineBlockEntity.this.mineralInputLava + accepted);
               MachineBlockEntity.this.setChanged();
            }
            return accepted;
         }
         public FluidStack drain(FluidStack resource, FluidAction action) {
            if (!output || resource.isEmpty()) return FluidStack.EMPTY;
            int available = MachineBlockEntity.this.availableMineralFluidForExternalDrain();
            if (available <= 0) return FluidStack.EMPTY;
            FluidStack bounded = resource.copy();
            bounded.setAmount(Math.min(bounded.getAmount(), available));
            return MachineBlockEntity.this.fluidHandler.drain(bounded, action);
         }
         public FluidStack drain(int maxDrain, FluidAction action) {
            if (!output) return FluidStack.EMPTY;
            int available = MachineBlockEntity.this.availableMineralFluidForExternalDrain();
            return available <= 0 ? FluidStack.EMPTY
               : MachineBlockEntity.this.fluidHandler.drain(Math.min(maxDrain, available), action);
         }
      };
   }

   private int availableMineralFluidForExternalDrain() {
      if (this.kind() != MachineKind.SMALL_MINERAL_SMELTER) return this.fluidAmount;
      int reserved = Math.max(this.mineralInputLava,
         this.mineralLegacyBatch && this.mineralCooling ? BUCKET_AMOUNT : 0);
      return Math.max(0, this.fluidAmount - reserved);
   }
   private final IFluidHandler mineralTopFluid = this.mineralPort(true, false);
   private final IFluidHandler mineralBottomFluid = this.mineralPort(false, true);
   private final IFluidHandler mineralUnsidedFluid = this.mineralPort(true, true);
   private final IFluidHandler freezerTopFluid = this.mineralPort(true, false);

   /** Dedicated v0.5 Smelter GUI projection; the legacy generic bus keeps its original meanings. */
   private final ContainerData mineralSmelterUiDataAccess = new ContainerData() {
      public int get(int index) { return MachineBlockEntity.this.mineralSmelterUiField(index); }
      public void set(int index, int value) { }
      public int getCount() { return 17; } // v0.5 fields 0..15 plus active-lot progress extension 16.
   };


   private final ContainerData dataAccess = new ContainerData() {
      public int get(int index) {
         return MachineBlockEntity.this.fieldValue(MachineBlockEntity.this.kind(), index);
      }

      public void set(int index, int value) {
         MachineBlockEntity.this.setFieldValue(MachineBlockEntity.this.kind(), index, value);
      }

      public int getCount() {
         return 16;
      }
   };
   private final IEnergyStorage energyHandler = new IEnergyStorage() {
      public int receiveEnergy(int maxReceive, boolean simulate) {
         MachineKind kind = MachineBlockEntity.this.kind();
         if (MachineBlockEntity.this.canReceiveEnergy(kind) && maxReceive > 0) {
            int capacity = MachineBlockEntity.this.energyCapacity(kind);
            int transferLimit = kind == MachineKind.SMALL_BLOCK_BREAKER
               ? Math.min(maxReceive, MachineBlockEntity.this.blockBreakerEnergyInputRemaining())
               : maxReceive;
            int received = Math.min(transferLimit, Math.max(0, capacity - MachineBlockEntity.this.energy));
            if (!simulate && received > 0) {
               MachineBlockEntity.this.energy += received;
               if (kind == MachineKind.SMALL_BLOCK_BREAKER) {
                  MachineBlockEntity.this.recordBlockBreakerEnergyInput(received);
               }
               MachineBlockEntity.this.setChanged();
            }

            return received;
         } else {
            return 0;
         }
      }

      public int extractEnergy(int maxExtract, boolean simulate) {
         MachineKind kind = MachineBlockEntity.this.kind();
         if (kind == MachineKind.SMALL_SOLAR_PANEL && maxExtract > 0) {
            int extracted = Math.min(maxExtract, Math.max(0, MachineBlockEntity.this.energy));
            if (!simulate && extracted > 0) {
               MachineBlockEntity.this.energy -= extracted;
               MachineBlockEntity.this.setChanged();
               MachineBlockEntity.this.updateComparator();
            }

            return extracted;
         } else {
            return 0;
         }
      }

      public int getEnergyStored() {
         return MachineBlockEntity.this.energy;
      }

      public int getMaxEnergyStored() {
         return MachineBlockEntity.this.energyCapacity(MachineBlockEntity.this.kind());
      }

      public boolean canExtract() {
         return MachineBlockEntity.this.kind() == MachineKind.SMALL_SOLAR_PANEL;
      }

      public boolean canReceive() {
         return MachineBlockEntity.this.canReceiveEnergy(MachineBlockEntity.this.kind());
      }
   };

   public MachineBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.MACHINE.get(), pos, state);
      if (isLabeledCrateState(state)) {
         this.items = NonNullList.withSize(LabeledCrateMenu.CRATE_SLOT_COUNT, ItemStack.EMPTY);
      } else if (this.kind() == MachineKind.METAL_CRAFTING_TABLE) {
         this.items = NonNullList.withSize(29, ItemStack.EMPTY);
      }
   }

   private static boolean isLabeledCrateState(BlockState state) {
      return state.getBlock() instanceof MachineBlocks.MachineBlock machineBlock && machineBlock.kind() == MachineKind.LABELED_CRATE;
   }

   public boolean beginLabeledCrateDropHandling() {
      if (this.labeledCrateDropHandled) {
         return false;
      }
      this.labeledCrateDropHandled = true;
      return true;
   }

   public boolean consumeLabeledCrateDropHandling() {
      boolean handled = this.labeledCrateDropHandled;
      this.labeledCrateDropHandled = false;
      return handled;
   }

   public boolean isLabeledCrateDropHandled() {
      return this.labeledCrateDropHandled;
   }

   public void beginLabeledCratePlayerBreak() {
      if (this.kind() == MachineKind.LABELED_CRATE) {
         this.labeledCratePlayerBreakPending = true;
      }
   }

   public boolean consumeLabeledCratePlayerBreak() {
      boolean pending = this.labeledCratePlayerBreakPending;
      this.labeledCratePlayerBreakPending = false;
      return pending;
   }

   public List<ItemStack> drainLabeledCrateContents() {
      if (this.kind() != MachineKind.LABELED_CRATE) {
         return List.of();
      }
      List<ItemStack> contents = new ArrayList<>();
      for (int slot = 0; slot < LabeledCrateMenu.CRATE_SLOT_COUNT && slot < this.items.size(); slot++) {
         ItemStack stack = this.items.get(slot);
         if (!stack.isEmpty()) {
            contents.add(stack.copy());
            this.items.set(slot, ItemStack.EMPTY);
         }
      }
      this.setChanged();
      return contents;
   }

   public List<String> labelLines() {
      return List.of(this.labelLines[0], this.labelLines[1]);
   }

   public String labelLine(int index) {
      return index >= 0 && index < 2 ? this.labelLines[index] : "";
   }

   public void setLabeledCrateLabel(String line0, String line1) {
      String sanitized0 = sanitizeLabelLine(line0);
      String sanitized1 = sanitizeLabelLine(line1);
      if (!sanitized0.equals(this.labelLines[0]) || !sanitized1.equals(this.labelLines[1])) {
         this.labelLines[0] = sanitized0;
         this.labelLines[1] = sanitized1;
         this.setChanged();
         if (this.level != null) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
            if (!this.level.isClientSide && this.level instanceof ServerLevel serverLevel) {
               serverLevel.getChunkSource().blockChanged(this.worldPosition);
            }
         }
      }
   }

   public ItemEnchantments labeledCrateItemEnchantments() {
      return this.kind() == MachineKind.LABELED_CRATE ? this.labeledCrateItemEnchantments : ItemEnchantments.EMPTY;
   }

   public void setLabeledCrateItemEnchantments(ItemEnchantments enchantments) {
      if (this.kind() != MachineKind.LABELED_CRATE) {
         return;
      }
      this.labeledCrateItemEnchantments = enchantments == null ? ItemEnchantments.EMPTY : enchantments;
      this.setChanged();
   }

   public static String sanitizeLabelLine(String value) {
      if (value != null && !value.isBlank()) {
         StringBuilder builder = new StringBuilder();
         value.codePoints().filter(codePoint -> !Character.isISOControl(codePoint)).limit(24L).forEach(builder::appendCodePoint);
         return builder.toString().trim();
      } else {
         return "";
      }
   }

   public IItemHandler itemHandler(Direction side) {
      if (this.kind() == MachineKind.SMALL_MINERAL_SMELTER) {
         if (side == this.facing(this.getBlockState()).getOpposite()) return this.mineralTopItems;
         if (side == Direction.DOWN) return this.mineralBottomItems;
         return side == null ? this.itemHandler : null; // Direct access; registered public capabilities guard unsided requests.
      }
      if (this.kind() == MachineKind.SMALL_FREEZER) {
         if (side == this.facing(this.getBlockState()).getOpposite()) return this.freezerTopItems;
         if (side == Direction.DOWN) return this.freezerBottomItems;
         return side == null ? this.itemHandler : null;
      }
      if (this.kind() == MachineKind.SMALL_BLOCK_BREAKER) {
         return side != null && side == this.facing(this.getBlockState()).getOpposite()
            ? this.blockBreakerOutputHandler
            : null;
      }
      return this.itemHandler;
   }

   private ItemStack extractBlockBreakerOutput(int amount, boolean simulate) {
      ItemStack output = (ItemStack)this.items.get(0);
      if (output.isEmpty()) {
         return ItemStack.EMPTY;
      }

      int extracted = Math.min(amount, Math.min(output.getCount(), output.getMaxStackSize()));
      ItemStack result = output.copyWithCount(extracted);
      if (!simulate) {
         output.shrink(extracted);
         if (output.isEmpty()) {
            this.items.set(0, ItemStack.EMPTY);
         }
         this.fillBlockBreakerOutput();
         this.blockBreakerPendingItemCount = this.blockBreakerPendingItemCount();
         this.setChanged();
         this.updateComparator();
      }
      return result;
   }

   public String blockBreakerTargetName() {
      ItemStack target = this.blockBreakerTargetStack();
      if (target.isEmpty()) {
         return "No target";
      }
      return target.getHoverName().getString();
   }

   public ItemStack blockBreakerTargetStack() {
      if (this.level == null || this.kind() != MachineKind.SMALL_BLOCK_BREAKER) {
         return ItemStack.EMPTY;
      }
      Direction front = this.facing(this.getBlockState());
      BlockState target = this.level.getBlockState(this.worldPosition.relative(front));
      Item item = target.getBlock().asItem();
      return target.isAir() || item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
   }

   private int blockBreakerTargetBlockId() {
      if (this.level == null || this.kind() != MachineKind.SMALL_BLOCK_BREAKER) {
         return BuiltInRegistries.BLOCK.getId(Blocks.AIR);
      }

      Direction front = this.facing(this.getBlockState());
      BlockState target = this.level.getBlockState(this.worldPosition.relative(front));
      return BuiltInRegistries.BLOCK.getId(target.getBlock());
   }

   public IFluidHandler fluidHandler(Direction side) {
      if (this.kind() == MachineKind.SMALL_BLOCK_BREAKER) {
         return this.isBlockBreakerLubricantSide(side) ? this.blockBreakerLubricantHandler(side) : null;
      }
      if (this.kind() == MachineKind.SMALL_FREEZER)
         return side == this.facing(this.getBlockState()).getOpposite() ? this.freezerTopFluid : side == null ? this.fluidHandler : null;
      if (this.kind() == MachineKind.SMALL_MINERAL_SMELTER) {
         if (side == this.facing(this.getBlockState()).getOpposite()) return this.mineralTopFluid;
         if (side == Direction.DOWN) return this.mineralBottomFluid;
         return side == null ? this.fluidHandler : null; // Direct diagnostic access; public routing uses fluidCapability().
      }
      if (this.kind() == MachineKind.SMALL_FLUID_FUNNEL) return this.unreadableFunnelFluid == null ? this.funnelTank : null;
      if (this.kind() == MachineKind.FLUID_BARREL && side != null && side.getAxis() != Direction.Axis.Y) {
         return null;
      }
      return this.canHandleFluids(this.kind()) ? this.fluidHandler : null;
   }

   public IEnergyStorage energyStorage(Direction side) {
      MachineKind kind = this.kind();
      if (kind == MachineKind.SMALL_MINERAL_SMELTER) {
         // Direct test access; registered public capability rejects a null side for this machine.
         return side == null || side == this.facing(this.getBlockState()).getOpposite() ? this.energyHandler : null;
      }
      if (kind == MachineKind.SMALL_BLOCK_BREAKER) {
         return side == Direction.DOWN ? this.energyHandler : null;
      }
      return kind != MachineKind.SMALL_ELECTRICAL_FURNACE
            && kind != MachineKind.SMALL_WASTE_INCINERATOR
            && kind != MachineKind.SMALL_SOLAR_PANEL
            && kind != MachineKind.SMALL_MINERAL_SMELTER
            && kind != MachineKind.SMALL_FREEZER
            && kind != MachineKind.SMALL_LAB_FURNACE
         ? null
         : this.energyHandler;
   }

   /** Registered capability entry points keep Smelter side-null access distinct from test hooks. */
   public IItemHandler itemCapability(Direction side) {
      if ((this.kind() == MachineKind.SMALL_MINERAL_SMELTER || this.kind() == MachineKind.SMALL_FREEZER) && side == null) return null;
      return this.itemHandler(side);
   }

   public IFluidHandler fluidCapability(Direction side) {
      if (this.kind() == MachineKind.SMALL_MINERAL_SMELTER && side == null) return this.mineralUnsidedFluid;
      if (this.kind() == MachineKind.SMALL_FREEZER && side == null) return null;
      return this.fluidHandler(side);
   }

   public IEnergyStorage energyCapability(Direction side) {
      if (this.kind() == MachineKind.SMALL_MINERAL_SMELTER && side == null) return null;
      return this.energyStorage(side);
   }

   public ContainerData dataAccessForTests() {
      return this.dataAccess;
   }

   public ContainerData milkingDataAccessForTests() {
      return this.milkingDataAccess;
   }

   public ContainerData mineralSmelterUiDataAccessForTests() {
      return this.mineralSmelterUiDataAccess;
   }



   public static void serverTick(Level level, BlockPos pos, BlockState state, MachineBlockEntity machine) {
      MachineKind kind = machine.kind();
      if (kind == MachineKind.SMALL_FLUID_FUNNEL && machine.funnelTransferLocked) return;
      if (kind != null) {
         machine.tickCounter++;
         if (machine.cooldown > 0) {
            machine.cooldown--;
         }

         if (machine.burnTicks > 0) {
            machine.burnTicks--;
         }

         if (machine.guiSignalFlashTicks > 0) {
            machine.guiSignalFlashTicks--;
         }

         // The Funnel has no redstone input; avoid unrelated neighbour reads at chunk edges.
         boolean powered = kind != MachineKind.SMALL_FLUID_FUNNEL && level.hasNeighborSignal(pos);
         boolean powerChanged = powered != machine.previousPowered;
         if (powerChanged && kind != MachineKind.FACTORY_HOPPER) {
            machine.redstoneUpdated = true;
         }

         if (kind != MachineKind.FACTORY_HOPPER) machine.previousPowered = powered;
         switch (kind) {
            case METAL_CRAFTING_TABLE:
               machine.tickMetalCraftingTable();
               break;
            case FACTORY_HOPPER:
               machine.tickFactoryHopper(powered);
               break;
            case FACTORY_DROPPER:
               machine.tickFactoryDropper(powered);
               break;
            case FACTORY_PLACER:
               machine.tickFactoryPlacer(powered);
               break;
            case SMALL_BLOCK_BREAKER:
               machine.tickBlockBreaker(powered);
               break;
            case SMALL_TREE_CUTTER:
               machine.tickTreeCutter(powered);
               break;
            case SMALL_WASTE_INCINERATOR:
               machine.tickIncinerator();
               break;
            case SMALL_LAB_FURNACE:
               machine.tickLabFurnace();
               break;
            case SMALL_ELECTRICAL_FURNACE:
               machine.tickElectricalFurnace();
               break;
            case SMALL_MINERAL_SMELTER:
               machine.tickMineralSmelter(powered);
               machine.pushMineralOutputs();
               break;
            case SMALL_FREEZER:
               machine.tickFreezer(powered);
               break;
            case FLUID_BARREL:
               machine.tickFluidBarrel();
               machine.tickFluidBucketSlots(kind);
               machine.syncFluidLevel(MachineBlocks.LEVEL_0_4, BARREL_CAPACITY);
               break;
            case SMALL_FLUID_FUNNEL:
               machine.tickFluidFunnel();
               machine.tickFluidBucketSlots(kind);
               break;
            case PASSIVE_FLUID_ACCUMULATOR:
               machine.tickFluidAccumulator();
               machine.tickFluidBucketSlots(kind);
               break;
            case SMALL_SOLAR_PANEL:
               machine.tickSolarPanel();
               break;
            case SMALL_MILKING_MACHINE:
               if (!machine.milkingTransactionActive) {
                  machine.tickFluidBucketSlots(kind);
                  machine.tickMilkingMachine(powered);
               }
            case LABELED_CRATE:
         }
      }
   }

   public MachineKind kind() {
      return this.getBlockState().getBlock() instanceof MachineBlocks.MachineBlock machineBlock ? machineBlock.kind() : null;
   }

   public boolean handleItemUse(ItemStack stack, Player player, InteractionHand hand) {
      MachineKind kind = this.kind();
      if (this.level != null && kind != null && !this.level.isClientSide && !stack.isEmpty()) {
         boolean changed = false;
         if (kind.isFluidContainer()) {
            changed = this.handleFluidBucket(stack, player, hand, this.capacityFor(kind));
         } else if (kind == MachineKind.SMALL_FREEZER && stack.is(Items.WATER_BUCKET)) {
            // Right-click inserts an ingredient; it must not bypass the timed server cycle.
            if (this.items.get(0).isEmpty() && this.canPlaceItem(0, stack)) {
               this.items.set(0, new ItemStack(Items.WATER_BUCKET));
               if (!player.getAbilities().instabuild) {
                  stack.shrink(1);
                  if (stack.isEmpty()) player.setItemInHand(hand, ItemStack.EMPTY);
               }
               this.stopFreezerProcess();
               changed = true;
            }
         }

         if (changed) {
            this.setChanged();
            this.updateComparator();
         }

         return changed;
      } else {
         return false;
      }
   }

   public boolean canPreviewItemUse(ItemStack stack) {
      MachineKind kind = this.kind();
      if (kind == null || stack.isEmpty()) {
         return false;
      } else {
         return kind.isFluidContainer()
            ? this.canHandleFluidBucket(stack, this.capacityFor(kind))
            : kind == MachineKind.SMALL_FREEZER && stack.is(Items.WATER_BUCKET)
               && this.items.get(0).isEmpty() && this.canPlaceItem(0, stack);
      }
   }

   public int comparatorOutput() {
      MachineKind kind = this.kind();
      if (kind == MachineKind.FACTORY_HOPPER) {
         float fullness = 0;
         boolean occupied = false;
         for (int slot = 0; slot < 18; slot++) {
            ItemStack stack = this.items.get(slot);
            if (!stack.isEmpty()) {
               fullness += (float)stack.getCount() / Math.min(this.getMaxStackSize(stack), stack.getMaxStackSize());
               occupied = true;
            }
         }
         return Mth.clamp(Mth.floor(fullness / 18 * 14) + (occupied ? 1 : 0), 0, 15);
      } else if (kind == MachineKind.SMALL_SOLAR_PANEL) {
         return this.scaleToComparator(this.energy, 64000);
      } else if (kind == MachineKind.SMALL_MINERAL_SMELTER) {
         return this.scaleToComparator(this.propertyValue(MachineBlocks.PHASE_0_3), 3);
      } else if (kind == MachineKind.SMALL_FREEZER) {
         return this.scaleToComparator(this.propertyValue(MachineBlocks.PHASE_0_4), 4);
      } else {
         return kind != null && kind.isFluidContainer()
            ? this.scaleToComparator(this.fluidAmount, this.capacityFor(kind))
            : AbstractContainerMenu.getRedstoneSignalFromContainer(this);
      }
   }

   public int getContainerSize() {
      return this.items.size();
   }

   private void syncLabeledCrateFrameClients(ItemStack previousFrame) {
      if (this.kind() == MachineKind.LABELED_CRATE
            && !ItemStack.matches(previousFrame, this.getItem(LabeledCrateMenu.FRAME_SLOT))
            && this.level != null
            && !this.level.isClientSide) {
         this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
      }
   }

   @Override
   public ItemStack removeItem(int slot, int amount) {
      boolean updateFrame = this.kind() == MachineKind.LABELED_CRATE && slot == LabeledCrateMenu.FRAME_SLOT;
      ItemStack previousFrame = updateFrame ? this.getItem(slot).copy() : ItemStack.EMPTY;
      ItemStack removed = super.removeItem(slot, amount);
      if (!removed.isEmpty() && this.kind() == MachineKind.FACTORY_HOPPER) this.hopperTickTimer = Math.min(this.hopperTickTimer, 8);
      if (updateFrame) {
         this.syncLabeledCrateFrameClients(previousFrame);
      }
      return removed;
   }

   @Override
   public ItemStack removeItemNoUpdate(int slot) {
      boolean updateFrame = this.kind() == MachineKind.LABELED_CRATE && slot == LabeledCrateMenu.FRAME_SLOT;
      ItemStack previousFrame = updateFrame ? this.getItem(slot).copy() : ItemStack.EMPTY;
      ItemStack removed = super.removeItemNoUpdate(slot);
      if (updateFrame) {
         this.syncLabeledCrateFrameClients(previousFrame);
      }
      return removed;
   }

   @Override
   public void setItem(int slot, ItemStack stack) {
      if (this.kind() == MachineKind.LABELED_CRATE) {
         if (slot < 0 || slot >= LabeledCrateMenu.CRATE_SLOT_COUNT || !LabeledCrateItemRules.canStore(stack)) {
            return;
         }
         if (slot == LabeledCrateMenu.FRAME_SLOT && stack.getCount() > 1) {
            stack = stack.copyWithCount(1);
         }
      }
      boolean updateFrame = this.kind() == MachineKind.LABELED_CRATE && slot == LabeledCrateMenu.FRAME_SLOT;
      ItemStack previousFrame = updateFrame ? this.getItem(slot).copy() : ItemStack.EMPTY;
      super.setItem(slot, stack);
      if (this.kind() == MachineKind.FACTORY_HOPPER) this.hopperTickTimer = Math.min(this.hopperTickTimer, 8);
      if (updateFrame) {
         this.syncLabeledCrateFrameClients(previousFrame);
      }
   }

   @Override
   public int[] getSlotsForFace(Direction side) {
        if (this.kind() == MachineKind.LABELED_CRATE) {
            return this.slotsUpTo(LabeledCrateMenu.STORAGE_SLOT_COUNT);
        }
        if (this.kind() == MachineKind.SMALL_MINERAL_SMELTER) {
            return side == this.facing(this.getBlockState()).getOpposite() ? new int[]{0}
               : side == Direction.DOWN ? new int[]{2} : new int[0];
        }
        if (this.kind() == MachineKind.SMALL_FREEZER) {
            return side == this.facing(this.getBlockState()).getOpposite() ? new int[]{0}
               : side == Direction.DOWN ? new int[]{2, 0} : new int[0];
        }
      if (this.kind() == MachineKind.SMALL_BLOCK_BREAKER) {
         return this.isBlockBreakerRearSide(side) ? new int[]{0} : new int[0];
      }
      if (this.kind() == MachineKind.SMALL_TREE_CUTTER) return new int[]{0};
      if (this.kind() == MachineKind.FACTORY_HOPPER) return this.slotsUpTo(18);
      // Keep the preexisting unsided Container slot visibility for other machine types.
      return this.slotsUpTo(this.items.size());
   }

   @Override
   public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
      if (this.kind() == MachineKind.SMALL_MINERAL_SMELTER || this.kind() == MachineKind.SMALL_FREEZER)
         return side == this.facing(this.getBlockState()).getOpposite() && slot == 0 && this.canPlaceItem(0, stack);
      return this.kind() != MachineKind.SMALL_BLOCK_BREAKER && this.canPlaceItem(slot, stack);
   }

   @Override
   public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
      if (this.kind() == MachineKind.SMALL_TREE_CUTTER) return slot == 0;
      if (this.kind() == MachineKind.SMALL_FREEZER)
         return side == Direction.DOWN && (slot == 2 || slot == 0 && stack.is(Items.BUCKET));
        if (this.kind() == MachineKind.LABELED_CRATE) {
            return slot >= 0 && slot < LabeledCrateMenu.STORAGE_SLOT_COUNT;
        }
        if (this.kind() == MachineKind.SMALL_MINERAL_SMELTER) {
            return side == Direction.DOWN && slot == 2;
        }
      return this.kind() != MachineKind.SMALL_BLOCK_BREAKER
         || slot == 0 && this.isBlockBreakerRearSide(side);
   }

   @Override
   public boolean canTakeItem(Container destination, int slot, ItemStack stack) {
      if (this.kind() == MachineKind.SMALL_TREE_CUTTER) return slot == 0;
      if (this.kind() == MachineKind.SMALL_FREEZER) {
         return (slot == 2 || slot == 0 && stack.is(Items.BUCKET))
            && destination instanceof BlockEntity below && below.getLevel() == this.level
            && below.getBlockPos().equals(this.worldPosition.below());
      }
        if (this.kind() == MachineKind.LABELED_CRATE) {
            return slot >= 0 && slot < LabeledCrateMenu.STORAGE_SLOT_COUNT;
        }
        if (this.kind() == MachineKind.SMALL_MINERAL_SMELTER) {
            return slot == 2 && destination instanceof BlockEntity block && block.getLevel() == this.level
                && block.getBlockPos().equals(this.worldPosition.below());
        }
      if (this.kind() != MachineKind.SMALL_BLOCK_BREAKER) {
         return true;
      }
      return slot == 0 && destination instanceof BlockEntity destinationBlockEntity
         && destinationBlockEntity.getLevel() == this.level
         && this.worldPosition.relative(this.facing(this.getBlockState()).getOpposite()).equals(destinationBlockEntity.getBlockPos());
   }

   private boolean isBlockBreakerRearSide(Direction side) {
      return side != null
         && this.kind() == MachineKind.SMALL_BLOCK_BREAKER
         && side == this.facing(this.getBlockState()).getOpposite();
   }

   protected NonNullList<ItemStack> getItems() {
      return this.items;
   }

   protected void setItems(NonNullList<ItemStack> items) {
      this.items = items;
   }

   protected Component getDefaultName() {
      MachineKind kind = this.kind();
      String key = kind == null ? "labeled_crate" : kind.registryName();
      return Component.translatable("block.immersive_engineer_decor_controls_tool_reforged." + key);
   }

   protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
      MachineKind kind = this.kind();
        if (kind == MachineKind.SMALL_MINERAL_SMELTER) {
            return new MachineMenu(kind, id, inventory, this, this.mineralSmelterUiDataAccess);
        }
        if (kind == MachineKind.LABELED_CRATE) {
            return new LabeledCrateMenu(id, inventory, this);
        }
      return new MachineMenu(kind == null ? MachineKind.LABELED_CRATE : kind, id, inventory, this, this.dataAccess);
   }

   public boolean canPlaceItem(int index, ItemStack stack) {
      MachineKind kind = this.kind();
      if (kind == MachineKind.LABELED_CRATE) {
         return index >= 0 && index < LabeledCrateMenu.STORAGE_SLOT_COUNT && LabeledCrateItemRules.canStore(stack);
      }
      if (kind == null || index < 0 || index >= this.visibleSlotCount(kind)) {
         return false;
      }

      if (MachineLayout.forKind(kind).isOutputSlot(index)) {
         return false;
      }

      return switch (kind) {
         case METAL_CRAFTING_TABLE -> {
            switch (index) {
               case 0:
                  yield isHammer(stack);
               case 10:
                  yield false;
               default:
                  yield index >= 1 && index < 29;
            }
         }
         default -> true;
         case FACTORY_PLACER -> isFactoryPlacerItem(stack);
         case SMALL_WASTE_INCINERATOR -> index <= WASTE_BURN_SLOT;
         case SMALL_LAB_FURNACE -> {
            switch (index) {
               case 0:
               case 3:
               case 4:
                  yield this.canSmelt(stack);
               case 1:
               case 5:
               case 6:
                  yield this.isFuel(stack);
               case 2:
               case 7:
               case 8:
                  yield false;
               default:
                  yield true;
            }
         }
         case SMALL_ELECTRICAL_FURNACE -> {
            switch (index) {
               case 0:
               case 3:
               case 4:
                  yield this.canSmelt(stack);
               case 1:
                  yield stack.is(Items.HOPPER);
               case 2:
               case 5:
               case 6:
                  yield false;
               default:
                  yield false;
            }
         }
         case SMALL_MINERAL_SMELTER -> {
            switch (index) {
               case 0:
                  yield this.isMineralInput(stack) || stack.is(Items.MAGMA_BLOCK);
               default:
                  yield false;
            }
         }
         case SMALL_FREEZER -> {
            switch (index) {
               case 0:
                  yield !this.freezerResult(stack).isEmpty();
               default:
                  yield false;
            }
         }
         case FLUID_BARREL, SMALL_FLUID_FUNNEL, PASSIVE_FLUID_ACCUMULATOR -> {
            switch (index) {
               case 0:
                  yield stack.is(Items.BUCKET);
               default:
                  yield false;
            }
         }
         case SMALL_SOLAR_PANEL -> isEnergyItem(stack);
         case SMALL_MILKING_MACHINE -> {
            switch (index) {
                case 0:
                   yield stack.is(Items.BUCKET);
                default:
                   yield false;
             }
         }
      };
   }


   public void handleGuiAction(Player player, int action, int valueA, int valueB) {
      MachineKind kind = this.kind();
      if (kind != null && this.level != null && !this.level.isClientSide) {
         if (action == 31) {
            if (kind == MachineKind.SMALL_MINERAL_SMELTER) this.selectMineralMode(valueA, valueB);
            return;
         }
         switch (action) {
            case 1:
               if (kind == MachineKind.FACTORY_HOPPER) {
                  this.hopperRange = Mth.clamp(valueA, 0, 4);
               }
               break;
            case 2:
               if (kind == MachineKind.FACTORY_HOPPER) {
                  this.hopperTransferCount = Mth.clamp(valueA, 1, 32);
               }
               break;
            case 3:
               if (kind == MachineKind.FACTORY_HOPPER) {
                  this.hopperLogic = sanitizeTriggerLogic(valueA);
               }
               break;
            case 4:
               if (kind == MachineKind.FACTORY_HOPPER) {
                  this.hopperPeriod = Mth.clamp(valueA, 0, 100);
               }
               break;
            case 5:
               if (kind == MachineKind.FACTORY_HOPPER) {
                  this.previousPowered = true;
                  this.redstoneUpdated = true;
                  this.hopperTickTimer = 1;
                  this.guiSignalFlashTicks = 10;
               }
               break;
            case 6:
            case 7:
            case 8:
            case 9:
            case 17:
            case 18:
            case 19:
            case 23:
            case 24:
            case 25:
            case 26:
            case 27:
            case 28:
            case 29:
            default:
               return;
            case 10:
               if (kind == MachineKind.FACTORY_DROPPER) {
                  this.dropperSpeed = Mth.clamp(valueA, 0, 100);
               }
               break;
            case 11:
               if (kind == MachineKind.FACTORY_DROPPER) {
                  this.dropperXDeviation = Mth.clamp(valueA, -100, 100);
                  this.dropperYDeviation = Mth.clamp(valueB, -100, 100);
               }
               break;
            case 12:
               if (kind == MachineKind.FACTORY_DROPPER) {
                  this.dropperCount = Mth.clamp(valueA, 1, 32);
               }
               break;
            case 13:
               if (kind == MachineKind.FACTORY_DROPPER) {
                  this.dropperPeriod = Mth.clamp(valueA, 0, 100);
               }
               break;
            case 14:
               if (kind == MachineKind.FACTORY_DROPPER) {
                  this.dropperLogic = sanitizeDropperLogic(valueA);
               }
               break;
            case 15:
               if (kind == MachineKind.FACTORY_DROPPER) {
                  this.manualRedstoneTrigger = true;
                  this.guiSignalFlashTicks = 10;
               }
               break;
            case 16:
               if (kind == MachineKind.FACTORY_DROPPER) {
                  this.manualTrigger = true;
                  this.cooldown = Math.min(this.cooldown, 1);
               }
               break;
            case 20:
               if (kind == MachineKind.FACTORY_PLACER) {
                  this.placerLogic = sanitizeTriggerLogic(valueA);
               }
               break;
            case 21:
               if (kind == MachineKind.FACTORY_PLACER) {
                  this.manualTrigger = true;
                  this.guiSignalFlashTicks = 10;
                  this.cooldown = Math.min(this.cooldown, 1);
               }
               break;
            case 22:
               if (kind == MachineKind.FACTORY_PLACER) {
                  int row = Mth.clamp(valueA, 0, 2);
                  this.machineSlotCursor = Mth.clamp(row * 6, 0, this.visibleSlotCount(kind) - 1);
               }
               break;
            case ElectricalFurnaceControl.SET_SPEED_ACTION:
               if (kind == MachineKind.SMALL_ELECTRICAL_FURNACE) {
                  this.electricalSpeed = Mth.clamp(valueA, 0, 3);
               }
               break;
            case ElectricalFurnaceControl.CYCLE_SPEED_ACTION:
               if (kind != MachineKind.SMALL_ELECTRICAL_FURNACE
                  || !ElectricalFurnaceControl.validCycleRequest(valueA, valueB)) return;
               // Resolve every click against the latest server detent, including
               // multiple requests arriving before a client sync round trip.
               this.electricalSpeed = ElectricalFurnaceControl.cycleSpeed(this.electricalSpeed, valueA);
               break;
         }

         this.setChanged();
      }
   }

   private void selectMineralMode(int requested, int expectedRevision) {
      // Legacy action is inert; recipes depend exclusively on input.
   }

   private int mineralSmelterUiField(int index) {
      if (this.kind() != MachineKind.SMALL_MINERAL_SMELTER) return 0;
      return switch (index) {
         case 0 -> 1; // Synchronized data only; interactive recipe selection is disabled.
         case 1 -> this.mineralModeRevision;
         case 2 -> -1;
         case 3 -> this.mineralLegacyBatch && this.mineralBatchActive ? this.mineralBatchMode : -1;
         case 4 -> -1;
         case 5 -> this.mineralTemperature;
         case 6 -> this.mineralTemperature >= 100 ? 3 : this.mineralTemperature >= 90 ? 2 : this.mineralTemperature >= 5 ? 1 : 0;
         case 7 -> this.fluidAmount;
         case 8 -> this.capacityFor(MachineKind.SMALL_MINERAL_SMELTER);
         case 9 -> this.energy;
         case 10 -> this.energyCapacity(MachineKind.SMALL_MINERAL_SMELTER);
         case 11 -> this.mineralActualFeRate;
         case 12 -> this.previousPowered ? 1 : 0;
         case 13 -> this.comparatorOutput();
         case 14 -> this.mineralHotSurface() ? 1 : 0;
         case 15 -> this.mineralSmelterUiStatus();
         case 16 -> this.mineralBatchActive ? this.progress : -1;
         default -> 0;
      };
   }

   private int mineralSmelterUiStatus() {
      // v0.5 stable enum; WAIT_LAVA is an appended v0.4 mechanics extension at 11.
      if (this.mineralStatus == 0) return 9;
      return switch (this.mineralStatus) {
         case 1 -> 1;  // HEATING
         case 2 -> 2;  // COOLING
         case 3 -> 7;  // NO_INPUT
         case 4 -> 8;  // INVALID_INPUT
         case 5 -> 5;  // TANK_FULL
         case 6 -> 6;  // OUTPUT_FULL
         case 7 -> 11; // WAIT_LAVA extension
         case 8 -> 4;  // REDSTONE_INHIBITED
         case 9 -> 3;  // WAIT_FE
         default -> 0; // SYNCING
      };
   }

   public boolean requestMineralModeFromGui(Player player, int requested, int expectedRevision) {
      return false; // The old GUI/network packet cannot select hidden modes.
   }

   private int fieldValue(MachineKind kind, int index) {
      if (kind == null) {
         return 0;
      }

      return switch (kind) {
         case FACTORY_HOPPER -> {
            switch (index) {
               case 0:
                  yield this.hopperRange;
               case 1:
                  yield this.hopperTransferCount;
               case 2:
                  yield this.hopperLogic;
               case 3:
                  yield this.hopperPeriod;
               case 4:
                  yield this.cooldown;
               case 5:
                  yield !this.previousPowered && this.guiSignalFlashTicks <= 0 ? 0 : 1;
               case 6:
                  yield Mth.clamp(this.machineSlotCursor, 0, 17);
               default:
                  yield 0;
            }
         }
         case FACTORY_DROPPER -> {
            switch (index) {
               case 0:
                  yield this.dropperSpeed;
               case 1:
                  yield this.dropperXDeviation;
               case 2:
                  yield this.dropperYDeviation;
               case 3:
                  yield this.dropperNoise;
               case 4:
                  yield this.dropperCount;
               case 5:
                  yield this.dropperLogic;
               case 6:
                  yield this.dropperPeriod;
               case 7:
               case 8:
               default:
                  yield 0;
               case 9:
                  yield this.cooldown;
               case 10:
                  yield this.dropperOpenTimer;
               case 11:
                  yield !this.previousPowered && this.guiSignalFlashTicks <= 0 ? 0 : 1;
               case 12:
                  yield this.dropperFilterMatches[0];
               case 13:
                  yield this.dropperFilterMatches[1];
               case 14:
                  yield this.dropperFilterMatches[2];
               case 15:
                  yield Mth.clamp(this.machineSlotCursor, 0, 11);
            }
         }
         case FACTORY_PLACER -> {
            switch (index) {
               case 0:
                  yield this.placerLogic;
               case 1:
                  yield !this.previousPowered && this.guiSignalFlashTicks <= 0 ? 0 : 1;
               case 2:
                  yield Mth.clamp(this.machineSlotCursor, 0, this.visibleSlotCount(kind) - 1);
               default:
                  yield 0;
            }
         }
         case SMALL_MINERAL_SMELTER -> {
            switch (index) {
               case 0: yield kind.ordinal();
               case 1: yield this.progress;
               case 2: yield this.fluidAmount;
               case 3: yield this.energy / 100;
               case 4: yield this.comparatorOutput();
               case 5: yield this.mineralCooling ? 1 : 0;
               case 6: yield this.energy;
               case 7: yield this.mineralMode;
               case 8: yield this.mineralBatchMode;
               case 9: yield this.mineralQueuedMode;
               case 10: yield this.mineralTemperature;
               case 11: yield this.previousPowered ? 1 : 0;
               case 12: yield this.mineralStatus;
               case 13: yield this.mineralActualFeRate;
               case 14: yield this.mineralModeRevision;
               case 15: yield this.mineralBatchActive ? 1 : 0;
               default: yield 0;
            }
         }
         case SMALL_BLOCK_BREAKER -> {
            switch (index) {
               case 0:
                  yield kind.ordinal();
               case 1:
                  yield this.progress;
               case 2:
                  yield this.blockBreakerLubricantTank.getFluidAmount();
               case 3:
                  yield this.processTimeNeeded;
               case 4:
                  yield (this.blockBreakerLubricantTank.getFluidAmount() <= 0 ? 0 : 1)
                     | (this.blockBreakerCycleAccelerated ? 2 : 0)
                     | (this.blockBreakerCycleTarget != null ? 4 : 0);
               case 5:
                  yield this.cooldown;
               case 6:
                  yield this.blockBreakerStatus;
               case MachineBlockBreakerDataSync.HARDNESS_LOW_FIELD:
               case MachineBlockBreakerDataSync.HARDNESS_MIDDLE_FIELD:
               case MachineBlockBreakerDataSync.HARDNESS_HIGH_FIELD:
                  yield MachineBlockBreakerDataSync.hardnessFieldValue(this.blockBreakerHardnessBits, index);
               case 8:
                  yield this.blockBreakerPendingItemCount;
               case 9:
                  yield this.previousPowered ? 1 : 0;
                 case 10:
                    yield this.energy;
                // Keep each registry-ID component within the positive signed-short range used by menu data sync.
                case 11:
                   yield this.blockBreakerTargetBlockId() & 0x7FFF;
                case 12:
                   yield (this.blockBreakerTargetBlockId() >>> 15) & 0x7FFF;
                case 13:
                   yield this.blockBreakerTargetBlockId() >>> 30;
               default:
                  yield 0;
            }
         }
         case SMALL_FREEZER -> {
            switch (index) {
               case 0:
                  yield kind.ordinal();
               case 1:
                  yield this.progress;
               case 2:
                  yield this.fluidAmount;
               case 3:
                  yield this.energy;
               case 4:
                  yield this.comparatorOutput();
               case 14:
                  yield Mth.clamp(this.propertyValue(MachineBlocks.PHASE_0_4), 0, 4);
               case 15:
                  yield this.freezerStatusSyncValue();
               default:
                  yield 0;
            }
         }
         default -> {
            switch (index) {
               case 0:
                  yield kind.ordinal();
               case 1:
                  yield this.progress;
               case 2:
                  yield this.fluidAmount;
               case 3:
                  yield this.energy / 100;
               case 4:
                  yield this.comparatorOutput();
               case 5:
                  yield Math.max(this.cooldown, this.burnTicks);
                case 11:
                   if (kind == MachineKind.SMALL_FLUID_FUNNEL) {
                      yield SmallFluidFunnelFluidSync.encode(this.fluidType, this.fluidAmount);
                   } else if (kind == MachineKind.FLUID_BARREL) {
                      yield this.fluidRegistryId() & 0x7FFF;
                   } else {
                      yield 0;
                   }
                case 12:
                   yield kind == MachineKind.FLUID_BARREL ? this.fluidRegistryId() >>> 15 & 0x7FFF : 0;
                case 13:
                   yield kind == MachineKind.FLUID_BARREL ? this.fluidRegistryId() >>> 30 : 0;
               default:
                  yield 0;
            }
         }
         case SMALL_LAB_FURNACE -> {
            switch (index) {
               case 0:
                  yield this.burnTicks;
               case 1:
                  yield this.fuelBurnTime;
               case 2:
                  yield this.progress;
               case 3:
                  yield this.processTimeNeeded;
               case 4:
                  yield this.burnTicks > 0 ? 1 : 0;
               case LAB_ENERGY_SYNC_FIELD:
                  yield this.energy;
               default:
                  yield 0;
            }
         }
         case SMALL_ELECTRICAL_FURNACE -> {
            switch (index) {
                case 0:
                   yield this.burnTicks;
                case 1:
                   yield this.energy;
                case 2:
                   yield this.progress;
                case 3:
                   yield this.processTimeNeeded;
                case 4:
                   yield this.electricalSpeed;
                case 5:
                   yield this.energyCapacity(kind);
                case 6:
                   yield this.burnTicks > 0 ? 1 : 0;
                case 7:
                   yield this.powerConsumptionField;
                default:
                   yield 0;
             }
         }
      };
   }

   private void setFieldValue(MachineKind kind, int index, int value) {
      if (kind != null) {
         switch (kind) {
            case FACTORY_HOPPER:
               switch (index) {
                  case 0:
                     this.hopperRange = Mth.clamp(value, 0, 4);
                     return;
                  case 1:
                     this.hopperTransferCount = Mth.clamp(value, 1, 32);
                     return;
                  case 2:
                     this.hopperLogic = sanitizeTriggerLogic(value);
                     return;
                  case 3:
                     this.hopperPeriod = Mth.clamp(value, 0, 100);
                     return;
                  case 4:
                     this.cooldown = Mth.clamp(value, 0, 400);
                     return;
                  case 5:
                     this.previousPowered = value != 0;
                     return;
                  case 6:
                     this.machineSlotCursor = Mth.clamp(value, 0, this.visibleSlotCount(kind) - 1);
                     return;
                  default:
                     return;
               }
            case FACTORY_DROPPER:
               switch (index) {
                  case 0:
                     this.dropperSpeed = Mth.clamp(value, 0, 100);
                     return;
                  case 1:
                     this.dropperXDeviation = Mth.clamp(value, -100, 100);
                     return;
                  case 2:
                     this.dropperYDeviation = Mth.clamp(value, -100, 100);
                     return;
                  case 3:
                     this.dropperNoise = Mth.clamp(value, 0, 100);
                     return;
                  case 4:
                     this.dropperCount = Mth.clamp(value, 1, 32);
                     return;
                  case 5:
                     this.dropperLogic = sanitizeDropperLogic(value);
                     return;
                  case 6:
                     this.dropperPeriod = Mth.clamp(value, 0, 100);
                     return;
                  case 7:
                  case 8:
                  default:
                     return;
                  case 9:
                     this.cooldown = Mth.clamp(value, 0, 400);
                     return;
                  case 10:
                     this.dropperOpenTimer = Mth.clamp(value, 0, 400);
                     return;
                  case 11:
                     this.previousPowered = value != 0;
                     return;
                  case 12:
                     this.dropperFilterMatches[0] = Mth.clamp(value, 0, 2);
                     return;
                  case 13:
                     this.dropperFilterMatches[1] = Mth.clamp(value, 0, 2);
                     return;
                  case 14:
                     this.dropperFilterMatches[2] = Mth.clamp(value, 0, 2);
                     return;
                  case 15:
                     this.machineSlotCursor = Mth.clamp(value, 0, 11);
                     return;
               }
            case FACTORY_PLACER:
               switch (index) {
                  case 0:
                     this.placerLogic = sanitizeTriggerLogic(value);
                     return;
                  case 1:
                     this.previousPowered = value != 0;
                     return;
                  case 2:
                     this.machineSlotCursor = Mth.clamp(value, 0, this.visibleSlotCount(kind) - 1);
                     return;
                  default:
                     return;
               }
            case SMALL_TREE_CUTTER:
            case SMALL_WASTE_INCINERATOR:
            default:
               switch (index) {
                  case 1:
                     this.progress = value;
                     return;
                  case 2:
                     this.fluidAmount = value;
                     return;
                  case 3:
                     this.energy = value * 100;
                     return;
                  case 4:
                  default:
                     return;
                  case 5:
                     this.cooldown = value;
                     return;
               }
            case SMALL_MINERAL_SMELTER:
               switch (index) {
                  case 1: this.progress = Mth.clamp(value, 0, 100); return;
                  case 2: this.fluidAmount = Mth.clamp(value, 0, this.capacityFor(kind)); return;
                  case 3: this.energy = Mth.clamp(value * 100, 0, this.energyCapacity(kind)); return;
                  case 6: this.energy = Mth.clamp(value, 0, this.energyCapacity(kind)); return;
                  case 7: this.mineralMode = Mth.clamp(value, 0, 2); return;
                  case 10: this.mineralTemperature = Mth.clamp(value, 0, 100); return;
                  default: return;
               }
            case SMALL_BLOCK_BREAKER:
               switch (index) {
                  case 2:
                  case 4:
                     return;
                  case 1:
                     this.progress = value;
                     return;
                  case 3:
                     this.processTimeNeeded = Math.max(0, value);
                     return;
                  case 5:
                     this.cooldown = value;
                     return;
                  case 6:
                     this.blockBreakerStatus = Mth.clamp(value, BREAKER_STATUS_NO_TARGET, BREAKER_STATUS_UNBREAKABLE);
                     return;
                  case MachineBlockBreakerDataSync.HARDNESS_LOW_FIELD:
                  case MachineBlockBreakerDataSync.HARDNESS_MIDDLE_FIELD:
                  case MachineBlockBreakerDataSync.HARDNESS_HIGH_FIELD:
                     this.blockBreakerHardnessBits = MachineBlockBreakerDataSync.withHardnessField(this.blockBreakerHardnessBits, index, value);
                     return;
                  case 8:
                     this.blockBreakerPendingItemCount = Math.max(0, value);
                     return;
                  case 9:
                     this.previousPowered = value != 0;
                     return;
                  case 10:
                      this.energy = Mth.clamp(value, 0, this.energyCapacity(kind));
                     return;
                  default:
                     return;
               }
            case SMALL_LAB_FURNACE:
               switch (index) {
                  case 0:
                     this.burnTicks = value;
                     return;
                  case 1:
                     this.fuelBurnTime = value;
                     return;
                  case 2:
                     this.progress = value;
                     return;
                  case 3:
                     this.processTimeNeeded = value;
                     return;
                  case LAB_ENERGY_SYNC_FIELD:
                     this.energy = Mth.clamp(value, 0, this.energyCapacity(kind));
                     return;
                  default:
                     return;
               }
            case SMALL_FREEZER:
               switch (index) {
                  case 1:
                     this.progress = Mth.clamp(value, 0, FREEZER_PROCESS_TICKS);
                     return;
                  case 2:
                     this.fluidAmount = Mth.clamp(value, 0, FREEZER_WATER_CAPACITY);
                     this.fluidType = this.fluidAmount > 0 ? "water" : "";
                     return;
                  case 3:
                     this.energy = Mth.clamp(value, 0, this.energyCapacity(kind));
                     return;
                  default:
                     return;
               }
            case SMALL_ELECTRICAL_FURNACE:
               switch (index) {
                  case 0:
                     this.burnTicks = value;
                     break;
                  case 1:
                     this.energy = Mth.clamp(value, 0, this.energyCapacity(kind));
                     break;
                  case 2:
                     this.progress = value;
                     break;
                  case 3:
                     this.processTimeNeeded = value;
                     break;
                  case 4:
                     this.electricalSpeed = Mth.clamp(value, 0, 3);
                  case 5:
                  case 6:
                  default:
                     break;
                  case 7:
                     this.setPowerConsumptionField(value);
               }
         }
      }
   }

   protected void loadAdditional(CompoundTag tag, Provider registries) {
      super.loadAdditional(tag, registries);
      // Identity and recovery are live animal observations, never machine save state.
      this.milkingState = MilkingState.empty();
      this.milkingRetries.clear();
      this.lastMilkingAttemptId = -1;
      this.items = NonNullList.withSize(
         this.kind() == MachineKind.LABELED_CRATE ? LabeledCrateMenu.CRATE_SLOT_COUNT
            : this.kind() == MachineKind.METAL_CRAFTING_TABLE ? 29 : SLOT_COUNT, ItemStack.EMPTY
      );
      ContainerHelper.loadAllItems(tag, this.items, registries);
      if (this.kind() == MachineKind.SMALL_TREE_CUTTER) {
         this.treeInventoryVersion = !tag.contains("TreeInventoryVersion") ? 0
            : tag.contains("TreeInventoryVersion", Tag.TAG_INT) ? tag.getInt("TreeInventoryVersion") : -1;
      }
      if (this.kind() == MachineKind.METAL_CRAFTING_TABLE) {
         this.items.set(10, ItemStack.EMPTY);
      }
      if (this.kind() == MachineKind.LABELED_CRATE) {
         this.labeledCrateItemEnchantments = tag.contains("LabeledCrateEnchantments")
            ? ItemEnchantments.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get("LabeledCrateEnchantments"))
               .result().orElse(ItemEnchantments.EMPTY)
            : ItemEnchantments.EMPTY;
      }

      this.tickCounter = tag.getInt("TickCounter");
      this.fifoTimer = tag.getInt("FifoTimer");
      this.machineSlotCursor = tag.getInt("MachineSlotCursor");
      this.progress = tag.getInt("Progress");
      this.processTimeNeeded = tag.getInt("ProcessTimeNeeded");
      this.cooldown = tag.getInt("Cooldown");
      this.burnTicks = tag.getInt("BurnTicks");
      this.fuelBurnTime = tag.getInt("FuelBurnTime");
      this.fluidAmount = tag.getInt("FluidAmount");
      this.energy = tag.getInt("Energy");
      this.fluidType = tag.getString("FluidType");
      this.freezerFluidProcess = this.kind() == MachineKind.SMALL_FREEZER && tag.getBoolean("FreezerFluidProcess");
      if (this.kind() == MachineKind.SMALL_BLOCK_BREAKER) {
         this.unreadableBlockBreakerFluid = null;
         this.blockBreakerLubricantTank.setFluid(FluidStack.EMPTY);
         if (tag.contains("BlockBreakerLubricant")) {
            Tag raw = tag.get("BlockBreakerLubricant");
            if (!(raw instanceof CompoundTag savedFluid)
                  || !savedFluid.contains("id", Tag.TAG_STRING)
                  || !savedFluid.contains("amount", Tag.TAG_INT)
                  || !BLOCK_BREAKER_LUBRICANT_ID.toString().equals(savedFluid.getString("id"))
                  || savedFluid.getInt("amount") <= 0
                  || savedFluid.getInt("amount") > BLOCK_BREAKER_LUBRICANT_CAPACITY) {
               this.unreadableBlockBreakerFluid = raw.copy();
            } else {
               FluidStack parsed = FluidStack.parseOptional(registries, savedFluid);
               if (parsed.isEmpty() || !isBlockBreakerLubricant(parsed)) this.unreadableBlockBreakerFluid = savedFluid.copy();
               else this.blockBreakerLubricantTank.setFluid(parsed);
            }
         }

         this.blockBreakerCycleTarget = null;
         this.blockBreakerCyclePosition = null;
         this.blockBreakerCycleAccelerated = false;
         this.blockBreakerCycleEnergyCost = 0;
         if (tag.contains("BlockBreakerCycleTarget", Tag.TAG_COMPOUND)
               && tag.contains("BlockBreakerCyclePosition", Tag.TAG_LONG)
               && tag.contains("BlockBreakerCycleAccelerated", Tag.TAG_BYTE)
               && tag.contains("BlockBreakerCycleEnergyCost", Tag.TAG_INT)) {
            BlockState savedTarget = NbtUtils.readBlockState(
               registries.lookupOrThrow(Registries.BLOCK), tag.getCompound("BlockBreakerCycleTarget")
            );
            int savedCost = tag.getInt("BlockBreakerCycleEnergyCost");
            boolean savedAccelerated = tag.getBoolean("BlockBreakerCycleAccelerated");
            if (!savedTarget.isAir() && this.progress > 0 && this.progress < this.processTimeNeeded
                  && this.processTimeNeeded >= 20 && this.processTimeNeeded <= 200 && savedCost > 0
                  && (!savedAccelerated || this.blockBreakerLubricantTank.getFluidAmount() >= BLOCK_BREAKER_LUBRICANT_PER_SUCCESS)) {
               this.blockBreakerCycleTarget = savedTarget;
               this.blockBreakerCyclePosition = BlockPos.of(tag.getLong("BlockBreakerCyclePosition"));
               this.blockBreakerCycleAccelerated = savedAccelerated;
               this.blockBreakerCycleEnergyCost = savedCost;
            } else {
               this.progress = 0;
               this.processTimeNeeded = 0;
            }
         } else if (tag.contains("BlockBreakerCycleTarget") || tag.contains("BlockBreakerCyclePosition")
               || tag.contains("BlockBreakerCycleAccelerated") || tag.contains("BlockBreakerCycleEnergyCost")
               || !tag.contains("Progress", Tag.TAG_INT) || !tag.contains("ProcessTimeNeeded", Tag.TAG_INT)
               || this.processTimeNeeded < 20 || this.processTimeNeeded > 200
               || this.progress <= 0 || this.progress >= this.processTimeNeeded) {
            // Reject incomplete modern records and invalid legacy progress.
            this.progress = 0;
            this.processTimeNeeded = 0;
         }
       }
      if (this.kind() == MachineKind.SMALL_FREEZER) {
         boolean historicalMarker = tag.contains("FreezerFluidProcess", Tag.TAG_BYTE);
         boolean noBatchVersion = !tag.contains("FreezerBatchVersion");
         boolean currentBatchVersion = tag.contains("FreezerBatchVersion", Tag.TAG_INT)
            && tag.getInt("FreezerBatchVersion") == FREEZER_BATCH_VERSION;
         boolean signedItemBatch = historicalMarker && !this.freezerFluidProcess
            && (noBatchVersion || currentBatchVersion)
            && tag.contains("FreezerBatchInput", Tag.TAG_COMPOUND);
         boolean historicalItemBatch = historicalMarker && !this.freezerFluidProcess
            && noBatchVersion && !tag.contains("FreezerBatchInput")
            && this.progress > 0 && this.progress < FREEZER_PROCESS_TICKS
            && !this.freezerResult(this.items.get(0)).isEmpty();
         // main@e8b21c91 wrote FreezerFluidProcess=false for item work, but no
         // item signature. Only that exact legacy shape may recover paid work.
         // Modern versioned states with an absent signature cannot borrow it.
         this.freezerBatchInput = signedItemBatch
            ? ItemStack.parseOptional(registries, tag.getCompound("FreezerBatchInput"))
            : historicalItemBatch ? this.items.get(0).copyWithCount(1) : ItemStack.EMPTY;
      } else {
         this.freezerBatchInput = ItemStack.EMPTY;
      }
      if (this.kind() == MachineKind.SMALL_FLUID_FUNNEL) {
         this.unreadableFunnelFluid = null;
         this.funnelCaptureProgress = 0;
         this.funnelCaptureSource = null;
         this.funnelCaptureBlock = null;
         this.funnelCaptureFluid = FluidStack.EMPTY;
         if (tag.contains("FunnelFluid") && !tag.contains("FunnelFluid", Tag.TAG_COMPOUND)) {
            this.unreadableFunnelFluid = tag.get("FunnelFluid").copy();
            this.funnelTank.setFluid(FluidStack.EMPTY);
         } else if (tag.contains("FunnelFluid", Tag.TAG_COMPOUND)) {
            CompoundTag savedFluid = tag.getCompound("FunnelFluid");
            FluidStack parsed = FluidStack.parseOptional(registries, savedFluid.getCompound("Fluid"));
            if (savedFluid.getInt("Version") != 1 || parsed.getAmount() > FUNNEL_CAPACITY
                  || (savedFluid.contains("Fluid") && !savedFluid.contains("Fluid", Tag.TAG_COMPOUND))
                  || (!savedFluid.getCompound("Fluid").isEmpty() && parsed.isEmpty())) {
               this.unreadableFunnelFluid = savedFluid.copy(); // Preserve unknown data and refuse operation.
               this.funnelTank.setFluid(FluidStack.EMPTY);
            } else {
               this.funnelTank.setFluid(parsed.copyWithAmount(Math.min(FUNNEL_CAPACITY, parsed.getAmount())));
               CompoundTag pending = savedFluid.getCompound("Pending");
               int work = pending.getInt("Progress");
               FluidStack resource = FluidStack.parseOptional(registries, pending.getCompound("Fluid"));
               if (work > 0 && work < BUCKET_AMOUNT && work % FUNNEL_TRANSFER == 0
                     && pending.contains("Source", Tag.TAG_LONG) && pending.contains("Block", Tag.TAG_COMPOUND) && !resource.isEmpty()) {
                  this.funnelCaptureProgress = work;
                  this.funnelCaptureSource = BlockPos.of(pending.getLong("Source"));
                  this.funnelCaptureBlock = NbtUtils.readBlockState(registries.lookupOrThrow(Registries.BLOCK), pending.getCompound("Block"));
                  this.funnelCaptureFluid = resource.copyWithAmount(BUCKET_AMOUNT);
               }
            }
         } else {
            Fluid legacy = this.fluidForType(this.fluidType);
            this.funnelTank.setFluid(legacy == Fluids.EMPTY || this.fluidAmount <= 0 ? FluidStack.EMPTY
               : new FluidStack(legacy, Math.min(FUNNEL_CAPACITY, this.fluidAmount)));
         }
      }
      if (this.kind() == MachineKind.SMALL_FLUID_FUNNEL && this.unreadableFunnelFluid != null) {
         this.unreadableFunnelLegacyAmount = tag.getInt("FluidAmount");
         this.unreadableFunnelLegacyType = tag.getString("FluidType");
      }
      this.previousPowered = tag.getBoolean("PreviousPowered");
      this.redstoneUpdated = tag.getBoolean("RedstoneUpdated");
      this.manualTrigger = tag.getBoolean("ManualTrigger");
      this.manualRedstoneTrigger = tag.getBoolean("ManualRedstoneTrigger");
      if (this.kind() == MachineKind.FACTORY_HOPPER) {
         this.hopperTickTimer = 0;
         this.hopperCollectionTimer = 0;
         this.cooldown = 0;
         this.redstoneUpdated = false;
         this.manualTrigger = false;
         this.machineSlotCursor = Math.floorMod(this.machineSlotCursor, 18);
      }
      this.mineralCooling = tag.getBoolean("MineralCooling");
      // Legacy saves predate the hybrid; preserve input/output/FE/tank, but reset obsolete work.
      if (this.kind() == MachineKind.SMALL_MINERAL_SMELTER && tag.getInt("MineralHybridVersion") == 1) {
         this.mineralMode = Mth.clamp(tag.getInt("MineralMode"), 0, 2);
         this.mineralBatchMode = Mth.clamp(tag.getInt("MineralBatchMode"), 0, 2);
         this.mineralQueuedMode = Mth.clamp(tag.getInt("MineralQueuedMode"), -1, 2);
         this.mineralModeRevision = Mth.clamp(tag.getInt("MineralModeRevision"), 0, 29999);
         this.mineralTemperature = Mth.clamp(tag.getInt("MineralTemperature"), 0, 100);
         this.mineralBatchActive = tag.getBoolean("MineralBatchActive");
         int savedHeatTickRemainder = tag.getInt("MineralHeatTickRemainder");
         this.mineralHeatTickRemainder = this.mineralBatchActive && !this.mineralCooling
            && savedHeatTickRemainder >= 0 && savedHeatTickRemainder < MINERAL_HEAT_TICK_PERIOD
            ? savedHeatTickRemainder : 0;
         this.mineralBatchInput = ItemStack.parseOptional(registries, tag.getCompound("MineralBatchInput"));
      } else if (this.kind() == MachineKind.SMALL_MINERAL_SMELTER) {
         this.progress = 0;
         this.mineralCooling = false;
         this.mineralHeatTickRemainder = 0;
         this.mineralBatchInput = ItemStack.EMPTY;
      }
      if (this.kind() == MachineKind.SMALL_MINERAL_SMELTER) {
         int version = tag.getInt("MineralAutoVersion");
         this.mineralLegacyBatch = version < 1 ? this.mineralBatchActive
            : tag.getBoolean("MineralLegacyBatch") && this.mineralBatchActive;
         this.mineralAutoRecipe = version >= 1 && this.mineralBatchActive && !this.mineralLegacyBatch
            ? Mth.clamp(tag.getInt("MineralAutoRecipe"), -1, 2) : -1;
         this.mineralInputLava = version >= 1
            ? Mth.clamp(tag.getInt("MineralInputLava"), 0, this.fluidAmount) : 0;
         this.mineralQueuedMode = -1; // Never carry a hidden next-recipe preference.
         if (this.mineralBatchActive && !this.mineralLegacyBatch && this.mineralAutoRecipe < 0) {
            this.mineralBatchActive = false;
            this.progress = 0;
         }
      }
      this.hopperRange = Mth.clamp(tag.getInt("HopperRange"), 0, 4);
      this.hopperTransferCount = Mth.clamp(tag.getInt("HopperTransferCount"), 1, 32);
      this.hopperLogic = sanitizeTriggerLogic(savedIntOrDefault(tag, "HopperLogic", 3));
      this.hopperPeriod = Mth.clamp(tag.getInt("HopperPeriod"), 0, 100);
      this.dropperSpeed = Mth.clamp(savedIntOrDefault(tag, "DropperSpeed", 10), 0, 100);
      this.dropperXDeviation = Mth.clamp(tag.getInt("DropperXDeviation"), -100, 100);
      this.dropperYDeviation = Mth.clamp(tag.getInt("DropperYDeviation"), -100, 100);
      this.dropperNoise = Mth.clamp(tag.getInt("DropperNoise"), 0, 100);
      this.dropperCount = Mth.clamp(savedIntOrDefault(tag, "DropperCount", 1), 1, 32);
      this.dropperLogic = sanitizeDropperLogic(savedIntOrDefault(tag, "DropperLogic", 2));
      this.dropperPeriod = Mth.clamp(tag.getInt("DropperPeriod"), 0, 100);
      this.dropperOpenTimer = Mth.clamp(tag.getInt("DropperOpenTimer"), 0, 400);

      for (int i = 0; i < this.dropperFilterMatches.length; i++) {
         this.dropperFilterMatches[i] = Mth.clamp(tag.getInt("DropperFilterMatch" + i), 0, 2);
      }

      this.placerLogic = sanitizeTriggerLogic(savedIntOrDefault(tag, "PlacerLogic", 6));
      this.electricalSpeed = Mth.clamp(savedIntOrDefault(tag, "ElectricalSpeed", 1), 0, 3);
      this.powerConsumptionField = tag.getInt("PowerConsumptionField");

      for (int i = 0; i < 2; i++) {
         this.labelLines[i] = sanitizeLabelLine(tag.getString("LabelLine" + i));
      }

      this.normalizeLoadedState();
   }

   private static int savedIntOrDefault(CompoundTag tag, String key, int defaultValue) {
      return tag.contains(key, Tag.TAG_INT) ? tag.getInt(key) : defaultValue;
   }

   protected void saveAdditional(CompoundTag tag, Provider registries) {
      super.saveAdditional(tag, registries);
      if (this.kind() == MachineKind.SMALL_TREE_CUTTER) {
         // Do not mark old contents migrated if saved before their first server tick.
         if (this.treeInventoryVersion == 0) tag.remove("TreeInventoryVersion");
         else tag.putInt("TreeInventoryVersion", this.treeInventoryVersion);
      }
      if (this.kind() == MachineKind.METAL_CRAFTING_TABLE) {
         ItemStack result = (ItemStack)this.items.get(10);
         this.items.set(10, ItemStack.EMPTY);
         ContainerHelper.saveAllItems(tag, this.items, registries);
         this.items.set(10, result);
      } else {
         ContainerHelper.saveAllItems(tag, this.items, registries);
      }

      if (this.kind() == MachineKind.LABELED_CRATE) {
         if (this.labeledCrateItemEnchantments.isEmpty()) {
            tag.remove("LabeledCrateEnchantments");
         } else {
            ItemEnchantments.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), this.labeledCrateItemEnchantments)
               .result().ifPresent(value -> tag.put("LabeledCrateEnchantments", value));
         }
      }

      tag.putInt("TickCounter", this.tickCounter);
      tag.putInt("FifoTimer", this.fifoTimer);
      tag.putInt("MachineSlotCursor", this.machineSlotCursor);
      tag.putInt("Progress", this.progress);
      if (this.kind() == MachineKind.SMALL_FREEZER) {
         tag.putInt("FreezerBatchVersion", FREEZER_BATCH_VERSION);
         tag.putBoolean("FreezerFluidProcess", this.freezerFluidProcess);
         if (!this.freezerBatchInput.isEmpty())
            tag.put("FreezerBatchInput", this.freezerBatchInput.save(registries));
         else tag.remove("FreezerBatchInput");
      }
      tag.putInt("ProcessTimeNeeded", this.processTimeNeeded);
      if (this.kind() != MachineKind.FACTORY_HOPPER) tag.putInt("Cooldown", this.cooldown);
      tag.putInt("BurnTicks", this.burnTicks);
      tag.putInt("FuelBurnTime", this.fuelBurnTime);
      tag.putInt("FluidAmount", this.kind() == MachineKind.SMALL_FLUID_FUNNEL && this.unreadableFunnelFluid != null
         ? this.unreadableFunnelLegacyAmount : this.fluidAmount);
      tag.putInt("Energy", this.energy);
      tag.putString("FluidType", this.kind() == MachineKind.SMALL_FLUID_FUNNEL && this.unreadableFunnelFluid != null
         ? this.unreadableFunnelLegacyType : this.fluidType);
      if (this.kind() == MachineKind.SMALL_FLUID_FUNNEL) {
         if (this.unreadableFunnelFluid != null) tag.put("FunnelFluid", this.unreadableFunnelFluid.copy());
         else {
            CompoundTag savedFluid = this.funnelTank.writeToNBT(registries, new CompoundTag());
            savedFluid.putInt("Version", 1);
            if (this.funnelCaptureProgress > 0 && this.funnelCaptureSource != null && this.funnelCaptureBlock != null && !this.funnelCaptureFluid.isEmpty()) {
               CompoundTag pending = new CompoundTag();
               pending.putInt("Progress", this.funnelCaptureProgress);
               pending.putLong("Source", this.funnelCaptureSource.asLong());
               pending.put("Block", NbtUtils.writeBlockState(this.funnelCaptureBlock));
               pending.put("Fluid", this.funnelCaptureFluid.save(registries));
               savedFluid.put("Pending", pending);
            }
            tag.put("FunnelFluid", savedFluid);
         }
      }
      if (this.kind() == MachineKind.SMALL_BLOCK_BREAKER) {
         if (this.unreadableBlockBreakerFluid != null) tag.put("BlockBreakerLubricant", this.unreadableBlockBreakerFluid.copy());
         else if (this.blockBreakerLubricantTank.getFluidAmount() > 0) {
            tag.put("BlockBreakerLubricant", this.blockBreakerLubricantTank.getFluid().save(registries));
         }
         if (this.blockBreakerCycleTarget != null) {
            tag.put("BlockBreakerCycleTarget", NbtUtils.writeBlockState(this.blockBreakerCycleTarget));
            tag.putLong("BlockBreakerCyclePosition", this.blockBreakerCyclePosition.asLong());
            tag.putBoolean("BlockBreakerCycleAccelerated", this.blockBreakerCycleAccelerated);
            tag.putInt("BlockBreakerCycleEnergyCost", this.blockBreakerCycleEnergyCost);
         }
      }
      tag.putBoolean("PreviousPowered", this.previousPowered);
      if (this.kind() != MachineKind.FACTORY_HOPPER) {
         tag.putBoolean("RedstoneUpdated", this.redstoneUpdated);
         tag.putBoolean("ManualTrigger", this.manualTrigger);
      }
      tag.putBoolean("ManualRedstoneTrigger", this.manualRedstoneTrigger);
      tag.putBoolean("MineralCooling", this.mineralCooling);
      if (this.kind() == MachineKind.SMALL_MINERAL_SMELTER) {
         tag.putInt("MineralAutoVersion", 1);
         tag.putInt("MineralAutoRecipe", this.mineralAutoRecipe);
         tag.putInt("MineralInputLava", this.mineralInputLava);
         tag.putBoolean("MineralLegacyBatch", this.mineralLegacyBatch);
         tag.putInt("MineralHybridVersion", 1);
         tag.putInt("MineralMode", this.mineralMode);
         tag.putInt("MineralBatchMode", this.mineralBatchMode);
         tag.putInt("MineralQueuedMode", this.mineralQueuedMode);
         tag.putInt("MineralModeRevision", this.mineralModeRevision);
         tag.putInt("MineralTemperature", this.mineralTemperature);
         tag.putBoolean("MineralBatchActive", this.mineralBatchActive);
         tag.putInt("MineralHeatTickRemainder", this.mineralHeatTickRemainder);
         if (!this.mineralBatchInput.isEmpty()) tag.put("MineralBatchInput", this.mineralBatchInput.save(registries));
      }
      tag.putInt("HopperRange", this.hopperRange);
      tag.putInt("HopperTransferCount", this.hopperTransferCount);
      tag.putInt("HopperLogic", this.hopperLogic);
      tag.putInt("HopperPeriod", this.hopperPeriod);
      tag.putInt("DropperSpeed", this.dropperSpeed);
      tag.putInt("DropperXDeviation", this.dropperXDeviation);
      tag.putInt("DropperYDeviation", this.dropperYDeviation);
      tag.putInt("DropperNoise", this.dropperNoise);
      tag.putInt("DropperCount", this.dropperCount);
      tag.putInt("DropperLogic", this.dropperLogic);
      tag.putInt("DropperPeriod", this.dropperPeriod);
      tag.putInt("DropperOpenTimer", this.dropperOpenTimer);

      for (int i = 0; i < this.dropperFilterMatches.length; i++) {
         tag.putInt("DropperFilterMatch" + i, this.dropperFilterMatches[i]);
      }

      tag.putInt("PlacerLogic", this.placerLogic);
      tag.putInt("ElectricalSpeed", this.electricalSpeed);
      tag.putInt("PowerConsumptionField", this.powerConsumptionField);

      for (int i = 0; i < 2; i++) {
         tag.putString("LabelLine" + i, this.labelLines[i]);
      }
   }

   public CompoundTag getUpdateTag(Provider registries) {
      CompoundTag tag = super.getUpdateTag(registries);
      this.saveAdditional(tag, registries);
      return tag;
   }

   public ClientboundBlockEntityDataPacket getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }

   /** ED 1.3.29 EdHopper semantics (Stefan Wilhelm, MIT); modern safe item handlers retained. */
   private void tickFactoryHopper(boolean powered) {
      if (this.level == null || --this.hopperTickTimer > 0) return;
      this.hopperTickTimer = 10;
      boolean allowed = this.logicAllowsTrigger(this.hopperLogic, this.previousPowered);
      boolean pulse = (this.hopperLogic & 6) == 0;
      boolean trigger = (this.hopperLogic & 4) != 0 || allowed && (this.redstoneUpdated || !pulse);
      boolean dirty = this.redstoneUpdated || this.previousPowered != powered;
      this.redstoneUpdated = this.previousPowered != powered;
      this.previousPowered = powered;
      if (dirty) this.setChanged();
      Direction output = this.facing(this.getBlockState());
      Direction input = output == Direction.UP ? Direction.DOWN : Direction.UP;
      if (allowed || pulse) {
         BlockPos sourcePos = this.worldPosition.relative(input);
         if (this.level.hasChunkAt(sourcePos)) {
         IItemHandler source = this.level.getCapability(ItemHandler.BLOCK, sourcePos, input.getOpposite());
         if (source != null) this.pullHopperItems(source, this.hopperTransferCount);
         else {
            BlockEntity neighbor = this.level.getBlockEntity(sourcePos);
            if (neighbor instanceof Container container)
               this.pullHopperItems(this.hopperContainerHandler(container, input.getOpposite()), this.hopperTransferCount);
            source = this.hopperEntityInventory(sourcePos);
            if (source != null) this.pullHopperItems(source, this.hopperTransferCount);
         }
         if (source == null && (this.hopperCollectionTimer -= 10) <= 0) {
            this.hopperCollectionTimer = 50;
            this.collectNearbyItems(input);
         }
         }
      }
      if (trigger && this.cooldown <= 0) {
         this.cooldown = 10 + this.hopperPeriod * 2;
         this.pushItems(output, this.hopperTransferCount);
      }
   }

   public void hopperNeighborChanged() {
      if (this.kind() != MachineKind.FACTORY_HOPPER || this.level == null || this.level.isClientSide) return;
      boolean powered = this.level.hasNeighborSignal(this.worldPosition);
      if (this.previousPowered != powered) this.redstoneUpdated = true;
      this.previousPowered = powered;
      this.hopperTickTimer = 1;
      this.setChanged();
   }

   public void beginHopperPlayerBreak(boolean creative) {
      if (this.kind() != MachineKind.FACTORY_HOPPER) return;
      this.hopperPlayerBreakPending = !creative;
      if (creative) { this.hopperDropHandled = true; this.clearContent(); }
   }

   public boolean consumeHopperPlayerBreak() {
      boolean pending = this.hopperPlayerBreakPending;
      this.hopperPlayerBreakPending = false;
      return pending;
   }

   public boolean hopperDropHandled() { return this.hopperDropHandled; }

   public void explodeHopperContents() {
      if (this.kind() != MachineKind.FACTORY_HOPPER || this.hopperDropHandled || this.level == null) return;
      this.hopperDropHandled = true;
      if (this.level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOBLOCKDROPS))
         Containers.dropContents(this.level, this.worldPosition, this);
      this.clearContent();
   }

   /** Whitelisted portable state; never carry an arbitrary block entity id or runtime work. */
   public CompoundTag portableHopperData() {
      CompoundTag tag = new CompoundTag();
      if (this.kind() != MachineKind.FACTORY_HOPPER || this.isEmpty() || this.level == null) return tag;
      ContainerHelper.saveAllItems(tag, this.items, this.level.registryAccess());
      tag.putInt("HopperRange", this.hopperRange);
      tag.putInt("HopperTransferCount", this.hopperTransferCount);
      tag.putInt("HopperLogic", this.hopperLogic);
      tag.putInt("HopperPeriod", this.hopperPeriod);
      tag.putInt("MachineSlotCursor", Math.floorMod(this.machineSlotCursor, 18));
      return tag;
   }

   public void restorePortableHopperData(CompoundTag tag) {
      if (this.kind() != MachineKind.FACTORY_HOPPER || this.level == null) return;
      NonNullList<ItemStack> imported = NonNullList.withSize(this.items.size(), ItemStack.EMPTY);
      ContainerHelper.loadAllItems(tag, imported, this.level.registryAccess());
      for (int slot = 0; slot < this.items.size(); slot++) this.items.set(slot, imported.get(slot));
      this.hopperRange = Mth.clamp(tag.getInt("HopperRange"), 0, 4);
      this.hopperTransferCount = Mth.clamp(tag.getInt("HopperTransferCount"), 1, 32);
      this.hopperLogic = sanitizeTriggerLogic(savedIntOrDefault(tag, "HopperLogic", 3));
      this.hopperPeriod = Mth.clamp(tag.getInt("HopperPeriod"), 0, 100);
      this.machineSlotCursor = Math.floorMod(tag.getInt("MachineSlotCursor"), 18);
      this.previousPowered = false;
      this.redstoneUpdated = false;
      this.manualTrigger = false;
      this.hopperTickTimer = this.hopperCollectionTimer = this.cooldown = 0;
      this.setChanged();
   }

   public void hopperItemFell() {
      if (this.kind() == MachineKind.FACTORY_HOPPER) this.hopperCollectionTimer = 0;
   }

   private void tickFactoryDropper(boolean powered) {
      if (this.level != null) {
         if (this.dropperOpenTimer > 0) {
            this.dropperOpenTimer--;
         }

         if (this.dropperOpenTimer <= 0) {
            this.setBooleanProperty(MachineBlocks.OPEN, false);
         }

         if (this.tickCounter % 4 == 0) {
            this.updateDropperFilters();
            boolean continuousMode = (this.dropperLogic & 16) != 0;
            boolean redstoneTrigger = this.manualRedstoneTrigger || powered && (this.redstoneUpdated || continuousMode) || (this.dropperLogic & 32) != 0;
            boolean filterDefined = false;
            boolean filterTrigger = false;
            int matched = 0;
            int defined = 0;

            for (int filter : this.dropperFilterMatches) {
               if (filter > 0) {
                  defined++;
                  filterDefined = true;
               }

               if (filter > 1) {
                  matched++;
               }
            }

            if (filterDefined) {
               filterTrigger = matched > 0;
               if ((this.dropperLogic & 1) != 0 && matched != defined) {
                  filterTrigger = false;
               }
            }

            boolean trigger = this.manualTrigger
               || (filterDefined ? ((this.dropperLogic & 2) != 0 ? filterTrigger && redstoneTrigger : filterTrigger || redstoneTrigger) : redstoneTrigger);
            this.manualTrigger = false;
            this.manualRedstoneTrigger = false;
            this.redstoneUpdated = false;
            if (this.hasDropperCandidate(filterTrigger) && (trigger || filterTrigger || redstoneTrigger)) {
               this.dropperOpenTimer = 40;
               this.setBooleanProperty(MachineBlocks.OPEN, true);
            }

            if (trigger && this.cooldown <= 0) {
               Direction direction = this.facing(this.getBlockState());
               boolean dropped = filterTrigger ? this.dropFilteredStacks(direction) : this.dropRoundRobinStack(direction);
               if (dropped) {
                  this.cooldown = 10 + this.dropperPeriod * 2;
                  this.dropperOpenTimer = 40;
                  this.setBooleanProperty(MachineBlocks.OPEN, true);
                  this.level.playSound(null, this.worldPosition, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 0.1F, 4.0F);
                  this.setChanged();
                  this.updateComparator();
               }
            }
         }
      }
   }

   private void tickFactoryPlacer(boolean powered) {
      if (this.level != null && this.tickCounter % 10 == 0) {
         boolean redstoneAllowed = this.logicAllowsTrigger(this.placerLogic, powered);
         boolean continuousMode = (this.placerLogic & 2) != 0;
         boolean trigger = (this.placerLogic & 4) != 0 || this.manualTrigger || redstoneAllowed && (this.redstoneUpdated || continuousMode);
         boolean triggeredByManual = this.manualTrigger;
         boolean triggeredByEdge = redstoneAllowed && this.redstoneUpdated;
         boolean shouldSpitFailedPlacement = triggeredByManual || triggeredByEdge;
         this.manualTrigger = false;
         this.redstoneUpdated = false;
         if (trigger && this.cooldown <= 0) {
            Direction direction = this.facing(this.getBlockState());
            BlockPos target = this.worldPosition.relative(direction);
            int[] slots = this.slotsUpTo(this.visibleSlotCount(this.kind()));

            for (int offset = 0; offset < slots.length; offset++) {
               int slotIndex = (this.machineSlotCursor + offset) % slots.length;
               ItemStack slot = (ItemStack)this.items.get(slotIndex);
               if (!slot.isEmpty() && isFactoryPlacerItem(slot)) {
                  ItemStack placing = slot.copyWithCount(1);
                  if (!this.level.getBlockState(target).canBeReplaced()) {
                     if (shouldSpitFailedPlacement) {
                        this.spitOut(direction, slotIndex, false);
                     }
                  } else {
                     boolean placed = false;
                     if (slot.getItem() instanceof BlockItem blockItem) {
                        DirectionalPlaceContext context = new DirectionalPlaceContext(this.level, target, direction.getOpposite(), placing, direction);
                        InteractionResult result = blockItem.place(context);
                        placed = result.consumesAction();
                        if (!placed && this.level.getBlockState(target).canBeReplaced()) {
                           BlockState fallback = blockItem.getBlock().defaultBlockState();
                           placed = !fallback.isAir() && fallback.canSurvive(this.level, target) && this.level.setBlock(target, fallback, 3);
                        }
                     } else {
                        BlockState crop = cropForSeed(slot);
                        if (crop != null && this.level.getBlockState(target.below()).is(Blocks.FARMLAND) && crop.canSurvive(this.level, target)) {
                           placed = this.level.setBlock(target, crop, 3);
                        }
                     }

                     if (placed) {
                        slot.shrink(1);
                        this.machineSlotCursor = (slotIndex + 1) % slots.length;
                        this.cooldown = 4;
                        this.setChanged();
                        this.updateComparator();
                        return;
                     }

                     if (shouldSpitFailedPlacement) {
                        this.spitOut(direction, slotIndex, false);
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean isFactoryPlacerItem(ItemStack stack) {
      return stack.getItem() instanceof BlockItem || cropForSeed(stack) != null;
   }

   private static BlockState cropForSeed(ItemStack stack) {
      if (stack.is(Items.WHEAT_SEEDS)) {
         return Blocks.WHEAT.defaultBlockState();
      } else if (stack.is(Items.BEETROOT_SEEDS)) {
         return Blocks.BEETROOTS.defaultBlockState();
      } else if (stack.is(Items.MELON_SEEDS)) {
         return Blocks.MELON_STEM.defaultBlockState();
      } else if (stack.is(Items.PUMPKIN_SEEDS)) {
         return Blocks.PUMPKIN_STEM.defaultBlockState();
      } else if (stack.is(Items.TORCHFLOWER_SEEDS)) {
         return Blocks.TORCHFLOWER_CROP.defaultBlockState();
      } else {
         return stack.is(Items.PITCHER_POD) ? Blocks.PITCHER_CROP.defaultBlockState() : null;
      }
   }

   private void tickBlockBreaker(boolean powered) {
      if (this.level != null) {
         this.fillBlockBreakerOutput();
         this.blockBreakerPendingItemCount = this.blockBreakerPendingItemCount();
         Direction direction = this.facing(this.getBlockState());
         BlockPos target = this.worldPosition.relative(direction);
         BlockState targetState = this.level.getBlockState(target);
         float hardness = targetState.isAir() ? 0.0F : targetState.getDestroySpeed(this.level, target);
         this.blockBreakerHardnessBits = Float.floatToIntBits(targetState.isAir() ? 0.0F : hardness);
         if (this.blockBreakerCycleTarget != null && (!this.blockBreakerCycleTarget.equals(targetState)
               || !target.equals(this.blockBreakerCyclePosition))) {
            this.clearBlockBreakerCycle();
            this.progress = 0;
            this.processTimeNeeded = 0;
         }
         if (powered) {
            this.blockBreakerStatus = BREAKER_STATUS_REDSTONE_STOP;
            this.progress = 0;
            this.processTimeNeeded = 0;
            this.clearBlockBreakerCycle();
            this.setBooleanProperty(MachineBlocks.ACTIVE, false);
         } else if (this.cooldown > 0) {
            this.blockBreakerStatus = BREAKER_STATUS_COOLDOWN;
            this.setBooleanProperty(MachineBlocks.ACTIVE, false);
         } else if (targetState.isAir()) {
            this.blockBreakerStatus = BREAKER_STATUS_NO_TARGET;
            this.progress = 0;
            this.processTimeNeeded = 0;
            this.clearBlockBreakerCycle();
            this.setBooleanProperty(MachineBlocks.ACTIVE, false);
         } else if (hardness < 0.0F) {
            this.blockBreakerStatus = BREAKER_STATUS_UNBREAKABLE;
            this.progress = 0;
            this.processTimeNeeded = 0;
            this.clearBlockBreakerCycle();
            this.setBooleanProperty(MachineBlocks.ACTIVE, false);
         } else {
            if (this.blockBreakerCycleTarget == null && this.progress > 0) {
               // Legacy saves paid for elapsed normal ticks without recording a target.
               if (this.processTimeNeeded == this.blockBreakerProcessTicks(targetState, target)) {
                  this.blockBreakerCycleTarget = targetState;
                  this.blockBreakerCyclePosition = target;
                  this.blockBreakerCycleEnergyCost = blockBreakerEnergyCostPerBlock(hardness);
               } else {
                  this.progress = 0;
                  this.processTimeNeeded = 0;
               }
               this.setChanged();
            }
            int requiredTicks = this.processTimeNeeded;
            int energyCost;
            if (this.blockBreakerCycleTarget == null) {
               int normalTicks = this.blockBreakerProcessTicks(targetState, target);
               boolean accelerated = this.blockBreakerLubricantTank.getFluidAmount() >= BLOCK_BREAKER_LUBRICANT_PER_SUCCESS;
               requiredTicks = accelerated ? Math.max(20, (normalTicks + 1) / 2) : normalTicks;
               int cycleCost = blockBreakerEnergyCostPerBlock(hardness);
               this.processTimeNeeded = requiredTicks;
               if (!this.canBlockBreakerStoreDrops(target, targetState)) {
                  this.blockBreakerStatus = BREAKER_STATUS_OUTPUT_BLOCKED;
                  this.setBooleanProperty(MachineBlocks.ACTIVE, false);
                  return;
               }
               energyCost = this.blockBreakerEnergyCostPerTick(cycleCost, 0, requiredTicks);
               if (energyCost <= 0 || this.energy < energyCost) {
                  this.blockBreakerStatus = BREAKER_STATUS_WAITING_FOR_ENERGY;
                  this.setBooleanProperty(MachineBlocks.ACTIVE, false);
                  return;
               }
               this.blockBreakerCycleTarget = targetState;
               this.blockBreakerCyclePosition = target;
               this.blockBreakerCycleAccelerated = accelerated;
               this.blockBreakerCycleEnergyCost = cycleCost;
               this.progress = 0;
            } else {
               if (requiredTicks < 20 || requiredTicks > 200 || this.blockBreakerCycleEnergyCost <= 0) {
                  this.clearBlockBreakerCycle();
                  this.progress = 0;
                  this.processTimeNeeded = 0;
                  this.setBooleanProperty(MachineBlocks.ACTIVE, false);
                  return;
               }
               if (!this.canBlockBreakerStoreDrops(target, targetState)) {
                  this.blockBreakerStatus = BREAKER_STATUS_OUTPUT_BLOCKED;
                  this.setBooleanProperty(MachineBlocks.ACTIVE, false);
                  return;
               }
               energyCost = this.blockBreakerEnergyCostPerTick(this.blockBreakerCycleEnergyCost, this.progress, requiredTicks);
               if (energyCost <= 0 || this.energy < energyCost) {
                  this.blockBreakerStatus = BREAKER_STATUS_WAITING_FOR_ENERGY;
                  this.setBooleanProperty(MachineBlocks.ACTIVE, false);
                  return;
               }
            }

            this.blockBreakerStatus = BREAKER_STATUS_WORKING;
            this.energy -= energyCost;
            this.progress++;
            this.setBooleanProperty(MachineBlocks.ACTIVE, true);
            if (this.progress < this.processTimeNeeded) {
               this.setChanged();
            } else {
               if (this.destroyBlockIntoDropBuffer(target, targetState)) {
                  if (this.blockBreakerCycleAccelerated) {
                     FluidStack stored = this.blockBreakerLubricantTank.getFluid();
                     if (stored.getAmount() >= BLOCK_BREAKER_LUBRICANT_PER_SUCCESS) {
                        this.blockBreakerLubricantTank.setFluid(stored.getAmount() == BLOCK_BREAKER_LUBRICANT_PER_SUCCESS
                           ? FluidStack.EMPTY : stored.copyWithAmount(stored.getAmount() - BLOCK_BREAKER_LUBRICANT_PER_SUCCESS));
                     }
                  }
                  this.progress = 0;
                  this.processTimeNeeded = 0;
                  this.clearBlockBreakerCycle();
                  this.cooldown = 12;
                  this.fillBlockBreakerOutput();
                  this.blockBreakerPendingItemCount = this.blockBreakerPendingItemCount();
                  this.setChanged();
                  this.updateComparator();
               } else {
                  this.blockBreakerStatus = BREAKER_STATUS_OUTPUT_BLOCKED;
                  this.progress = Math.max(0, this.progress - 1);
                  this.setBooleanProperty(MachineBlocks.ACTIVE, false);
                  this.energy = Math.min(this.energyCapacity(this.kind()), this.energy + energyCost);
                  this.setChanged();
                  this.updateComparator();
               }
            }
         }
      }
   }

   private void clearBlockBreakerCycle() {
      this.blockBreakerCycleTarget = null;
      this.blockBreakerCyclePosition = null;
      this.blockBreakerCycleAccelerated = false;
      this.blockBreakerCycleEnergyCost = 0;
   }

   public static int blockBreakerEnergyCostPerBlock(float hardness) {
      if (Float.isNaN(hardness) || hardness <= 0.0F) {
         return BLOCK_BREAKER_BASE_ENERGY_COST;
      }

      double cost = BLOCK_BREAKER_BASE_ENERGY_COST + BLOCK_BREAKER_ENERGY_COST_PER_HARDNESS * (double)hardness;
      if (!Double.isFinite(cost) || cost >= Integer.MAX_VALUE) {
         return Integer.MAX_VALUE;
      }
      return Math.max(BLOCK_BREAKER_BASE_ENERGY_COST, (int)Math.round(cost));
   }

   private int blockBreakerEnergyCostPerTick(float hardness, int elapsedTicks, int totalTicks) {
      return this.blockBreakerEnergyCostPerTick(blockBreakerEnergyCostPerBlock(hardness), elapsedTicks, totalTicks);
   }

   private int blockBreakerEnergyCostPerTick(int totalCost, int elapsedTicks, int totalTicks) {
      if (totalTicks <= 0) {
         return 0;
      }

      int elapsed = Mth.clamp(elapsedTicks, 0, totalTicks - 1);
      long costBefore = (long)totalCost * elapsed / totalTicks;
      long costAfter = totalCost * (elapsed + 1L) / totalTicks;
      return (int)(costAfter - costBefore);
   }

   private int blockBreakerEnergyInputRemaining() {
      int usedThisTick = this.blockBreakerEnergyInputTick == this.tickCounter ? this.blockBreakerEnergyInputThisTick : 0;
      return Math.max(0, BLOCK_BREAKER_MAX_ENERGY_INPUT_PER_TICK - usedThisTick);
   }

   private void recordBlockBreakerEnergyInput(int received) {
      if (this.blockBreakerEnergyInputTick != this.tickCounter) {
         this.blockBreakerEnergyInputTick = this.tickCounter;
         this.blockBreakerEnergyInputThisTick = 0;
      }
      this.blockBreakerEnergyInputThisTick = Math.min(
         BLOCK_BREAKER_MAX_ENERGY_INPUT_PER_TICK,
         this.blockBreakerEnergyInputThisTick + received
      );
   }

   private boolean canBlockBreakerStoreDrops(BlockPos target, BlockState targetState) {
      if (!(this.level instanceof ServerLevel serverLevel) || targetState.isAir()) {
         return false;
      }
      BlockEntity targetEntity = this.level.getBlockEntity(target);
      List<ItemStack> drops = Block.getDrops(targetState, serverLevel, target, targetEntity);
      return this.canInsertAllIntoSlots(drops, this.accessibleSlots());
   }

   private boolean fillBlockBreakerOutput() {
      if (this.kind() != MachineKind.SMALL_BLOCK_BREAKER || this.items.isEmpty()) {
         return false;
      }

      ItemStack output = (ItemStack)this.items.get(0);
      boolean changed = false;
      // Slots 1-9 were visible in the old ten-slot GUI; drain only this legacy range after upgrade.
      for (int slot = 1; slot <= BREAKER_LEGACY_OUTPUT_SLOT_END && slot < this.items.size(); slot++) {
         ItemStack queued = (ItemStack)this.items.get(slot);
         if (queued.isEmpty()) {
            continue;
         }

         if (output.isEmpty()) {
            int move = Math.min(queued.getCount(), Math.min(queued.getMaxStackSize(), this.getMaxStackSize(queued)));
            this.items.set(0, queued.copyWithCount(move));
            queued.shrink(move);
            if (queued.isEmpty()) {
               this.items.set(slot, ItemStack.EMPTY);
            }
            output = (ItemStack)this.items.get(0);
            changed = true;
         } else if (ItemStack.isSameItemSameComponents(output, queued)) {
            int limit = Math.min(output.getMaxStackSize(), this.getMaxStackSize(output));
            int move = Math.min(queued.getCount(), Math.max(0, limit - output.getCount()));
            if (move > 0) {
               output.grow(move);
               queued.shrink(move);
               if (queued.isEmpty()) {
                  this.items.set(slot, ItemStack.EMPTY);
               }
               changed = true;
            }
         }
      }

      if (changed) {
         this.setChanged();
         this.updateComparator();
      }
      return changed;
   }

   private int blockBreakerPendingItemCount() {
      int count = 0;
      for (int slot = 1; slot <= BREAKER_LEGACY_OUTPUT_SLOT_END && slot < this.items.size(); slot++) {
         count = Math.min(32767, count + ((ItemStack)this.items.get(slot)).getCount());
      }
      return count;
   }

   private boolean destroyBlockIntoDropBuffer(BlockPos target, BlockState targetState) {
      if (!(this.level instanceof ServerLevel serverLevel) || targetState.isAir()) {
         return false;
      }

      BlockEntity targetEntity = this.level.getBlockEntity(target);
      List<ItemStack> drops = Block.getDrops(targetState, serverLevel, target, targetEntity);
      int[] slots = this.accessibleSlots();
      if (!this.canInsertAllIntoSlots(drops, slots)) {
         return false;
      }

      MachineBlockEntity crate = targetEntity instanceof MachineBlockEntity machine && machine.kind() == MachineKind.LABELED_CRATE
         ? machine
         : null;
      if (crate != null && !crate.beginLabeledCrateDropHandling()) {
         return false;
      }
      if (!this.level.destroyBlock(target, false, null, 512)) {
         if (crate != null) {
            crate.consumeLabeledCrateDropHandling();
         }
         return false;
      }

      for (ItemStack drop : drops) {
         this.insertIntoSlots(drop.copy(), slots);
      }

      return true;
   }

   private int blockBreakerProcessTicks(BlockState targetState, BlockPos target) {
      if (this.level != null && !targetState.isAir()) {
         float hardness = targetState.getDestroySpeed(this.level, target);
         if (hardness < 0.0F) {
            return 0;
         }
         long ticks = 20L + Math.round(hardness * 20.0F);
         return (int)Math.max(20L, Math.min(200L, ticks));
      } else {
         return 0;
      }
   }

   /** Drain-only compatibility storage: never admit newly harvested or inserted items here.
    * Keep every old position in the existing save format, including the formerly hidden 10-26.
    * Moving only server-side, on ticks, keeps capability simulations and menu reads inert.
    */
   private boolean drainTreeCutterLegacyItems() {
      ItemStack output = this.items.get(0);
      boolean changed = false;
      boolean pending = false;
      for (int slot = 1; slot < this.items.size(); slot++) {
         ItemStack legacy = this.items.get(slot);
         if (legacy.isEmpty()) continue;
         int move = output.isEmpty()
            ? Math.min(legacy.getCount(), Math.min(legacy.getMaxStackSize(), this.getMaxStackSize(legacy)))
            : ItemStack.isSameItemSameComponents(output, legacy)
               ? Math.min(legacy.getCount(), Math.max(0, Math.min(output.getMaxStackSize(), this.getMaxStackSize(output)) - output.getCount()))
               : 0;
         if (move > 0) {
            if (output.isEmpty()) {
               output = legacy.copyWithCount(move);
               this.items.set(0, output);
            } else {
               output.grow(move);
            }
            legacy.shrink(move);
            if (legacy.isEmpty()) this.items.set(slot, ItemStack.EMPTY);
            changed = true;
         }
         pending |= !legacy.isEmpty();
      }
      if (changed) {
         this.setChanged();
         this.updateComparator();
      }
      return pending;
   }

   private void migrateTreeCutterInventory() {
      if (this.treeInventoryVersion != 0) return;
      // Authorized legacy-log discard is deliberately narrow: preserve modded/customized items.
      // Tags are consulted on the server tick, after registry/tag loading, not during NBT decode.
      for (int slot = 0; slot < this.items.size(); slot++) {
         ItemStack stack = this.items.get(slot);
         if (!stack.isEmpty() && stack.is(net.minecraft.tags.ItemTags.LOGS)
               && "minecraft".equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace())
               && stack.getComponentsPatch().isEmpty()) {
            this.items.set(slot, ItemStack.EMPTY);
         }
      }
      this.treeInventoryVersion = 1;
      this.setChanged();
      this.updateComparator();
   }

   private void tickTreeCutter(boolean powered) {
      this.migrateTreeCutterInventory();
      // Recovery remains available while paused. Do not let new production starve old contents.
      if (this.drainTreeCutterLegacyItems()) {
         this.setBooleanProperty(MachineBlocks.ACTIVE, false);
         return;
      }
      if (this.level != null && powered) {
         this.setBooleanProperty(MachineBlocks.ACTIVE, false);
      } else if (this.level != null && this.cooldown <= 0 && this.tickCounter % 40 == 0) {
         Direction direction = this.facing(this.getBlockState());
         BlockPos cursor = this.worldPosition.relative(direction);
         int cut = 0;

         for (int i = 0; i < 18; i++) {
            BlockState state = this.level.getBlockState(cursor);
            if (!state.is(BlockTags.LOGS)) {
               break;
            }

            if (!this.destroyBlockIntoDropBuffer(cursor, state)) {
               break;
            }

            cut++;
            cursor = cursor.above();
         }

         this.setBooleanProperty(MachineBlocks.ACTIVE, cut > 0);
         if (cut > 0) {
            this.cooldown = 30;
            this.setChanged();
            this.updateComparator();
         }
      } else {
         if (this.cooldown <= 0) {
            this.setBooleanProperty(MachineBlocks.ACTIVE, false);
         }
      }
   }

   private void tickIncinerator() {
      boolean boosted = this.energy >= 8;
      if (this.tickCounter % this.incineratorInterval(boosted) == 0) {
         boolean hadWaste = this.hasWasteQueued();

         for (int slot = 14; slot >= 0; slot--) {
            this.transferItems(slot, slot + 1, 64);
         }

         ItemStack burnSlot = (ItemStack)this.items.get(15);
         if (!burnSlot.isEmpty()) {
            if (boosted && hadWaste) {
               this.energy -= 8;
            }

            burnSlot.shrink(1);
            this.cooldown = 15;
            this.setBooleanProperty(MachineBlocks.LIT, true);
            this.setChanged();
            this.updateComparator();
         } else {
            this.setBooleanProperty(MachineBlocks.LIT, false);
         }
      }
   }

   private boolean hasWasteQueued() {
      for (int slot = 0; slot <= 15; slot++) {
         if (!((ItemStack)this.items.get(slot)).isEmpty()) {
            return true;
         }
      }

      return false;
   }

   private void tickMetalCraftingTable() {
      if (this.level != null && this.tickCounter % 5 == 0) {
         this.refreshMetalCraftingResult();
      }
   }

   public void refreshMetalCraftingResult() {
      if (this.kind() == MachineKind.METAL_CRAFTING_TABLE) {
         Optional<MachineBlockEntity.MetalCraftingResult> result = this.metalTableCraftingResult();
         ItemStack output = result.map(MachineBlockEntity.MetalCraftingResult::output).orElse(ItemStack.EMPTY);
         if (!ItemStack.matches((ItemStack)this.items.get(10), output)) {
            this.items.set(10, output.copy());
            this.progress = output.isEmpty() ? 0 : 100;
            this.processTimeNeeded = output.isEmpty() ? 0 : 100;
            this.setChanged();
            this.updateComparator();
         }
      }
   }

   public void consumeMetalCraftingResult() {
      if (this.kind() == MachineKind.METAL_CRAFTING_TABLE && this.level != null) {
         Optional<MachineBlockEntity.MetalCraftingResult> result = this.metalTableCraftingResult();
         if (result.isEmpty()) {
            this.items.set(10, ItemStack.EMPTY);
            this.setChanged();
         } else {
            MachineBlockEntity.MetalCraftingResult crafting = result.get();
            if (crafting.plateRecipe()) {
               ItemStack material = (ItemStack)this.items.get(crafting.plateMaterialSlot());
               if (!material.isEmpty()) {
                  material.shrink(1);
               }

               ItemUtils.damageDirect((ItemStack)this.items.get(0), 1);
            } else if (crafting.recipe().isPresent()) {
               this.consumeVanillaCraftingGrid(crafting.input(), crafting.recipe().get());
            }

            this.items.set(10, ItemStack.EMPTY);
            this.refreshMetalCraftingResult();
            this.cooldown = 8;
            this.setChanged();
            this.updateComparator();
         }
      }
   }

   public void clearMetalCraftingResultForDrop() {
      if (this.kind() == MachineKind.METAL_CRAFTING_TABLE) {
         this.items.set(10, ItemStack.EMPTY);
      }
   }

   private void tickLabFurnace() {
      if (this.level != null) {
         if (this.tickCounter % 20 == 0) {
            this.transferItems(7, 8, 1);
            this.transferItems(2, 7, 1);
            this.transferItems(5, 1, 1);
            this.transferItems(6, 5, 1);
            this.transferItems(3, 0, 1);
            this.transferItems(4, 3, 1);
         }

         Optional<RecipeHolder<SmeltingRecipe>> recipe = this.smeltingRecipe(0);
         if (recipe.isEmpty()) {
            this.progress = 0;
            this.processTimeNeeded = 0;
            this.setBooleanProperty(MachineBlocks.LIT, false);
         } else {
            ItemStack result = ((SmeltingRecipe)recipe.get().value())
               .assemble(new SingleRecipeInput((ItemStack)this.items.get(0)), this.level.registryAccess());
            if (result.isEmpty() || !this.canInsertIntoSlots(result, 2)) {
               this.setBooleanProperty(MachineBlocks.LIT, false);
            } else if (this.burnTicks <= 0 && !this.consumeFuelFromSlot(1)) {
               this.progress = 0;
               this.setBooleanProperty(MachineBlocks.LIT, false);
            } else {
               boolean heaterBoost = this.hasLabFurnaceHeater() && this.energy >= 8;
               this.processTimeNeeded = this.smeltingTime(recipe.get(), 1.2);
               this.progress += heaterBoost ? 2 : 1;
               if (heaterBoost) {
                  this.energy -= 8;
               }

               this.setBooleanProperty(MachineBlocks.LIT, true);
               if (this.progress >= this.processTimeNeeded) {
                  ((ItemStack)this.items.get(0)).shrink(1);
                  this.insertIntoSlots(result.copy(), 2);
                  this.progress = 0;
                  this.setChanged();
                  this.updateComparator();
               }
            }
         }
      }
   }

   private void tickElectricalFurnace() {
      if (this.level != null) {
         this.setPowerConsumptionField(0);
         if (this.tickCounter % 20 == 0) {
            this.transferItems(5, 6, 64);
            this.transferItems(2, 5, 64);
            this.transferItems(3, 0, 64);
            this.transferItems(4, 3, 64);
            this.tickElectricalFeeders();
         }

         if (this.burnTicks > 0 && this.tickCounter % 4 == 0) {
            this.burnTicks = Math.max(0, this.burnTicks - 4);
         }

         Optional<RecipeHolder<SmeltingRecipe>> recipe = this.smeltingRecipe(0);
         if (recipe.isEmpty()) {
            this.progress = 0;
            this.processTimeNeeded = 0;
            this.setBooleanProperty(MachineBlocks.LIT, false);
         } else if (this.electricalSpeed <= 0) {
            this.setBooleanProperty(MachineBlocks.LIT, this.burnTicks > 0);
         } else {
            ItemStack result = ((SmeltingRecipe)recipe.get().value())
               .assemble(new SingleRecipeInput((ItemStack)this.items.get(0)), this.level.registryAccess());
            if (!result.isEmpty() && this.canInsertIntoSlots(result, 2)) {
               int energyPerTick = this.electricalEnergyPerTick();
               if (this.energy < energyPerTick) {
                  this.setBooleanProperty(MachineBlocks.LIT, false);
               } else {
                  this.energy -= energyPerTick;
                  this.setPowerConsumptionField(energyPerTick);
                  this.burnTicks = Math.min(200, this.burnTicks + 20);
                  this.processTimeNeeded = this.smeltingTime(recipe.get(), 1.0);
                  this.progress = this.progress + this.electricalProgressStep();
                  this.setBooleanProperty(MachineBlocks.LIT, this.burnTicks > 0);
                  if (this.progress >= this.processTimeNeeded) {
                     ((ItemStack)this.items.get(0)).shrink(1);
                     this.insertIntoSlots(result.copy(), 2);
                     this.progress = 0;
                     this.setChanged();
                     this.updateComparator();
                  }
               }
            } else {
               this.setBooleanProperty(MachineBlocks.LIT, false);
            }
         }
      }
   }

   private boolean mineralHeatingUnavailable(boolean powered) {
      if (powered || this.energy < MINERAL_SMELTER_ENERGY_PER_TICK || this.mineralCooling || !this.mineralBatchActive) {
         return true;
      }
      ItemStack mineral = this.items.get(0);
      if (!this.isMineralInput(mineral) || !ItemStack.isSameItemSameComponents(mineral, this.mineralBatchInput)) {
         return true;
      }
      if (this.mineralBatchMode == MINERAL_MODE_MAGMA) {
         return !this.canInsertIntoSlots(new ItemStack(Items.MAGMA_BLOCK), 2);
      }
      return !this.canAddFluid("lava", MINERAL_LAVA_PER_INPUT, this.capacityFor(MachineKind.SMALL_MINERAL_SMELTER));
   }

   /** Hybrid mineral process. Each lot is checked before consumption; product and input
    * are changed only on the authoritative server tick after capacity preflight.
    * Balancing remains candidate until reviewed in the draft PR. */
   /** One machine, one automatic stage per cycle.
    * Item mineral -> item magma; item magma -> output lava fluid;
    * externally pumped top lava -> item obsidian. No hidden mode selects a result.
    */
   private void tickMineralSmelter(boolean powered) {
      if (this.mineralLegacyBatch) {
         this.tickLegacyMineralSmelter(powered);
         return;
      }
      this.mineralActualFeRate = 0;
      if (this.level == null) return;
      if (!this.mineralBatchActive && this.tickCounter % MINERAL_COOL_TICK_PERIOD == 0
         && this.mineralTemperature > 0) {
         this.setMineralTemperature(this.mineralTemperature - 1);
      }

      ItemStack input = this.items.get(0);
      if (!this.mineralBatchActive) {
         this.mineralAutoRecipe = this.nextAutomaticMineralStage();
         if (this.mineralAutoRecipe < 0) {
            this.mineralStatus = input.isEmpty() ? 3 : 4; // NO_INPUT / INVALID_INPUT
            return;
         }
         this.mineralBatchActive = true;
         this.mineralCooling = this.mineralAutoRecipe == 2;
         this.mineralBatchInput = this.mineralCooling ? ItemStack.EMPTY : input.copyWithCount(1);
         this.progress = 0;
         this.mineralHeatTickRemainder = 0;
         if (this.mineralCooling) this.setMineralTemperature(100);
         this.setChanged();
      }

      int stage = this.mineralAutoRecipe;
      boolean inputValid = stage == 2
         ? input.isEmpty() && "lava".equals(this.fluidType)
            && this.mineralInputLava >= BUCKET_AMOUNT && this.fluidAmount >= BUCKET_AMOUNT
         : (stage == 0 ? this.isMineralInput(input) : input.is(Items.MAGMA_BLOCK))
            && ItemStack.isSameItemSameComponents(input, this.mineralBatchInput);
      if (!inputValid) {
         this.cancelMineralWork();
         this.mineralStatus = 4;
         return;
      }

      ItemStack result = new ItemStack(stage == 2 ? Items.OBSIDIAN : Items.MAGMA_BLOCK);
      if (stage != 1 && !this.canInsertIntoSlots(result, 2)) {
         this.mineralStatus = 6; // OUTPUT_FULL, preserve paid work
         this.coolAutoMineralWhileBlocked();
         return;
      }
      if (stage == 1 && !this.canAddFluid("lava", MINERAL_LAVA_PER_INPUT,
         this.capacityFor(MachineKind.SMALL_MINERAL_SMELTER))) {
         this.mineralStatus = 5; // TANK_FULL, preserve paid work
         this.coolAutoMineralWhileBlocked();
         return;
      }
      if (powered) {
         this.mineralStatus = 8; // REDSTONE_PAUSED
         this.coolAutoMineralWhileBlocked();
         return;
      }
      if (stage == 2) {
         // Cooling consumes no FE as in the former Obsidian cooling stage.
         this.mineralStatus = 2;
         if (this.tickCounter % MINERAL_COOL_TICK_PERIOD != 0) return;
         this.progress = Math.min(100, this.progress + 1);
         // Cooling progress is a ceiling, never a heat source after output/redstone pauses.
         this.setMineralTemperature(Math.min(this.mineralTemperature, Math.max(0, 100 - this.progress)));
         this.setChanged();
         if (this.progress >= 100) {
            // Atomic server-side commit after output and ingredient revalidation.
            if (!this.canInsertIntoSlots(result, 2)
               || this.mineralInputLava < BUCKET_AMOUNT || this.fluidAmount < BUCKET_AMOUNT) return;
            this.fluidAmount -= BUCKET_AMOUNT;
            this.mineralInputLava -= BUCKET_AMOUNT;
            if (this.fluidAmount == 0) this.fluidType = "";
            this.insertIntoSlots(result, 2);
            this.finishMineralBatch();
         }
         return;
      }

      if (this.energy < MINERAL_SMELTER_ENERGY_PER_TICK) {
         this.mineralStatus = 9; // WAIT_FE, preserve paid work
         this.coolAutoMineralWhileBlocked();
         return;
      }
      this.energy -= MINERAL_SMELTER_ENERGY_PER_TICK;
      this.mineralActualFeRate = MINERAL_SMELTER_ENERGY_PER_TICK;
      this.mineralStatus = 1; // HEATING
      this.mineralHeatTickRemainder++;
      if (this.mineralHeatTickRemainder >= MINERAL_HEAT_TICK_PERIOD) {
         this.mineralHeatTickRemainder = 0;
         this.progress = Math.min(100, this.progress + 1);
         this.setMineralTemperature(Math.max(this.mineralTemperature, this.progress));
      }
      this.setChanged();
      int goal = stage == 0 ? 90 : 100;
      if (this.progress < goal) return;

      if (stage == 0 && this.canInsertIntoSlots(result, 2)) {
         input.shrink(1);
         this.insertIntoSlots(result, 2);
         this.finishMineralBatch();
      } else if (stage == 1 && this.canAddFluid("lava", MINERAL_LAVA_PER_INPUT,
         this.capacityFor(MachineKind.SMALL_MINERAL_SMELTER))) {
         input.shrink(1);
         this.addFluid("lava", MINERAL_LAVA_PER_INPUT, this.capacityFor(MachineKind.SMALL_MINERAL_SMELTER));
         // Generated lava has NO input credit: it is a product for the next machine.
         this.finishMineralBatch();
      }
   }

   private void coolAutoMineralWhileBlocked() {
      if (this.tickCounter % MINERAL_COOL_TICK_PERIOD == 0 && this.mineralTemperature > 0)
         this.setMineralTemperature(this.mineralTemperature - 1);
   }

   private int nextAutomaticMineralStage() {
      ItemStack input = this.items.get(0);
      return MineralStageRules.select(!input.isEmpty(), this.isMineralInput(input),
         input.is(Items.MAGMA_BLOCK), "lava".equals(this.fluidType),
         this.mineralInputLava, BUCKET_AMOUNT);
   }

   /** Legacy selected-mode batch runs ONLY if it was active in an old saved world. */
   private void tickLegacyMineralSmelter(boolean powered) {
      this.mineralActualFeRate = 0;
      if (this.level == null) return;
      if (!this.mineralBatchActive && this.mineralQueuedMode >= 0) this.applyQueuedMineralMode();
      if (this.tickCounter % MINERAL_COOL_TICK_PERIOD == 0 && this.mineralTemperature > 0
         && this.mineralHeatingUnavailable(powered)) {
         this.setMineralTemperature(this.mineralTemperature - 1);
      }

      // Selected Obsidian mode solidifies exactly one bucket (no water item).
      if (!this.mineralBatchActive && this.mineralMode == MINERAL_MODE_OBSIDIAN && this.fluidAmount >= BUCKET_AMOUNT) {
         this.mineralBatchActive = true;
         this.mineralBatchMode = MINERAL_MODE_OBSIDIAN;
         this.mineralCooling = true;
         this.mineralBatchInput = ItemStack.EMPTY;
         this.progress = 0;
         this.mineralHeatTickRemainder = 0;
         this.setMineralTemperature(100);
         this.setChanged();
      }
      if (this.mineralCooling) {
         ItemStack result = new ItemStack(Items.OBSIDIAN);
         if (!this.canInsertIntoSlots(result, 2)) {
            this.mineralStatus = 6; // OUTPUT_FULL
            return;
         }
         if (!"lava".equals(this.fluidType) || this.fluidAmount < BUCKET_AMOUNT) {
            this.mineralStatus = 7; // WAIT_LAVA; fluid may have been extracted during cooling
            return;
         }
         this.mineralStatus = 2; // COOLING
         if (this.tickCounter % MINERAL_COOL_TICK_PERIOD == 0) {
            this.progress = Math.min(100, this.progress + 1);
            this.setMineralTemperature(Math.min(this.mineralTemperature, Math.max(0, 100 - this.progress)));
            this.setChanged();
         }
         if (this.progress >= 100) {
            this.fluidAmount -= BUCKET_AMOUNT;
            if (this.fluidAmount == 0) this.fluidType = "";
            this.insertIntoSlots(result, 2);
            this.finishMineralBatch();
         }
         return;
      }

      ItemStack mineral = this.items.get(0);
      if (!this.isMineralInput(mineral)) {
         if (this.mineralBatchActive && !this.mineralBatchInput.isEmpty()) this.cancelMineralWork();
         this.mineralStatus = mineral.isEmpty() ? 3 : 4; // NO_INPUT / INVALID_INPUT
         return;
      }
      if (!this.mineralBatchActive) {
         this.mineralBatchActive = true;
         this.mineralBatchMode = this.mineralMode;
         this.mineralBatchInput = mineral.copyWithCount(1);
         this.mineralHeatTickRemainder = 0;
         this.progress = 0;
         this.setChanged();
      }
      if (!ItemStack.isSameItemSameComponents(mineral, this.mineralBatchInput)) {
         this.cancelMineralWork();
         this.mineralStatus = 4; // newly inserted item does not inherit paid work
         return;
      }
      ItemStack result = new ItemStack(Items.MAGMA_BLOCK);
      if (this.mineralBatchMode == MINERAL_MODE_MAGMA && !this.canInsertIntoSlots(result, 2)) {
         this.mineralStatus = 6; // OUTPUT_FULL
         return;
      }
      if (this.mineralBatchMode != MINERAL_MODE_MAGMA
          && !this.canAddFluid("lava", MINERAL_LAVA_PER_INPUT, this.capacityFor(MachineKind.SMALL_MINERAL_SMELTER))) {
         this.mineralStatus = 5; // TANK_FULL
         return;
      }
      if (powered) {
         this.mineralStatus = 8; // REDSTONE_INHIBITED
         return;
      }
      if (this.energy < MINERAL_SMELTER_ENERGY_PER_TICK) {
         this.mineralStatus = 9; // WAIT_FE
         return;
      }
      this.energy -= MINERAL_SMELTER_ENERGY_PER_TICK;
      this.mineralActualFeRate = MINERAL_SMELTER_ENERGY_PER_TICK;
      this.mineralStatus = 1; // HEATING
      this.mineralHeatTickRemainder++;
      if (this.mineralHeatTickRemainder >= MINERAL_HEAT_TICK_PERIOD) {
         this.mineralHeatTickRemainder = 0;
         this.progress = Math.min(100, this.progress + 1);
         this.setMineralTemperature(Math.max(this.mineralTemperature, this.progress));
      }
      this.setChanged();
      int goal = this.mineralBatchMode == MINERAL_MODE_MAGMA ? 90 : 100;
      if (this.progress < goal) return;
      // Atomic on this server tick: no output when preflight failed or input changed.
      if (this.mineralBatchMode == MINERAL_MODE_MAGMA) {
         if (!this.canInsertIntoSlots(result, 2)) return;
         mineral.shrink(1);
         this.insertIntoSlots(result, 2);
         this.finishMineralBatch();
      } else if (this.canAddFluid("lava", MINERAL_LAVA_PER_INPUT, this.capacityFor(MachineKind.SMALL_MINERAL_SMELTER))) {
         mineral.shrink(1);
         this.addFluid("lava", MINERAL_LAVA_PER_INPUT, this.capacityFor(MachineKind.SMALL_MINERAL_SMELTER));
         if (this.mineralBatchMode == MINERAL_MODE_OBSIDIAN) {
            this.mineralCooling = true;
            this.mineralBatchInput = ItemStack.EMPTY;
            this.progress = 0;
            this.mineralHeatTickRemainder = 0;
            this.mineralStatus = 2; // Cooling now; no free Magma item.
         } else this.finishMineralBatch();
      }
   }

   private void setMineralTemperature(int value) {
      int next = Mth.clamp(value, 0, 100);
      if (next != this.mineralTemperature) {
         this.mineralTemperature = next;
         int phase = next >= 100 ? 3 : next >= 90 ? 2 : next >= 5 ? 1 : 0;
         this.setIntProperty(MachineBlocks.PHASE_0_3, phase);
         this.updateComparator();
         this.setChanged();
      }
   }

   private void finishMineralBatch() {
      this.progress = 0;
      this.mineralCooling = false;
      this.mineralBatchActive = false;
      this.mineralHeatTickRemainder = 0;
      this.mineralBatchInput = ItemStack.EMPTY;
      this.mineralAutoRecipe = -1;
      this.mineralLegacyBatch = false;
      this.mineralQueuedMode = -1;
      this.mineralStatus = 0;
      this.setChanged();
      this.updateComparator();
   }

   private void applyQueuedMineralMode() {
      if (this.mineralQueuedMode >= 0) {
         this.mineralMode = this.mineralQueuedMode;
         this.mineralQueuedMode = -1;
         this.setChanged();
      }
   }

   private void cancelMineralWork() {
      this.progress = 0;
      this.mineralBatchActive = false;
      this.mineralCooling = false;
      this.mineralHeatTickRemainder = 0;
      this.mineralBatchInput = ItemStack.EMPTY;
      this.mineralAutoRecipe = -1;
      this.mineralLegacyBatch = false;
      this.mineralQueuedMode = -1;
      this.setChanged();
   }

   public boolean mineralHotSurface() {
      return this.kind() == MachineKind.SMALL_MINERAL_SMELTER && this.mineralTemperature >= 5;
   }

   private void pushMineralOutputs() {
      if (this.level == null || this.tickCounter % 20 != 0) return;
      BlockPos below = this.worldPosition.below();
      if (!this.level.hasChunkAt(below)) return;
      IItemHandler dest = this.level.getCapability(ItemHandler.BLOCK, below, Direction.UP);
      if (dest != null && !this.items.get(2).isEmpty()) {
         ItemStack existing = this.items.get(2);
         ItemStack sent = existing.copyWithCount(Math.min(1, existing.getCount()));
         ItemStack remainder = ItemHandlerHelper.insertItem(dest, sent, false);
         int accepted = sent.getCount() - remainder.getCount();
         if (accepted > 0) this.extractMineralOutput(accepted, false);
      }
      int extractable = this.availableMineralFluidForExternalDrain();
      if (extractable > 0) this.pushFluid(Direction.DOWN, Math.min(100, extractable));
   }

   private void tickFreezer(boolean powered) {
      // Confirmed Freezer contract: redstone and insufficient FE stop the paid cycle.
      // Owner-confirmed: full output resets work, without refunding already-paid FE.
      if (powered) {
         this.stopFreezerProcess();
         return;
      }
      boolean fluidInput = this.freezerFluidInputReady();
      int slot = this.firstFreezableSlot();
      if (slot < 0 && !fluidInput) {
         this.stopFreezerProcess();
         return;
      }
      if (this.progress > 0 && this.freezerFluidProcess != fluidInput) {
         this.stopFreezerProcess();
      }
      if (!fluidInput && this.progress > 0
         && !ItemStack.isSameItemSameComponents(this.items.get(slot), this.freezerBatchInput)) {
         this.stopFreezerProcess(); // New ingredient must not inherit work paid for another.
      }
      ItemStack result = fluidInput ? new ItemStack(Items.ICE) : this.freezerResult(this.items.get(slot));
      if (result.isEmpty()) {
         this.stopFreezerProcess();
         return;
      }
      if (!this.canInsertIntoSlots(result, 2)) {
         this.stopFreezerProcess();
         return;
      }
      if (this.energy < FREEZER_ENERGY_PER_TICK) {
         this.stopFreezerProcess();
         return;
      }
      this.freezerFluidProcess = fluidInput;
      if (!fluidInput && this.progress == 0) this.freezerBatchInput = this.items.get(slot).copyWithCount(1);
      this.energy -= FREEZER_ENERGY_PER_TICK;
      this.setChanged();
      this.progress++;
      this.setIntProperty(MachineBlocks.PHASE_0_4, Math.min(4, this.progress / 45));
      if (this.progress < FREEZER_PROCESS_TICKS) return;

      if (fluidInput) {
         if (this.fluidAmount < BUCKET_AMOUNT || !"water".equals(this.fluidType)) return;
         this.fluidAmount -= BUCKET_AMOUNT;
         if (this.fluidAmount == 0) this.fluidType = "";
      } else {
         ItemStack input = this.items.get(slot);
         if (!ItemStack.isSameItemSameComponents(input, this.freezerBatchInput)) {
            this.stopFreezerProcess();
            return;
         }
         if (input.is(Items.WATER_BUCKET)) {
            input.shrink(1);
            this.insertIntoSlots(new ItemStack(Items.BUCKET), slot);
         } else {
            input.shrink(1);
         }
      }
      this.insertIntoSlots(result, 2);
      this.stopFreezerProcess(); // Next unit starts a new independent cycle.
   }

   private void stopFreezerProcess() {
      boolean changed = this.progress != 0 || this.freezerFluidProcess
         || !this.freezerBatchInput.isEmpty() || this.propertyValue(MachineBlocks.PHASE_0_4) != 0;
      this.progress = 0;
      this.freezerFluidProcess = false;
      this.freezerBatchInput = ItemStack.EMPTY;
      this.setIntProperty(MachineBlocks.PHASE_0_4, 0);
      if (changed) {
         this.setChanged();
         this.updateComparator();
      }
   }

   /** One virtual250mB work quantum; no extractible credit until a whole source is consumed. */
   private boolean collectFlowingSource(int maxDistance) {
      if (!(this.level instanceof ServerLevel server) || this.funnelTransferLocked || this.unreadableFunnelFluid != null) return false;
      this.funnelTransferLocked = true;
      try {
         FlowingFluidIntake.Search search = FlowingFluidIntake.search(server, this.worldPosition.above(), maxDistance);
         FlowingFluidIntake.Source source = search.source();
         if (search.incomplete() || source == null || !FlowingFluidIntake.canDrain(server, source) || !this.fitsFunnelSource(source.volume())) {
            this.resetFunnelCapture();
            return false;
         }
         if (!this.sameFunnelSource(source)) {
            this.funnelCaptureSource = source.pos();
            this.funnelCaptureBlock = source.block();
            this.funnelCaptureFluid = source.volume();
            this.funnelCaptureProgress = 0;
         }
         if (this.funnelCaptureProgress + FUNNEL_TRANSFER < BUCKET_AMOUNT) {
            this.funnelCaptureProgress += FUNNEL_TRANSFER;
            this.setChanged();
            return true;
         }
         // Re-run the graph before consuming: a different nearest source must not inherit old work.
         FlowingFluidIntake.Search checked = FlowingFluidIntake.search(server, this.worldPosition.above(), maxDistance);
         source = checked.source();
         if (checked.incomplete() || source == null || !this.sameFunnelSource(source) || !this.fitsFunnelSource(source.volume())) {
            this.resetFunnelCapture();
            return false;
         }
         FluidStack previous = this.funnelTank.getFluid().copy();
         if (!FlowingFluidIntake.drain(server, source)) {
            this.resetFunnelCapture();
            return false;
         }
         this.funnelTank.setFluid(previous.isEmpty() ? source.volume() : previous.copyWithAmount(previous.getAmount() + BUCKET_AMOUNT));
         this.resetFunnelCapture();
         this.syncFunnelTank();
         return true;
      } finally {
         this.funnelTransferLocked = false;
      }
   }

   private boolean fitsFunnelSource(FluidStack source) {
      FluidStack stored = this.funnelTank.getFluid();
      return source.getAmount() == BUCKET_AMOUNT && stored.getAmount() <= FUNNEL_CAPACITY - BUCKET_AMOUNT
         && (stored.isEmpty() || FluidStack.isSameFluidSameComponents(stored, source));
   }

   private boolean sameFunnelSource(FlowingFluidIntake.Source source) {
      return source.pos().equals(this.funnelCaptureSource) && source.block().equals(this.funnelCaptureBlock)
         && FluidStack.isSameFluidSameComponents(source.volume(), this.funnelCaptureFluid);
   }

   private void resetFunnelCapture() {
      if (this.funnelCaptureProgress != 0 || this.funnelCaptureSource != null) this.setChanged();
      this.funnelCaptureProgress = 0;
      this.funnelCaptureSource = null;
      this.funnelCaptureBlock = null;
      this.funnelCaptureFluid = FluidStack.EMPTY;
   }

   private void tickFluidFunnel() {
      if (this.level != null && this.tickCounter % 40 == 0) {
         boolean collectingSource = this.collectFlowingSource(FlowingFluidIntake.MAX_PATH_DISTANCE);
         if (!collectingSource && this.tickCounter % 80 == 0) {
            this.collectWeatherWater(50, 100, FUNNEL_CAPACITY);
         }
         this.pushFluid(Direction.DOWN, FUNNEL_TRANSFER);
         this.syncFluidLevel(MachineBlocks.LEVEL_0_3, FUNNEL_CAPACITY);
      } else {
         this.syncFluidLevel(MachineBlocks.LEVEL_0_3, FUNNEL_CAPACITY);
      }
   }

   private void tickFluidBarrel() {
      if (this.level != null && this.tickCounter % 40 == 0 && this.fluidAmount > 0 && this.getBlockState().hasProperty(MachineBlocks.FACING)) {
         if (this.getBlockState().getValue(MachineBlocks.FACING) == Direction.UP) {
            this.pushFluid(Direction.DOWN, 250);
         }
      }
   }

   private void tickFluidAccumulator() {
      if (this.level != null && this.tickCounter % 80 == 0 && this.fluidAmount < 4000) {
         for (Direction direction : Direction.values()) {
            if (this.level.getFluidState(this.worldPosition.relative(direction)).getType() == Fluids.WATER) {
               this.addFluid("water", 250, 4000);
               return;
            }
         }

         this.collectWeatherWater(100, 200, 4000);
      }
   }

   private void collectWeatherWater(int rainAmount, int thunderAmount, int capacity) {
      BlockPos opening = this.worldPosition.above();
      if (this.level != null && this.level.hasChunkAt(opening) && this.level.isRainingAt(opening)) {
         this.addFluid("water", this.level.isThundering() ? thunderAmount : rainAmount, capacity);
      }
   }

   private void tickFluidBucketSlots(MachineKind kind) {
      if (kind == MachineKind.SMALL_FLUID_FUNNEL) {
         if (this.funnelTransferLocked || this.unreadableFunnelFluid != null || this.funnelTank.getFluidAmount() < BUCKET_AMOUNT
               || !this.items.get(0).is(Items.BUCKET)) return;
         ItemStack filled = this.bucketForFluid();
         if (filled.isEmpty() || !this.canInsertIntoSlots(filled, 1)) return;
         this.funnelTransferLocked = true;
         try {
            FluidStack remaining = this.funnelTank.getFluid().copy();
            remaining.shrink(BUCKET_AMOUNT);
            this.funnelTank.setFluid(remaining);
            this.items.get(0).shrink(1);
            this.insertIntoSlots(filled, 1);
            this.syncFunnelTank();
         } finally {
            this.funnelTransferLocked = false;
         }
         return;
      }
      if (hasBucketFillSlots(kind) && this.fluidAmount >= 1000 && ((ItemStack)this.items.get(0)).is(Items.BUCKET)) {
         ItemStack filledBucket = this.bucketForFluid();
         if (!filledBucket.isEmpty() && this.canInsertIntoSlots(filledBucket, 1)) {
            ((ItemStack)this.items.get(0)).shrink(1);
            this.insertIntoSlots(filledBucket, 1);
            this.fluidAmount -= 1000;
            if (this.fluidAmount <= 0) {
               this.fluidAmount = 0;
               this.fluidType = "";
            }

            this.syncFluidLevel(this.propertyForFluidLevel(), this.capacityFor(kind));
            this.syncMilkingFilled();
            this.setChanged();
            this.updateComparator();
         }
      }
   }

   private static boolean hasBucketFillSlots(MachineKind kind) {
      return kind == MachineKind.FLUID_BARREL
         || kind == MachineKind.SMALL_FLUID_FUNNEL
         || kind == MachineKind.PASSIVE_FLUID_ACCUMULATOR
         || kind == MachineKind.SMALL_MILKING_MACHINE;
   }

   private void tickSolarPanel() {
      if (this.level != null && this.tickCounter % 20 == 0) {
         int exposure = 0;
         if (this.level.dimensionType().hasSkyLight() && this.level.isDay() && this.level.canSeeSky(this.worldPosition.above())) {
            exposure = 4;
            if (this.level.isRainingAt(this.worldPosition.above())) {
               exposure = Math.max(1, exposure - 2);
            }

            this.energy = Math.min(SOLAR_CAPACITY, this.energy + exposure * 8);
         }

         int transferBudget = SOLAR_ITEM_TRANSFER;
         transferBudget -= this.chargeSolarCell(transferBudget);
         this.pushSolarEnergy(transferBudget);
         this.setIntProperty(MachineBlocks.EXPOSITION, exposure);
         this.setChanged();
         this.updateComparator();
      }
   }

   private int chargeSolarCell(int maxTransfer) {
      if (this.energy > 0 && maxTransfer > 0) {
         ItemStack cell = (ItemStack)this.items.get(0);
         IEnergyStorage cellEnergy = (IEnergyStorage)cell.getCapability(EnergyStorage.ITEM);
         if (cellEnergy != null && cellEnergy.canReceive()) {
            int received = Mth.clamp(cellEnergy.receiveEnergy(Math.min(maxTransfer, this.energy), false), 0, Math.min(maxTransfer, this.energy));
            if (received > 0) {
               this.energy -= received;
            }

            return received;
         }
      }

      return 0;
   }

   private int pushSolarEnergy(int maxTransfer) {
      if (this.level == null || this.level.isClientSide || this.energy <= 0 || maxTransfer <= 0) {
         return 0;
      }

      int transferred = 0;
      for (Direction direction : SOLAR_OUTPUT_DIRECTIONS) {
         int remaining = Math.min(maxTransfer - transferred, this.energy);
         if (remaining <= 0) {
            break;
         }

         IEnergyStorage receiver = this.level.getCapability(EnergyStorage.BLOCK, this.worldPosition.relative(direction), direction.getOpposite());
         if (receiver == null || !receiver.canReceive()) {
            continue;
         }

         int simulated = Mth.clamp(receiver.receiveEnergy(remaining, true), 0, remaining);
         if (simulated <= 0) {
            continue;
         }

         int accepted = Mth.clamp(receiver.receiveEnergy(simulated, false), 0, simulated);
         this.energy -= accepted;
         transferred += accepted;
      }

      return transferred;
   }

   private void tickMilkingMachine(boolean powered) {
      if (this.level instanceof ServerLevel serverLevel) {
         Direction direction = this.facing(this.getBlockState());
         if (this.tickCounter % 20 == 0) {
            this.tickMilkingMachineContainerIo(direction);
         }
         if (!powered && this.tickCounter % 120 == 0) {
            this.tickMilkingMachineContainerIo(direction);
         }

         ItemStack milkBucket = new ItemStack(Items.MILK_BUCKET);
         boolean canFillBucket = this.items.get(0).is(Items.BUCKET) && this.canInsertIntoSlots(milkBucket, 1);
         boolean canStoreFluid = this.canAddFluid("milk", 1000, 4000);
         AABB box = new AABB(this.worldPosition.relative(direction)).inflate(2.0, 1.5, 2.0);
         this.milkingRetries.replaceAll((animal, ticks) -> ticks - 1);
         this.milkingRetries.entrySet().removeIf(entry -> entry.getValue() <= 0
               || TfcMilkingCompat.inspect(serverLevel, box, entry.getKey()).state() != MilkingState.READY);
         Cow vanilla = this.level.getEntitiesOfClass(Cow.class, box,
               cow -> cow.isAlive() && !cow.isRemoved() && !cow.isBaby()).stream()
               .min(java.util.Comparator.comparingInt(Cow::getId)).orElse(null);
         // Preserve the existing vanilla-first transaction policy. A partial tank may
         // still accept an event-modified TFC product, as it could before this projection.
         MilkingState selected = vanilla != null && (canFillBucket || canStoreFluid)
               ? new MilkingState(MilkingState.VANILLA, MilkingState.READY, vanilla.getId(), vanilla.getUUID(), 0, 0, 0)
               : TfcMilkingCompat.select(serverLevel, box, this.milkingRetries.keySet(), this.lastMilkingAttemptId);
         if (selected.source() == MilkingState.NONE && vanilla != null) {
            selected = new MilkingState(MilkingState.VANILLA, MilkingState.READY, vanilla.getId(), vanilla.getUUID(), 0, 0, 0);
         }
         boolean produced = false;
         if (!powered && selected.source() == MilkingState.VANILLA && this.tickCounter % 120 == 0
               && (canFillBucket || canStoreFluid)) {
               if (canFillBucket) {
                  ((ItemStack)this.items.get(0)).shrink(1);
                  this.insertIntoSlots(milkBucket, 1);
                  this.tickMilkingMachineContainerIo(direction);
               } else {
                  this.addFluid("milk", 1000, 4000);
               }
               produced = true;
         } else if (!powered && selected.source() == MilkingState.TFC && selected.state() == MilkingState.READY
               && !this.milkingRetries.containsKey(selected.animalId())
               && (canFillBucket || this.canAddFluid("milk", 1, 4000))) {
            this.milkingTransactionActive = true;
            this.lastMilkingAttemptId = selected.entityId();
            try {
               produced = TfcMilkingCompat.tryMilk(serverLevel, this.worldPosition, box, selected.animalId(),
                     product -> this.commitTfcMilk(serverLevel, direction, product));
            } finally {
               this.milkingTransactionActive = false;
            }
            // Read the exact attempted animal again: callbacks may milk, remove, move
            // or invalidate it. Never display the pre-transaction recovery snapshot.
            selected = TfcMilkingCompat.inspect(serverLevel, box, selected.animalId());
            if (!produced && selected.state() == MilkingState.READY) {
               this.milkingRetries.put(selected.animalId(), 120);
               // At most one native attempt per tick. Eviction may allow an older
               // refusal to retry early in pathological herds; it never delays a
               // new ready cow or grows unbounded machine memory.
               if (this.milkingRetries.size() > 64) this.milkingRetries.remove(this.milkingRetries.keySet().iterator().next());
            }
         }
         int flags = serverLevel.hasNeighborSignal(this.worldPosition) ? MilkingState.PAUSED : 0;
         boolean bucketSpace = this.items.get(0).is(Items.BUCKET) && this.canInsertIntoSlots(milkBucket, 1);
         if (!bucketSpace && !this.canAddFluid("milk", selected.source() == MilkingState.VANILLA ? 1000 : 1, 4000))
            flags |= MilkingState.STORAGE_BLOCKED;
         if (selected.source() == MilkingState.TFC && this.milkingRetries.containsKey(selected.animalId())
               && selected.state() == MilkingState.READY)
            flags |= MilkingState.RETRY_WAIT;
         this.milkingState = selected.withMachineFlags(flags);
         this.setBooleanProperty(MachineBlocks.ACTIVE, produced);
         this.syncMilkingFilled();
         if (produced) {
            this.setChanged();
            this.updateComparator();
         }
      }
   }

   /** Commit local storage only: native cooldown/uses must precede any neighbor callbacks. */
   private boolean commitTfcMilk(ServerLevel serverLevel, Direction direction, FluidStack product) {
      int amount = product.getAmount();
      if (this.isRemoved() || this.level != serverLevel || !serverLevel.hasChunkAt(this.worldPosition)
            || serverLevel.getBlockEntity(this.worldPosition) != this || this.kind() != MachineKind.SMALL_MILKING_MACHINE
            || this.facing(this.getBlockState()) != direction || serverLevel.hasNeighborSignal(this.worldPosition)
            || amount <= 0 || amount > 4000
            || !FluidStack.isSameFluidSameComponents(product, new FluidStack(NeoForgeMod.MILK.get(), amount))) return false;
      ItemStack milkBucket = new ItemStack(Items.MILK_BUCKET);
      if (amount == 1000 && this.items.get(0).is(Items.BUCKET) && this.canInsertIntoSlots(milkBucket, 1)) {
         this.items.get(0).shrink(1);
         if (this.items.get(1).isEmpty()) this.items.set(1, milkBucket);
         else this.items.get(1).grow(1);
         return true;
      }
      // Subtraction avoids integer overflow from an event-modified amount. The legacy
      // storage can represent only plain milk, so incompatible products fail before consumption.
      if (!(this.fluidType.isEmpty() || this.fluidType.equals("milk"))
            || amount > 4000 - this.fluidAmount) return false;
      this.fluidType = "milk";
      this.fluidAmount += amount;
      return true;
   }

   private void tickMilkingMachineContainerIo(Direction direction) {
      boolean moved = this.pushMilkingResultToContainer(Direction.DOWN);
      moved |= this.pushMilkingResultToContainer(direction.getOpposite());
      int fluidBefore = this.fluidAmount;
      this.pushFluid(Direction.DOWN, 250);
      moved |= this.fluidAmount != fluidBefore;
      if (((ItemStack)this.items.get(0)).isEmpty()) {
         moved |= this.pullEmptyBucketFromContainer(direction.getOpposite());
      }

      if (((ItemStack)this.items.get(0)).isEmpty()) {
         moved |= this.pullEmptyBucketFromContainer(Direction.DOWN);
      }

      if (moved) {
         this.syncMilkingFilled();
         this.setChanged();
         this.updateComparator();
      }
   }

   private boolean pullEmptyBucketFromContainer(Direction direction) {
      if (this.level != null
         && ((ItemStack)this.items.get(0)).isEmpty()
         && this.level.getBlockEntity(this.worldPosition.relative(direction)) instanceof Container source) {
         for (int var6 = 0; var6 < source.getContainerSize(); var6++) {
            ItemStack stored = source.getItem(var6);
            if (stored.is(Items.BUCKET) && source.canTakeItem(this, var6, stored)) {
               ItemStack moving = stored.copyWithCount(1);
               if (!this.canInsertIntoSlots(moving, 0)) {
                  return false;
               }

               stored.shrink(1);
               if (stored.isEmpty()) {
                  source.setItem(var6, ItemStack.EMPTY);
               }

               this.insertIntoSlots(moving, 0);
               source.setChanged();
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private boolean pushMilkingResultToContainer(Direction direction) {
      if (this.level != null
         && ((ItemStack)this.items.get(1)).is(Items.MILK_BUCKET)
         && this.level.getBlockEntity(this.worldPosition.relative(direction)) instanceof Container target) {
         ItemStack var4 = ((ItemStack)this.items.get(1)).copyWithCount(1);
         if (!this.insertIntoContainer(target, var4)) {
            return false;
         }

         ((ItemStack)this.items.get(1)).shrink(1);
         if (((ItemStack)this.items.get(1)).isEmpty()) {
            this.items.set(1, ItemStack.EMPTY);
         }

         target.setChanged();
         return true;
      } else {
         return false;
      }
   }

   private boolean handleFluidBucket(ItemStack stack, Player player, InteractionHand hand, int capacity) {
      if (this.kind() == MachineKind.SMALL_FLUID_FUNNEL) {
         // A plain bucket cannot represent arbitrary FluidStack components.
         if (stack.is(Items.BUCKET) && this.bucketForFluid().isEmpty()) return false;
         return this.unreadableFunnelFluid == null && FluidUtil.interactWithFluidHandler(player, hand, this.funnelTank);
      }
      if (stack.is(Items.WATER_BUCKET)) {
         return this.addHeldFluid(stack, player, hand, "water", capacity);
      }

      if (stack.is(Items.LAVA_BUCKET)) {
         return this.addHeldFluid(stack, player, hand, "lava", capacity);
      }

      if (stack.is(Items.MILK_BUCKET)) {
         return this.addHeldFluid(stack, player, hand, "milk", capacity);
      }

      if (stack.is(Items.BUCKET) && this.availableMineralFluidForExternalDrain() >= 1000) {
         ItemStack filledBucket = this.bucketForFluid();
         if (filledBucket.isEmpty()) {
            return false;
         }

         this.fluidAmount -= 1000;
         if (this.fluidAmount <= 0) {
            this.fluidAmount = 0;
            this.fluidType = "";
         }

         this.fillHeldBucketFromMachine(stack, player, hand, filledBucket);
         this.syncFluidLevel(this.propertyForFluidLevel(), capacity);
         this.syncMilkingFilled();
         return true;
      } else {
         return false;
      }
   }

   private boolean canHandleFluidBucket(ItemStack stack, int capacity) {
      if (stack.is(Items.WATER_BUCKET)) {
         return this.canAddFluid("water", 1000, capacity);
      } else if (stack.is(Items.LAVA_BUCKET)) {
         return this.canAddFluid("lava", 1000, capacity);
      } else {
         return stack.is(Items.MILK_BUCKET)
            ? this.canAddFluid("milk", 1000, capacity)
            : stack.is(Items.BUCKET) && this.availableMineralFluidForExternalDrain() >= 1000 && !this.bucketForFluid().isEmpty();
      }
   }

   private boolean addHeldFluid(ItemStack stack, Player player, InteractionHand hand, String type, int capacity) {
      if (!this.addFluid(type, 1000, capacity)) {
         return false;
      }

      this.syncFluidLevel(this.propertyForFluidLevel(), capacity);
      this.syncMilkingFilled();
      return this.consumeHeldBucket(stack, player, hand, new ItemStack(Items.BUCKET));
   }

   private boolean consumeHeldBucket(ItemStack stack, Player player, InteractionHand hand, ItemStack replacement) {
      if (!player.getAbilities().instabuild) {
         stack.shrink(1);
         if (stack.isEmpty()) {
            player.setItemInHand(hand, replacement);
         } else {
            this.giveOrDrop(player, replacement);
         }
      }

      return true;
   }

   private boolean fillHeldBucketFromMachine(ItemStack stack, Player player, InteractionHand hand, ItemStack filledBucket) {
      if (player.getAbilities().instabuild) {
         this.giveOrDrop(player, filledBucket.copy());
         return true;
      } else {
         return this.consumeHeldBucket(stack, player, hand, filledBucket);
      }
   }

   private void giveOrDrop(Player player, ItemStack stack) {
      if (!player.getInventory().add(stack)) {
         player.drop(stack, false);
      }
   }

   private boolean addFluid(String type, int amount, int capacity) {
      if (this.kind() == MachineKind.SMALL_FLUID_FUNNEL) {
         Fluid fluid = this.fluidForType(type);
         if (fluid == Fluids.EMPTY || amount <= 0) return false;
         FluidStack offered = new FluidStack(fluid, amount);
         return this.funnelTank.fill(offered, FluidAction.SIMULATE) == amount
            && this.funnelTank.fill(offered, FluidAction.EXECUTE) == amount;
      }
      if (!this.canAddFluid(type, amount, capacity)) {
         return false;
      }

      this.fluidType = type;
      this.fluidAmount += amount;
      this.setChanged();
      this.updateComparator();
      return true;
   }

   private boolean canAddFluid(String type, int amount, int capacity) {
      if (this.kind() == MachineKind.SMALL_FLUID_FUNNEL) {
         Fluid fluid = this.fluidForType(type);
         return fluid != Fluids.EMPTY && amount > 0 && this.funnelTank.fill(new FluidStack(fluid, amount), FluidAction.SIMULATE) == amount;
      }
      return this.canStoreFluidType(this.kind(), type) && (this.fluidType.isEmpty() || this.fluidType.equals(type)) && this.fluidAmount + amount <= capacity;
   }

   private void pushFluid(Direction direction, int maxTransfer) {
      if (this.kind() == MachineKind.SMALL_FLUID_FUNNEL) {
         this.pushFunnelFluid(direction, maxTransfer);
         return;
      }
      if (this.level != null && this.fluidAmount > 0 && maxTransfer > 0) {
         Fluid fluid = this.fluidForType(this.fluidType);
         if (fluid != Fluids.EMPTY) {
            IFluidHandler target = (IFluidHandler)this.level.getCapability(FluidHandler.BLOCK, this.worldPosition.relative(direction), direction.getOpposite());
            if (target != null) {
               FluidStack offered = new FluidStack(fluid, Math.min(maxTransfer, this.fluidAmount));
               int accepted = target.fill(offered, FluidAction.SIMULATE);
               if (accepted > 0) {
                  FluidStack drained = this.fluidHandler.drain(Math.min(accepted, offered.getAmount()), FluidAction.EXECUTE);
                  if (!drained.isEmpty()) {
                     int filled = target.fill(drained, FluidAction.EXECUTE);
                     if (filled < drained.getAmount()) {
                        this.addFluid(this.typeForFluid(drained.getFluid()), drained.getAmount() - filled, this.capacityFor(this.kind()));
                     }
                  }
               }
            }
         }
      }
   }

   private void pushFunnelFluid(Direction direction, int maxTransfer) {
      if (this.level == null || this.funnelTransferLocked || this.unreadableFunnelFluid != null || maxTransfer <= 0) return;
      BlockPos targetPos = this.worldPosition.relative(direction);
      if (!this.level.hasChunkAt(targetPos)) return;
      IFluidHandler target = this.level.getCapability(FluidHandler.BLOCK, targetPos, direction.getOpposite());
      if (target == null) return;
      FluidStack stored = this.funnelTank.getFluid().copy();
      if (stored.isEmpty()) return;
      FluidStack offered = stored.copyWithAmount(Math.min(maxTransfer, stored.getAmount()));
      this.funnelTransferLocked = true;
      try {
         int accepted = Math.max(0, Math.min(offered.getAmount(), target.fill(offered.copy(), FluidAction.SIMULATE)));
         if (accepted <= 0) return;
         int filled = Math.max(0, Math.min(accepted, target.fill(offered.copyWithAmount(accepted), FluidAction.EXECUTE)));
         // Reserve the tank against re-entry; debit only what the destination actually accepted.
         if (filled > 0) this.funnelTank.setFluid(stored.copyWithAmount(stored.getAmount() - filled));
         this.syncFunnelTank();
      } finally {
         this.funnelTransferLocked = false;
      }
   }

   private ItemStack bucketForFluid() {
      if (this.kind() == MachineKind.SMALL_FLUID_FUNNEL) {
         FluidStack fluid = this.funnelTank.getFluid();
         if (this.unreadableFunnelFluid != null || fluid.getAmount() < BUCKET_AMOUNT) return ItemStack.EMPTY;
         ItemStack bucket = FluidUtil.getFilledBucket(fluid.copyWithAmount(BUCKET_AMOUNT));
         FluidStack contained = FluidUtil.getFluidContained(bucket).orElse(FluidStack.EMPTY);
         return contained.getAmount() == BUCKET_AMOUNT && FluidStack.isSameFluidSameComponents(contained, fluid) ? bucket : ItemStack.EMPTY;
      }
      return switch (this.fluidType) {
         case "water" -> new ItemStack(Items.WATER_BUCKET);
         case "lava" -> new ItemStack(Items.LAVA_BUCKET);
         case "milk" -> new ItemStack(Items.MILK_BUCKET);
         default -> ItemStack.EMPTY;
      };
   }

   private void syncFluidLevel(IntegerProperty property, int capacity) {
      if (property != null) {
         this.setIntProperty(
            property,
            Math.min(property.getPossibleValues().stream().max(Integer::compareTo).orElse(0), this.scaleToLevel(this.fluidAmount, capacity, property))
         );
      }
   }

   private void syncMilkingFilled() {
      this.setBooleanProperty(MachineBlocks.FILLED, this.fluidAmount > 0 || ((ItemStack)this.items.get(1)).is(Items.MILK_BUCKET));
   }

   private IntegerProperty propertyForFluidLevel() {
      MachineKind kind = this.kind();
      if (kind == MachineKind.FLUID_BARREL) {
         return MachineBlocks.LEVEL_0_4;
      } else {
         return kind == MachineKind.SMALL_FLUID_FUNNEL ? MachineBlocks.LEVEL_0_3 : null;
      }
   }

   private boolean canHandleFluids(MachineKind kind) {
      // Keep bucket-hand interaction and comparator semantics separate from pipe capability support.
      return kind != null && (kind.isFluidContainer() || kind == MachineKind.SMALL_FREEZER);
   }

   private boolean canStoreFluidType(MachineKind kind, String type) {
      if (kind == null || type.isEmpty()) {
         return false;
      }

      return switch (kind) {
         case SMALL_MINERAL_SMELTER -> type.equals("lava");
         case PASSIVE_FLUID_ACCUMULATOR, SMALL_FREEZER -> type.equals("water");
         case SMALL_MILKING_MACHINE -> type.equals("milk");
         case FLUID_BARREL, SMALL_FLUID_FUNNEL -> type.equals("water") || type.equals("lava") || type.equals("milk");
         default -> false;
      };
   }

   private String typeForFluid(Fluid fluid) {
      if (fluid == Fluids.WATER) {
         return "water";
      } else if (NeoForgeMod.MILK.isBound() && fluid == NeoForgeMod.MILK.value()) {
         return "milk";
      } else {
         return fluid == Fluids.LAVA ? "lava" : "";
      }
   }

   private Fluid fluidForType(String type) {
      return (Fluid)(switch (type) {
         case "water" -> Fluids.WATER;
         case "lava" -> Fluids.LAVA;
         case "milk" -> NeoForgeMod.MILK.isBound() ? NeoForgeMod.MILK.value() : Fluids.EMPTY;
         default -> Fluids.EMPTY;
      });
   }

   private int fluidRegistryId() {
      Fluid fluid = this.fluidForType(this.fluidType);
      return fluid == Fluids.EMPTY ? 0 : BuiltInRegistries.FLUID.getId(fluid);
   }

   private int capacityFor(MachineKind kind) {
      if (kind == MachineKind.SMALL_FREEZER) return FREEZER_WATER_CAPACITY;
      if (kind == MachineKind.SMALL_FLUID_FUNNEL) {
         return 3000;
      } else {
         return kind == MachineKind.FLUID_BARREL ? BARREL_CAPACITY : 4000;
      }
   }

   private int scaleToComparator(int amount, int capacity) {
      return amount > 0 && capacity > 0 ? Math.max(1, Math.min(15, (int)Math.ceil(amount * 15.0 / capacity))) : 0;
   }

   private int scaleToLevel(int amount, int capacity, IntegerProperty property) {
      int max = property.getPossibleValues().stream().max(Integer::compareTo).orElse(0);
      return amount > 0 && max > 0 ? Math.max(1, Math.min(max, (int)Math.ceil((double)amount * max / capacity))) : 0;
   }

   private Direction facing(BlockState state) {
      if (state.hasProperty(MachineBlocks.HORIZONTAL_FACING)) {
         return (Direction)state.getValue(MachineBlocks.HORIZONTAL_FACING);
      } else {
         return state.hasProperty(MachineBlocks.FACING) ? (Direction)state.getValue(MachineBlocks.FACING) : Direction.NORTH;
      }
   }

   private void setBooleanProperty(BooleanProperty property, boolean value) {
      if (this.level != null) {
         BlockState state = this.getBlockState();
         if (state.hasProperty(property) && (Boolean)state.getValue(property) != value) {
            this.level.setBlock(this.worldPosition, (BlockState)state.setValue(property, value), 3);
         }
      }
   }

   private void setIntProperty(IntegerProperty property, int value) {
      if (this.level != null) {
         BlockState state = this.getBlockState();
         if (state.hasProperty(property)) {
            int clamped = Math.max(
               property.getPossibleValues().stream().min(Integer::compareTo).orElse(value),
               Math.min(property.getPossibleValues().stream().max(Integer::compareTo).orElse(value), value)
            );
            if ((Integer)state.getValue(property) != clamped) {
               this.level.setBlock(this.worldPosition, (BlockState)state.setValue(property, clamped), 3);
            }
         }
      }
   }

   private int propertyValue(IntegerProperty property) {
      BlockState state = this.getBlockState();
      return state.hasProperty(property) ? (Integer)state.getValue(property) : 0;
   }

   private Optional<RecipeHolder<SmeltingRecipe>> smeltingRecipe(int inputSlot) {
      return this.level != null && inputSlot >= 0
         ? this.level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput((ItemStack)this.items.get(inputSlot)), this.level)
         : Optional.empty();
   }

   private Optional<RecipeHolder<SmeltingRecipe>> smeltingRecipeFor(ItemStack stack) {
      return this.level != null && !stack.isEmpty()
         ? this.level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(stack), this.level)
         : Optional.empty();
   }

   private boolean canSmelt(ItemStack stack) {
      return this.smeltingRecipeFor(stack).isPresent();
   }

   private int smeltingTime(RecipeHolder<SmeltingRecipe> recipe, double speed) {
      int base = Math.max(1, ((SmeltingRecipe)recipe.value()).getCookingTime());
      return Math.max(1, (int)Math.ceil(base / speed));
   }

   private boolean consumeFuelFromSlot(int slot) {
      if (slot >= 0 && slot < this.items.size()) {
         ItemStack fuel = (ItemStack)this.items.get(slot);
         int burnTime = this.fuelBurnTime(fuel);
         if (burnTime <= 0) {
            return false;
         }

         Item remainder = fuel.getItem().getCraftingRemainingItem();
         ItemStack remainderStack = remainder == null ? ItemStack.EMPTY : new ItemStack(remainder);
         fuel.shrink(1);
         if (!remainderStack.isEmpty()) {
            if (fuel.isEmpty()) {
               this.items.set(slot, remainderStack);
            } else if (!this.insertIntoSlots(remainderStack, slot) && this.level != null) {
               this.dropItem(this.facing(this.getBlockState()), remainderStack);
            }
         }

         this.burnTicks = burnTime;
         this.fuelBurnTime = burnTime;
         this.setChanged();
         return true;
      } else {
         return false;
      }
   }

   private int fuelBurnTime(ItemStack stack) {
      return stack.isEmpty() ? 0 : AbstractFurnaceBlockEntity.getFuel().getOrDefault(stack.getItem(), 0);
   }

   private boolean isFuel(ItemStack stack) {
      return this.fuelBurnTime(stack) > 0;
   }

   private static boolean isEnergyItem(ItemStack stack) {
      return !stack.isEmpty() && stack.getCapability(EnergyStorage.ITEM) != null;
   }

   private Optional<MachineBlockEntity.MetalCraftingResult> metalTableCraftingResult() {
      if (this.level == null) {
         return Optional.empty();
      }

      CraftingInput grid = this.metalTableGridInput();
      Optional<MachineBlockEntity.MetalCraftingResult> plateRecipe = this.metalTablePlateCraftingResult(grid);
      if (plateRecipe.isPresent()) {
         return plateRecipe;
      }

      Optional<RecipeHolder<CraftingRecipe>> vanillaRecipe = this.level
         .getRecipeManager()
         .getRecipeFor(RecipeType.CRAFTING, grid, this.level)
         .filter(recipe -> !isIePlateHammerRecipe(recipe.id()));
      if (vanillaRecipe.isPresent()) {
         ItemStack output = ((CraftingRecipe)vanillaRecipe.get().value()).assemble(grid, this.level.registryAccess());
         if (!output.isEmpty()) {
            return Optional.of(new MachineBlockEntity.MetalCraftingResult(output, vanillaRecipe, grid, false, -1));
         }
      }

      return Optional.empty();
   }

   private Optional<MachineBlockEntity.MetalCraftingResult> metalTablePlateCraftingResult(CraftingInput grid) {
      ItemStack hammer = (ItemStack)this.items.get(0);
      if (!isHammer(hammer)) {
         return Optional.empty();
      }

      int materialSlot = this.singleGridMaterialSlot();
      if (materialSlot < 0) {
         return Optional.empty();
      }

      ItemStack material = (ItemStack)this.items.get(materialSlot);
      CraftingInput plateInput = CraftingInput.of(2, 1, List.of(material.copyWithCount(1), hammer.copyWithCount(1)));
      return this.level
         .getRecipeManager()
         .getAllRecipesFor(RecipeType.CRAFTING)
         .stream()
         .filter(recipe -> isIePlateHammerRecipe(recipe.id()))
         .filter(recipe -> ((CraftingRecipe)recipe.value()).matches(plateInput, this.level))
         .map(
            recipe -> new MachineBlockEntity.MetalCraftingResult(
               ((CraftingRecipe)recipe.value()).assemble(plateInput, this.level.registryAccess()),
               Optional.of((RecipeHolder<CraftingRecipe>)recipe),
               grid,
               true,
               materialSlot
            )
         )
         .filter(result -> isIePlateStack(result.output()))
         .findFirst();
   }

   private CraftingInput metalTableGridInput() {
      List<ItemStack> stacks = new ArrayList<>(9);

      for (int slot = 1; slot < 10; slot++) {
         stacks.add(((ItemStack)this.items.get(slot)).copy());
      }

      return CraftingInput.of(3, 3, stacks);
   }

   private int singleGridMaterialSlot() {
      int foundSlot = -1;

      for (int slot = 1; slot < 10; slot++) {
         ItemStack stack = (ItemStack)this.items.get(slot);
         if (!stack.isEmpty()) {
            if (isHammer(stack) || foundSlot != -1) {
               return -1;
            }

            foundSlot = slot;
         }
      }

      return foundSlot;
   }

   private void consumeVanillaCraftingGrid(CraftingInput input, RecipeHolder<CraftingRecipe> recipe) {
      NonNullList<ItemStack> remainders = ((CraftingRecipe)recipe.value()).getRemainingItems(input);

      for (int gridIndex = 0; gridIndex < 9; gridIndex++) {
         int slot = 1 + gridIndex;
         ItemStack stack = (ItemStack)this.items.get(slot);
         if (!stack.isEmpty()) {
            stack.shrink(1);
         }

         ItemStack remainder = gridIndex < remainders.size() ? (ItemStack)remainders.get(gridIndex) : ItemStack.EMPTY;
         if (!remainder.isEmpty()) {
            this.addCraftingRemainder(slot, remainder.copy());
         }
      }
   }

   private void addCraftingRemainder(int slot, ItemStack remainder) {
      ItemStack current = (ItemStack)this.items.get(slot);
      if (current.isEmpty()) {
         this.items.set(slot, remainder);
      } else if (ItemStack.isSameItemSameComponents(current, remainder) && current.getCount() + remainder.getCount() <= current.getMaxStackSize()) {
         current.grow(remainder.getCount());
      } else {
         ItemStack moving = remainder.copy();
         if (!this.insertIntoSlots(moving, metalTableGridSlots()) && !moving.isEmpty() && this.level != null) {
            this.dropItem(this.facing(this.getBlockState()), moving);
         }
      }
   }

   private static int[] metalTableGridSlots() {
      int[] slots = new int[9];

      for (int i = 0; i < slots.length; i++) {
         slots[i] = 1 + i;
      }

      return slots;
   }

   private static boolean isHammer(ItemStack stack) {
      return !stack.isEmpty() && stack.is(IE_HAMMERS);
   }

   private static boolean isExternalHeater(ItemStack stack) {
      return !stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(IE_FURNACE_HEATER);
   }

   private boolean hasLabFurnaceHeater() {
      return isExternalHeater((ItemStack)this.items.get(9)) || isExternalHeater((ItemStack)this.items.get(10));
   }

   private static boolean isIePlateHammerRecipe(ResourceLocation id) {
      String path = id.getPath();
      return "immersiveengineering".equals(id.getNamespace()) && path.startsWith("crafting/plate_") && path.endsWith("_hammering");
   }

   private static boolean isIePlateStack(ItemStack stack) {
      ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
      return !stack.isEmpty() && "immersiveengineering".equals(itemId.getNamespace()) && itemId.getPath().startsWith("plate_");
   }

   private int visibleSlotCount(MachineKind kind) {
      return kind == MachineKind.LABELED_CRATE
         ? LabeledCrateMenu.STORAGE_SLOT_COUNT
         : MachineLayout.forKind(kind).machineSlots().size();
   }

   private int[] accessibleSlots() {
      MachineKind kind = this.kind();
      if (kind == null) {
         return this.slotsUpTo(this.items.size());
      }
      // New drops have one real output slot; legacy slots are handled only by fillBlockBreakerOutput().
      return this.slotsUpTo(kind == MachineKind.SMALL_BLOCK_BREAKER ? 1 : this.visibleSlotCount(kind));
   }

   private int[] slotsUpTo(int count) {
      int safeCount = Math.max(0, Math.min(count, this.items.size()));
      int[] slots = new int[safeCount];
      int i = 0;

      while (i < safeCount) {
         slots[i] = i++;
      }

      return slots;
   }

   private boolean canInsertIntoSlots(ItemStack source, int... slots) {
      if (source.isEmpty()) {
         return true;
      }

      int remaining = source.getCount();

      for (int slotIndex : slots) {
         if (this.validSlot(slotIndex)) {
            ItemStack slot = (ItemStack)this.items.get(slotIndex);
            if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, source)) {
               int capacity = Math.min(slot.getMaxStackSize(), this.getMaxStackSize(slot));
               remaining -= Math.max(0, capacity - slot.getCount());
               if (remaining <= 0) {
                  return true;
               }
            }
         }
      }

      for (int slotIndex : slots) {
         if (this.validSlot(slotIndex) && ((ItemStack)this.items.get(slotIndex)).isEmpty()) {
            remaining -= Math.min(source.getMaxStackSize(), this.getMaxStackSize(source));
            if (remaining <= 0) {
               return true;
            }
         }
      }

      return false;
   }

   private boolean canInsertAllIntoSlots(List<ItemStack> sources, int... slots) {
      NonNullList<ItemStack> simulated = NonNullList.withSize(this.items.size(), ItemStack.EMPTY);

      for (int i = 0; i < this.items.size(); i++) {
         simulated.set(i, ((ItemStack)this.items.get(i)).copy());
      }

      for (ItemStack source : sources) {
         if (!this.simulateInsertIntoSlots(simulated, source, slots)) {
            return false;
         }
      }

      return true;
   }

   private boolean simulateInsertIntoSlots(NonNullList<ItemStack> simulated, ItemStack source, int... slots) {
      if (source.isEmpty()) {
         return true;
      }

      ItemStack remaining = source.copy();

      for (int slotIndex : slots) {
         if (this.validSlot(slotIndex)) {
            ItemStack slot = (ItemStack)simulated.get(slotIndex);
            if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, remaining)) {
               int move = Math.min(remaining.getCount(), Math.min(slot.getMaxStackSize(), this.getMaxStackSize(slot)) - slot.getCount());
               if (move > 0) {
                  slot.grow(move);
                  remaining.shrink(move);
                  if (remaining.isEmpty()) {
                     return true;
                  }
               }
            }
         }
      }

      for (int slotIndex : slots) {
         if (this.validSlot(slotIndex) && ((ItemStack)simulated.get(slotIndex)).isEmpty()) {
            int move = Math.min(remaining.getCount(), Math.min(remaining.getMaxStackSize(), this.getMaxStackSize(remaining)));
            simulated.set(slotIndex, remaining.copyWithCount(move));
            remaining.shrink(move);
            if (remaining.isEmpty()) {
               return true;
            }
         }
      }

      return remaining.isEmpty();
   }

   private boolean insertIntoSlots(ItemStack source, int... slots) {
      if (source.isEmpty()) {
         return true;
      }

      ItemStack remaining = source;

      for (int slotIndex : slots) {
         if (this.validSlot(slotIndex)) {
            ItemStack slot = (ItemStack)this.items.get(slotIndex);
            if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, remaining)) {
               int move = Math.min(remaining.getCount(), Math.min(slot.getMaxStackSize(), this.getMaxStackSize(slot)) - slot.getCount());
               if (move > 0) {
                  slot.grow(move);
                  remaining.shrink(move);
                  this.setChanged();
                  if (remaining.isEmpty()) {
                     return true;
                  }
               }
            }
         }
      }

      for (int slotIndex : slots) {
         if (this.validSlot(slotIndex) && ((ItemStack)this.items.get(slotIndex)).isEmpty()) {
            int move = Math.min(remaining.getCount(), Math.min(remaining.getMaxStackSize(), this.getMaxStackSize(remaining)));
            this.items.set(slotIndex, remaining.copyWithCount(move));
            remaining.shrink(move);
            this.setChanged();
            if (remaining.isEmpty()) {
               return true;
            }
         }
      }

      return remaining.isEmpty();
   }

   private boolean transferItems(int fromSlot, int toSlot, int maxCount) {
      if (this.validSlot(fromSlot) && this.validSlot(toSlot) && fromSlot != toSlot && maxCount > 0) {
         ItemStack from = (ItemStack)this.items.get(fromSlot);
         if (from.isEmpty()) {
            return false;
         }

         ItemStack to = (ItemStack)this.items.get(toSlot);
         int move;
         if (to.isEmpty()) {
            int capacity = Math.min(from.getMaxStackSize(), this.getMaxStackSize(from));
            move = Math.min(maxCount, Math.min(from.getCount(), capacity));
            if (move <= 0) {
               return false;
            }

            this.items.set(toSlot, from.copyWithCount(move));
         } else {
            if (!ItemStack.isSameItemSameComponents(from, to)) {
               return false;
            }

            int capacity = Math.min(to.getMaxStackSize(), this.getMaxStackSize(to));
            move = Math.min(maxCount, Math.min(from.getCount(), capacity - to.getCount()));
            if (move <= 0) {
               return false;
            }

            to.grow(move);
         }

         from.shrink(move);
         if (from.isEmpty()) {
            this.items.set(fromSlot, ItemStack.EMPTY);
         }

         this.setChanged();
         this.updateComparator();
         return true;
      } else {
         return false;
      }
   }

   private boolean logicAllowsTrigger(int logic, boolean powered) {
      if ((logic & 4) != 0) {
         return true;
      }

      boolean inverted = (logic & 1) != 0;
      return inverted ? !powered : powered;
   }

   private static int sanitizeTriggerLogic(int logic) {
      return logic & TRIGGER_LOGIC_MASK;
   }

   private static int sanitizeDropperLogic(int logic) {
      return logic & DROPPER_LOGIC_MASK;
   }

   private void collectNearbyItems(Direction facing) {
      if (this.level != null) {
         AABB range = facing == Direction.UP
            ? new AABB(this.worldPosition.above()).inflate(0.1 + this.hopperRange, 0.6, 0.1 + this.hopperRange)
            : new AABB(this.worldPosition.below(2)).inflate(0.1 + this.hopperRange, 1.0, 0.1 + this.hopperRange);

         Vec3 center = Vec3.atCenterOf(facing == Direction.UP ? this.worldPosition.above() : this.worldPosition.below(2));
         int distantCollected = 0;
         for (ItemEntity itemEntity : this.level.getEntitiesOfClass(ItemEntity.class, range, item -> item.isAlive() && item.onGround() && !item.getItem().isEmpty())) {
            boolean direct = itemEntity.distanceToSqr(center) < 0.7;
            if (!direct && itemEntity.hasPickUpDelay()) continue;
            ItemStack stack = itemEntity.getItem();
            ItemStack remainder = this.insertRemainder(stack);
            int accepted = stack.getCount() - remainder.getCount();
            if (remainder.isEmpty()) {
               itemEntity.discard();
            } else if (remainder.getCount() != stack.getCount()) {
               itemEntity.setItem(remainder);
            }
            if (accepted > 0 && !direct && ++distantCollected >= 3) break;
         }
      }
   }

   private void pushItems(Direction direction, int maxCount) {
      int size = this.accessibleSlots().length;
      for (int n = 0; n < size && this.items.get(this.machineSlotCursor % size).isEmpty(); n++)
         this.machineSlotCursor = (this.machineSlotCursor + 1) % size;
      ItemStack stack = this.items.get(this.machineSlotCursor % size);
      if (stack.isEmpty()) { this.machineSlotCursor = 0; return; }
      BlockPos targetPos = this.worldPosition.relative(direction);
      if (!this.level.hasChunkAt(targetPos)) return;
      BlockState targetState = this.level.getBlockState(targetPos);
      if (targetState.getBlock() instanceof net.minecraft.world.level.block.HopperBlock
            && targetState.getValue(net.minecraft.world.level.block.HopperBlock.FACING) == direction.getOpposite()) return;
      if (targetState.is(ModBlocks.FACTORY_HOPPER.get())
            && targetState.getValue(MachineBlocks.FACING) == direction.getOpposite()) return;
      IItemHandler target = this.hopperInventory(direction);
      if (target == null) { this.cooldown = 12; return; }
      ItemStack remaining = stack.copyWithCount(Math.min(stack.getCount(), Math.max(1, maxCount)));
      int initial = remaining.getCount();
      // Complete matching stacks before consuming a free slot, as in the original Hopper.
      for (int slot = 0; slot < target.getSlots() && !remaining.isEmpty(); slot++)
         if (ItemStack.isSameItemSameComponents(target.getStackInSlot(slot), remaining))
            remaining = target.insertItem(slot, remaining.copy(), false);
      for (int slot = 0; slot < target.getSlots() && !remaining.isEmpty(); slot++)
         remaining = target.insertItem(slot, remaining.copy(), false);
      int inserted = initial - remaining.getCount();
      if (inserted > 0) {
         stack.shrink(inserted);
         this.hopperTickTimer = Math.min(this.hopperTickTimer, 8);
         this.setChanged(); this.updateComparator();
      }
      if (!remaining.isEmpty()) {
         this.machineSlotCursor = (this.machineSlotCursor + 1) % size;
         this.setChanged();
      }
   }

   private void pullItems(Direction direction, int maxCount) {
      this.pullHopperItems(this.hopperInventory(direction), maxCount);
   }

   private void pullHopperItems(IItemHandler source, int maxCount) {
      if (source != null) {
         int remaining = Math.max(1, maxCount);

         for (int slot = 0; slot < source.getSlots() && remaining > 0; slot++) {
            ItemStack candidate = source.extractItem(slot, remaining, true);
            if (!candidate.isEmpty()) {
               ItemStack simulatedRemainder = ItemHandlerHelper.insertItem(this.itemHandler, candidate, true);
               int accepted = candidate.getCount() - simulatedRemainder.getCount();
               if (accepted > 0) {
                  // Only account for the real extraction result; never mutate a handler's slot view.
                  ItemStack extracted = source.extractItem(slot, accepted, false);
                  remaining -= extracted.getCount();
                  ItemStack remainder = this.insertRemainder(extracted);
                  if (!remainder.isEmpty()) {
                     // A handler that changes item type during execution must not destroy its output.
                     Containers.dropItemStack(this.level, this.worldPosition.getX() + 0.5,
                        this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5, remainder);
                  }
               }
            }
         }
      }
   }

   private IItemHandler hopperInventory(Direction direction) {
      if (this.level == null) return null;
      BlockPos pos = this.worldPosition.relative(direction);
      if (!this.level.hasChunkAt(pos)) return null;
      Direction side = direction.getOpposite();
      IItemHandler handler = this.level.getCapability(ItemHandler.BLOCK, pos, side);
      if (handler != null) return handler;

      // A present block entity without a capability is authoritative on the output side.
      if (this.level.getBlockEntity(pos) != null) return null;
      return this.hopperEntityInventory(pos);
   }

   private IItemHandler hopperContainerHandler(Container container, Direction side) {
      if (container instanceof WorldlyContainer sided) {
         return new SidedInvWrapper(sided, side) {
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
               int actualSlot = SidedInvWrapper.getSlot(sided, slot, side);
               return actualSlot >= 0 && sided.canTakeItem(MachineBlockEntity.this, actualSlot, sided.getItem(actualSlot))
                  ? super.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
            }
         };
      }
      return new InvWrapper(container) {
         @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return container.canTakeItem(MachineBlockEntity.this, slot, container.getItem(slot))
               ? super.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
         }
      };
   }

   private IItemHandler hopperEntityInventory(BlockPos pos) {
      if (!this.level.hasChunkAt(pos)) return null;
      for (net.minecraft.world.entity.Entity entity : this.level.getEntities((net.minecraft.world.entity.Entity)null,
            new AABB(pos), net.minecraft.world.entity.EntitySelector.CONTAINER_ENTITY_SELECTOR)) {
         IItemHandler entityHandler = entity.getCapability(ItemHandler.ENTITY, null);
         if (entityHandler != null) return entityHandler;
         if (entity instanceof Container container) return this.hopperContainerHandler(container, Direction.UP);
         break;
      }
      return null;
   }

   private int insertIntoContainerCount(Container target, ItemStack stack) {
      int before = stack.getCount();

      for (int slot = 0; slot < target.getContainerSize() && !stack.isEmpty(); slot++) {
         if (target.canPlaceItem(slot, stack)) {
            ItemStack existing = target.getItem(slot);
            if (existing.isEmpty()) {
               int move = Math.min(stack.getCount(), Math.min(stack.getMaxStackSize(), target.getMaxStackSize(stack)));
               if (move > 0) {
                  target.setItem(slot, stack.copyWithCount(move));
                  stack.shrink(move);
               }
            } else if (ItemStack.isSameItemSameComponents(existing, stack)) {
               int capacity = Math.min(existing.getMaxStackSize(), target.getMaxStackSize(existing));
               int move = Math.min(stack.getCount(), capacity - existing.getCount());
               if (move > 0) {
                  existing.grow(move);
                  stack.shrink(move);
               }
            }
         }
      }

      return before - stack.getCount();
   }

   private void tickElectricalFeeders() {
      if (this.level != null && ((ItemStack)this.items.get(1)).is(Items.HOPPER)) {
         Direction outputSide = this.facing(this.getBlockState());
         Direction inputSide = outputSide.getOpposite();
         if (this.energy >= 4 && this.pullSmeltableFromContainer(inputSide, 64)) {
            this.energy -= 4;
            this.setChanged();
         }

         if (this.energy >= 4 && this.pushSlotsToContainer(outputSide, 64, 6, 5, 2)) {
            this.energy -= 4;
            this.setChanged();
         }
      }
   }

   private boolean pullSmeltableFromContainer(Direction direction, int maxCount) {
      if (this.level != null && this.level.getBlockEntity(this.worldPosition.relative(direction)) instanceof Container source) {
         int var10 = Math.max(1, maxCount);

         for (int slot = 0; slot < source.getContainerSize() && var10 > 0; slot++) {
            ItemStack stored = source.getItem(slot);
            if (!stored.isEmpty() && this.canSmelt(stored) && source.canTakeItem(this, slot, stored)) {
               ItemStack moving = stored.copyWithCount(Math.min(var10, stored.getCount()));
               int before = moving.getCount();
               this.insertIntoSlots(moving, 0, 3, 4);
               int moved = before - moving.getCount();
               if (moved > 0) {
                  stored.shrink(moved);
                  if (stored.isEmpty()) {
                     source.setItem(slot, ItemStack.EMPTY);
                  }

                  source.setChanged();
                  this.setChanged();
                  this.updateComparator();
                  return true;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private boolean pushSlotsToContainer(Direction direction, int maxCount, int... sourceSlots) {
      if (this.level != null && this.level.getBlockEntity(this.worldPosition.relative(direction)) instanceof Container target) {
         int var14 = Math.max(1, maxCount);
         boolean movedAny = false;

         for (int sourceSlot : sourceSlots) {
            if (this.validSlot(sourceSlot) && var14 > 0) {
               ItemStack stored = (ItemStack)this.items.get(sourceSlot);
               if (!stored.isEmpty()) {
                  ItemStack moving = stored.copyWithCount(Math.min(var14, stored.getCount()));
                  int moved = this.insertIntoContainerCount(target, moving);
                  if (moved > 0) {
                     stored.shrink(moved);
                     if (stored.isEmpty()) {
                        this.items.set(sourceSlot, ItemStack.EMPTY);
                     }

                     var14 -= moved;
                     movedAny = true;
                  }
               }
            }
         }

         if (movedAny) {
            target.setChanged();
            this.setChanged();
            this.updateComparator();
         }

         return movedAny;
      } else {
         return false;
      }
   }

   private void updateDropperFilters() {
      Arrays.fill(this.dropperFilterMatches, 0);
      int[] availableCounts = new int[12];

      for (int slot = 0; slot < 12; slot++) {
         availableCounts[slot] = ((ItemStack)this.items.get(slot)).getCount();
      }

      for (int filter = 0; filter < 3; filter++) {
         ItemStack wanted = (ItemStack)this.items.get(12 + filter);
         if (!wanted.isEmpty()) {
            this.dropperFilterMatches[filter] = 1;
            if (this.countAvailableDropperStock(wanted, availableCounts) >= wanted.getCount()) {
               this.dropperFilterMatches[filter] = 2;
               this.reserveAvailableDropperStock(wanted, availableCounts);
            }
         }
      }
   }

   private int countAvailableDropperStock(ItemStack wanted, int[] availableCounts) {
      int found = 0;

      for (int slot = 0; slot < 12; slot++) {
         ItemStack candidate = (ItemStack)this.items.get(slot);
         if (availableCounts[slot] > 0 && ItemStack.isSameItemSameComponents(candidate, wanted)) {
            found += availableCounts[slot];
         }
      }

      return found;
   }

   private void reserveAvailableDropperStock(ItemStack wanted, int[] availableCounts) {
      int remaining = wanted.getCount();

      for (int slot = 0; slot < 12 && remaining > 0; slot++) {
         ItemStack candidate = (ItemStack)this.items.get(slot);
         if (availableCounts[slot] > 0 && ItemStack.isSameItemSameComponents(candidate, wanted)) {
            int take = Math.min(remaining, availableCounts[slot]);
            availableCounts[slot] -= take;
            remaining -= take;
         }
      }
   }

   private boolean hasDropperCandidate(boolean filterTrigger) {
      if (filterTrigger) {
         for (int i = 0; i < 3; i++) {
            if (this.dropperFilterMatches[i] > 1) {
               return true;
            }
         }

         return false;
      } else {
         for (int i = 0; i < 12; i++) {
            ItemStack stack = (ItemStack)this.items.get(i);
            if (!stack.isEmpty() && stack.getCount() >= this.dropperCount) {
               return true;
            }
         }

         return false;
      }
   }

   private boolean dropRoundRobinStack(Direction direction) {
      for (int offset = 0; offset < 12; offset++) {
         int i = (this.machineSlotCursor + offset) % 12;
         ItemStack slot = (ItemStack)this.items.get(i);
         if (!slot.isEmpty() && slot.getCount() >= this.dropperCount && !this.matchesAnyDropperFilter(slot)) {
            ItemStack dropped = slot.split(this.dropperCount);
            this.dropItem(direction, dropped);
            this.machineSlotCursor = (i + 1) % 12;
            return true;
         }
      }

      return false;
   }

   private boolean dropFilteredStacks(Direction direction) {
      boolean droppedAny = false;

      for (int filter = 0; filter < 3; filter++) {
         if (this.dropperFilterMatches[filter] > 1) {
            ItemStack wanted = ((ItemStack)this.items.get(12 + filter)).copy();
            int wantedCount = wanted.getCount();
            if (this.countDropperStock(wanted) < wantedCount) {
               continue;
            }

            int remaining = wantedCount;

            for (int slot = 11; slot >= 0 && remaining > 0; slot--) {
               ItemStack stored = (ItemStack)this.items.get(slot);
               if (ItemStack.isSameItemSameComponents(stored, wanted)) {
                  int take = Math.min(remaining, stored.getCount());
                  stored.shrink(take);
                  remaining -= take;
               }
            }

            this.dropItem(direction, wanted.copyWithCount(wantedCount));
            droppedAny = true;
         }
      }

      return droppedAny;
   }

   private int countDropperStock(ItemStack wanted) {
      int found = 0;

      for (int slot = 0; slot < 12; slot++) {
         ItemStack candidate = (ItemStack)this.items.get(slot);
         if (ItemStack.isSameItemSameComponents(candidate, wanted)) {
            found += candidate.getCount();
         }
      }

      return found;
   }

   private boolean matchesAnyDropperFilter(ItemStack stack) {
      for (int filter = 0; filter < 3; filter++) {
         ItemStack wanted = (ItemStack)this.items.get(12 + filter);
         if (!wanted.isEmpty() && ItemStack.isSameItemSameComponents(stack, wanted)) {
            return true;
         }
      }

      return false;
   }

   private void dropItem(Direction direction, ItemStack stack) {
      if (this.level != null && !stack.isEmpty()) {
         double offset = direction == Direction.DOWN ? 0.8 : 0.7;
         Vec3 velocity = new Vec3(direction.getStepX(), direction.getStepY(), direction.getStepZ());
         double xDeviation = 0.01 * Mth.clamp(this.dropperXDeviation, -100, 100);
         double yDeviation = 0.01 * Mth.clamp(this.dropperYDeviation, -100, 100);

         velocity = switch (direction) {
            case DOWN -> velocity.add(xDeviation, 0.0, -yDeviation);
            case NORTH -> velocity.add(xDeviation, yDeviation, 0.0);
            case SOUTH -> velocity.add(-xDeviation, yDeviation, 0.0);
            case EAST -> velocity.add(0.0, yDeviation, xDeviation);
            case WEST -> velocity.add(0.0, yDeviation, -xDeviation);
            case UP -> velocity.add(xDeviation, 0.0, yDeviation);
            default -> throw new MatchException(null, null);
         };
         if (this.dropperNoise > 0) {
            velocity = velocity.add(
               (this.level.random.nextDouble() - 0.5) * 0.001 * this.dropperNoise,
               (this.level.random.nextDouble() - 0.5) * 0.001 * this.dropperNoise,
               (this.level.random.nextDouble() - 0.5) * 0.001 * this.dropperNoise
            );
         }

         double speed = Math.max(5, this.dropperSpeed) * 0.01;
         velocity = velocity.normalize().scale(speed);
         ItemEntity itemEntity = new ItemEntity(
            this.level,
            this.worldPosition.getX() + 0.5 + direction.getStepX() * offset,
            this.worldPosition.getY() + 0.5 + direction.getStepY() * offset,
            this.worldPosition.getZ() + 0.5 + direction.getStepZ() * offset,
            stack
         );
         itemEntity.setDeltaMovement(velocity);
         itemEntity.hurtMarked = true;
         this.level.addFreshEntity(itemEntity);
      }
   }

   private void spitOut(Direction direction, int slotIndex, boolean all) {
      if (this.validSlot(slotIndex)) {
         ItemStack slot = (ItemStack)this.items.get(slotIndex);
         if (!slot.isEmpty()) {
            ItemStack drop = all ? slot.copy() : slot.copyWithCount(1);
            if (all) {
               this.items.set(slotIndex, ItemStack.EMPTY);
            } else {
               slot.shrink(1);
            }

            this.dropItem(direction, drop);
            this.setChanged();
            this.updateComparator();
         }
      }
   }

   private int electricalProgressStep() {
      return switch (this.electricalSpeed) {
         case 0 -> 0;
         default -> 3;
         case 2 -> 4;
         case 3 -> 6;
      };
   }

   private int electricalEnergyPerTick() {
      return switch (this.electricalSpeed) {
         case 0 -> 0;
         default -> 16;
         case 2 -> 32;
         case 3 -> 64;
      };
   }

   private void setPowerConsumptionField(int value) {
      int clamped = Mth.clamp(value, 0, ELECTRIC_MAX_ENERGY_PER_TICK);
      if (this.powerConsumptionField != clamped) {
         this.powerConsumptionField = clamped;
         this.setChanged();
      }
   }

   private boolean canReceiveEnergy(MachineKind kind) {
      return kind == MachineKind.SMALL_ELECTRICAL_FURNACE
         || kind == MachineKind.SMALL_WASTE_INCINERATOR
         || kind == MachineKind.SMALL_MINERAL_SMELTER
         || kind == MachineKind.SMALL_FREEZER
         || kind == MachineKind.SMALL_LAB_FURNACE
         || kind == MachineKind.SMALL_BLOCK_BREAKER;
   }

   private boolean canStoreEnergy(MachineKind kind) {
      return kind == MachineKind.SMALL_SOLAR_PANEL || this.canReceiveEnergy(kind);
   }

   private void normalizeLoadedState() {
      this.tickCounter = Math.max(0, this.tickCounter);
      this.fifoTimer = Math.max(0, this.fifoTimer);
      this.cooldown = Mth.clamp(this.cooldown, 0, 400);
      this.burnTicks = Math.max(0, this.burnTicks);
      this.fuelBurnTime = Math.max(0, this.fuelBurnTime);
      this.redstoneUpdated = false;
      this.manualTrigger = false;
      this.manualRedstoneTrigger = false;
      this.guiSignalFlashTicks = 0;
      MachineKind kind = this.kind();
      if (kind == null) {
         this.energy = 0;
         this.fluidAmount = 0;
         this.fluidType = "";
         return;
      }

      this.machineSlotCursor = Mth.clamp(this.machineSlotCursor, 0, this.visibleSlotCount(kind) - 1);
      this.hopperLogic = sanitizeTriggerLogic(this.hopperLogic);
      this.dropperLogic = sanitizeDropperLogic(this.dropperLogic);
      this.placerLogic = sanitizeTriggerLogic(this.placerLogic);
      if (this.canStoreEnergy(kind)) {
         this.energy = Mth.clamp(this.energy, 0, this.energyCapacity(kind));
      } else {
         this.energy = 0;
      }

      if (kind == MachineKind.SMALL_MINERAL_SMELTER) {
         this.progress = Mth.clamp(this.progress, 0, MINERAL_SMELTER_PROCESS_TICKS);
         this.mineralTemperature = Mth.clamp(this.mineralTemperature, 0, 100);
         if (this.mineralBatchActive && !this.mineralCooling && this.mineralBatchInput.isEmpty()) {
            this.progress = 0;
            this.mineralBatchActive = false;
         }
         this.setIntProperty(MachineBlocks.PHASE_0_3, this.mineralTemperature >= 100 ? 3 : this.mineralTemperature >= 90 ? 2 : this.mineralTemperature >= 5 ? 1 : 0);
      } else if (kind == MachineKind.SMALL_FREEZER) {
         this.progress = validSavedProgress(this.progress, FREEZER_PROCESS_TICKS);
      } else if (kind == MachineKind.SMALL_LAB_FURNACE
         || kind == MachineKind.SMALL_ELECTRICAL_FURNACE
         || kind == MachineKind.SMALL_BLOCK_BREAKER) {
         this.processTimeNeeded = Math.max(0, this.processTimeNeeded);
         this.progress = validSavedProgress(this.progress, this.processTimeNeeded);
      }

      if (kind == MachineKind.SMALL_ELECTRICAL_FURNACE) {
         this.powerConsumptionField = Mth.clamp(this.powerConsumptionField, 0, ELECTRIC_MAX_ENERGY_PER_TICK);
      } else {
         this.powerConsumptionField = 0;
      }

      if (kind == MachineKind.SMALL_FLUID_FUNNEL) {
         this.syncFunnelTank();
      } else if (this.canHandleFluids(kind)) {
         int capacity = this.capacityFor(kind);
         if (this.fluidAmount <= 0 || !this.canStoreFluidType(kind, this.fluidType)) {
            this.fluidAmount = 0;
            this.fluidType = "";
         } else {
            this.fluidAmount = Mth.clamp(this.fluidAmount, 0, capacity);
         }
      } else {
         this.fluidAmount = 0;
         this.fluidType = "";
      }
      if (kind == MachineKind.SMALL_FREEZER) {
         if (this.progress == 0) {
            this.freezerFluidProcess = false;
            this.freezerBatchInput = ItemStack.EMPTY;
         } else if (this.freezerFluidProcess) {
            if (!this.freezerFluidInputReady() || !this.freezerBatchInput.isEmpty()) this.stopFreezerProcess();
         } else if (this.freezerBatchInput.isEmpty() || this.freezerBatchInput.getCount() != 1
               || this.firstFreezableSlot() < 0
               || !ItemStack.isSameItemSameComponents(this.items.get(0), this.freezerBatchInput)) {
            // Modern missing/mismatched signature is not legacy item progress.
            this.stopFreezerProcess();
         }
      }
   }

   private static int validSavedProgress(int value, int completeAt) {
      return value >= 0 && value < completeAt ? value : 0;
   }

   private int energyCapacity(MachineKind kind) {
      if (kind == MachineKind.SMALL_SOLAR_PANEL) {
         return 64000;
      } else if (kind == MachineKind.SMALL_BLOCK_BREAKER) {
         return BLOCK_BREAKER_ENERGY_CAPACITY;
      } else {
         return kind != MachineKind.SMALL_WASTE_INCINERATOR && kind != MachineKind.SMALL_MINERAL_SMELTER && kind != MachineKind.SMALL_FREEZER ? 32000 : 16000;
      }
   }

   private int incineratorInterval(boolean boosted) {
      return boosted ? 10 : 30;
   }

   private boolean validSlot(int slot) {
      return slot >= 0 && slot < this.items.size();
   }

   private boolean validAutomationSlot(int slot) {
      MachineKind kind = this.kind();
      if (kind == MachineKind.SMALL_MINERAL_SMELTER) return slot == 0 || slot == 2;
      if (kind != null && slot >= 0 && slot < this.visibleSlotCount(kind)) {
         return switch (kind) {
            case METAL_CRAFTING_TABLE -> slot != 10;
            case FACTORY_DROPPER -> slot < 12;
            default -> true;
         };
      } else {
         return false;
      }
   }

   private boolean canAutomationExtract(int slot) {
      MachineKind kind = this.kind();
      if (kind == null || !this.validAutomationSlot(slot)) {
         return false;
      }
      if (kind == MachineKind.SMALL_FREEZER && slot == 0 && this.items.get(0).is(Items.BUCKET)) return true;

      return MachineLayout.forKind(kind).allowsAutomationExtraction(slot);
   }

   private int firstSlotWith(Item item) {
      for (int i : this.accessibleSlots()) {
         if (((ItemStack)this.items.get(i)).is(item)) {
            return i;
         }
      }

      return -1;
   }

   private int firstMineralSlot() {
      return this.isMineralInput((ItemStack)this.items.get(0)) ? 0 : -1;
   }

   private boolean isMineralInput(ItemStack stack) {
      return stack.is(MINERAL_INPUT_TAG) || stack.is(Items.STONE)
         || stack.is(Items.COBBLESTONE)
         || stack.is(Items.DEEPSLATE)
         || stack.is(Items.COBBLED_DEEPSLATE)
         || stack.is(Items.GRANITE)
         || stack.is(Items.DIORITE)
         || stack.is(Items.ANDESITE)
         || stack.is(Items.NETHERRACK)
         || stack.is(Items.BLACKSTONE);
   }

   private int firstFreezableSlot() {
      return !this.freezerResult((ItemStack)this.items.get(0)).isEmpty() ? 0 : -1;
   }

   private boolean freezerFluidInputReady() {
      return this.items.get(0).isEmpty() && "water".equals(this.fluidType) && this.fluidAmount >= BUCKET_AMOUNT;
   }

   private int freezerStatusSyncValue() {
      int status;
      if (this.previousPowered) {
         status = FREEZER_STATUS_REDSTONE_PAUSED;
      } else {
         ItemStack input = (ItemStack)this.items.get(0);
         boolean fluidInput = this.freezerFluidInputReady();
         if (input.isEmpty() && !fluidInput) {
            status = FREEZER_STATUS_IDLE;
         } else {
            ItemStack result = fluidInput ? new ItemStack(Items.ICE) : this.freezerResult(input);
            if (result.isEmpty()) {
               status = FREEZER_STATUS_INVALID_INPUT;
            } else if (!this.canInsertIntoSlots(result, 2)) {
               status = FREEZER_STATUS_OUTPUT_BLOCKED;
            } else if (this.energy < FREEZER_ENERGY_PER_TICK) {
               status = FREEZER_STATUS_WAITING_FOR_ENERGY;
            } else {
               status = this.progress > 0 ? FREEZER_STATUS_PROCESSING : FREEZER_STATUS_READY;
            }
         }
      }

      return status | (this.previousPowered ? FREEZER_REDSTONE_FLAG : 0);
   }

   public static ItemStack freezerResultForDisplay(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return ItemStack.EMPTY;
      }

      if (stack.is(Items.WATER_BUCKET)) {
         return new ItemStack(Items.ICE);
      } else if (stack.is(Items.ICE)) {
         return new ItemStack(Items.PACKED_ICE);
      } else {
         return stack.is(Items.PACKED_ICE) ? new ItemStack(Items.BLUE_ICE) : ItemStack.EMPTY;
      }
   }

   private ItemStack freezerResult(ItemStack stack) {
      return freezerResultForDisplay(stack);
   }

   private boolean canAddItem(ItemStack stack) {
      return this.canInsertIntoSlots(stack, this.accessibleSlots());
   }

   private boolean addItem(ItemStack stack) {
      ItemStack remainder = this.insertRemainder(stack);
      return remainder.isEmpty();
   }

   private ItemStack insertRemainder(ItemStack source) {
      if (source.isEmpty()) {
         return ItemStack.EMPTY;
      }

      ItemStack remaining = source.copy();
      int[] slots = this.accessibleSlots();
      boolean insertedAny = false;

      for (int slotIndex : slots) {
         ItemStack slot = (ItemStack)this.items.get(slotIndex);
         if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, remaining)) {
            int move = Math.min(remaining.getCount(), Math.min(slot.getMaxStackSize(), this.getMaxStackSize(slot)) - slot.getCount());
            if (move > 0) {
               slot.grow(move);
               remaining.shrink(move);
               this.setChanged();
               insertedAny = true;
               if (remaining.isEmpty()) {
                  this.updateComparator();
                  return ItemStack.EMPTY;
               }
            }
         }
      }

      for (int i : slots) {
         if (((ItemStack)this.items.get(i)).isEmpty()) {
            int move = Math.min(remaining.getCount(), Math.min(remaining.getMaxStackSize(), this.getMaxStackSize(remaining)));
            this.items.set(i, remaining.copyWithCount(move));
            if (this.kind() == MachineKind.FACTORY_HOPPER) this.hopperTickTimer = Math.min(this.hopperTickTimer, 8);
            remaining.shrink(move);
            this.setChanged();
            insertedAny = true;
            if (remaining.isEmpty()) {
               this.updateComparator();
               return ItemStack.EMPTY;
            }
         }
      }

      if (insertedAny) {
         this.updateComparator();
      }

      return remaining;
   }

   private void pushOneItem(Direction direction) {
      if (this.level != null && this.level.getBlockEntity(this.worldPosition.relative(direction)) instanceof Container target) {
         for (int slotIndex : this.accessibleSlots()) {
            ItemStack stack = (ItemStack)this.items.get(slotIndex);
            if (!stack.isEmpty()) {
               ItemStack moving = stack.copyWithCount(1);
               if (this.insertIntoContainer(target, moving)) {
                  stack.shrink(1);
                  this.setChanged();
                  target.setChanged();
                  this.updateComparator();
                  return;
               }
            }
         }
      }
   }

   private boolean insertIntoContainer(Container target, ItemStack stack) {
      for (int slot = 0; slot < target.getContainerSize(); slot++) {
         if (target.canPlaceItem(slot, stack)) {
            ItemStack existing = target.getItem(slot);
            if (existing.isEmpty()) {
               target.setItem(slot, stack.copy());
               return true;
            }

            if (ItemStack.isSameItemSameComponents(existing, stack)
               && existing.getCount() < Math.min(existing.getMaxStackSize(), target.getMaxStackSize(existing))) {
               existing.grow(1);
               return true;
            }
         }
      }

      return false;
   }

   private void updateComparator() {
      if (this.level != null) {
         this.level.updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
      }
   }

   private record MetalCraftingResult(
      ItemStack output, Optional<RecipeHolder<CraftingRecipe>> recipe, CraftingInput input, boolean plateRecipe, int plateMaterialSlot
   ) {
   }
}
