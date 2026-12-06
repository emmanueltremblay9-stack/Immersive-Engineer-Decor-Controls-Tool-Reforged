package com.oblixorprime.engineersdecorreforged.gametest;

import blusunrize.immersiveengineering.common.blocks.metal.FluidPipeBlockEntity;

import com.oblixorprime.engineersdecorreforged.EngineersDecorReforged;
import com.oblixorprime.engineersdecorreforged.ModBlockEntities;
import com.oblixorprime.engineersdecorreforged.ModBlocks;
import com.oblixorprime.engineersdecorreforged.ModItems;
import com.oblixorprime.engineersdecorreforged.ModMenus;
import com.oblixorprime.engineersdecorreforged.ModRecipeSerializers;
import com.oblixorprime.engineersdecorreforged.ReforgedConfig;
import com.oblixorprime.engineersdecorreforged.menu.MachineMenu;
import com.oblixorprime.engineersdecorreforged.network.LabeledCrateLabelPayload;
import com.oblixorprime.engineersdecorreforged.rsgauges.ControlsModule;
import com.oblixorprime.engineersdecorreforged.utility.MachineBlockBreakerDataSync;
import com.oblixorprime.engineersdecorreforged.utility.MachineBlockEntity;
import com.oblixorprime.engineersdecorreforged.utility.MachineBlocks;
import com.oblixorprime.engineersdecorreforged.utility.MachineKind;
import com.oblixorprime.engineersdecorreforged.utility.MachineLayout;
import com.oblixorprime.engineersdecorreforged.utility.ElectricalFurnaceControl;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage;
import net.neoforged.neoforge.capabilities.Capabilities.FluidHandler;
import net.neoforged.neoforge.capabilities.Capabilities.ItemHandler;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.registries.DeferredBlock;

@GameTestHolder("immersive_engineer_decor_controls_tool_reforged")
@PrefixGameTestTemplate(false)
public final class MachineGuiGameTests {
   private static final String TEMPLATE = "empty";
   private static final BlockPos TEST_POS = new BlockPos(1, 1, 1);
   private static final List<MachineGuiGameTests.MachineEntry> MACHINE_ENTRIES = List.of(
      new MachineGuiGameTests.MachineEntry(ModBlocks.METAL_CRAFTING_TABLE, MachineKind.METAL_CRAFTING_TABLE, 29, "metal_crafting_v3"),
      new MachineGuiGameTests.MachineEntry(ModBlocks.FACTORY_HOPPER, MachineKind.FACTORY_HOPPER, 18, "factory_hopper_gui"),
      new MachineGuiGameTests.MachineEntry(ModBlocks.FACTORY_DROPPER, MachineKind.FACTORY_DROPPER, 15, "factory_dropper_gui"),
      new MachineGuiGameTests.MachineEntry(ModBlocks.FACTORY_PLACER, MachineKind.FACTORY_PLACER, 18, "factory_placer_gui"),
      new MachineGuiGameTests.MachineEntry(
         ModBlocks.SMALL_BLOCK_BREAKER, MachineKind.SMALL_BLOCK_BREAKER, 1, "block_breaker_rp_v3/background"
      ),
      new MachineGuiGameTests.MachineEntry(ModBlocks.SMALL_WASTE_INCINERATOR, MachineKind.SMALL_WASTE_INCINERATOR, 16, "retained_furnaces/incinerator"),
      new MachineGuiGameTests.MachineEntry(ModBlocks.SMALL_LAB_FURNACE, MachineKind.SMALL_LAB_FURNACE, 11, "small_lab_furnace_gui"),
      new MachineGuiGameTests.MachineEntry(ModBlocks.SMALL_ELECTRICAL_FURNACE, MachineKind.SMALL_ELECTRICAL_FURNACE, 7, "retained_furnaces/electrical"),
      new MachineGuiGameTests.MachineEntry(ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER, 2, "small_mineral_smelter_hybrid_v05/background"),
      new MachineGuiGameTests.MachineEntry(
         ModBlocks.SMALL_FREEZER, MachineKind.SMALL_FREEZER, 3, "small_water_freezer/background"
      ),
      new MachineGuiGameTests.MachineEntry(ModBlocks.FLUID_BARREL, MachineKind.FLUID_BARREL, 2, null),
      new MachineGuiGameTests.MachineEntry(ModBlocks.SMALL_FLUID_FUNNEL, MachineKind.SMALL_FLUID_FUNNEL, 2, null),
      new MachineGuiGameTests.MachineEntry(ModBlocks.PASSIVE_FLUID_ACCUMULATOR, MachineKind.PASSIVE_FLUID_ACCUMULATOR, 2, null),
      new MachineGuiGameTests.MachineEntry(ModBlocks.SMALL_SOLAR_PANEL, MachineKind.SMALL_SOLAR_PANEL, 1, null),
      new MachineGuiGameTests.MachineEntry(ModBlocks.SMALL_MILKING_MACHINE, MachineKind.SMALL_MILKING_MACHINE, 2, "milking_redesign_v1/background"),
      new MachineGuiGameTests.MachineEntry(ModBlocks.SMALL_TREE_CUTTER, MachineKind.SMALL_TREE_CUTTER, 1, null)
   );

   @GameTest(template = "empty", timeoutTicks = 40)
   public static void legacy_registry_ids_alias_to_renamed_mod_namespace(GameTestHelper helper) {
      ResourceLocation legacyCrate = legacyId("labeled_crate");
      helper.assertTrue(
         BuiltInRegistries.BLOCK.get(legacyCrate) == ModBlocks.LABELED_CRATE.get(), "old labeled crate block id should alias to the renamed mod id"
      );
      helper.assertTrue(
         BuiltInRegistries.ITEM.get(legacyCrate) == ((Block)ModBlocks.LABELED_CRATE.get()).asItem(),
         "old labeled crate item id should alias to the renamed mod id"
      );
      helper.assertTrue(
         BuiltInRegistries.ITEM.get(legacyId("redia_tool")) == ModItems.ORDERED_ITEMS.stream()
            .filter(item -> item.getId().getPath().equals("redia_tool"))
            .findFirst()
            .orElseThrow()
            .get(),
         "old REDIA Tool item id should alias to the renamed mod id"
      );
      helper.assertTrue(
         BuiltInRegistries.BLOCK.get(legacyId("industrial_lever")) == BuiltInRegistries.BLOCK.get(currentId("industrial_lever")),
         "old industrial lever block id should alias after controls initialize"
      );
      helper.assertTrue(
         BuiltInRegistries.ITEM.get(legacyId("industrial_lever")) == BuiltInRegistries.ITEM.get(currentId("industrial_lever")),
         "old industrial lever item id should alias after controls initialize"
      );
      helper.assertTrue(
         BuiltInRegistries.BLOCK_ENTITY_TYPE.get(legacyId("machine")) == ModBlockEntities.MACHINE.get(),
         "old machine block entity id should alias to the renamed mod id"
      );
      helper.assertTrue(
         BuiltInRegistries.MENU.get(legacyId("labeled_crate_menu")) == ModMenus.LABELED_CRATE.get(),
         "old labeled crate menu id should alias to the renamed mod id"
      );
      helper.assertTrue(
         BuiltInRegistries.RECIPE_SERIALIZER.get(legacyId("redia_tool_repair")) == ModRecipeSerializers.REDIA_TOOL_REPAIR.get(),
         "old REDIA repair recipe serializer id should alias to the renamed mod id"
      );
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 40)
   public static void feature_config_defaults_keep_registry_content_stable(GameTestHelper helper) {
      assertDefaultTrue(helper, ReforgedConfig.ENABLE_DECOR_BLOCKS, "decor block visibility");
      assertDefaultTrue(helper, ReforgedConfig.ENABLE_UTILITY_BLOCKS, "utility block visibility");
      assertDefaultTrue(helper, ReforgedConfig.ENABLE_REDSTONE_CONTROLS, "redstone control visibility");
      assertDefaultTrue(helper, ReforgedConfig.ENABLE_GAUGES, "gauge visibility");
      assertDefaultTrue(helper, ReforgedConfig.ENABLE_INDICATORS, "indicator visibility");
      assertDefaultTrue(helper, ReforgedConfig.ENABLE_SENSORS, "sensor visibility");
      assertDefaultTrue(helper, ReforgedConfig.ENABLE_WIRELESS_CONTROLS, "wireless control visibility");
      assertDefaultTrue(helper, ReforgedConfig.ENABLE_SOUND_INDICATORS, "sound indicator visibility");
      assertDefaultTrue(helper, ReforgedConfig.ENABLE_STYLE_INDUSTRIAL, "industrial style visibility");
      assertDefaultTrue(helper, ReforgedConfig.ENABLE_STYLE_RETRO_INDUSTRIAL, "retro industrial style visibility");
      assertDefaultTrue(helper, ReforgedConfig.ENABLE_STYLE_RUSTIC, "rustic style visibility");
      assertDefaultTrue(helper, ReforgedConfig.ENABLE_STYLE_OLD_FANCY, "old fancy style visibility");
      assertDefaultTrue(helper, ReforgedConfig.ENABLE_STYLE_GLASS, "glass style visibility");
      helper.assertValueEqual(MachineKind.values().length, ModMenus.machineTypes().size(), "utility menus should stay registered for world compatibility");
      for (MachineKind kind : MachineKind.values()) {
         helper.assertTrue(ModMenus.typeFor(kind) != null, kind.registryName() + " menu should stay registered");
      }
      helper.assertValueEqual(
         ControlsModule.configuredControlCount(), ControlsModule.CONTROLS.size(), "redstone controls should stay registered regardless of visibility config"
      );
      helper.assertTrue(ReforgedConfig.isUtilityBlockItem("metal_crafting_table"), "metal crafting table should be classified as utility content");
      helper.assertTrue(ControlsModule.isControlContent("industrial_lever"), "industrial lever should be classified as redstone control content");
      helper.assertTrue(ControlsModule.isControlContent("switchlink_pearl"), "switchlink pearl should follow wireless control visibility");
      helper.succeed();
   }

   private static ResourceLocation currentId(String path) {
      return ResourceLocation.fromNamespaceAndPath(EngineersDecorReforged.MOD_ID, path);
   }

   private static ResourceLocation legacyId(String path) {
      return ResourceLocation.fromNamespaceAndPath(EngineersDecorReforged.LEGACY_MOD_ID, path);
   }

   private static void assertDefaultTrue(GameTestHelper helper, net.neoforged.neoforge.common.ModConfigSpec.BooleanValue value, String name) {
      helper.assertTrue(value.getDefault(), name + " config default should be true");
   }

   private MachineGuiGameTests() {
   }

   @GameTest(template = "empty", timeoutTicks = 120)
   public static void all_machine_blocks_open_machine_menu(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.CREATIVE);

      for (MachineGuiGameTests.MachineEntry entry : MACHINE_ENTRIES) {
         MachineBlockEntity machine = placeMachine(helper, entry.block(), entry.kind());
         MachineMenu menu = new MachineMenu(entry.kind(), 0, player.getInventory(), machine,
            new SimpleContainerData(entry.kind() == MachineKind.SMALL_MINERAL_SMELTER ? MachineMenu.SMALL_MINERAL_SMELTER_V05_DATA_COUNT : MachineMenu.DATA_COUNT));
         helper.assertValueEqual(entry.kind(), menu.kind(), entry.kind().registryName() + " menu should sync the matching machine kind");
         helper.assertValueEqual(
            (MenuType)ModMenus.typeFor(entry.kind()).get(), menu.getType(), entry.kind().registryName() + " should use its dedicated machine menu type"
         );
         helper.assertValueEqual(
            entry.expectedSlots(), menu.visibleMachineSlots(), entry.kind().registryName() + " should expose the parent machine slot count"
         );
         helper.assertValueEqual(
            menu.visibleMachineSlots() + 36, menu.slots.size(), entry.kind().registryName() + " should expose its machine-specific slots plus player inventory"
         );
         if (entry.textureName() != null) {
            helper.assertValueEqual(
               entry.kind() == MachineKind.METAL_CRAFTING_TABLE ? MachineLayout.LayoutStyle.ARTWORK_TEXTURE
                  : MachineLayout.LayoutStyle.ORIGINAL_TEXTURE, menu.layout().style(), entry.kind().registryName() + " should use its contracted GUI texture renderer"
            );
            helper.assertValueEqual(
               entry.textureName(), menu.layout().textureName(), entry.kind().registryName() + " should use the supplied parent GUI texture"
            );
         }
         if (entry.kind() == MachineKind.SMALL_BLOCK_BREAKER) {
            helper.assertValueEqual(256, menu.layout().imageWidth(), "Block Breaker should use the v3 logical width");
            helper.assertValueEqual(256, menu.layout().imageHeight(), "Block Breaker should use the v3 logical height");
            helper.assertValueEqual(0, menu.layout().machineSlots().get(0).containerIndex(), "single visible output should use vanilla slot index 0");
            helper.assertTrue(
               menu.layout().machineSlots().get(0).role().toLowerCase(java.util.Locale.ROOT).contains("output"),
               "the only Block Breaker machine slot should be a result slot"
            );
         }

         if (entry.kind() == MachineKind.SMALL_MINERAL_SMELTER) {
            helper.assertValueEqual(234, menu.layout().imageWidth(), "Smelter v0.5 panel logical width");
            helper.assertValueEqual(270, menu.layout().imageHeight(), "Smelter v0.5 panel logical height");
            helper.assertValueEqual(0, menu.layout().machineSlots().get(0).containerIndex(), "Smelter input backing index");
            helper.assertValueEqual(126, menu.slots.get(0).x, "Smelter mineral input x");
            helper.assertValueEqual(46, menu.slots.get(0).y, "Smelter mineral input y");
            helper.assertValueEqual(2, menu.layout().machineSlots().get(1).containerIndex(), "Smelter output backing index");
            helper.assertTrue(menu.slots.get(1).isActive(), "Server output slot stays active with client drawer closed");
            int[] smelterColumns = {27, 48, 68, 88, 109, 129, 150, 170, 191};
            for (int column = 0; column < 9; column++) {
               helper.assertValueEqual(smelterColumns[column], menu.slots.get(2 + column).x, "Smelter inventory x " + column);
               helper.assertValueEqual(smelterColumns[column], menu.slots.get(29 + column).x, "Smelter hotbar x " + column);
            }
            helper.assertValueEqual(171, menu.slots.get(2).y, "Smelter inventory first row y");
            helper.assertValueEqual(189, menu.slots.get(11).y, "Smelter inventory second row y");
            helper.assertValueEqual(207, menu.slots.get(20).y, "Smelter inventory third row y");
            helper.assertValueEqual(231, menu.slots.get(29).y, "Smelter hotbar y");
         }
         menu.removed(player);
         if (entry.kind() == MachineKind.LABELED_CRATE) {
            assertLabeledCrateLabelBehavior(helper, machine);
         }
      }

      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 40)
   public static void labeled_crate_label_payload_accepts_supplementary_characters(GameTestHelper helper) {
      String supplementaryCharacter = new String(Character.toChars(0x1F4A1));
      String fullLine = supplementaryCharacter.repeat(MachineBlockEntity.LABEL_MAX_LINE_LENGTH);
      LabeledCrateLabelPayload payload = new LabeledCrateLabelPayload(helper.absolutePos(TEST_POS), fullLine, fullLine);
      RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());

      try {
         LabeledCrateLabelPayload.STREAM_CODEC.encode(buffer, payload);
         LabeledCrateLabelPayload decoded = LabeledCrateLabelPayload.STREAM_CODEC.decode(buffer);
         helper.assertValueEqual(fullLine, decoded.line0(), "labeled crate label packet should round-trip supplementary characters in line 0");
         helper.assertValueEqual(fullLine, decoded.line1(), "labeled crate label packet should round-trip supplementary characters in line 1");
      } finally {
         buffer.release();
      }

      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 40)
   public static void labeled_crate_label_payload_strips_unicode_controls(GameTestHelper helper) {
      String rawLine = "A\u0000B\u001FC\u007FD\u0085E\u009FF";
      String sanitizedLine = "ABCDEF";
      LabeledCrateLabelPayload payload = new LabeledCrateLabelPayload(helper.absolutePos(TEST_POS), rawLine, rawLine);
      RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());

      try {
         helper.assertValueEqual(sanitizedLine, MachineBlockEntity.sanitizeLabelLine(rawLine), "labeled crate labels should strip all control characters");
         LabeledCrateLabelPayload.STREAM_CODEC.encode(buffer, payload);
         LabeledCrateLabelPayload decoded = LabeledCrateLabelPayload.STREAM_CODEC.decode(buffer);
         helper.assertValueEqual(sanitizedLine, decoded.line0(), "labeled crate label packet should sanitize controls in line 0");
         helper.assertValueEqual(sanitizedLine, decoded.line1(), "labeled crate label packet should sanitize controls in line 1");
      } finally {
         buffer.release();
      }

      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void metal_crafting_table_opens_plate_workstation_menu(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      helper.setBlock(TEST_POS, ((MachineBlocks.MetalCraftingTableBlock)ModBlocks.METAL_CRAFTING_TABLE.get()).defaultBlockState());
      MenuProvider provider = helper.getBlockState(TEST_POS).getMenuProvider(helper.getLevel(), helper.absolutePos(TEST_POS));
      helper.assertTrue(provider != null, "metal crafting table should provide a plate workstation menu");
      AbstractContainerMenu menu = provider.createMenu(0, player.getInventory(), player);
      helper.assertTrue(menu instanceof MachineMenu, "metal crafting table should open its machine workstation menu");
      if (menu instanceof MachineMenu machineMenu) {
         helper.assertValueEqual(MachineKind.METAL_CRAFTING_TABLE, machineMenu.kind(), "metal crafting table should sync the plate workstation kind");
         helper.assertValueEqual(29, machineMenu.visibleMachineSlots(), "metal table exposes crafting plus 18 persistent storage slots");
         helper.assertValueEqual(65, machineMenu.slots.size(), "table includes exactly 36 player slots");
      }

      if (menu != null) {
         menu.removed(player);
      }

      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void metal_crafting_table_storage_survives_save_and_stays_out_of_recipes(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.METAL_CRAFTING_TABLE, MachineKind.METAL_CRAFTING_TABLE);
      helper.assertValueEqual(29, machine.getContainerSize(), "table backing must include final storage slot");
      for (int slot = 11; slot < 29; slot++) {
         helper.assertTrue(machine.canPlaceItem(slot, new ItemStack(Items.OAK_PLANKS)), "all storage slots accept ordinary items");
         machine.setItem(slot, new ItemStack(Items.OAK_PLANKS, slot));
      }
      machine.refreshMetalCraftingResult();
      helper.assertTrue(machine.getItem(10).isEmpty(), "storage must not become crafting ingredients");
      CompoundTag saved = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
      MachineBlockEntity loaded = new MachineBlockEntity(machine.getBlockPos(), machine.getBlockState());
      loaded.loadWithComponents(saved, helper.getLevel().registryAccess());
      for (int slot = 11; slot < 29; slot++) {
         helper.assertValueEqual(slot, loaded.getItem(slot).getCount(), "storage count survives NBT at slot " + slot);
         helper.assertTrue(loaded.getItem(slot).is(Items.OAK_PLANKS), "storage identity survives NBT");
      }
      Player player = helper.makeMockPlayer(GameType.SURVIVAL);
      MachineMenu menu = new MachineMenu(MachineKind.METAL_CRAFTING_TABLE, 81, player.getInventory(), machine, machine.dataAccessForTests());
      helper.assertValueEqual(65, menu.slots.size(), "65 non-overlapping crafting/storage/player slots");
      int lastStorageMenuSlot = -1;
      for (int i = 0; i < menu.visibleMachineSlots(); i++) {
         if (menu.slots.get(i).getSlotIndex() == 28) lastStorageMenuSlot = i;
      }
      helper.assertTrue(lastStorageMenuSlot >= 0, "last storage slot is reachable");
      menu.quickMoveStack(player, lastStorageMenuSlot);
      helper.assertTrue(machine.getItem(28).isEmpty(), "shift-click retrieves last storage stack");
      helper.assertValueEqual(28, player.getInventory().countItem(Items.OAK_PLANKS), "shift-click conserves storage contents");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void metal_crafting_table_loads_legacy_27_slot_inventory_without_remapping(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.METAL_CRAFTING_TABLE, MachineKind.METAL_CRAFTING_TABLE);
      CompoundTag saved = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
      // Serialize an actual old-size container, including formerly hidden indices 11–26.
      var legacy = net.minecraft.core.NonNullList.withSize(27, ItemStack.EMPTY);
      for (int slot = 0; slot < 27; slot++) legacy.set(slot, new ItemStack(Items.DIRT, slot + 1));
      legacy.set(10, new ItemStack(Items.DIAMOND, 4)); // stale virtual output must never survive loading
      net.minecraft.world.ContainerHelper.saveAllItems(saved, legacy, helper.getLevel().registryAccess());
      MachineBlockEntity loaded = new MachineBlockEntity(machine.getBlockPos(), machine.getBlockState());
      loaded.loadWithComponents(saved, helper.getLevel().registryAccess());
      helper.assertValueEqual(29, loaded.getContainerSize(), "legacy inventory expands to 29 slots");
      for (int slot = 0; slot < 27; slot++) {
         if (slot == 10) continue;
         helper.assertTrue(loaded.getItem(slot).is(Items.DIRT), "legacy item remains at its original index " + slot);
         helper.assertValueEqual(slot + 1, loaded.getItem(slot).getCount(), "legacy stack count remains unchanged");
      }
      helper.assertTrue(loaded.getItem(10).isEmpty(), "legacy virtual output is discarded");
      helper.assertTrue(loaded.getItem(27).isEmpty() && loaded.getItem(28).isEmpty(), "new slots start empty");
      CompoundTag upgraded = loaded.saveWithFullMetadata(helper.getLevel().registryAccess());
      MachineBlockEntity reloaded = new MachineBlockEntity(machine.getBlockPos(), machine.getBlockState());
      reloaded.loadWithComponents(upgraded, helper.getLevel().registryAccess());
      for (int slot = 0; slot < 29; slot++) {
         helper.assertTrue(ItemStack.matches(loaded.getItem(slot), reloaded.getItem(slot)), "upgraded save remains lossless at slot " + slot);
      }
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void metal_crafting_table_shift_click_falls_back_to_storage_when_grid_full(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.METAL_CRAFTING_TABLE, MachineKind.METAL_CRAFTING_TABLE);
      Player player = helper.makeMockPlayer(GameType.SURVIVAL);
      for (int slot = 1; slot < 10; slot++) machine.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
      // Force the fallback to prove the final new backing slot is usable, not just index 11.
      for (int slot = 11; slot < 28; slot++) machine.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
      machine.refreshMetalCraftingResult();
      ItemStack previousOutput = machine.getItem(10).copy();
      MachineMenu menu = new MachineMenu(MachineKind.METAL_CRAFTING_TABLE, 82, player.getInventory(), machine, machine.dataAccessForTests());
      player.getInventory().setItem(9, new ItemStack(Items.DIRT, 23));
      ItemStack moved = menu.quickMoveStack(player, menu.visibleMachineSlots());
      helper.assertTrue(moved.is(Items.DIRT), "player stack moves through storage fallback");
      helper.assertTrue(player.getInventory().getItem(9).isEmpty(), "source player stack is removed");
      helper.assertTrue(machine.getItem(28).is(Items.DIRT), "last storage slot receives the stack");
      helper.assertValueEqual(23, machine.getItem(28).getCount(), "storage fallback preserves full count");
      for (int slot = 1; slot < 28; slot++) {
         if (slot == 10) continue;
         helper.assertTrue(machine.getItem(slot).is(Items.COBBLESTONE), "occupied slots remain unchanged");
         helper.assertValueEqual(64, machine.getItem(slot).getCount(), "occupied stack counts remain unchanged");
      }
      helper.assertTrue(machine.getItem(0).isEmpty(), "fallback never writes hammer slot");
      helper.assertTrue(ItemStack.matches(previousOutput, machine.getItem(10)), "fallback never overwrites the recipe preview");
      menu.removed(player);
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void metal_crafting_table_forms_ie_plates_with_hammer_damage(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.METAL_CRAFTING_TABLE, MachineKind.METAL_CRAFTING_TABLE);
      Item hammer = (Item)BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("immersiveengineering", "hammer"));
      Item ironPlate = (Item)BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("immersiveengineering", "plate_iron"));
      helper.assertTrue(hammer != Items.AIR, "IE hammer item should be registered");
      helper.assertTrue(ironPlate != Items.AIR, "IE iron plate item should be registered");
      machine.setItem(0, new ItemStack(hammer));
      machine.setItem(1, new ItemStack(Items.IRON_INGOT));
      helper.succeedWhen(() -> {
         tickMachine(helper, machine, 5);
         helper.assertTrue(machine.getItem(10).is(ironPlate), "metal crafting table should preview the verified IE iron plate in the output");
         helper.assertTrue(machine.getItem(1).is(Items.IRON_INGOT), "metal crafting table should not consume the plate material until the output is taken");
         helper.assertValueEqual(0, machine.getItem(0).getDamageValue(), "metal crafting table should not damage the hammer until the output is taken");
         machine.consumeMetalCraftingResult();
         helper.assertTrue(machine.getItem(10).isEmpty(), "metal crafting table output should clear after taking the plate when no material remains");
         helper.assertTrue(machine.getItem(1).isEmpty(), "metal crafting table should consume one grid material when the plate is taken");
         helper.assertValueEqual(1, machine.getItem(0).getDamageValue(), "metal crafting table should damage the hammer by one use when the plate is taken");
      });
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void metal_crafting_table_grid_accepts_normal_ingredients(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.METAL_CRAFTING_TABLE, MachineKind.METAL_CRAFTING_TABLE);
      IItemHandler handler = machine.itemHandler(Direction.UP);
      helper.assertTrue(handler != null, "metal crafting table should expose an item handler capability");
      ItemStack rejectedJunk = handler.insertItem(0, new ItemStack(Items.COBBLESTONE), false);
      helper.assertValueEqual(1, rejectedJunk.getCount(), "hammer slot should reject non-hammer items");
      helper.assertTrue(machine.getItem(0).isEmpty(), "hammer slot should stay empty after rejecting non-hammer items");
      ItemStack acceptedIngredient = handler.insertItem(1, new ItemStack(Items.COBBLESTONE), false);
      helper.assertTrue(acceptedIngredient.isEmpty(), "crafting grid should accept normal crafting ingredients");
      helper.assertTrue(machine.getItem(1).is(Items.COBBLESTONE), "crafting grid should store normal crafting ingredients");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void metal_crafting_table_shift_click_reaches_last_grid_slot(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.SURVIVAL);
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.METAL_CRAFTING_TABLE, MachineKind.METAL_CRAFTING_TABLE);
      MachineMenu menu = new MachineMenu(MachineKind.METAL_CRAFTING_TABLE, 8, player.getInventory(), machine, machine.dataAccessForTests());

      for (int slot = 1; slot < 9; slot++) {
         machine.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
      }

      player.getInventory().setItem(9, new ItemStack(Items.DIRT));
      ItemStack moved = menu.quickMoveStack(player, menu.visibleMachineSlots());
      helper.assertTrue(moved.is(Items.DIRT), "shift-click should move the player ingredient stack");
      helper.assertTrue(machine.getItem(9).is(Items.DIRT), "shift-click should reach the last backing grid slot");
      helper.assertTrue(machine.getItem(10).isEmpty(), "shift-click should not target the virtual output slot");
      helper.assertTrue(player.getInventory().getItem(9).isEmpty(), "player inventory source slot should be emptied");
      menu.removed(player);
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void metal_crafting_table_shift_click_output_requires_full_player_space(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.SURVIVAL);
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.METAL_CRAFTING_TABLE, MachineKind.METAL_CRAFTING_TABLE);
      MachineMenu menu = new MachineMenu(MachineKind.METAL_CRAFTING_TABLE, 9, player.getInventory(), machine, machine.dataAccessForTests());
      machine.setItem(1, new ItemStack(Items.OAK_LOG));
      tickMachine(helper, machine, 5);
      helper.assertValueEqual(4, machine.getItem(10).getCount(), "metal crafting table should preview four planks from one log");

      for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
         player.getInventory().setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
      }

      player.getInventory().setItem(9, new ItemStack(Items.OAK_PLANKS, 61));
      ItemStack refused = menu.quickMoveStack(player, 1);
      helper.assertTrue(refused.isEmpty(), "shift-click should refuse virtual output when only part of the result fits");
      helper.assertTrue(machine.getItem(1).is(Items.OAK_LOG), "refused shift-click should not consume the crafting input");
      helper.assertValueEqual(4, machine.getItem(10).getCount(), "refused shift-click should keep the full virtual output preview");
      helper.assertValueEqual(61, player.getInventory().getItem(9).getCount(), "refused shift-click should not partially fill the player stack");

      player.getInventory().setItem(10, ItemStack.EMPTY);
      ItemStack moved = menu.quickMoveStack(player, 1);
      helper.assertTrue(moved.is(Items.OAK_PLANKS), "shift-click should move the virtual output once the full result fits");
      helper.assertTrue(machine.getItem(1).isEmpty(), "successful shift-click should consume the crafting input");
      helper.assertValueEqual(65, countItem(player.getInventory(), Items.OAK_PLANKS), "successful shift-click should deliver every crafted plank");
      menu.removed(player);
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void shift_click_does_not_merge_player_items_into_output_slots(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.SURVIVAL);
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER);
      MachineMenu menu = new MachineMenu(MachineKind.SMALL_MINERAL_SMELTER, 10, player.getInventory(), machine, machine.mineralSmelterUiDataAccessForTests());
      helper.assertValueEqual(2, menu.visibleMachineSlots(), "Smelter exposes input 0 and output 2 only");
      helper.assertValueEqual(0, menu.slots.get(0).getSlotIndex(), "first menu slot is the ingredient input");
      helper.assertValueEqual(2, menu.slots.get(1).getSlotIndex(), "second menu slot is the product output");
      machine.setItem(2, new ItemStack(Items.MAGMA_BLOCK));
      player.getInventory().setItem(9, new ItemStack(Items.MAGMA_BLOCK, 5));
      player.getInventory().setItem(10, new ItemStack(Items.DIRT, 3));
      player.getInventory().setItem(11, new ItemStack(Items.BUCKET, 2));

      // Magma is a legitimate ingredient of the NEXT machine stage, not only an output.
      helper.assertTrue(menu.slots.get(0).mayPlace(new ItemStack(Items.MAGMA_BLOCK)), "input accepts player-supplied Magma");
      helper.assertFalse(menu.slots.get(1).mayPlace(new ItemStack(Items.MAGMA_BLOCK)), "output forbids Magma insertion");
      helper.assertFalse(menu.slots.get(1).mayPlace(new ItemStack(Items.DIRT)), "output forbids unrelated item insertion");
      helper.assertFalse(menu.slots.get(0).mayPlace(new ItemStack(Items.DIRT)), "input rejects unrelated Dirt");
      helper.assertFalse(menu.slots.get(0).mayPlace(new ItemStack(Items.BUCKET)), "input rejects unrelated Bucket");

      // Merely retaining Magma in the output must not start the Magma-to-lava stage.
      tickMachine(helper, machine, 5);
      helper.assertTrue(machine.getItem(0).isEmpty(), "own output cannot become an ingredient");
      helper.assertValueEqual(1, machine.getItem(2).getCount(), "unconsumed output stays available");
      helper.assertValueEqual(7, machine.mineralSmelterUiDataAccessForTests().get(MachineMenu.SMS_UI_STATUS), "output-only state remains NO_INPUT");
      helper.assertValueEqual(-1, machine.mineralSmelterUiDataAccessForTests().get(MachineMenu.SMS_UI_BATCH_PROGRESS), "output-only state cannot start a batch");
      helper.assertValueEqual(0, machine.mineralSmelterUiDataAccessForTests().get(MachineMenu.SMS_UI_TANK_AMOUNT), "output-only state creates no free lava");

      // Preserve the old refusal and conservation coverage for incompatible items.
      ItemStack refusedDirt = menu.quickMoveStack(player, menu.visibleMachineSlots() + 1);
      ItemStack refusedBucket = menu.quickMoveStack(player, menu.visibleMachineSlots() + 2);
      helper.assertTrue(refusedDirt.isEmpty() && refusedBucket.isEmpty(), "shift-click refuses incompatible player items");
      helper.assertTrue(machine.getItem(0).isEmpty(), "refused items do not enter the ingredient slot");
      helper.assertValueEqual(1, machine.getItem(2).getCount(), "refused items never merge into the output");
      helper.assertValueEqual(3, player.getInventory().getItem(10).getCount(), "rejected Dirt remains with the player");
      helper.assertValueEqual(2, player.getInventory().getItem(11).getCount(), "rejected Bucket remains with the player");

      // The five Magma Blocks move to input 0, while the existing product remains in output 2.
      ItemStack admitted = menu.quickMoveStack(player, menu.visibleMachineSlots());
      helper.assertTrue(admitted.is(Items.MAGMA_BLOCK) && admitted.getCount() == 5, "player Magma is a valid next-stage ingredient");
      helper.assertTrue(machine.getItem(0).is(Items.MAGMA_BLOCK), "Magma enters the ingredient slot");
      helper.assertValueEqual(5, machine.getItem(0).getCount(), "all five input Magma Blocks are retained");
      helper.assertValueEqual(1, machine.getItem(2).getCount(), "input transfer never merges into the output slot");
      helper.assertTrue(player.getInventory().getItem(9).isEmpty(), "accepted player stack leaves its source slot");
      helper.assertValueEqual(6, machine.getItem(0).getCount() + machine.getItem(2).getCount()
         + countItem(player.getInventory(), Items.MAGMA_BLOCK), "input transfer neither loses nor duplicates Magma");

      // The independently produced Magma remains extractable by shift-click.
      ItemStack taken = menu.quickMoveStack(player, 1);
      helper.assertTrue(taken.is(Items.MAGMA_BLOCK) && taken.getCount() == 1, "shift-click extracts the produced Magma");
      helper.assertTrue(machine.getItem(2).isEmpty(), "the product leaves its output slot");
      helper.assertValueEqual(5, machine.getItem(0).getCount(), "extracting the product does not consume next-stage ingredients");
      helper.assertValueEqual(1, countItem(player.getInventory(), Items.MAGMA_BLOCK), "player receives the single produced Magma");
      helper.assertValueEqual(6, machine.getItem(0).getCount() + countItem(player.getInventory(), Items.MAGMA_BLOCK),
         "output extraction conserves all six Magma Blocks");
      helper.assertValueEqual(3, countItem(player.getInventory(), Items.DIRT), "incompatible Dirt stays unchanged");
      helper.assertValueEqual(2, countItem(player.getInventory(), Items.BUCKET), "incompatible Bucket stays unchanged");

      // A deliberately supplied input may initiate heating; it still cannot produce lava after one tick.
      machine.energyStorage(null).receiveEnergy(16000, false);
      tickMachine(helper, machine, 1);
      helper.assertValueEqual(1, machine.mineralSmelterUiDataAccessForTests().get(MachineMenu.SMS_UI_STATUS), "manually supplied Magma starts HEATING");
      helper.assertValueEqual(0, machine.mineralSmelterUiDataAccessForTests().get(MachineMenu.SMS_UI_TANK_AMOUNT), "first heating tick produces no free lava");
      helper.assertValueEqual(5, machine.getItem(0).getCount(), "first paid tick does not prematurely consume the input");
      helper.assertTrue(machine.getItem(2).isEmpty(), "no item appears in the output during Magma heating");
      helper.assertValueEqual(6, machine.getItem(0).getCount() + countItem(player.getInventory(), Items.MAGMA_BLOCK),
         "first heating tick retains every Magma Block");

      menu.removed(player);
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void machine_menu_quick_move_rejects_invalid_slot_indices(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.SURVIVAL);
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.FACTORY_HOPPER, MachineKind.FACTORY_HOPPER);
      MachineMenu menu = new MachineMenu(MachineKind.FACTORY_HOPPER, 11, player.getInventory(), machine, machine.dataAccessForTests());
      helper.assertTrue(menu.quickMoveStack(player, -1).isEmpty(), "quick move should ignore negative slot indices");
      helper.assertTrue(menu.quickMoveStack(player, menu.slots.size()).isEmpty(), "quick move should ignore slot indices just past the menu");
      helper.assertTrue(menu.quickMoveStack(player, menu.slots.size() + 100).isEmpty(), "quick move should ignore far out-of-range slot indices");
      menu.removed(player);
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void metal_crafting_table_crafts_vanilla_grid_recipes(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.METAL_CRAFTING_TABLE, MachineKind.METAL_CRAFTING_TABLE);
      machine.setItem(1, new ItemStack(Items.OAK_PLANKS));
      machine.setItem(2, new ItemStack(Items.OAK_PLANKS));
      machine.setItem(4, new ItemStack(Items.OAK_PLANKS));
      machine.setItem(5, new ItemStack(Items.OAK_PLANKS));
      helper.succeedWhen(() -> {
         tickMachine(helper, machine, 5);
         helper.assertTrue(machine.getItem(10).is(Items.CRAFTING_TABLE), "metal crafting table should preview vanilla 3x3 crafting results");
         machine.consumeMetalCraftingResult();
         helper.assertTrue(machine.getItem(10).isEmpty(), "vanilla crafting output should clear after the result is taken");
         helper.assertTrue(machine.getItem(1).isEmpty(), "vanilla crafting should consume grid slot 1");
         helper.assertTrue(machine.getItem(2).isEmpty(), "vanilla crafting should consume grid slot 2");
         helper.assertTrue(machine.getItem(4).isEmpty(), "vanilla crafting should consume grid slot 4");
         helper.assertTrue(machine.getItem(5).isEmpty(), "vanilla crafting should consume grid slot 5");
      });
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void machine_crafting_recipes_are_registered(GameTestHelper helper) {
      for (MachineGuiGameTests.MachineEntry entry : MACHINE_ENTRIES) {
         assertRecipe(helper, entry.kind().registryName());
      }

      assertRecipe(helper, "treated_wood_table");
      assertRecipe(helper, "metal_crafting_table");
      assertRecipe(helper, "straight_pipe_valve");
      assertRecipe(helper, "straight_pipe_valve_redstone");
      assertRecipe(helper, "straight_pipe_valve_redstone_analog");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 260)
   public static void small_lab_furnace_smelts_from_parent_input_and_fuel_slots(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_LAB_FURNACE, MachineKind.SMALL_LAB_FURNACE);
      machine.setItem(0, new ItemStack(Items.COBBLESTONE));
      machine.setItem(1, new ItemStack(Items.COAL));
      helper.succeedWhen(() -> {
         helper.assertTrue(machine.getItem(2).is(Items.STONE), "small lab furnace should smelt into the parent output slot");
         helper.assertTrue(machine.getItem(0).isEmpty(), "small lab furnace should consume one input item");
      });
   }

   @GameTest(template = "empty", timeoutTicks = 120)
   public static void small_lab_furnace_external_heater_boost_uses_fe(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_LAB_FURNACE, MachineKind.SMALL_LAB_FURNACE);
      Item heater = (Item)BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("immersiveengineering", "furnace_heater"));
      helper.assertTrue(heater != Items.AIR, "IE external heater item should be registered as furnace_heater");
      helper.assertTrue(machine.energyStorage(null) != null, "small lab furnace should expose FE input for external heater boost");
      machine.setItem(0, new ItemStack(Items.COBBLESTONE));
      machine.setItem(1, new ItemStack(Items.COAL));
      machine.setItem(9, new ItemStack(heater));
      machine.energyStorage(null).receiveEnergy(1000, false);
      tickMachine(helper, machine, 90);
      helper.assertTrue(machine.getItem(2).is(Items.STONE), "small lab furnace external heater boost should speed up smelting");
      helper.assertTrue(machine.energyStorage(null).getEnergyStored() < 1000, "small lab furnace external heater boost should consume FE");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 180)
   public static void small_electrical_furnace_uses_fe_and_parent_slots(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_ELECTRICAL_FURNACE, MachineKind.SMALL_ELECTRICAL_FURNACE);
      machine.energyStorage(null).receiveEnergy(8000, false);
      machine.setItem(0, new ItemStack(Items.COBBLESTONE));
      helper.succeedWhen(() -> {
         helper.assertTrue(machine.getItem(2).is(Items.STONE), "small electrical furnace should smelt into the parent output slot");
         helper.assertTrue(machine.energyStorage(null).getEnergyStored() < 8000, "small electrical furnace should consume FE while working");
      });
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void small_electrical_furnace_clears_power_consumption_when_idle(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_ELECTRICAL_FURNACE, MachineKind.SMALL_ELECTRICAL_FURNACE);
      MachineMenu menu = new MachineMenu(MachineKind.SMALL_ELECTRICAL_FURNACE, 1, player.getInventory(), machine, machine.dataAccessForTests());
      machine.energyStorage(null).receiveEnergy(16, false);
      machine.setItem(0, new ItemStack(Items.COBBLESTONE));
      tickMachine(helper, machine, 1);
      helper.assertValueEqual(16, menu.field(7), "small electrical furnace should report FE/t while it consumes energy");
      tickMachine(helper, machine, 1);
      helper.assertValueEqual(0, menu.field(7), "small electrical furnace should clear FE/t once it stops consuming energy");
      menu.removed(player);
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void small_electrical_furnace_clamps_synced_power_consumption(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_ELECTRICAL_FURNACE, MachineKind.SMALL_ELECTRICAL_FURNACE);
      MachineMenu menu = new MachineMenu(MachineKind.SMALL_ELECTRICAL_FURNACE, 1, player.getInventory(), machine, machine.dataAccessForTests());
      machine.dataAccessForTests().set(7, -40);
      helper.assertValueEqual(0, menu.field(7), "small electrical furnace should reject negative synced FE/t values");
      machine.dataAccessForTests().set(7, 999);
      helper.assertValueEqual(64, menu.field(7), "small electrical furnace should cap synced FE/t at its fastest valid consumption");
      menu.removed(player);
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void small_electrical_furnace_hopper_aux_feeds_input_and_output_sides(GameTestHelper helper) {
      helper.setBlock(TEST_POS, Blocks.AIR);
      helper.setBlock(TEST_POS.west(), Blocks.CHEST.defaultBlockState());
      helper.setBlock(TEST_POS.east(), Blocks.CHEST.defaultBlockState());
      helper.setBlock(
         TEST_POS,
         (BlockState)((MachineBlocks.LitHorizontalMachineBlock)ModBlocks.SMALL_ELECTRICAL_FURNACE.get())
            .defaultBlockState()
            .setValue(MachineBlocks.HORIZONTAL_FACING, Direction.EAST)
      );
      BlockEntity blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      BlockEntity inputEntity = helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS.west()));
      BlockEntity outputEntity = helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS.east()));
      helper.assertTrue(blockEntity instanceof MachineBlockEntity, "small electrical furnace should create a machine block entity");
      helper.assertTrue(inputEntity instanceof Container, "input-side chest should expose a vanilla container");
      helper.assertTrue(outputEntity instanceof Container, "output-side chest should expose a vanilla container");
      MachineBlockEntity machine = (MachineBlockEntity)blockEntity;
      Container input = (Container)inputEntity;
      Container output = (Container)outputEntity;
      input.setItem(0, new ItemStack(Items.APPLE, 3));
      input.setItem(1, new ItemStack(Items.COBBLESTONE, 4));
      machine.setItem(1, new ItemStack(Items.HOPPER));
      machine.setItem(2, new ItemStack(Items.STONE, 2));
      machine.energyStorage(null).receiveEnergy(1000, false);
      tickMachine(helper, machine, 20);
      helper.assertValueEqual(3, input.getItem(0).getCount(), "small electrical furnace feeder should skip non-smeltable input items");
      helper.assertTrue(input.getItem(1).isEmpty(), "small electrical furnace feeder should pull smeltable input from the input side");
      helper.assertValueEqual(
         4, countItems(machine, Items.COBBLESTONE, 0, 3, 4), "small electrical furnace feeder should queue pulled smeltable input in furnace input slots"
      );
      helper.assertTrue(
         machine.getItem(2).isEmpty() && machine.getItem(5).isEmpty() && machine.getItem(6).isEmpty(),
         "small electrical furnace feeder should move output-side results out of the furnace buffer"
      );
      helper.assertTrue(output.getItem(0).is(Items.STONE), "small electrical furnace feeder should push output to the output-side inventory");
      helper.assertValueEqual(2, output.getItem(0).getCount(), "small electrical furnace feeder should preserve the pushed output count");
      helper.assertTrue(machine.energyStorage(null).getEnergyStored() < 1000, "small electrical furnace feeder should consume FE when moving items");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void machine_internal_transfer_respects_item_stack_limit_into_empty_slot(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_ELECTRICAL_FURNACE, MachineKind.SMALL_ELECTRICAL_FURNACE);
      machine.setItem(2, new ItemStack(Items.ENDER_PEARL, 16));
      CompoundTag saved = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
      ListTag items = saved.getList("Items", Tag.TAG_COMPOUND);
      helper.assertValueEqual(items.size(), 1, "test setup should save the electrical furnace output stack");
      items.getCompound(0).putInt("count", 32);
      machine.loadWithComponents(saved, helper.getLevel().registryAccess());
      helper.assertValueEqual(machine.getItem(2).getCount(), 32, "test setup should reload an over-limit stack before transfer");
      tickMachine(helper, machine, 20);
      helper.assertValueEqual(machine.getItem(5).getCount(), 16, "internal transfer should cap empty destination slots to the item stack limit");
      helper.assertValueEqual(machine.getItem(2).getCount(), 16, "internal transfer should leave over-limit remainder in the source slot");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void small_waste_incinerator_speedup_uses_fe_not_redstone(GameTestHelper helper) {
      helper.setBlock(TEST_POS.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
      MachineBlockEntity redstonePowered = placeMachine(helper, ModBlocks.SMALL_WASTE_INCINERATOR, MachineKind.SMALL_WASTE_INCINERATOR);
      redstonePowered.setItem(15, new ItemStack(Items.ROTTEN_FLESH, 2));
      tickMachine(helper, redstonePowered, 20);
      helper.assertValueEqual(redstonePowered.getItem(15).getCount(), 2, "small waste incinerator redstone power alone should not use the FE speed-up interval");
      BlockPos feTestPos = TEST_POS.offset(3, 0, 0);
      MachineBlockEntity fePowered = placeMachineAt(helper, feTestPos, ModBlocks.SMALL_WASTE_INCINERATOR, MachineKind.SMALL_WASTE_INCINERATOR);
      fePowered.setItem(15, new ItemStack(Items.ROTTEN_FLESH, 2));
      fePowered.energyStorage(null).receiveEnergy(8, false);
      tickMachine(helper, fePowered, 10);
      helper.assertValueEqual(fePowered.getItem(15).getCount(), 1, "small waste incinerator FE should use the faster burn interval");
      helper.assertValueEqual(fePowered.energyStorage(null).getEnergyStored(), 0, "small waste incinerator FE speed-up should consume stored FE");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void small_waste_incinerator_accepts_last_queue_slot(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_WASTE_INCINERATOR, MachineKind.SMALL_WASTE_INCINERATOR);
      IItemHandler itemHandler = machine.itemHandler(Direction.UP);
      ItemStack waste = new ItemStack(Items.ROTTEN_FLESH);
      helper.assertTrue(machine.canPlaceItem(15, waste), "small waste incinerator should accept items in its visible last queue slot");
      helper.assertTrue(itemHandler.insertItem(15, waste.copy(), false).isEmpty(), "small waste incinerator automation should insert into slot 15");
      helper.assertValueEqual(1, machine.getItem(15).getCount(), "small waste incinerator slot 15 should receive inserted waste");
      tickMachine(helper, machine, 30);
      helper.assertTrue(machine.getItem(15).isEmpty(), "small waste incinerator should burn waste from slot 15");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void small_solar_panel_charges_energy_items_in_cell_slot(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_SOLAR_PANEL, MachineKind.SMALL_SOLAR_PANEL);
      IItemHandler itemHandler = machine.itemHandler(Direction.UP);
      helper.assertTrue(itemHandler != null, "small solar panel should expose an item handler capability");
      ItemStack blocked = itemHandler.insertItem(0, new ItemStack(Items.COBBLESTONE), false);
      helper.assertValueEqual(1, blocked.getCount(), "small solar panel cell slot should reject non-energy items");
      helper.assertTrue(machine.getItem(0).isEmpty(), "small solar panel cell slot should stay empty after rejected insert");
      Item capacitor = (Item)BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("immersiveengineering", "capacitor_lv"));
      helper.assertTrue(capacitor != Items.AIR, "IE LV capacitor item should be registered");
      ItemStack cell = new ItemStack(capacitor);
      IEnergyStorage cellEnergy = (IEnergyStorage)cell.getCapability(EnergyStorage.ITEM);
      helper.assertTrue(cellEnergy != null && cellEnergy.canReceive(), "IE LV capacitor item should expose a chargeable FE capability");
      ItemStack accepted = itemHandler.insertItem(0, cell, false);
      helper.assertTrue(accepted.isEmpty(), "small solar panel cell slot should accept FE-capable items");
      machine.dataAccessForTests().set(3, 10);
      tickMachine(helper, machine, 20);
      IEnergyStorage chargedCell = (IEnergyStorage)machine.getItem(0).getCapability(EnergyStorage.ITEM);
      helper.assertTrue(chargedCell != null && chargedCell.getEnergyStored() > 0, "small solar panel should transfer stored FE into the cell slot item");
      helper.assertTrue(machine.energyStorage(null).getEnergyStored() < 1000, "small solar panel should reduce its internal buffer after charging a cell item");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void small_solar_panel_auto_outputs_to_adjacent_receiver(GameTestHelper helper) {
      MachineBlockEntity solar = placeMachine(helper, ModBlocks.SMALL_SOLAR_PANEL, MachineKind.SMALL_SOLAR_PANEL);
      MachineBlockEntity receiver = placeMachineAt(
         helper, TEST_POS.east(), ModBlocks.SMALL_ELECTRICAL_FURNACE, MachineKind.SMALL_ELECTRICAL_FURNACE
      );
      solar.dataAccessForTests().set(3, 10);
      tickMachine(helper, solar, 20);
      int generated = solar.getBlockState().getValue(MachineBlocks.EXPOSITION) * 8;
      helper.assertValueEqual(receiver.energyStorage(null).getEnergyStored(), 256, "solar panel should actively push FE into an adjacent receiver");
      helper.assertValueEqual(
         solar.energyStorage(null).getEnergyStored(), 1000 + generated - 256, "solar output should preserve generated FE and debit one transfer budget"
      );
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void small_solar_panel_output_budget_prevents_duplication(GameTestHelper helper) {
      MachineBlockEntity solar = placeMachine(helper, ModBlocks.SMALL_SOLAR_PANEL, MachineKind.SMALL_SOLAR_PANEL);
      MachineBlockEntity westReceiver = placeMachineAt(
         helper, TEST_POS.west(), ModBlocks.SMALL_ELECTRICAL_FURNACE, MachineKind.SMALL_ELECTRICAL_FURNACE
      );
      MachineBlockEntity eastReceiver = placeMachineAt(
         helper, TEST_POS.east(), ModBlocks.SMALL_ELECTRICAL_FURNACE, MachineKind.SMALL_ELECTRICAL_FURNACE
      );
      solar.dataAccessForTests().set(3, 10);
      tickMachine(helper, solar, 20);
      int generated = solar.getBlockState().getValue(MachineBlocks.EXPOSITION) * 8;
      int received = westReceiver.energyStorage(null).getEnergyStored() + eastReceiver.energyStorage(null).getEnergyStored();
      helper.assertValueEqual(received, 256, "all adjacent receivers should share one 256 FE solar transfer budget");
      helper.assertValueEqual(
         solar.energyStorage(null).getEnergyStored(), 1000 + generated - received, "multiple receivers must not duplicate or void solar FE"
      );
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void small_solar_panel_cell_and_block_share_transfer_budget(GameTestHelper helper) {
      MachineBlockEntity solar = placeMachine(helper, ModBlocks.SMALL_SOLAR_PANEL, MachineKind.SMALL_SOLAR_PANEL);
      MachineBlockEntity receiver = placeMachineAt(
         helper, TEST_POS.east(), ModBlocks.SMALL_ELECTRICAL_FURNACE, MachineKind.SMALL_ELECTRICAL_FURNACE
      );
      Item capacitor = (Item)BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("immersiveengineering", "capacitor_lv"));
      solar.setItem(0, new ItemStack(capacitor));
      solar.dataAccessForTests().set(3, 10);
      tickMachine(helper, solar, 20);
      int generated = solar.getBlockState().getValue(MachineBlocks.EXPOSITION) * 8;
      IEnergyStorage cell = (IEnergyStorage)solar.getItem(0).getCapability(EnergyStorage.ITEM);
      helper.assertTrue(cell != null, "solar test capacitor should expose FE storage");
      helper.assertValueEqual(cell.getEnergyStored(), 256, "solar panel should charge its cell first within the shared transfer budget");
      helper.assertValueEqual(receiver.energyStorage(null).getEnergyStored(), 0, "cell charging should consume the cycle budget before block output");
      helper.assertValueEqual(
         solar.energyStorage(null).getEnergyStored(), 1000 + generated - 256, "shared cell and block output must not duplicate or void FE"
      );
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void small_solar_panel_does_not_output_upward(GameTestHelper helper) {
      MachineBlockEntity solar = placeMachine(helper, ModBlocks.SMALL_SOLAR_PANEL, MachineKind.SMALL_SOLAR_PANEL);
      MachineBlockEntity receiver = placeMachineAt(
         helper, TEST_POS.above(), ModBlocks.SMALL_ELECTRICAL_FURNACE, MachineKind.SMALL_ELECTRICAL_FURNACE
      );
      solar.dataAccessForTests().set(3, 10);
      tickMachine(helper, solar, 20);
      int generated = solar.getBlockState().getValue(MachineBlocks.EXPOSITION) * 8;
      helper.assertValueEqual(receiver.energyStorage(null).getEnergyStored(), 0, "solar panel should keep its sky-facing top as a non-output side");
      helper.assertValueEqual(solar.energyStorage(null).getEnergyStored(), 1000 + generated, "an upward receiver must not drain the solar buffer");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void small_solar_panel_exposes_registered_energy_capability_on_every_side(GameTestHelper helper) {
      placeMachine(helper, ModBlocks.SMALL_SOLAR_PANEL, MachineKind.SMALL_SOLAR_PANEL);
      BlockPos absolutePos = helper.absolutePos(TEST_POS);
      for (Direction direction : Direction.values()) {
         IEnergyStorage storage = (IEnergyStorage)helper.getLevel().getCapability(EnergyStorage.BLOCK, absolutePos, direction);
         helper.assertTrue(storage != null && storage.canExtract(), "solar panel should expose its pull capability on " + direction);
      }

      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void small_solar_panel_menu_reports_full_energy_capacity(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_SOLAR_PANEL, MachineKind.SMALL_SOLAR_PANEL);
      MachineMenu menu = new MachineMenu(MachineKind.SMALL_SOLAR_PANEL, 1, player.getInventory(), machine, machine.dataAccessForTests());
      machine.dataAccessForTests().set(3, 320);
      helper.assertValueEqual(32000, menu.energyStored(), "small solar panel menu should report stored FE from synced data");
      helper.assertValueEqual(64000, menu.energyCapacity(), "small solar panel menu should expose the full solar FE capacity for client meters");
      menu.removed(player);
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void energy_machine_menus_report_full_energy_capacity(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      assertMenuEnergyCapacity(helper, player, TEST_POS, ModBlocks.SMALL_LAB_FURNACE, MachineKind.SMALL_LAB_FURNACE, 32000);
      assertMenuEnergyCapacity(
         helper, player, TEST_POS, ModBlocks.SMALL_ELECTRICAL_FURNACE, MachineKind.SMALL_ELECTRICAL_FURNACE, 32000
      );
      assertMenuEnergyCapacity(helper, player, TEST_POS, ModBlocks.SMALL_WASTE_INCINERATOR, MachineKind.SMALL_WASTE_INCINERATOR, 16000);
      assertMenuEnergyCapacity(helper, player, TEST_POS, ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER, 16000);
      assertMenuEnergyCapacity(helper, player, TEST_POS, ModBlocks.SMALL_FREEZER, MachineKind.SMALL_FREEZER, 16000);
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void energy_machine_menus_report_synced_energy_stored(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      assertMenuEnergyStored(helper, player, TEST_POS, ModBlocks.SMALL_LAB_FURNACE, MachineKind.SMALL_LAB_FURNACE, 12345);
      assertMenuEnergyStored(helper, player, TEST_POS, ModBlocks.SMALL_ELECTRICAL_FURNACE, MachineKind.SMALL_ELECTRICAL_FURNACE, 23456);
      assertMenuEnergyStored(helper, player, TEST_POS, ModBlocks.SMALL_WASTE_INCINERATOR, MachineKind.SMALL_WASTE_INCINERATOR, 12000);
      assertMenuEnergyStored(helper, player, TEST_POS, ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER, 8000);
      assertMenuEnergyStored(helper, player, TEST_POS, ModBlocks.SMALL_FREEZER, MachineKind.SMALL_FREEZER, 9000);
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void machine_menus_report_normalized_progress_percentages(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      assertMenuProgress(helper, player, TEST_POS, ModBlocks.SMALL_LAB_FURNACE, MachineKind.SMALL_LAB_FURNACE, 50, 200, 25);
      assertMenuProgress(
         helper, player, TEST_POS.offset(2, 0, 0), ModBlocks.SMALL_ELECTRICAL_FURNACE, MachineKind.SMALL_ELECTRICAL_FURNACE, 75, 150, 50
      );
      assertMenuProgress(helper, player, TEST_POS.offset(4, 0, 0), ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER, 50, 100, 50);
      assertMenuProgress(helper, player, TEST_POS.offset(6, 0, 0), ModBlocks.SMALL_FREEZER, MachineKind.SMALL_FREEZER, 45, 180, 25);
      assertMenuProgress(helper, player, TEST_POS.offset(8, 0, 0), ModBlocks.SMALL_BLOCK_BREAKER, MachineKind.SMALL_BLOCK_BREAKER, 20, 80, 25);
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void small_solar_panel_updates_comparator_after_fe_extraction(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_SOLAR_PANEL, MachineKind.SMALL_SOLAR_PANEL);
      machine.dataAccessForTests().set(3, 640);
      helper.assertValueEqual(15, machine.comparatorOutput(), "full solar panel should report a full comparator signal");
      helper.assertValueEqual(64000, machine.energyStorage(null).extractEnergy(64000, false), "small solar panel should allow direct FE extraction");
      helper.assertValueEqual(0, machine.energyStorage(null).getEnergyStored(), "small solar panel direct extraction should drain the internal buffer");
      helper.assertValueEqual(0, machine.comparatorOutput(), "small solar panel comparator output should clear after direct FE extraction");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void machine_load_clamps_energy_before_capability_io(GameTestHelper helper) {
      MachineBlockEntity source = placeMachine(helper, ModBlocks.SMALL_WASTE_INCINERATOR, MachineKind.SMALL_WASTE_INCINERATOR);
      CompoundTag saved = source.saveWithFullMetadata(helper.getLevel().registryAccess());
      saved.putInt("Energy", 999999);
      MachineBlockEntity loaded = new MachineBlockEntity(source.getBlockPos(), source.getBlockState());
      loaded.loadWithComponents(saved, helper.getLevel().registryAccess());
      IEnergyStorage energyStorage = loaded.energyStorage(null);
      helper.assertTrue(energyStorage != null, "loaded small waste incinerator should expose FE storage");
      helper.assertValueEqual(16000, energyStorage.getEnergyStored(), "loaded small waste incinerator should clamp stored FE to capacity");
      helper.assertValueEqual(0, energyStorage.receiveEnergy(1, false), "full loaded FE storage should not report negative inserted energy");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void machine_load_clamps_negative_runtime_timers(GameTestHelper helper) {
      MachineBlockEntity labFurnace = placeMachine(helper, ModBlocks.SMALL_LAB_FURNACE, MachineKind.SMALL_LAB_FURNACE);
      CompoundTag labSave = labFurnace.saveWithFullMetadata(helper.getLevel().registryAccess());
      labSave.putInt("TickCounter", -20);
      labSave.putInt("FifoTimer", -20);
      labSave.putInt("BurnTicks", -100);
      labSave.putInt("FuelBurnTime", -100);
      MachineBlockEntity loadedLabFurnace = new MachineBlockEntity(labFurnace.getBlockPos(), labFurnace.getBlockState());
      loadedLabFurnace.loadWithComponents(labSave, helper.getLevel().registryAccess());
      helper.assertValueEqual(0, loadedLabFurnace.dataAccessForTests().get(0), "loaded lab furnace should clamp negative burn time");
      helper.assertValueEqual(0, loadedLabFurnace.dataAccessForTests().get(1), "loaded lab furnace should clamp negative fuel time");
      CompoundTag normalizedLabSave = loadedLabFurnace.saveWithFullMetadata(helper.getLevel().registryAccess());
      helper.assertValueEqual(0, normalizedLabSave.getInt("TickCounter"), "loaded machine should clamp negative tick counter before saving again");
      helper.assertValueEqual(0, normalizedLabSave.getInt("FifoTimer"), "loaded machine should clamp negative FIFO timer before saving again");

      MachineBlockEntity hopper = placeMachineAt(helper, TEST_POS.offset(3, 0, 0), ModBlocks.FACTORY_HOPPER, MachineKind.FACTORY_HOPPER);
      CompoundTag hopperSave = hopper.saveWithFullMetadata(helper.getLevel().registryAccess());
      hopperSave.putInt("Cooldown", -10);
      MachineBlockEntity loadedLowCooldown = new MachineBlockEntity(hopper.getBlockPos(), hopper.getBlockState());
      loadedLowCooldown.loadWithComponents(hopperSave, helper.getLevel().registryAccess());
      helper.assertValueEqual(0, loadedLowCooldown.dataAccessForTests().get(4), "loaded factory hopper should clamp negative cooldown");
      hopperSave.putInt("Cooldown", 9999);
      MachineBlockEntity loadedHighCooldown = new MachineBlockEntity(hopper.getBlockPos(), hopper.getBlockState());
      loadedHighCooldown.loadWithComponents(hopperSave, helper.getLevel().registryAccess());
      helper.assertValueEqual(0, loadedHighCooldown.dataAccessForTests().get(4), "original hopper resets transient insertion delay on reload, including oversized legacy values");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void factory_hopper_load_clamps_collection_range(GameTestHelper helper) {
      MachineBlockEntity source = placeMachine(helper, ModBlocks.FACTORY_HOPPER, MachineKind.FACTORY_HOPPER);
      CompoundTag saved = source.saveWithFullMetadata(helper.getLevel().registryAccess());
      saved.putInt("HopperRange", 99);
      MachineBlockEntity high = new MachineBlockEntity(source.getBlockPos(), source.getBlockState());
      high.loadWithComponents(saved, helper.getLevel().registryAccess());
      helper.assertValueEqual(high.dataAccessForTests().get(0), 4, "loaded factory hopper should clamp oversized collection range");
      saved.putInt("HopperRange", -99);
      MachineBlockEntity low = new MachineBlockEntity(source.getBlockPos(), source.getBlockState());
      low.loadWithComponents(saved, helper.getLevel().registryAccess());
      helper.assertValueEqual(low.dataAccessForTests().get(0), 0, "loaded factory hopper should clamp negative collection range");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 160)
   public static void factory_machines_ignore_stale_transient_triggers_after_load(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      helper.setBlock(
         TEST_POS,
         (BlockState)((MachineBlocks.DirectionalMachineBlock)ModBlocks.FACTORY_PLACER.get()).defaultBlockState().setValue(MachineBlocks.FACING, Direction.EAST)
      );
      BlockEntity blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      helper.assertTrue(blockEntity instanceof MachineBlockEntity, "factory placer should create a machine block entity");
      MachineBlockEntity placer = (MachineBlockEntity)blockEntity;
      placer.setItem(0, new ItemStack(Items.DIRT));
      CompoundTag placerSave = placer.saveWithFullMetadata(helper.getLevel().registryAccess());
      placerSave.putInt("PlacerLogic", 0);
      placerSave.putBoolean("ManualTrigger", true);
      placer.loadWithComponents(placerSave, helper.getLevel().registryAccess());
      tickMachine(helper, placer, 12);
      helper.assertTrue(helper.getBlockState(TEST_POS.east()).isAir(), "loaded factory placer should ignore stale manual GUI trigger state");
      helper.assertValueEqual(1, placer.getItem(0).getCount(), "loaded factory placer should keep stock when only a stale trigger was saved");
      MachineMenu placerMenu = new MachineMenu(MachineKind.FACTORY_PLACER, 8, player.getInventory(), placer, placer.dataAccessForTests());
      placerMenu.handleAction(player, 21, 1, 0);
      tickMachine(helper, placer, 12);
      helper.assertTrue(helper.getBlockState(TEST_POS.east()).is(Blocks.DIRT), "factory placer should still respond to a fresh manual GUI trigger");

      BlockPos dropperPos = TEST_POS.offset(3, 0, 0);
      MachineBlockEntity dropper = placeMachineAt(helper, dropperPos, ModBlocks.FACTORY_DROPPER, MachineKind.FACTORY_DROPPER);
      dropper.setItem(0, new ItemStack(Items.COBBLESTONE, 2));
      CompoundTag dropperSave = dropper.saveWithFullMetadata(helper.getLevel().registryAccess());
      dropperSave.putBoolean("ManualRedstoneTrigger", true);
      dropperSave.putBoolean("RedstoneUpdated", true);
      dropper.loadWithComponents(dropperSave, helper.getLevel().registryAccess());
      tickMachine(helper, dropper, 8);
      helper.assertValueEqual(2, dropper.getItem(0).getCount(), "loaded factory dropper should ignore stale GUI redstone trigger state");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void smelting_machine_load_resets_out_of_bounds_progress(GameTestHelper helper) {
      MachineBlockEntity labFurnace = placeMachine(helper, ModBlocks.SMALL_LAB_FURNACE, MachineKind.SMALL_LAB_FURNACE);
      labFurnace.setItem(0, new ItemStack(Items.COBBLESTONE));
      labFurnace.setItem(1, new ItemStack(Items.COAL));
      tickMachine(helper, labFurnace, 1);
      CompoundTag labSave = labFurnace.saveWithFullMetadata(helper.getLevel().registryAccess());
      labSave.putInt("Progress", labSave.getInt("ProcessTimeNeeded") + 10);
      labFurnace.loadWithComponents(labSave, helper.getLevel().registryAccess());
      tickMachine(helper, labFurnace, 1);
      helper.assertTrue(labFurnace.getItem(0).is(Items.COBBLESTONE), "loaded lab furnace should not consume input from impossible saved progress");
      helper.assertTrue(labFurnace.getItem(2).isEmpty(), "loaded lab furnace should not finish after one tick from impossible saved progress");

      MachineBlockEntity electricalFurnace = placeMachineAt(
         helper, TEST_POS.offset(3, 0, 0), ModBlocks.SMALL_ELECTRICAL_FURNACE, MachineKind.SMALL_ELECTRICAL_FURNACE
      );
      electricalFurnace.setItem(0, new ItemStack(Items.COBBLESTONE));
      electricalFurnace.energyStorage(null).receiveEnergy(8000, false);
      tickMachine(helper, electricalFurnace, 1);
      CompoundTag electricalSave = electricalFurnace.saveWithFullMetadata(helper.getLevel().registryAccess());
      electricalSave.putInt("Progress", electricalSave.getInt("ProcessTimeNeeded") + 10);
      electricalFurnace.loadWithComponents(electricalSave, helper.getLevel().registryAccess());
      tickMachine(helper, electricalFurnace, 1);
      helper.assertTrue(
         electricalFurnace.getItem(0).is(Items.COBBLESTONE), "loaded electrical furnace should not consume input from impossible saved progress"
      );
      helper.assertTrue(electricalFurnace.getItem(2).isEmpty(), "loaded electrical furnace should not finish after one tick from impossible saved progress");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void temperature_machine_load_resets_out_of_bounds_progress(GameTestHelper helper) {
      MachineBlockEntity smelter = placeMachine(helper, ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER);
      smelter.setItem(0, new ItemStack(Items.COBBLESTONE));
      smelter.energyStorage(null).receiveEnergy(16000, false);
      CompoundTag smelterSave = smelter.saveWithFullMetadata(helper.getLevel().registryAccess());
      smelterSave.putInt("Progress", 999);
      smelter.loadWithComponents(smelterSave, helper.getLevel().registryAccess());
      tickMachine(helper, smelter, 1);
      helper.assertTrue(smelter.getItem(0).is(Items.COBBLESTONE), "loaded mineral smelter should not consume input from impossible saved progress");
      helper.assertTrue(smelter.getItem(2).isEmpty(), "loaded mineral smelter should not finish after one tick from impossible saved progress");
      helper.assertValueEqual(0, smelter.dataAccessForTests().get(1), "legacy hybrid migration should reset obsolete work without consuming mineral");

      MachineBlockEntity freezer = placeMachineAt(helper, TEST_POS.offset(3, 0, 0), ModBlocks.SMALL_FREEZER, MachineKind.SMALL_FREEZER);
      freezer.setItem(0, new ItemStack(Items.ICE));
      freezer.energyStorage(null).receiveEnergy(16000, false);
      CompoundTag freezerSave = freezer.saveWithFullMetadata(helper.getLevel().registryAccess());
      freezerSave.putInt("Progress", 999);
      freezer.loadWithComponents(freezerSave, helper.getLevel().registryAccess());
      tickMachine(helper, freezer, 1);
      helper.assertTrue(freezer.getItem(0).is(Items.ICE), "loaded freezer should not consume input from impossible saved progress");
      helper.assertTrue(freezer.getItem(2).isEmpty(), "loaded freezer should not finish after one tick from impossible saved progress");
      helper.assertValueEqual(freezer.dataAccessForTests().get(1), 1, "loaded freezer should restart invalid progress from the first tick");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void thermal_inputs_route_only_from_rotating_rear(GameTestHelper helper) {
      Direction[] facings={Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST};
      for (int i=0;i<facings.length;i++) {
         Direction facing=facings[i], rear=facing.getOpposite();
         BlockPos freezerPos=TEST_POS, smelterPos=TEST_POS.offset(0,0,1);
         helper.setBlock(freezerPos,((MachineBlocks.MachineBlock)ModBlocks.SMALL_FREEZER.get()).defaultBlockState().setValue(MachineBlocks.HORIZONTAL_FACING,facing));
         helper.setBlock(smelterPos,((MachineBlocks.MachineBlock)ModBlocks.SMALL_MINERAL_SMELTER.get()).defaultBlockState().setValue(MachineBlocks.HORIZONTAL_FACING,facing));
         MachineBlockEntity freezer=(MachineBlockEntity)helper.getLevel().getBlockEntity(helper.absolutePos(freezerPos));
         MachineBlockEntity smelter=(MachineBlockEntity)helper.getLevel().getBlockEntity(helper.absolutePos(smelterPos));
         helper.assertTrue(freezer!=null&&smelter!=null,"both thermal machines load for every horizontal facing");
         for (MachineBlockEntity machine : new MachineBlockEntity[]{freezer,smelter}) {
            BlockPos pos=machine.getBlockPos();
            IItemHandler rearItems=helper.getLevel().getCapability(ItemHandler.BLOCK,pos,rear);
            helper.assertTrue(rearItems!=null,"rear item input follows facing");
            ItemStack accepted=machine==freezer?new ItemStack(Items.ICE):new ItemStack(Items.COBBLESTONE);
            helper.assertTrue(rearItems.insertItem(0,accepted,false).isEmpty(),"rear item input accepts its existing recipe item");
            helper.assertTrue(helper.getLevel().getCapability(ItemHandler.BLOCK,pos,Direction.UP)==null,"top item capability is absent");
            helper.assertTrue(helper.getLevel().getCapability(ItemHandler.BLOCK,pos,facing)==null,"front item capability is absent");
            for(Direction side:Direction.Plane.HORIZONTAL) if(side!=rear&&side!=facing)
               helper.assertTrue(helper.getLevel().getCapability(ItemHandler.BLOCK,pos,side)==null,"lateral item capability is absent");
            helper.assertTrue(machine.canPlaceItemThroughFace(0,accepted,rear),"vanilla sided container accepts input from rear");
            helper.assertTrue(!machine.canPlaceItemThroughFace(0,accepted,Direction.UP)&&!machine.canPlaceItemThroughFace(0,accepted,facing),"vanilla sided container rejects top/front input");
            helper.assertValueEqual(1,machine.getSlotsForFace(rear).length,"WorldlyContainer exposes rear input");
            helper.assertValueEqual(0,machine.getSlotsForFace(Direction.UP).length,"WorldlyContainer rejects top input");
            helper.assertValueEqual(2,machine.getSlotsForFace(Direction.DOWN)[0],"WorldlyContainer keeps the output below");
            for(Direction face:Direction.values()) if(face!=rear)
               helper.assertTrue(!machine.canPlaceItemThroughFace(0,accepted,face),"WorldlyContainer rejects every non-rear input face");
            helper.assertTrue(!machine.canTakeItemThroughFace(0,accepted,rear),"rear does not extract its input");
            ItemStack output=machine==freezer?new ItemStack(Items.PACKED_ICE):new ItemStack(Items.MAGMA_BLOCK);
            machine.setItem(2,output);
            helper.assertTrue(machine.canTakeItemThroughFace(2,output,Direction.DOWN),"output remains extractable below");
            machine.setItem(0, ItemStack.EMPTY);
         }
         IFluidHandler rearFreezer=helper.getLevel().getCapability(FluidHandler.BLOCK,freezer.getBlockPos(),rear);
         IFluidHandler rearSmelter=helper.getLevel().getCapability(FluidHandler.BLOCK,smelter.getBlockPos(),rear);
         helper.assertTrue(rearFreezer!=null&&rearSmelter!=null,"fluid input capabilities follow rear orientation");
         helper.assertValueEqual(rearFreezer.fill(new FluidStack(Fluids.WATER,1000),FluidAction.EXECUTE),1000,"Freezer rear accepts water after independent item-port probe");
         helper.assertValueEqual(rearSmelter.fill(new FluidStack(Fluids.LAVA,1000),FluidAction.EXECUTE),1000,"Smelter rear accepts lava after independent item-port probe");
         helper.assertTrue(helper.getLevel().getCapability(FluidHandler.BLOCK,freezer.getBlockPos(),Direction.UP)==null,"Freezer top fluid capability is absent");
         helper.assertTrue(helper.getLevel().getCapability(FluidHandler.BLOCK,smelter.getBlockPos(),Direction.UP)==null,"Smelter top fluid capability is absent");
         helper.assertTrue(helper.getLevel().getCapability(FluidHandler.BLOCK,smelter.getBlockPos(),facing)==null,"Smelter front fluid capability is absent");
         for(Direction face:Direction.values()) if(face!=rear)
            helper.assertTrue(helper.getLevel().getCapability(FluidHandler.BLOCK,freezer.getBlockPos(),face)==null,"Freezer fluid input is absent from every non-rear face");
         for(Direction face:Direction.values()) if(face!=rear&&face!=Direction.DOWN)
            helper.assertTrue(helper.getLevel().getCapability(FluidHandler.BLOCK,smelter.getBlockPos(),face)==null,"Smelter has no fluid input on top/front/sides");
         helper.assertTrue(smelter.fluidHandler(Direction.DOWN).drain(1000,FluidAction.EXECUTE).isEmpty(),"bottom cannot drain reserved rear input lava");
         freezer.fluidHandler(null).drain(2000,FluidAction.EXECUTE);
         smelter.fluidHandler(null).drain(2000,FluidAction.EXECUTE);
      }
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 1200)
   public static void small_mineral_smelter_outputs_to_parent_output_slot(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER);
      machine.setItem(0, new ItemStack(Items.COBBLESTONE));
      machine.energyStorage(null).receiveEnergy(16000, false);
      tickMachine(helper, machine, 900);
      helper.assertTrue(machine.getItem(0).isEmpty(), "one mineral cycle consumes exactly one input");
      helper.assertTrue(machine.getItem(2).is(Items.MAGMA_BLOCK), "mineral always produces one magma item");
      helper.assertTrue(machine.getItem(1).isEmpty(), "legacy Heat slot is untouched");
      helper.assertValueEqual(0, machine.fluidHandler(thermalRear(machine)).getFluidInTank(0).getAmount(),
         "the mineral stage cannot jump directly to lava");
      helper.assertValueEqual(1600, machine.energyStorage(null).getEnergyStored(),
         "900 paid heat ticks cost exactly 14400 FE");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 200)
   public static void small_mineral_smelter_charges_every_sparse_active_heat_tick(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER);
      machine.setItem(0, new ItemStack(Items.COBBLESTONE));
      int acceptedFe = 0;
      for (int tick = 0; tick < 9000; tick++) {
         if ((tick + 1) % 10 == 0) acceptedFe += machine.energyStorage(null).receiveEnergy(16, false);
         MachineBlockEntity.serverTick(helper.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
      }
      helper.assertValueEqual(14400, acceptedFe, "exactly 900 paid heat ticks are supplied");
      helper.assertTrue(machine.getItem(0).isEmpty(), "one mineral item finishes its cycle");
      helper.assertTrue(machine.getItem(2).is(Items.MAGMA_BLOCK), "sparse FE preserves the stage product");
      helper.assertValueEqual(0, machine.fluidHandler(thermalRear(machine)).getFluidInTank(0).getAmount(),
         "sparse FE cannot make lava in the mineral stage");
      helper.assertValueEqual(0, machine.energyStorage(null).getEnergyStored(), "paid energy is conserved");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 160)
   public static void small_mineral_smelter_cools_when_magma_output_is_blocked(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER);
      machine.handleGuiAction(null, 31, 1, 0);
      machine.setItem(0, new ItemStack(Items.COBBLESTONE));
      helper.assertValueEqual(1600, machine.energyStorage(null).receiveEnergy(1600, false), "initial FE is accepted");
      tickMachine(helper, machine, 100);
      int warmTemperature = machine.dataAccessForTests().get(10);
      int paidProgress = machine.dataAccessForTests().get(1);
      helper.assertTrue(warmTemperature > 0, "paid heating raises the thermal core");
      helper.assertValueEqual(10, paidProgress, "100 paid ticks yield ten progress points");
      helper.assertValueEqual(0, machine.energyStorage(null).getEnergyStored(), "the initial FE is fully consumed");

      machine.setItem(2, new ItemStack(Items.MAGMA_BLOCK, 64));
      helper.assertValueEqual(1600, machine.energyStorage(null).receiveEnergy(1600, false), "FE remains available while the output is blocked");
      int energyBeforeBlockedTicks = machine.energyStorage(null).getEnergyStored();
      tickMachine(helper, machine, 10);

      helper.assertValueEqual(6, machine.dataAccessForTests().get(12), "the server reports the blocked item output");
      helper.assertTrue(machine.dataAccessForTests().get(10) < warmTemperature, "temperature cools when the blocked output stops heating");
      helper.assertValueEqual(paidProgress, machine.dataAccessForTests().get(1), "blocked output preserves paid progress");
      helper.assertTrue(machine.getItem(0).is(Items.COBBLESTONE), "blocked output preserves the mineral input");
      helper.assertValueEqual(64, machine.getItem(2).getCount(), "blocked output preserves the full result stack");
      helper.assertValueEqual(energyBeforeBlockedTicks, machine.energyStorage(null).getEnergyStored(), "blocked output consumes no FE");
      helper.assertValueEqual(0, machine.dataAccessForTests().get(11), "redstone remains LOW during the blocked output");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 160)
   public static void small_mineral_smelter_cools_when_lava_tank_is_full_during_heating(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER);
      machine.setItem(0, new ItemStack(Items.MAGMA_BLOCK));
      machine.energyStorage(null).receiveEnergy(1600, false);
      tickMachine(helper, machine, 100);
      int warm = machine.dataAccessForTests().get(10);
      int paid = machine.dataAccessForTests().get(1);
      helper.assertValueEqual(10, paid, "magma heating has ten progress points");
      IFluidHandler top = machine.fluidHandler(thermalRear(machine));
      helper.assertValueEqual(4000, top.fill(new FluidStack(Fluids.LAVA, 4000), FluidAction.EXECUTE),
         "top port accepts four input buckets and reserves them");
      machine.energyStorage(null).receiveEnergy(1600, false);
      int energy = machine.energyStorage(null).getEnergyStored();
      tickMachine(helper, machine, 10);
      helper.assertValueEqual(5, machine.dataAccessForTests().get(12), "tank-full state reported");
      helper.assertTrue(machine.dataAccessForTests().get(10) < warm, "physical heat cools while blocked");
      helper.assertValueEqual(paid, machine.dataAccessForTests().get(1), "paid work preserved");
      helper.assertTrue(machine.getItem(0).is(Items.MAGMA_BLOCK), "input not lost");
      helper.assertValueEqual(4000, top.getFluidInTank(0).getAmount(), "all lava is conserved");
      helper.assertValueEqual(energy, machine.energyStorage(null).getEnergyStored(), "no FE while full");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 200)
   public static void small_mineral_smelter_heat_tick_remainder_survives_redstone_pause_and_reload(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER);
      machine.setItem(0, new ItemStack(Items.COBBLESTONE));
      for (int tick = 0; tick < 9; tick++) {
         helper.assertValueEqual(16, machine.energyStorage(null).receiveEnergy(16, false), "one active FE tick is accepted");
         MachineBlockEntity.serverTick(helper.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
      }
      helper.assertValueEqual(0, machine.dataAccessForTests().get(1), "nine paid active ticks do not make a full progress point");
      helper.assertValueEqual(0, machine.energyStorage(null).getEnergyStored(), "each active tick costs 16 FE");

      CompoundTag saved = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
      saved.putInt("TickCounter", 9); // Put the legacy global timer at its boundary after saving the paid remainder.
      helper.assertValueEqual(9, saved.getInt("MineralHeatTickRemainder"), "the paid active-tick remainder is saved");
      machine.loadWithComponents(saved, helper.getLevel().registryAccess());

      helper.setBlock(TEST_POS.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
      MachineBlockEntity.serverTick(helper.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
      helper.assertValueEqual(0, machine.dataAccessForTests().get(1), "redstone inhibition does not add heat progress");
      helper.assertValueEqual(8, machine.dataAccessForTests().get(12), "the real server status reports redstone inhibition");
      helper.assertValueEqual(0, machine.energyStorage(null).getEnergyStored(), "redstone inhibition does not charge FE");

      helper.setBlock(TEST_POS.east(), Blocks.AIR);
      helper.assertValueEqual(16, machine.energyStorage(null).receiveEnergy(16, false), "FE can resume after redstone inhibition");
      MachineBlockEntity.serverTick(helper.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
      helper.assertValueEqual(1, machine.dataAccessForTests().get(1), "the tenth paid active tick advances exactly one point after reload");
      helper.assertValueEqual(0, machine.energyStorage(null).getEnergyStored(), "the resumed active tick costs 16 FE");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 240)
   public static void small_mineral_smelter_waits_when_lava_tank_is_full(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER);
      // A full tank of PREEXISTING PRODUCT lava: not top-inserted Obsidian ingredient.
      CompoundTag outputSave = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
      outputSave.putString("FluidType", "lava");
      outputSave.putInt("FluidAmount", 4000);
      outputSave.putInt("MineralInputLava", 0);
      machine.loadWithComponents(outputSave, helper.getLevel().registryAccess());
      IFluidHandler output = machine.fluidHandler(Direction.DOWN);
      machine.setItem(0, new ItemStack(Items.MAGMA_BLOCK));
      machine.energyStorage(null).receiveEnergy(4000, false);
      tickMachine(helper, machine, 220);
      helper.assertTrue(machine.getItem(0).is(Items.MAGMA_BLOCK), "full product tank preserves stage 2 input");
      helper.assertTrue(machine.getItem(2).isEmpty(), "no magma or obsidian byproduct");
      helper.assertValueEqual(4000, output.getFluidInTank(0).getAmount(), "tank content conserved");
      helper.assertValueEqual(4000, machine.energyStorage(null).getEnergyStored(), "blocked stage consumes no FE");
      helper.assertValueEqual(5, machine.dataAccessForTests().get(12), "tank full status is synchronized");
      FluidStack drained = output.drain(1000, FluidAction.EXECUTE);
      helper.assertValueEqual(1000, drained.getAmount(), "downstream can extract product lava");
      tickMachine(helper, machine, 10);
      helper.assertValueEqual(1, machine.dataAccessForTests().get(1), "magma-to-lava stage resumes");
      helper.assertValueEqual(3840, machine.energyStorage(null).getEnergyStored(), "ten active ticks debit 160 FE");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 1200)
   public static void small_mineral_smelter_clears_processing_phase_after_successful_melt(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER);
      machine.setItem(0, new ItemStack(Items.COBBLESTONE));
      machine.energyStorage(null).receiveEnergy(16000, false);
      tickMachine(helper, machine, 900);
      helper.assertTrue(machine.getItem(0).isEmpty(), "completed stage consumes one mineral");
      helper.assertTrue(machine.getItem(2).is(Items.MAGMA_BLOCK), "completed stage creates magma");
      helper.assertBlockProperty(TEST_POS, MachineBlocks.PHASE_0_3, 2);
      helper.assertValueEqual(10, machine.comparatorOutput(), "magma thermal phase maps to 10");
      helper.assertValueEqual(0, machine.dataAccessForTests().get(1), "progress resets after one stage");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 1200)
   public static void small_mineral_smelter_cools_lava_to_obsidian_when_disabled(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER);
      IFluidHandler top = machine.fluidHandler(thermalRear(machine));
      helper.assertValueEqual(1000, top.fill(new FluidStack(Fluids.LAVA, 1000), FluidAction.EXECUTE),
         "top lava port accepts one bucket");
      machine.handleGuiAction(null, 31, 2, 0); // Obsidian selected with current server revision.
      tickMachine(helper, machine, 1000);
      helper.assertTrue(machine.getItem(2).is(Items.OBSIDIAN), "Obsidian mode converts one cooled bucket into one solid item");
      helper.assertValueEqual(0, top.getFluidInTank(0).getAmount(), "Obsidian conversion debits 1000 mB once");
      helper.assertTrue(machine.getItem(0).isEmpty(), "direct lava-to-obsidian uses no free mineral");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 180)
   public static void small_mineral_smelter_v05_projection_and_mode_requests_use_dedicated_fields(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER);
      var data = machine.mineralSmelterUiDataAccessForTests();
      helper.assertValueEqual(17, data.getCount(), "v0.5 synced field count is preserved");
      helper.assertValueEqual(1, data.get(0), "synchronization is supported but mode selection is not");
      helper.assertValueEqual(-1, data.get(2), "no selected recipe is projected");
      helper.assertValueEqual(-1, data.get(3), "no active legacy recipe");
      helper.assertValueEqual(-1, data.get(4), "no queued recipe");
      helper.assertValueEqual(4000, data.get(8), "tank capacity preserved");
      helper.assertValueEqual(16000, data.get(10), "FE capacity preserved");
      Player player = helper.makeMockPlayer(GameType.SURVIVAL);
      player.setPos(machine.getBlockPos().getX() + 0.5,
         machine.getBlockPos().getY() + 0.5, machine.getBlockPos().getZ() + 0.5);
      MachineMenu menu = new MachineMenu(MachineKind.SMALL_MINERAL_SMELTER, 80, player.getInventory(), machine, data);
      player.containerMenu = menu;
      helper.assertTrue(menu.stillValid(player), "valid player is in range");
      helper.assertTrue(!menu.handleMineralModeRequest(player, 0, 1), "obsolete mode packet must be rejected");
      helper.assertTrue(!menu.handleMineralModeRequest(player, 0, 2), "all old selection packets are rejected");
      helper.assertValueEqual(-1, data.get(2), "no hidden mode was written");
      machine.setItem(0, new ItemStack(Items.COBBLESTONE));
      machine.energyStorage(null).receiveEnergy(16000, false);
      tickMachine(helper, machine, 100);
      helper.assertValueEqual(10, menu.progress(), "active recipe progress syncs");
      helper.assertValueEqual(10, data.get(5), "server temperature is synchronized");
      helper.assertValueEqual(1, data.get(6), "HOT phase is synchronized");
      helper.assertValueEqual(14400, data.get(9), "energy is debited");
      helper.assertValueEqual(16, data.get(11), "last active FE rate syncs");
      helper.assertValueEqual(1, data.get(15), "HEATING status is synchronized");
      helper.assertValueEqual(-1, data.get(4), "no queued recipe can be installed");
      menu.removed(player);
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 1200)
   public static void small_mineral_smelter_reserves_obsidian_lava_from_all_external_outputs(GameTestHelper helper) {
      MachineBlockEntity receiver = placeMachineAt(helper, TEST_POS.below(), ModBlocks.FLUID_BARREL, MachineKind.FLUID_BARREL);
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER);
      IFluidHandler tank = receiver.fluidHandler(Direction.UP);
      IFluidHandler top = machine.fluidHandler(thermalRear(machine));
      IFluidHandler bottom = machine.fluidHandler(Direction.DOWN);
      helper.assertValueEqual(1500, top.fill(new FluidStack(Fluids.LAVA, 1500), FluidAction.EXECUTE),
         "all top-inserted lava is recipe input, not immediately extractable output");
      tickMachine(helper, machine, 20);
      helper.assertValueEqual(0, tank.getFluidInTank(0).getAmount(), "bottom push cannot steal input");
      helper.assertValueEqual(0, bottom.drain(1000, FluidAction.EXECUTE).getAmount(),
         "bottom drain cannot steal any of the 1500 mB input");
      CompoundTag saved = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
      machine.loadWithComponents(saved, helper.getLevel().registryAccess());
      tickMachine(helper, machine, 980);
      helper.assertTrue(machine.getItem(2).is(Items.OBSIDIAN), "one cooling cycle creates one Obsidian");
      helper.assertValueEqual(500, top.getFluidInTank(0).getAmount(), "500 mB input remains credited");
      helper.assertValueEqual(0, bottom.drain(500, FluidAction.EXECUTE).getAmount(), "remaining input stays protected");
      helper.assertValueEqual(0, tank.getFluidInTank(0).getAmount(), "no ingredient reached receiver");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 100)
   public static void small_mineral_smelter_blocked_obsidian_cooling_never_reheats(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER);
      IFluidHandler top = machine.fluidHandler(thermalRear(machine));
      helper.assertValueEqual(1000, top.fill(new FluidStack(Fluids.LAVA, 1000), FluidAction.EXECUTE), "one bucket is accepted");
      machine.handleGuiAction(null, 31, 2, 0);
      machine.setItem(2, new ItemStack(Items.OBSIDIAN, 64));
      tickMachine(helper, machine, 21);

      int blockedTemperature = machine.dataAccessForTests().get(10);
      helper.assertTrue(blockedTemperature < 100, "blocked cooling still lowers the thermal core");
      helper.assertValueEqual(0, machine.dataAccessForTests().get(1), "the blocked result prevents cooling progress");
      helper.assertValueEqual(1000, top.getFluidInTank(0).getAmount(), "blocked output preserves the committed lava");
      helper.assertValueEqual(64, machine.getItem(2).getCount(), "blocked cooling preserves the full output stack");

      // Reload the active blocked cooling batch: paid progress, temperature and materials are retained.
      CompoundTag blockedSave = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
      machine.loadWithComponents(blockedSave, helper.getLevel().registryAccess());
      helper.assertValueEqual(blockedTemperature, machine.dataAccessForTests().get(10), "reload cannot raise blocked temperature");
      helper.assertValueEqual(0, machine.dataAccessForTests().get(1), "reload preserves the stalled cooling progress");
      helper.assertValueEqual(1000, top.getFluidInTank(0).getAmount(), "reload retains the input bucket");
      helper.assertValueEqual(64, machine.getItem(2).getCount(), "reload retains the full output");

      // After opening the output, redstone HIGH must still pause cooling without reheating.
      machine.setItem(2, ItemStack.EMPTY);
      BlockPos signalPos = machine.getBlockPos().west();
      helper.getLevel().setBlock(signalPos, Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
      tickMachine(helper, machine, 21);
      int pausedTemperature = machine.dataAccessForTests().get(10);
      helper.assertTrue(pausedTemperature <= blockedTemperature, "redstone pause cannot heat the core");
      helper.assertValueEqual(0, machine.dataAccessForTests().get(1), "redstone pause preserves cooling progress");
      helper.assertValueEqual(1000, top.getFluidInTank(0).getAmount(), "redstone pause preserves the lava input");
      helper.assertValueEqual(4, machine.mineralSmelterUiDataAccessForTests().get(15), "redstone inhibition is reported");
      helper.getLevel().setBlock(signalPos, Blocks.AIR.defaultBlockState(), 3);

      int previousTemperature = pausedTemperature;
      for (int tick = 0; tick < 30; tick++) {
         tickMachine(helper, machine, 1);
         int currentTemperature = machine.dataAccessForTests().get(10);
         helper.assertTrue(currentTemperature <= previousTemperature, "resuming Obsidian cooling never raises temperature");
         previousTemperature = currentTemperature;
      }
      helper.assertTrue(machine.dataAccessForTests().get(1) > 0, "cooling progress resumes after the result is unblocked");
      helper.assertValueEqual(1000, top.getFluidInTank(0).getAmount(), "the bucket remains reserved until the batch completes");
      helper.assertTrue(machine.getItem(2).isEmpty(), "the result is not created before the full cooling cycle");
      helper.assertValueEqual(0, machine.energyStorage(null).getEnergyStored(), "Obsidian cooling consumes no FE");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 40)
   public static void small_mineral_smelter_unsided_capabilities_preserve_port_guards(GameTestHelper helper) {
      BlockPos pos = helper.absolutePos(TEST_POS);
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER);
      machine.setItem(0, new ItemStack(Items.COBBLESTONE));
      Direction rear = thermalRear(machine);
      IFluidHandler topFluid = helper.getLevel().getCapability(FluidHandler.BLOCK, pos, rear);
      helper.assertTrue(topFluid != null, "the public rear fluid input remains available");
      helper.assertValueEqual(1000, topFluid.fill(new FluidStack(Fluids.LAVA, 1000), FluidAction.EXECUTE), "rear input accepts one bucket");
      helper.assertTrue(helper.getLevel().getCapability(FluidHandler.BLOCK, pos, Direction.UP) == null,
         "top has no fluid input capability");
      machine.handleGuiAction(null, 31, 2, 0);
      tickMachine(helper, machine, 1);

      IFluidHandler unsidedFluid = helper.getLevel().getCapability(FluidHandler.BLOCK, pos, null);
      helper.assertTrue(unsidedFluid != null, "the public unsided fluid handler remains available");
      helper.assertValueEqual(0, unsidedFluid.drain(new FluidStack(Fluids.LAVA, 1000), FluidAction.EXECUTE).getAmount(),
         "unsided fluid capability cannot drain the committed Obsidian bucket");
      helper.assertValueEqual(0, unsidedFluid.drain(1000, FluidAction.EXECUTE).getAmount(),
         "amount-based unsided drains also preserve the committed bucket");
      helper.assertValueEqual(1000, topFluid.getFluidInTank(0).getAmount(), "the reserved lava remains stored");

      IItemHandler unsidedItems = helper.getLevel().getCapability(ItemHandler.BLOCK, pos, null);
      helper.assertTrue(unsidedItems == null, "unsided item capability cannot bypass the top and bottom ports");
      IEnergyStorage unsidedEnergy = helper.getLevel().getCapability(EnergyStorage.BLOCK, pos, null);
      helper.assertTrue(unsidedEnergy == null, "unsided FE capability cannot bypass the rear input port");

      IItemHandler rearItems = helper.getLevel().getCapability(ItemHandler.BLOCK, pos, rear);
      IItemHandler topItems = helper.getLevel().getCapability(ItemHandler.BLOCK, pos, Direction.UP);
      IItemHandler bottomItems = helper.getLevel().getCapability(ItemHandler.BLOCK, pos, Direction.DOWN);
      helper.assertTrue(rearItems != null && bottomItems != null, "physical rear-input and bottom-output item ports remain available");
      helper.assertTrue(topItems == null, "the retired top item port is not exposed");
      helper.assertTrue(rearItems.extractItem(0, 1, true).isEmpty(), "rear item port cannot extract the input");
      helper.assertValueEqual(1, bottomItems.insertItem(0, new ItemStack(Items.COBBLESTONE), true).getCount(),
         "bottom item port rejects insertion");
      Direction back = machine.getBlockState().getValue(MachineBlocks.HORIZONTAL_FACING).getOpposite();
      IEnergyStorage rearEnergy = helper.getLevel().getCapability(EnergyStorage.BLOCK, pos, back);
      helper.assertTrue(rearEnergy != null && rearEnergy.canReceive() && !rearEnergy.canExtract(), "rear FE port receives energy without extraction");
      helper.assertTrue(helper.getLevel().getCapability(EnergyStorage.BLOCK, pos, back.getOpposite()) == null,
         "front face does not expose the rear-only FE port");
      helper.assertTrue(machine.getItem(0).is(Items.COBBLESTONE), "capability lookups preserve the mineral input");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 1050)
   public static void small_mineral_smelter_selected_magma_has_no_lava_byproduct(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER);
      machine.handleGuiAction(null, 31, 1, 0); // Magma; server-validated value range.
      machine.setItem(0, new ItemStack(Items.COBBLESTONE));
      machine.energyStorage(null).receiveEnergy(16000, false);
      tickMachine(helper, machine, 900);
      helper.assertTrue(machine.getItem(0).isEmpty(), "Magma batch consumes one input");
      helper.assertTrue(machine.getItem(2).is(Items.MAGMA_BLOCK), "Magma batch creates one item");
      helper.assertValueEqual(0, machine.fluidHandler(thermalRear(machine)).getFluidInTank(0).getAmount(),
         "Magma mode does not create free lava");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void small_mineral_smelter_faces_reject_unrelated_automation(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER);
      helper.assertTrue(machine.itemHandler(Direction.UP) == null,
         "top has no item input handler");
      helper.assertTrue(machine.itemHandler(thermalRear(machine)) != null && machine.itemHandler(thermalRear(machine)).getSlots() == 1,
         "rear item handler maps only the mineral input");
      helper.assertTrue(machine.itemHandler(Direction.DOWN) != null && machine.itemHandler(Direction.DOWN).getSlots() == 1,
         "bottom item handler maps only the product output");
      helper.assertTrue(machine.itemHandler(Direction.EAST) == null, "sides expose no item port");
      helper.assertTrue(machine.fluidHandler(Direction.EAST) == null, "sides expose no fluid port");
      helper.assertValueEqual(0, machine.fluidHandler(Direction.DOWN).fill(new FluidStack(Fluids.LAVA, 1000), FluidAction.EXECUTE),
         "bottom fluid port does not permit insertion");
      helper.assertTrue(machine.fluidHandler(Direction.UP) == null,
         "top fluid capability is absent");
      helper.assertTrue(machine.fluidHandler(thermalRear(machine)).drain(1000, FluidAction.EXECUTE).isEmpty(),
         "rear fluid input does not permit extraction");
      helper.assertTrue(machine.energyStorage(Direction.UP) == null, "top is not a FE port");
      Direction back = machine.getBlockState().getValue(MachineBlocks.HORIZONTAL_FACING).getOpposite();
      helper.assertTrue(machine.energyStorage(back) != null, "rear is the sole directional FE input");
      helper.assertValueEqual(0, machine.getSlotsForFace(Direction.WEST).length, "vanilla sided inventories also block lateral access");
      helper.assertValueEqual(0, machine.getSlotsForFace(Direction.UP).length, "top exposes no automation slots");
      helper.assertValueEqual(1, machine.getSlotsForFace(back).length, "rear exposes one input slot");
      helper.assertValueEqual(2, machine.getSlotsForFace(Direction.DOWN)[0], "bottom exposes the product backing index 2");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 140)
   public static void small_mineral_smelter_queued_mode_and_hot_contact_state(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER);
      machine.setItem(0, new ItemStack(Items.COBBLESTONE));
      machine.energyStorage(null).receiveEnergy(16000, false);
      tickMachine(helper, machine, 100);
      helper.assertTrue(machine.mineralHotSurface(), "active thermal core is hot");
      helper.assertValueEqual(5, machine.comparatorOutput(), "HOT comparator strength is five");
      machine.handleGuiAction(null, 31, 1, 0);
      machine.handleGuiAction(null, 31, 2, 0);
      helper.assertValueEqual(-1, machine.mineralSmelterUiDataAccessForTests().get(2),
         "no old mode action can set a selected product");
      helper.assertValueEqual(-1, machine.mineralSmelterUiDataAccessForTests().get(4),
         "no pending next recipe is stored");
      helper.assertValueEqual(10, machine.dataAccessForTests().get(1),
         "old actions cannot modify the live ingredient's paid progress");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 120)
   public static void small_mineral_smelter_magma_output_full_holds_input_and_fe(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER);
      machine.handleGuiAction(null, 31, 1, 0);
      machine.setItem(0, new ItemStack(Items.COBBLESTONE));
      machine.setItem(2, new ItemStack(Items.DIRT, 64));
      machine.energyStorage(null).receiveEnergy(4000, false);
      tickMachine(helper, machine, 80);
      helper.assertTrue(machine.getItem(0).is(Items.COBBLESTONE), "blocked output cannot consume input");
      helper.assertValueEqual(64, machine.getItem(2).getCount(), "unrelated output stack is unchanged");
      helper.assertValueEqual(4000, machine.energyStorage(null).getEnergyStored(), "blocked job does not burn FE");
      helper.assertValueEqual(6, machine.dataAccessForTests().get(12), "blocked item output status is synchronized from the server");
      machine.setItem(2, ItemStack.EMPTY);
      tickMachine(helper, machine, 10);
      helper.assertValueEqual(1, machine.dataAccessForTests().get(1), "the batch resumes after output space is freed");
      helper.assertValueEqual(3840, machine.energyStorage(null).getEnergyStored(), "resumed heating charges ten paid active ticks");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 100)
   public static void reference_flags_preserve_both_authoritative_menu_layouts(GameTestHelper helper) {
      String[] properties = {
         MachineMenu.DEV_FREEZER_REFERENCE_PROPERTY,
         MachineMenu.DEV_FREEZER_LIVE_ENERGY_PROPERTY,
         MachineMenu.DEV_FACTORY_PLACER_V2_REFERENCE_PROPERTY
      };
      String[] previous = java.util.Arrays.stream(properties).map(System::getProperty).toArray(String[]::new);
      try {
         Player player = helper.makeMockPlayer(GameType.SURVIVAL);
         // All eight flag combinations include both Freezer modes plus Placer at once.
         for (int flags = 0; flags < 8; flags++) {
            for (int i = 0; i < properties.length; i++) {
               System.setProperty(properties[i], Boolean.toString((flags & (1 << i)) != 0));
            }
            for (MachineKind kind : List.of(MachineKind.SMALL_FREEZER, MachineKind.FACTORY_PLACER)) {
               MachineMenu authoritative = new MachineMenu(kind, 1, player.getInventory(),
                  new SimpleContainer(27), new SimpleContainerData(MachineMenu.DATA_COUNT));
               MachineMenu fromClientFactory = MachineMenu.client(2, player.getInventory(), kind);
               for (MachineMenu menu : List.of(authoritative, fromClientFactory)) {
                  helper.assertTrue(!menu.freezerReferencePresentation(), "server world must not enable Freezer presentation");
                  helper.assertTrue(!menu.factoryPlacerV2ReferencePresentation(), "server world must not enable Placer presentation");
                  MachineLayout layout = MachineLayout.forKind(kind);
                  int machineSlots = layout.machineSlots().size();
                  helper.assertValueEqual(machineSlots + 36, menu.slots.size(), "protocol slot count is unchanged");
                  for (int i = 0; i < machineSlots; i++) {
                     MachineLayout.MachineSlot expected = layout.machineSlots().get(i);
                     helper.assertValueEqual(expected.containerIndex(), menu.getSlot(i).getSlotIndex(), "machine backing index is unchanged");
                     helper.assertValueEqual(expected.x(), menu.getSlot(i).x, "server machine x remains legacy");
                     helper.assertValueEqual(expected.y(), menu.getSlot(i).y, "server machine y remains legacy");
                  }
                  for (int i = 0; i < 36; i++) {
                     var slot = menu.getSlot(machineSlots + i);
                     helper.assertValueEqual(i < 27 ? i + 9 : i - 27, slot.getSlotIndex(), "player backing index is unchanged");
                     helper.assertValueEqual(i < 27 ? layout.playerSlotX(i % 9) : layout.hotbarSlotX(i % 9), slot.x, "server player x remains legacy");
                     helper.assertValueEqual(i < 27 ? layout.playerSlotY(i / 9) : layout.hotbarY(), slot.y, "server player y remains legacy");
                  }
                  menu.removed(player);
               }
            }
         }
         helper.succeed();
      } finally {
         for (int i = 0; i < properties.length; i++) {
            if (previous[i] == null) System.clearProperty(properties[i]);
            else System.setProperty(properties[i], previous[i]);
         }
      }
   }

   @GameTest(template = "empty", timeoutTicks = 100)
   public static void small_freezer_reference_flag_preserves_server_slots_and_reserved_recovery(GameTestHelper helper) {
      String previous = System.getProperty(MachineMenu.DEV_FREEZER_REFERENCE_PROPERTY);
      System.setProperty(MachineMenu.DEV_FREEZER_REFERENCE_PROPERTY, "true");
      try {
         Player player = helper.makeMockPlayer(GameType.SURVIVAL);
         MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_FREEZER, MachineKind.SMALL_FREEZER);
         ItemStack reserved = new ItemStack(Items.DIRT, 5);
         reserved.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Legacy reserved items"));
         machine.setItem(0, new ItemStack(Items.ICE));
         machine.setItem(1, reserved);
         machine.setItem(2, new ItemStack(Items.PACKED_ICE));
         CompoundTag saved = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
         machine.setItem(1, ItemStack.EMPTY);
         machine.loadWithComponents(saved, helper.getLevel().registryAccess());

         MachineMenu menu = new MachineMenu(
            MachineKind.SMALL_FREEZER, 1, player.getInventory(), machine, machine.dataAccessForTests());
         helper.assertTrue(!menu.freezerReferencePresentation(), "client development flag must not change server presentation");
         helper.assertValueEqual(39, menu.slots.size(), "both presentations preserve all 39 protocol slots");
         helper.assertValueEqual(3, menu.visibleMachineSlots(), "quickMove machine range stays 0..2");
         for (int index = 0; index < 3; index++) {
            helper.assertValueEqual(index, menu.getSlot(index).getSlotIndex(), "machine container indices stay unchanged");
         }
         for (int index = 3; index < 30; index++) {
            helper.assertValueEqual(index + 6, menu.getSlot(index).getSlotIndex(), "inventory slot order stays unchanged");
         }
         for (int index = 30; index < 39; index++) {
            helper.assertValueEqual(index - 30, menu.getSlot(index).getSlotIndex(), "hotbar slot order stays unchanged");
         }
         helper.assertValueEqual(30, menu.getSlot(0).x, "server retains legacy layout x");
         helper.assertValueEqual(66, menu.getSlot(0).y, "server retains legacy layout y");
         helper.assertTrue(menu.getSlot(1).isActive(), "server retains ordinary reserved slot access");
         helper.assertTrue(!menu.getSlot(1).mayPlace(new ItemStack(Items.DIRT)), "reserved insertion remains disabled");
         helper.assertTrue(!menu.getSlot(2).mayPlace(new ItemStack(Items.ICE)), "output insertion remains disabled");
         helper.assertTrue(ItemStack.isSameItemSameComponents(reserved, machine.getItem(1)), "saved reserved NBT/components survive");

         for (int index = 0; index < 36; index++) player.getInventory().setItem(index, new ItemStack(Items.STONE, 64));
         menu.clicked(1, 0, ClickType.QUICK_MOVE, player);
         helper.assertValueEqual(5, machine.getItem(1).getCount(), "full inventory does not lose reserved items");
         player.getInventory().setItem(0, ItemStack.EMPTY);
         menu.clicked(1, 0, ClickType.QUICK_MOVE, player);
         helper.assertTrue(machine.getItem(1).isEmpty(), "normal QUICK_MOVE packet path recovers reserved contents");
         helper.assertValueEqual(5, player.getInventory().getItem(0).getCount(), "all reserved items reach player inventory");
         helper.assertTrue(ItemStack.isSameItemSameComponents(reserved, player.getInventory().getItem(0)), "recovery retains item components");
         helper.assertTrue(machine.getItem(0).is(Items.ICE), "recovery leaves input untouched");
         helper.assertTrue(machine.getItem(2).is(Items.PACKED_ICE), "recovery leaves output untouched");
         menu.removed(player);
         helper.succeed();
      } finally {
         if (previous == null) System.clearProperty(MachineMenu.DEV_FREEZER_REFERENCE_PROPERTY);
         else System.setProperty(MachineMenu.DEV_FREEZER_REFERENCE_PROPERTY, previous);
      }
   }

   @GameTest(template = "empty", timeoutTicks = 100)
   public static void small_freezer_menu_syncs_exact_energy_progress_phase_and_status(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_FREEZER, MachineKind.SMALL_FREEZER);
      machine.setItem(0, new ItemStack(Items.WATER_BUCKET));
      machine.energyStorage(null).receiveEnergy(12345, false);
      MachineMenu menu = new MachineMenu(
         MachineKind.SMALL_FREEZER, 1, player.getInventory(), machine, machine.dataAccessForTests()
      );

      helper.assertValueEqual(12345, menu.energyStored(), "freezer menu should sync exact stored FE, not 100-FE buckets");
      helper.assertValueEqual(MachineMenu.FREEZER_STATUS_READY, menu.freezerStatus(), "valid freezer input should report ready");
      tickMachine(helper, machine, 45);
      helper.assertValueEqual(45, menu.freezerProgressTicks(), "freezer menu should sync the exact server progress tick count");
      helper.assertValueEqual(1, menu.freezerPhase(), "freezer menu should sync PHASE_0_4 from the live block state");
      helper.assertValueEqual(12345 - 45 * 8, menu.energyStored(), "freezer energy should reflect the server's 8-FE/tick processing cost");
      helper.assertValueEqual(MachineMenu.FREEZER_STATUS_PROCESSING, menu.freezerStatus(), "active freezer should report processing");
      helper.assertTrue(!menu.freezerRedstonePowered(), "unpowered freezer should report a LOW redstone input");
      menu.removed(player);
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 100)
   public static void small_freezer_menu_reports_live_states_and_preserves_cold_slot(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_FREEZER, MachineKind.SMALL_FREEZER);
      MachineMenu menu = new MachineMenu(
         MachineKind.SMALL_FREEZER, 1, player.getInventory(), machine, machine.dataAccessForTests()
      );
      helper.assertValueEqual(MachineMenu.FREEZER_STATUS_IDLE, menu.freezerStatus(), "empty freezer should report idle");

      machine.setItem(0, new ItemStack(Items.DIRT));
      helper.assertValueEqual(MachineMenu.FREEZER_STATUS_INVALID_INPUT, menu.freezerStatus(), "unsupported input should report invalid input");
      machine.setItem(0, new ItemStack(Items.ICE));
      helper.assertValueEqual(MachineMenu.FREEZER_STATUS_WAITING_FOR_ENERGY, menu.freezerStatus(), "valid input without FE should report waiting");
      machine.energyStorage(null).receiveEnergy(8, false);
      helper.assertValueEqual(MachineMenu.FREEZER_STATUS_READY, menu.freezerStatus(), "valid input with enough FE should report ready");
      machine.setItem(2, new ItemStack(Items.PACKED_ICE, 64));
      helper.assertValueEqual(MachineMenu.FREEZER_STATUS_OUTPUT_BLOCKED, menu.freezerStatus(), "a full output stack should report blocked");
      machine.setItem(2, ItemStack.EMPTY);
      machine.setItem(0, new ItemStack(Items.WATER_BUCKET));
      helper.setBlock(TEST_POS.west(), Blocks.REDSTONE_BLOCK);
      tickMachine(helper, machine, 1);
      helper.assertValueEqual(MachineMenu.FREEZER_STATUS_REDSTONE_PAUSED, menu.freezerStatus(), "HIGH redstone should pause freezer work");
      helper.assertTrue(menu.freezerRedstonePowered(), "freezer menu should sync the live HIGH redstone input");
      helper.assertValueEqual(0, menu.freezerProgressTicks(), "redstone pause should preserve the existing progress reset behavior");

      machine.setItem(1, new ItemStack(Items.DIRT));
      helper.assertValueEqual(3, menu.visibleMachineSlots(), "freezer menu should preserve the three historical machine slots");
      helper.assertValueEqual(39, menu.slots.size(), "three machine slots should be followed by 27 inventory and 9 hotbar slots");
      helper.assertTrue(menu.slots.get(1).getItem().is(Items.DIRT), "legacy Cold-slot contents should remain visible and extractable");
      helper.assertTrue(!menu.slots.get(1).mayPlace(new ItemStack(Items.DIRT)), "Cold slot should continue rejecting new insertions");
      ItemStack extracted = menu.quickMoveStack(player, 1);
      helper.assertTrue(extracted.is(Items.DIRT), "legacy Cold-slot contents should still quick-move to the player inventory");
      helper.assertTrue(machine.getItem(1).isEmpty(), "extracting a legacy Cold-slot item should clear only slot 1");
      player.getInventory().setItem(0, new ItemStack(Items.DIRT));
      ItemStack rejectedShiftClick = menu.quickMoveStack(player, 30);
      helper.assertTrue(rejectedShiftClick.isEmpty(), "shift-click should not insert a new item into the reserved Cold slot");
      helper.assertTrue(player.getInventory().getItem(0).is(Items.DIRT), "rejected shift-click should preserve the player stack");
      helper.assertTrue(machine.getItem(1).isEmpty(), "new GUI insertion should leave the reserved Cold slot empty");
      menu.removed(player);
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 220)
   public static void small_freezer_outputs_to_parent_output_slot(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_FREEZER, MachineKind.SMALL_FREEZER);
      machine.setItem(0, new ItemStack(Items.ICE));
      machine.energyStorage(null).receiveEnergy(3000, false);
      helper.succeedWhen(() -> {
         tickMachine(helper, machine, 10);
         helper.assertTrue(machine.getItem(0).isEmpty(), "small freezer should consume one ice input");
         helper.assertTrue(machine.getItem(1).isEmpty(), "small freezer cold slot should not receive output items");
         helper.assertTrue(machine.getItem(2).is(Items.PACKED_ICE), "small freezer should place packed ice in the parent output slot");
         helper.assertTrue(machine.energyStorage(null).getEnergyStored() < 3000, "small freezer should consume FE while freezing");
      });
   }

   @GameTest(template = "empty", timeoutTicks = 120)
   public static void small_freezer_clears_processing_phase_when_output_becomes_full(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_FREEZER, MachineKind.SMALL_FREEZER);
      machine.setItem(0, new ItemStack(Items.ICE));
      machine.energyStorage(null).receiveEnergy(1000, false);
      tickMachine(helper, machine, 60);
      helper.assertValueEqual(4, machine.comparatorOutput(), "small freezer should report active cooling before its output becomes blocked");
      machine.setItem(2, new ItemStack(Items.PACKED_ICE, 64));
      int energyBeforeBlockedTick = machine.energyStorage(null).getEnergyStored();
      tickMachine(helper, machine, 1);
      helper.assertTrue(machine.getItem(0).is(Items.ICE), "full output should keep the freezer input untouched");
      helper.assertValueEqual(64, machine.getItem(2).getCount(), "full output should stay full after the blocked tick");
      helper.assertValueEqual(energyBeforeBlockedTick, machine.energyStorage(null).getEnergyStored(), "blocked freezer output should not waste FE");
      helper.assertBlockProperty(TEST_POS, MachineBlocks.PHASE_0_4, 0);
      helper.assertValueEqual(0, machine.comparatorOutput(), "blocked output resets and clears the cold phase");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 220)
   public static void small_freezer_clears_processing_phase_after_successful_freeze(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_FREEZER, MachineKind.SMALL_FREEZER);
      machine.setItem(0, new ItemStack(Items.ICE));
      machine.energyStorage(null).receiveEnergy(3000, false);
      tickMachine(helper, machine, 180);
      helper.assertTrue(machine.getItem(0).isEmpty(), "successful freezer cycle should consume one ice input");
      helper.assertTrue(machine.getItem(2).is(Items.PACKED_ICE), "successful freezer cycle should create packed ice output");
      helper.assertBlockProperty(TEST_POS, MachineBlocks.PHASE_0_4, 0);
      helper.assertValueEqual(0, machine.comparatorOutput(), "successful freezer cycle should clear the finished cooling phase");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 220)
   public static void small_freezer_returns_water_bucket_to_input_and_outputs_ice(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_FREEZER, MachineKind.SMALL_FREEZER);
      machine.setItem(0, new ItemStack(Items.WATER_BUCKET));
      machine.energyStorage(null).receiveEnergy(3000, false);
      helper.succeedWhen(() -> {
         tickMachine(helper, machine, 10);
         helper.assertTrue(machine.getItem(0).is(Items.BUCKET), "small freezer should return the emptied bucket to the input slot");
         helper.assertTrue(machine.getItem(1).isEmpty(), "small freezer cold slot should not receive water bucket output items");
         helper.assertTrue(machine.getItem(2).is(Items.ICE), "small freezer should place ice in the parent output slot");
         helper.assertTrue(machine.energyStorage(null).getEnergyStored() < 3000, "small freezer should consume FE while freezing water");
      });
   }

   @GameTest(template = "empty", timeoutTicks = 220)
   public static void small_freezer_does_not_process_its_output_slot_as_input(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_FREEZER, MachineKind.SMALL_FREEZER);
      machine.setItem(2, new ItemStack(Items.ICE));
      tickMachine(helper, machine, 220);
      helper.assertTrue(machine.getItem(0).isEmpty(), "small freezer input slot should remain empty");
      helper.assertTrue(machine.getItem(1).isEmpty(), "small freezer cold slot should remain empty");
      helper.assertTrue(machine.getItem(2).is(Items.ICE), "small freezer should not upgrade ice already sitting in the output slot");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 220)
   public static void small_freezer_direct_water_bucket_use_outputs_ice_to_output_slot(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.SURVIVAL);
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_FREEZER, MachineKind.SMALL_FREEZER);
      player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
      machine.energyStorage(null).receiveEnergy(2000, false);
      boolean handled = machine.handleItemUse(player.getItemInHand(InteractionHand.MAIN_HAND), player, InteractionHand.MAIN_HAND);
      helper.assertTrue(handled, "right-click bucket is admitted as an input, not processed instantly");
      helper.assertTrue(player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty(), "player deposits one full bucket");
      helper.assertTrue(machine.getItem(0).is(Items.WATER_BUCKET), "one full bucket waits in top input");
      helper.assertTrue(machine.getItem(2).isEmpty(), "no free instant Ice in output");
      helper.assertValueEqual(2000, machine.energyStorage(null).getEnergyStored(), "no FE charged before work");
      tickMachine(helper, machine, 180);
      helper.assertTrue(machine.getItem(0).is(Items.BUCKET), "empty bucket returns to input for bottom recovery");
      helper.assertTrue(machine.getItem(2).is(Items.ICE), "one timed cycle yields one Ice");
      helper.assertValueEqual(560, machine.energyStorage(null).getEnergyStored(), "one stage consumes 1440 FE");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 300)
   public static void thermal_freezer_processes_stacked_inputs_without_reprocessing_outputs(GameTestHelper helper) {
      MachineBlockEntity freezer = placeMachine(helper, ModBlocks.SMALL_FREEZER, MachineKind.SMALL_FREEZER);
      freezer.setItem(0, new ItemStack(Items.ICE, 3));
      freezer.energyStorage(null).receiveEnergy(6000, false);
      tickMachine(helper, freezer, 540);
      helper.assertTrue(freezer.getItem(0).isEmpty(), "three consecutive cycles consume three Ice");
      helper.assertTrue(freezer.getItem(2).is(Items.PACKED_ICE), "one physical Freezer performs only Ice to Packed Ice");
      helper.assertValueEqual(3, freezer.getItem(2).getCount(), "compatible outputs stack to three items");
      helper.assertValueEqual(1680, freezer.energyStorage(null).getEnergyStored(), "three paid cycles each use 1440 FE");
      tickMachine(helper, freezer, 180);
      helper.assertValueEqual(3, freezer.getItem(2).getCount(), "result slot never re-enters its own recipe");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 300)
   public static void mineral_magma_lava_obsidian_each_requires_an_independent_machine(GameTestHelper helper) {
      MachineBlockEntity mineral = placeMachine(helper, ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER);
      mineral.setItem(0, new ItemStack(Items.COBBLESTONE));
      mineral.energyStorage(null).receiveEnergy(16000, false);
      tickMachine(helper, mineral, 900);
      helper.assertTrue(mineral.getItem(2).is(Items.MAGMA_BLOCK), "first stage yields a Magma Block");
      helper.assertValueEqual(0, mineral.fluidHandler(thermalRear(mineral)).getFluidInTank(0).getAmount(),
         "first stage cannot skip to lava");
      ItemStack transportedMagma = mineral.getItem(2).copy();

      // Replace the block entity: the next recipe runs on a different physical machine.
      MachineBlockEntity magma = placeMachine(helper, ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER);
      magma.setItem(0, transportedMagma);
      magma.energyStorage(null).receiveEnergy(16000, false);
      tickMachine(helper, magma, 1000);
      helper.assertTrue(magma.getItem(0).isEmpty(), "second stage consumed only the transported Magma Block");
      helper.assertTrue(magma.getItem(2).isEmpty(), "second stage returns no extra magma or obsidian");
      helper.assertValueEqual(1000, magma.fluidHandler(thermalRear(magma)).getFluidInTank(0).getAmount(),
         "second stage produces one bucket of lava");
      tickMachine(helper, magma, 100);
      helper.assertTrue(magma.getItem(2).isEmpty(), "its produced lava never becomes its own Obsidian input");
      FluidStack transportedLava = magma.fluidHandler(Direction.DOWN).drain(1000, FluidAction.EXECUTE);
      helper.assertValueEqual(1000, transportedLava.getAmount(), "output lava can be extracted from below");

      MachineBlockEntity obsidian = placeMachine(helper, ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER);
      helper.assertValueEqual(1000, obsidian.fluidHandler(thermalRear(obsidian)).fill(transportedLava, FluidAction.EXECUTE),
         "third machine accepts ingredient lava from the rear");
      tickMachine(helper, obsidian, 1000);
      helper.assertTrue(obsidian.getItem(2).is(Items.OBSIDIAN), "one cooling stage converts lava to Obsidian");
      helper.assertValueEqual(0, obsidian.fluidHandler(thermalRear(obsidian)).getFluidInTank(0).getAmount(),
         "third stage consumes the whole bucket once");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 240)
   public static void powered_temperature_machines_do_not_process_without_fe(GameTestHelper helper) {
      MachineBlockEntity mineralSmelter = placeMachine(helper, ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER);
      mineralSmelter.setItem(0, new ItemStack(Items.COBBLESTONE));
      helper.assertTrue(mineralSmelter.energyStorage(null) != null, "small mineral smelter should expose FE input");
      BlockPos freezerPos = TEST_POS.offset(3, 0, 0);
      MachineBlockEntity freezer = placeMachineAt(helper, freezerPos, ModBlocks.SMALL_FREEZER, MachineKind.SMALL_FREEZER);
      freezer.setItem(0, new ItemStack(Items.ICE));
      helper.assertTrue(freezer.energyStorage(null) != null, "small freezer should expose FE input");
      tickMachine(helper, mineralSmelter, 220);
      tickMachine(helper, freezer, 220);
      helper.assertTrue(mineralSmelter.getItem(0).is(Items.COBBLESTONE), "small mineral smelter should not consume input without FE");
      helper.assertTrue(mineralSmelter.getItem(2).isEmpty(), "small mineral smelter should not output magma without FE");
      helper.assertTrue(freezer.getItem(0).is(Items.ICE), "small freezer should not consume input without FE");
      helper.assertTrue(freezer.getItem(2).isEmpty(), "small freezer should not output packed ice without FE");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 120)
   public static void powered_temperature_machine_comparators_report_processing_phase(GameTestHelper helper) {
      MachineBlockEntity mineralSmelter = placeMachine(helper, ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER);
      mineralSmelter.setItem(0, new ItemStack(Items.COBBLESTONE));
      mineralSmelter.energyStorage(null).receiveEnergy(4000, false);
      tickMachine(helper, mineralSmelter, 60);
      helper.assertValueEqual(5, mineralSmelter.comparatorOutput(), "small mineral smelter comparator should report the melting phase, not tank fill");
      BlockPos freezerPos = TEST_POS.offset(3, 0, 0);
      MachineBlockEntity freezer = placeMachineAt(helper, freezerPos, ModBlocks.SMALL_FREEZER, MachineKind.SMALL_FREEZER);
      freezer.setItem(0, new ItemStack(Items.ICE));
      freezer.energyStorage(null).receiveEnergy(1000, false);
      tickMachine(helper, freezer, 60);
      helper.assertValueEqual(4, freezer.comparatorOutput(), "small freezer comparator should report the cooling phase, not inventory fullness");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void machine_gui_actions_update_original_parent_fields(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      MachineBlockEntity hopper = placeMachine(helper, ModBlocks.FACTORY_HOPPER, MachineKind.FACTORY_HOPPER);
      MachineMenu hopperMenu = new MachineMenu(MachineKind.FACTORY_HOPPER, 1, player.getInventory(), hopper, hopper.dataAccessForTests());
      attachTestMenu(helper, player, hopperMenu, TEST_POS);
      hopperMenu.handleAction(player, 1, 4, 0);
      hopperMenu.handleAction(player, 2, 16, 0);
      hopperMenu.handleAction(player, 4, 75, 0);
      helper.assertValueEqual(4, hopperMenu.field(0), "factory hopper GUI range action should update parent field 0");
      helper.assertValueEqual(16, hopperMenu.field(1), "factory hopper GUI count action should update parent field 1");
      helper.assertValueEqual(75, hopperMenu.field(3), "factory hopper GUI period action should update parent field 3");
      MachineBlockEntity dropper = placeMachine(helper, ModBlocks.FACTORY_DROPPER, MachineKind.FACTORY_DROPPER);
      MachineMenu dropperMenu = new MachineMenu(MachineKind.FACTORY_DROPPER, 2, player.getInventory(), dropper, dropper.dataAccessForTests());
      attachTestMenu(helper, player, dropperMenu, TEST_POS);
      dropperMenu.handleAction(player, 10, 80, 0);
      dropperMenu.handleAction(player, 11, -50, 25);
      dropperMenu.handleAction(player, 12, 7, 0);
      helper.assertValueEqual(80, dropperMenu.field(0), "factory dropper speed button should update parent field 0");
      helper.assertValueEqual(-50, dropperMenu.field(1), "factory dropper x-angle button should update parent field 1");
      helper.assertValueEqual(25, dropperMenu.field(2), "factory dropper y-angle button should update parent field 2");
      helper.assertValueEqual(7, dropperMenu.field(4), "factory dropper stack-size button should update parent field 4");
      MachineBlockEntity placer = placeMachine(helper, ModBlocks.FACTORY_PLACER, MachineKind.FACTORY_PLACER);
      MachineMenu placerMenu = new MachineMenu(MachineKind.FACTORY_PLACER, 3, player.getInventory(), placer, placer.dataAccessForTests());
      placerMenu.handleAction(player, 20, 1, 0);
      placerMenu.handleAction(player, 21, 1, 0);
      placerMenu.handleAction(player, 22, 2, 0);
      helper.assertValueEqual(1, placerMenu.field(0), "factory placer logic button should update parent field 0");
      helper.assertValueEqual(1, placerMenu.field(1), "factory placer manual trigger should light parent field 1");
      helper.assertValueEqual(12, placerMenu.field(2), "factory placer schematic line should select the matching stock row");
      MachineBlockEntity electrical = placeMachine(helper, ModBlocks.SMALL_ELECTRICAL_FURNACE, MachineKind.SMALL_ELECTRICAL_FURNACE);
      MachineMenu electricalMenu = new MachineMenu(MachineKind.SMALL_ELECTRICAL_FURNACE, 4, player.getInventory(), electrical, electrical.dataAccessForTests());
      attachTestMenu(helper, player, electricalMenu, TEST_POS);
      electricalMenu.handleAction(player, 30, 3, 0);
      helper.assertValueEqual(3, electricalMenu.field(4), "small electrical furnace speed selector should update parent field 4");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void electrical_speed_cycles_every_server_request_in_both_directions(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.SURVIVAL);
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_ELECTRICAL_FURNACE, MachineKind.SMALL_ELECTRICAL_FURNACE);
      MachineMenu menu = new MachineMenu(MachineKind.SMALL_ELECTRICAL_FURNACE, 90, player.getInventory(), machine, machine.dataAccessForTests());
      attachTestMenu(helper, player, menu, TEST_POS);
      machine.energyStorage(null).receiveEnergy(8000, false);
      menu.handleAction(player, ElectricalFurnaceControl.SET_SPEED_ACTION, 0, 0);
      // Consecutive requests deliberately have no tick or client acknowledgement between them.
      for (int expected : new int[]{1, 2, 3, 0, 1, 2}) {
         menu.handleAction(player, ElectricalFurnaceControl.CYCLE_SPEED_ACTION, 1, 0);
         helper.assertValueEqual(expected, menu.field(4), "every forward click must advance the current server detent");
      }
      for (int expected : new int[]{1, 0, 3, 2}) {
         menu.handleAction(player, ElectricalFurnaceControl.CYCLE_SPEED_ACTION, -1, 0);
         helper.assertValueEqual(expected, menu.field(4), "reverse clicks must wrap from OFF to HIGH");
      }
      helper.assertValueEqual(8000, menu.field(1), "turning the control itself must not consume FE");
      helper.assertValueEqual(32000, menu.field(5), "the speed control must preserve energy capacity");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void electrical_speed_rejects_unbounded_steps_and_unrelated_actions(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.SURVIVAL);
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_ELECTRICAL_FURNACE, MachineKind.SMALL_ELECTRICAL_FURNACE);
      MachineMenu menu = new MachineMenu(MachineKind.SMALL_ELECTRICAL_FURNACE, 91, player.getInventory(), machine, machine.dataAccessForTests());
      attachTestMenu(helper, player, menu, TEST_POS);
      for (int direction : new int[]{Integer.MIN_VALUE, -2, 0, 2, Integer.MAX_VALUE}) {
         menu.handleAction(player, ElectricalFurnaceControl.CYCLE_SPEED_ACTION, direction, 0);
         helper.assertValueEqual(1, menu.field(4), "invalid relative steps must not alter the speed");
      }
      menu.handleAction(player, ElectricalFurnaceControl.CYCLE_SPEED_ACTION, 1, 1);
      menu.handleAction(player, ElectricalFurnaceControl.CYCLE_SPEED_ACTION, -1, -1);
      for (int action : new int[]{1, 16, 31, 33, Integer.MAX_VALUE}) menu.handleAction(player, action, 1, 0);
      helper.assertValueEqual(1, menu.field(4), "reserved payloads and unrelated actions must remain inert");
      // Existing absolute requests retain their historic clamp behavior.
      menu.handleAction(player, ElectricalFurnaceControl.SET_SPEED_ACTION, -99, 0);
      helper.assertValueEqual(0, menu.field(4), "legacy absolute mode clamps below OFF");
      menu.handleAction(player, ElectricalFurnaceControl.SET_SPEED_ACTION, 99, 0);
      helper.assertValueEqual(3, menu.field(4), "legacy absolute mode clamps above HIGH");
      MachineBlockEntity hopper = placeMachineAt(helper, TEST_POS.offset(3, 0, 0), ModBlocks.FACTORY_HOPPER, MachineKind.FACTORY_HOPPER);
      MachineMenu hopperMenu = new MachineMenu(MachineKind.FACTORY_HOPPER, 92, player.getInventory(), hopper, hopper.dataAccessForTests());
      attachTestMenu(helper, player, hopperMenu, TEST_POS.offset(3, 0, 0));
      int hopperRange = hopperMenu.field(0);
      hopperMenu.handleAction(player, ElectricalFurnaceControl.CYCLE_SPEED_ACTION, 1, 0);
      helper.assertValueEqual(hopperRange, hopperMenu.field(0), "electrical rotation must be rejected by another machine menu");
      helper.assertValueEqual(3, menu.field(4), "a different active machine cannot change the electrical speed");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void electrical_speed_requires_an_active_nearby_non_spectator_menu(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.SURVIVAL);
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_ELECTRICAL_FURNACE, MachineKind.SMALL_ELECTRICAL_FURNACE);
      MachineMenu menu = new MachineMenu(MachineKind.SMALL_ELECTRICAL_FURNACE, 93, player.getInventory(), machine, machine.dataAccessForTests());
      attachTestMenu(helper, player, menu, TEST_POS);
      menu.handleAction(null, ElectricalFurnaceControl.CYCLE_SPEED_ACTION, 1, 0);
      player.containerMenu = player.inventoryMenu;
      menu.handleAction(player, ElectricalFurnaceControl.CYCLE_SPEED_ACTION, 1, 0);
      helper.assertValueEqual(1, menu.field(4), "closed/stale menu requests must be inert");
      attachTestMenu(helper, player, menu, TEST_POS);
      player.setPos(machine.getBlockPos().getX() + 32.0, machine.getBlockPos().getY(), machine.getBlockPos().getZ());
      helper.assertTrue(!menu.stillValid(player), "distance rejection fixture must be outside the menu radius");
      menu.handleAction(player, ElectricalFurnaceControl.CYCLE_SPEED_ACTION, 1, 0);
      menu.handleAction(player, ElectricalFurnaceControl.SET_SPEED_ACTION, 3, 0);
      helper.assertValueEqual(1, menu.field(4), "distant players must not alter either speed action");

      var spectator = new net.neoforged.neoforge.common.util.FakePlayer(helper.getLevel(),
         new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "ElectricalDialTest"));
      spectator.gameMode.changeGameModeForPlayer(GameType.SPECTATOR);
      attachTestMenu(helper, spectator, menu, TEST_POS);
      helper.assertTrue(spectator.isSpectator(), "spectator rejection fixture must be a spectator");
      menu.handleAction(spectator, ElectricalFurnaceControl.CYCLE_SPEED_ACTION, 1, 0);
      helper.assertValueEqual(1, menu.field(4), "spectators must not turn the control");
      attachTestMenu(helper, player, menu, TEST_POS);
      machine.setRemoved();
      menu.handleAction(player, ElectricalFurnaceControl.CYCLE_SPEED_ACTION, 1, 0);
      helper.assertValueEqual(1, menu.field(4), "a removed block entity must reject the control");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void electrical_speed_survives_menu_reopen_and_saved_state(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.SURVIVAL);
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_ELECTRICAL_FURNACE, MachineKind.SMALL_ELECTRICAL_FURNACE);
      MachineMenu first = new MachineMenu(MachineKind.SMALL_ELECTRICAL_FURNACE, 94, player.getInventory(), machine, machine.dataAccessForTests());
      attachTestMenu(helper, player, first, TEST_POS);
      first.handleAction(player, ElectricalFurnaceControl.CYCLE_SPEED_ACTION, 1, 0);
      CompoundTag saved = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
      first.removed(player);
      player.containerMenu = player.inventoryMenu;
      MachineMenu reopened = new MachineMenu(MachineKind.SMALL_ELECTRICAL_FURNACE, 95, player.getInventory(), machine, machine.dataAccessForTests());
      attachTestMenu(helper, player, reopened, TEST_POS);
      helper.assertValueEqual(2, reopened.field(4), "reopened menus must expose the selected server detent");
      first.handleAction(player, ElectricalFurnaceControl.CYCLE_SPEED_ACTION, 1, 0);
      helper.assertValueEqual(2, reopened.field(4), "the old menu must stay invalid after opening a new one");
      reopened.handleAction(player, ElectricalFurnaceControl.CYCLE_SPEED_ACTION, 1, 0);
      helper.assertValueEqual(3, reopened.field(4), "a reopened menu must continue from the persisted selection");
      MachineBlockEntity loaded = new MachineBlockEntity(machine.getBlockPos(), machine.getBlockState());
      loaded.loadWithComponents(saved, helper.getLevel().registryAccess());
      helper.assertValueEqual(2, loaded.dataAccessForTests().get(4), "save/load must restore the selected detent");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void machine_logic_fields_ignore_unknown_gui_and_nbt_bits(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      MachineBlockEntity hopper = placeMachine(helper, ModBlocks.FACTORY_HOPPER, MachineKind.FACTORY_HOPPER);
      MachineMenu hopperMenu = new MachineMenu(MachineKind.FACTORY_HOPPER, 5, player.getInventory(), hopper, hopper.dataAccessForTests());
      attachTestMenu(helper, player, hopperMenu, TEST_POS);
      hopperMenu.handleAction(player, 3, -1, 0);
      helper.assertValueEqual(hopperMenu.field(2), 7, "factory hopper GUI logic should discard unknown packet bits");
      CompoundTag hopperSave = hopper.saveWithFullMetadata(helper.getLevel().registryAccess());
      hopperSave.putInt("HopperLogic", -1);
      MachineBlockEntity loadedHopper = new MachineBlockEntity(hopper.getBlockPos(), hopper.getBlockState());
      loadedHopper.loadWithComponents(hopperSave, helper.getLevel().registryAccess());
      helper.assertValueEqual(loadedHopper.dataAccessForTests().get(2), 7, "factory hopper load should discard unknown saved logic bits");
      hopperMenu.removed(player);

      MachineBlockEntity dropper = placeMachineAt(helper, TEST_POS.offset(3, 0, 0), ModBlocks.FACTORY_DROPPER, MachineKind.FACTORY_DROPPER);
      MachineMenu dropperMenu = new MachineMenu(MachineKind.FACTORY_DROPPER, 6, player.getInventory(), dropper, dropper.dataAccessForTests());
      attachTestMenu(helper, player, dropperMenu, TEST_POS.offset(3, 0, 0));
      dropperMenu.handleAction(player, 14, -1, 0);
      helper.assertValueEqual(dropperMenu.field(5), 51, "factory dropper GUI logic should discard unknown packet bits");
      CompoundTag dropperSave = dropper.saveWithFullMetadata(helper.getLevel().registryAccess());
      dropperSave.putInt("DropperLogic", -1);
      MachineBlockEntity loadedDropper = new MachineBlockEntity(dropper.getBlockPos(), dropper.getBlockState());
      loadedDropper.loadWithComponents(dropperSave, helper.getLevel().registryAccess());
      helper.assertValueEqual(loadedDropper.dataAccessForTests().get(5), 51, "factory dropper load should discard unknown saved logic bits");
      dropperMenu.removed(player);

      MachineBlockEntity placer = placeMachineAt(helper, TEST_POS.offset(6, 0, 0), ModBlocks.FACTORY_PLACER, MachineKind.FACTORY_PLACER);
      MachineMenu placerMenu = new MachineMenu(MachineKind.FACTORY_PLACER, 7, player.getInventory(), placer, placer.dataAccessForTests());
      placerMenu.handleAction(player, 20, -1, 0);
      helper.assertValueEqual(placerMenu.field(0), 7, "factory placer GUI logic should discard unknown packet bits");
      CompoundTag placerSave = placer.saveWithFullMetadata(helper.getLevel().registryAccess());
      placerSave.putInt("PlacerLogic", -1);
      MachineBlockEntity loadedPlacer = new MachineBlockEntity(placer.getBlockPos(), placer.getBlockState());
      loadedPlacer.loadWithComponents(placerSave, helper.getLevel().registryAccess());
      helper.assertValueEqual(loadedPlacer.dataAccessForTests().get(0), 7, "factory placer load should discard unknown saved logic bits");
      placerMenu.removed(player);
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void machine_defaulted_saved_fields_ignore_wrong_nbt_types(GameTestHelper helper) {
      MachineBlockEntity hopper = placeMachine(helper, ModBlocks.FACTORY_HOPPER, MachineKind.FACTORY_HOPPER);
      CompoundTag hopperSave = hopper.saveWithFullMetadata(helper.getLevel().registryAccess());
      hopperSave.putString("HopperLogic", "bad");
      MachineBlockEntity loadedHopper = new MachineBlockEntity(hopper.getBlockPos(), hopper.getBlockState());
      loadedHopper.loadWithComponents(hopperSave, helper.getLevel().registryAccess());
      helper.assertValueEqual(loadedHopper.dataAccessForTests().get(2), 3, "factory hopper should use its default logic when saved logic is not numeric");

      MachineBlockEntity dropper = placeMachineAt(helper, TEST_POS.offset(3, 0, 0), ModBlocks.FACTORY_DROPPER, MachineKind.FACTORY_DROPPER);
      CompoundTag dropperSave = dropper.saveWithFullMetadata(helper.getLevel().registryAccess());
      dropperSave.putString("DropperSpeed", "bad");
      dropperSave.putString("DropperCount", "bad");
      dropperSave.putString("DropperLogic", "bad");
      MachineBlockEntity loadedDropper = new MachineBlockEntity(dropper.getBlockPos(), dropper.getBlockState());
      loadedDropper.loadWithComponents(dropperSave, helper.getLevel().registryAccess());
      helper.assertValueEqual(loadedDropper.dataAccessForTests().get(0), 10, "factory dropper should use its default speed when saved speed is not numeric");
      helper.assertValueEqual(loadedDropper.dataAccessForTests().get(4), 1, "factory dropper should use its default stack count when saved count is not numeric");
      helper.assertValueEqual(loadedDropper.dataAccessForTests().get(5), 2, "factory dropper should use its default logic when saved logic is not numeric");

      MachineBlockEntity placer = placeMachineAt(helper, TEST_POS.offset(6, 0, 0), ModBlocks.FACTORY_PLACER, MachineKind.FACTORY_PLACER);
      CompoundTag placerSave = placer.saveWithFullMetadata(helper.getLevel().registryAccess());
      placerSave.putString("PlacerLogic", "bad");
      MachineBlockEntity loadedPlacer = new MachineBlockEntity(placer.getBlockPos(), placer.getBlockState());
      loadedPlacer.loadWithComponents(placerSave, helper.getLevel().registryAccess());
      helper.assertValueEqual(loadedPlacer.dataAccessForTests().get(0), 6, "factory placer should use its default logic when saved logic is not numeric");

      MachineBlockEntity electrical = placeMachineAt(helper, TEST_POS.offset(9, 0, 0), ModBlocks.SMALL_ELECTRICAL_FURNACE, MachineKind.SMALL_ELECTRICAL_FURNACE);
      CompoundTag electricalSave = electrical.saveWithFullMetadata(helper.getLevel().registryAccess());
      electricalSave.putString("ElectricalSpeed", "bad");
      MachineBlockEntity loadedElectrical = new MachineBlockEntity(electrical.getBlockPos(), electrical.getBlockState());
      loadedElectrical.loadWithComponents(electricalSave, helper.getLevel().registryAccess());
      helper.assertValueEqual(loadedElectrical.dataAccessForTests().get(4), 1, "small electrical furnace should use its default speed when saved speed is not numeric");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 120)
   public static void factory_dropper_manual_gui_trigger_drops_configured_stack_size(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.FACTORY_DROPPER, MachineKind.FACTORY_DROPPER);
      MachineMenu menu = new MachineMenu(MachineKind.FACTORY_DROPPER, 4, player.getInventory(), machine, machine.dataAccessForTests());
      attachTestMenu(helper, player, menu, TEST_POS);
      machine.setItem(0, new ItemStack(Items.COBBLESTONE, 5));
      menu.handleAction(player, 12, 3, 0);
      menu.handleAction(player, 16, 1, 0);
      tickMachine(helper, machine, 8);
      helper.assertValueEqual(2, machine.getItem(0).getCount(), "factory dropper manual GUI trigger should eject the configured stack size");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 120)
   public static void factory_dropper_duplicate_filters_do_not_emit_partial_matches(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.FACTORY_DROPPER, MachineKind.FACTORY_DROPPER);
      MachineMenu menu = new MachineMenu(MachineKind.FACTORY_DROPPER, 5, player.getInventory(), machine, machine.dataAccessForTests());
      machine.setItem(0, new ItemStack(Items.DIRT, 6));
      machine.setItem(12, new ItemStack(Items.DIRT, 4));
      machine.setItem(13, new ItemStack(Items.DIRT, 4));
      attachTestMenu(helper, player, menu, TEST_POS);
      menu.handleAction(player, 16, 1, 0);
      tickMachine(helper, machine, 8);
      helper.assertValueEqual(2, machine.getItem(0).getCount(), "factory dropper should leave stock that cannot satisfy a full duplicate filter");
      AABB dropSearch = new AABB(helper.absolutePos(TEST_POS)).inflate(3.0);
      int droppedDirt = helper.getLevel()
         .getEntitiesOfClass(ItemEntity.class, dropSearch, item -> item.getItem().is(Items.DIRT))
         .stream()
         .mapToInt(item -> item.getItem().getCount())
         .sum();
      helper.assertValueEqual(4, droppedDirt, "factory dropper should only eject one full duplicate filter request");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 120)
   public static void factory_placer_manual_gui_trigger_places_next_block(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      helper.setBlock(TEST_POS, Blocks.AIR);
      helper.setBlock(
         TEST_POS,
         (BlockState)((MachineBlocks.DirectionalMachineBlock)ModBlocks.FACTORY_PLACER.get()).defaultBlockState().setValue(MachineBlocks.FACING, Direction.EAST)
      );
      BlockEntity blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      helper.assertTrue(blockEntity instanceof MachineBlockEntity, "factory placer should create a machine block entity");
      MachineBlockEntity machine = (MachineBlockEntity)blockEntity;
      MachineMenu menu = new MachineMenu(MachineKind.FACTORY_PLACER, 5, player.getInventory(), machine, machine.dataAccessForTests());
      machine.setItem(0, new ItemStack(Items.DIRT));
      menu.handleAction(player, 21, 1, 0);
      tickMachine(helper, machine, 12);
      helper.assertTrue(
         helper.getBlockState(TEST_POS.east()).is(Blocks.DIRT), "factory placer manual GUI trigger should place the next block in front of the machine"
      );
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 120)
   public static void factory_placer_accepts_and_plants_crop_seeds(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      BlockPos placerPos = new BlockPos(1, 2, 1);
      BlockPos cropPos = placerPos.east();
      helper.setBlock(cropPos.below(), Blocks.FARMLAND);
      helper.setBlock(cropPos, Blocks.AIR);
      helper.setBlock(cropPos.above(), Blocks.GLOWSTONE);
      helper.setBlock(
         placerPos,
         (BlockState)((MachineBlocks.DirectionalMachineBlock)ModBlocks.FACTORY_PLACER.get()).defaultBlockState().setValue(MachineBlocks.FACING, Direction.EAST)
      );
      BlockEntity blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(placerPos));
      helper.assertTrue(blockEntity instanceof MachineBlockEntity, "factory placer should create a machine block entity");
      MachineBlockEntity machine = (MachineBlockEntity)blockEntity;
      IItemHandler handler = machine.itemHandler(Direction.UP);
      helper.assertTrue(handler != null, "factory placer should expose an item handler capability");
      ItemStack rejected = handler.insertItem(0, new ItemStack(Items.WHEAT_SEEDS), false);
      helper.assertTrue(rejected.isEmpty(), "factory placer should accept crop seeds advertised by its help text");
      MachineMenu menu = new MachineMenu(MachineKind.FACTORY_PLACER, 6, player.getInventory(), machine, machine.dataAccessForTests());
      menu.handleAction(player, 21, 1, 0);
      tickMachine(helper, machine, 12);
      helper.assertTrue(helper.getBlockState(cropPos).is(Blocks.WHEAT), "factory placer manual GUI trigger should plant wheat seeds above farmland");
      helper.assertTrue(machine.getItem(0).isEmpty(), "factory placer should consume one planted seed");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 120)
   public static void factory_placer_does_not_force_place_unsupported_block_items(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      BlockPos placerPos = new BlockPos(1, 2, 1);
      BlockPos targetPos = placerPos.east();
      helper.setBlock(targetPos, Blocks.AIR);
      helper.setBlock(targetPos.below(), Blocks.AIR);
      helper.setBlock(
         placerPos,
         (BlockState)((MachineBlocks.DirectionalMachineBlock)ModBlocks.FACTORY_PLACER.get()).defaultBlockState().setValue(MachineBlocks.FACING, Direction.EAST)
      );
      BlockEntity blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(placerPos));
      helper.assertTrue(blockEntity instanceof MachineBlockEntity, "factory placer should create a machine block entity");
      MachineBlockEntity machine = (MachineBlockEntity)blockEntity;
      machine.setItem(0, new ItemStack(Items.SUGAR_CANE));
      MachineMenu menu = new MachineMenu(MachineKind.FACTORY_PLACER, 7, player.getInventory(), machine, machine.dataAccessForTests());
      menu.handleAction(player, 21, 1, 0);
      tickMachine(helper, machine, 12);
      helper.assertTrue(helper.getBlockState(targetPos).isAir(), "factory placer should not force-place unsupported sugar cane in mid-air");
      helper.assertTrue(machine.getItem(0).isEmpty(), "manual failed placement should eject the unsupported block item");
      AABB dropSearch = new AABB(helper.absolutePos(placerPos)).inflate(3.0);
      boolean sugarCaneDropFound = helper.getLevel()
         .getEntitiesOfClass(ItemEntity.class, dropSearch, item -> item.getItem().is(Items.SUGAR_CANE))
         .stream()
         .anyMatch(item -> item.getItem().getCount() == 1);
      helper.assertTrue(sugarCaneDropFound, "factory placer should spawn the unsupported block item as an item entity");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 120)
   public static void factory_placer_manual_trigger_spits_blocked_stock(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      helper.setBlock(TEST_POS.east(), Blocks.STONE);
      helper.setBlock(
         TEST_POS,
         (BlockState)((MachineBlocks.DirectionalMachineBlock)ModBlocks.FACTORY_PLACER.get()).defaultBlockState().setValue(MachineBlocks.FACING, Direction.EAST)
      );
      BlockEntity blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      helper.assertTrue(blockEntity instanceof MachineBlockEntity, "factory placer should create a machine block entity");
      MachineBlockEntity machine = (MachineBlockEntity)blockEntity;
      machine.setItem(0, new ItemStack(Items.DIRT));
      MachineMenu menu = new MachineMenu(MachineKind.FACTORY_PLACER, 7, player.getInventory(), machine, machine.dataAccessForTests());
      menu.handleAction(player, 21, 1, 0);
      tickMachine(helper, machine, 12);
      helper.assertTrue(machine.getItem(0).isEmpty(), "factory placer manual trigger should eject one blocked stock item");
      helper.assertTrue(helper.getBlockState(TEST_POS.east()).is(Blocks.STONE), "factory placer should not replace an occupied target position");
      AABB dropSearch = new AABB(helper.absolutePos(TEST_POS)).inflate(3.0);
      boolean dirtDropFound = helper.getLevel()
         .getEntitiesOfClass(ItemEntity.class, dropSearch, item -> item.getItem().is(Items.DIRT))
         .stream()
         .anyMatch(item -> item.getItem().getCount() == 1);
      helper.assertTrue(dirtDropFound, "factory placer should spawn the blocked stock item as an item entity");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 120)
   public static void factory_placer_spit_out_updates_adjacent_comparator(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      BlockPos comparatorPos = TEST_POS.east();
      BlockPos targetPos = TEST_POS.north();
      helper.setBlock(comparatorPos.below(), Blocks.STONE);
      helper.setBlock(targetPos, Blocks.STONE);
      helper.setBlock(
         TEST_POS,
         (BlockState)((MachineBlocks.DirectionalMachineBlock)ModBlocks.FACTORY_PLACER.get()).defaultBlockState().setValue(MachineBlocks.FACING, Direction.NORTH)
      );
      BlockEntity blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      helper.assertTrue(blockEntity instanceof MachineBlockEntity, "factory placer should create a machine block entity");
      MachineBlockEntity machine = (MachineBlockEntity)blockEntity;
      machine.setItem(0, new ItemStack(Items.DIRT));
      helper.setBlock(comparatorPos, (BlockState)Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.WEST));
      helper.getLevel().updateNeighbourForOutputSignal(helper.absolutePos(TEST_POS), helper.getBlockState(TEST_POS).getBlock());
      BlockEntity comparatorEntity = helper.getLevel().getBlockEntity(helper.absolutePos(comparatorPos));
      helper.assertTrue(comparatorEntity instanceof ComparatorBlockEntity, "factory placer comparator test should keep its block entity");
      helper.runAfterDelay(4L, () -> {
         helper.assertTrue(
            ((ComparatorBlockEntity)comparatorEntity).getOutputSignal() > 0, "stocked factory placer should prime the adjacent comparator"
         );
         MachineMenu menu = new MachineMenu(MachineKind.FACTORY_PLACER, 7, player.getInventory(), machine, machine.dataAccessForTests());
         menu.handleAction(player, 21, 1, 0);
         tickMachine(helper, machine, 12);
         helper.assertTrue(machine.getItem(0).isEmpty(), "blocked manual factory placer trigger should spit out its stocked block");
         helper.runAfterDelay(4L, () -> {
            helper.assertValueEqual(
               0,
               ((ComparatorBlockEntity)comparatorEntity).getOutputSignal(),
               "factory placer spit-out should refresh adjacent comparator output"
            );
            helper.succeed();
         });
      });
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void machines_expose_modded_item_handler_capability(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.FACTORY_HOPPER, MachineKind.FACTORY_HOPPER);
      IItemHandler handler = (IItemHandler)helper.getLevel().getCapability(ItemHandler.BLOCK, helper.absolutePos(TEST_POS), Direction.UP);
      helper.assertTrue(handler != null, "factory hopper should expose an item handler capability for modded automation");
      helper.assertValueEqual(18, handler.getSlots(), "factory hopper item capability should expose visible machine slots");
      ItemStack remainder = handler.insertItem(0, new ItemStack(Items.COBBLESTONE, 6), false);
      helper.assertTrue(remainder.isEmpty(), "factory hopper item capability should accept valid inventory input");
      helper.assertValueEqual(6, machine.getItem(0).getCount(), "factory hopper capability insert should update machine inventory");
      ItemStack limitedRemainder = handler.insertItem(1, new ItemStack(Items.SNOWBALL, 32), false);
      helper.assertValueEqual(16, machine.getItem(1).getCount(), "factory hopper capability insert should respect item max stack size");
      helper.assertValueEqual(16, limitedRemainder.getCount(), "factory hopper capability insert should return overflow above item max stack size");
      MachineBlockEntity dropper = placeMachine(helper, ModBlocks.FACTORY_DROPPER, MachineKind.FACTORY_DROPPER);
      IItemHandler dropperHandler = dropper.itemHandler(Direction.UP);
      helper.assertTrue(dropperHandler != null, "factory dropper should expose an item handler capability");
      ItemStack dropperInputAccepted = dropperHandler.insertItem(0, new ItemStack(Items.COBBLESTONE), false);
      helper.assertTrue(dropperInputAccepted.isEmpty(), "factory dropper automation should accept normal input slots");
      ItemStack dropperFilterBlocked = dropperHandler.insertItem(12, new ItemStack(Items.DIRT), false);
      helper.assertValueEqual(1, dropperFilterBlocked.getCount(), "factory dropper filter slots should reject automation inserts");
      helper.assertTrue(dropper.getItem(12).isEmpty(), "factory dropper filter slot should remain empty after rejected automation insert");
      dropper.setItem(12, new ItemStack(Items.DIRT));
      helper.assertTrue(dropperHandler.getStackInSlot(12).isEmpty(), "factory dropper filter slots should be hidden from automation reads");
      helper.assertTrue(dropperHandler.extractItem(12, 1, false).isEmpty(), "factory dropper filter slots should reject automation extraction");
      helper.assertTrue(dropper.getItem(12).is(Items.DIRT), "factory dropper filter slot should keep its manually configured item");
      MachineBlockEntity furnace = placeMachine(helper, ModBlocks.SMALL_LAB_FURNACE, MachineKind.SMALL_LAB_FURNACE);
      IItemHandler furnaceHandler = (IItemHandler)helper.getLevel().getCapability(ItemHandler.BLOCK, helper.absolutePos(TEST_POS), Direction.UP);
      helper.assertTrue(furnaceHandler != null, "small lab furnace should expose an item handler capability");
      ItemStack blocked = furnaceHandler.insertItem(2, new ItemStack(Items.COBBLESTONE), false);
      helper.assertValueEqual(1, blocked.getCount(), "small lab furnace item capability should reject insertion into output slot");
      MachineBlockEntity electricalFurnace = placeMachine(helper, ModBlocks.SMALL_ELECTRICAL_FURNACE, MachineKind.SMALL_ELECTRICAL_FURNACE);
      IItemHandler electricalHandler = electricalFurnace.itemHandler(Direction.UP);
      helper.assertTrue(electricalHandler != null, "small electrical furnace should expose an item handler capability");
      ItemStack auxJunkBlocked = electricalHandler.insertItem(1, new ItemStack(Items.COBBLESTONE), false);
      helper.assertValueEqual(1, auxJunkBlocked.getCount(), "small electrical furnace aux slot should reject non-Hopper automation inserts");
      helper.assertTrue(electricalFurnace.getItem(1).isEmpty(), "small electrical furnace aux slot should stay empty after rejected insert");
      ItemStack auxHopperAccepted = electricalHandler.insertItem(1, new ItemStack(Items.HOPPER), false);
      helper.assertTrue(auxHopperAccepted.isEmpty(), "small electrical furnace aux slot should accept a Hopper feeder");
      helper.assertTrue(electricalFurnace.getItem(1).is(Items.HOPPER), "small electrical furnace aux slot should store the accepted Hopper feeder");
      electricalFurnace.setItem(0, new ItemStack(Items.RAW_IRON));
      electricalFurnace.setItem(3, new ItemStack(Items.RAW_COPPER));
      electricalFurnace.setItem(4, new ItemStack(Items.RAW_GOLD));
      electricalFurnace.setItem(2, new ItemStack(Items.IRON_INGOT));
      electricalFurnace.setItem(5, new ItemStack(Items.COPPER_INGOT));
      helper.assertTrue(electricalHandler.extractItem(0, 1, false).isEmpty(), "small electrical furnace automation should not extract from active input slot");
      helper.assertTrue(electricalHandler.extractItem(1, 1, false).isEmpty(), "small electrical furnace automation should not extract from aux slot");
      helper.assertTrue(electricalHandler.extractItem(3, 1, false).isEmpty(), "small electrical furnace automation should not extract from input FIFO slot");
      helper.assertTrue(electricalHandler.extractItem(4, 1, false).isEmpty(), "small electrical furnace automation should not extract from input FIFO slot");
      helper.assertTrue(electricalFurnace.getItem(0).is(Items.RAW_IRON), "small electrical furnace input should remain after automation extraction attempt");
      helper.assertTrue(electricalFurnace.getItem(3).is(Items.RAW_COPPER), "small electrical furnace input FIFO should remain after automation extraction attempt");
      helper.assertTrue(electricalFurnace.getItem(4).is(Items.RAW_GOLD), "small electrical furnace input FIFO should remain after automation extraction attempt");
      ItemStack extractedElectricalOutput = electricalHandler.extractItem(2, 1, false);
      ItemStack extractedElectricalOutputFifo = electricalHandler.extractItem(5, 1, false);
      helper.assertTrue(extractedElectricalOutput.is(Items.IRON_INGOT), "small electrical furnace automation should extract from output slot");
      helper.assertTrue(extractedElectricalOutputFifo.is(Items.COPPER_INGOT), "small electrical furnace automation should extract from output FIFO slot");
      MachineBlockEntity mineralSmelter = placeMachine(helper, ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER);
      IItemHandler mineralSmelterHandler = mineralSmelter.itemHandler(thermalRear(mineralSmelter));
      helper.assertTrue(mineralSmelterHandler != null, "small mineral smelter should expose an item handler capability");
      ItemStack mineralBlocked = mineralSmelterHandler.insertItem(2, new ItemStack(Items.COBBLESTONE), false);
      helper.assertValueEqual(1, mineralBlocked.getCount(), "layout output slots should reject automated insertion");
      helper.assertTrue(mineralSmelter.getItem(2).isEmpty(), "small mineral smelter output slot should remain empty after rejected insert");
      ItemStack mineralHeatBlocked = mineralSmelterHandler.insertItem(1, new ItemStack(Items.COBBLESTONE), false);
      helper.assertValueEqual(1, mineralHeatBlocked.getCount(), "small mineral smelter heat slot should reject automated mineral insertion");
      helper.assertTrue(mineralSmelter.getItem(1).isEmpty(), "small mineral smelter heat slot should remain empty after rejected insert");
      MachineBlockEntity freezer = placeMachine(helper, ModBlocks.SMALL_FREEZER, MachineKind.SMALL_FREEZER);
      IItemHandler freezerHandler = freezer.itemHandler(thermalRear(freezer));
      helper.assertTrue(freezerHandler != null, "small freezer should expose an item handler capability");
      ItemStack coldSlotBlocked = freezerHandler.insertItem(1, new ItemStack(Items.ICE), false);
      helper.assertValueEqual(1, coldSlotBlocked.getCount(), "small freezer cold slot should reject automated input insertion");
      helper.assertTrue(freezer.getItem(1).isEmpty(), "small freezer cold slot should remain empty after rejected insert");
      MachineBlockEntity placer = placeMachine(helper, ModBlocks.FACTORY_PLACER, MachineKind.FACTORY_PLACER);
      IItemHandler placerHandler = placer.itemHandler(Direction.UP);
      helper.assertTrue(placerHandler != null, "factory placer should expose an item handler capability");
      ItemStack placerNonBlockBlocked = placerHandler.insertItem(0, new ItemStack(Items.APPLE), false);
      helper.assertValueEqual(1, placerNonBlockBlocked.getCount(), "factory placer block slot should reject non-block automation inserts");
      helper.assertTrue(placer.getItem(0).isEmpty(), "factory placer block slot should stay empty after rejected insert");
      ItemStack placerBlockAccepted = placerHandler.insertItem(0, new ItemStack(Items.DIRT), false);
      helper.assertTrue(placerBlockAccepted.isEmpty(), "factory placer block slot should accept block items");
      helper.assertTrue(placer.getItem(0).is(Items.DIRT), "factory placer block slot should store accepted blocks");
      MachineBlockEntity fluidBarrel = placeMachine(helper, ModBlocks.FLUID_BARREL, MachineKind.FLUID_BARREL);
      IItemHandler fluidBarrelHandler = fluidBarrel.itemHandler(Direction.UP);
      helper.assertTrue(fluidBarrelHandler != null, "fluid barrel should expose an item handler capability");
      ItemStack fluidInputBlocked = fluidBarrelHandler.insertItem(0, new ItemStack(Items.COBBLESTONE), false);
      helper.assertValueEqual(1, fluidInputBlocked.getCount(), "fluid barrel empty-bucket slot should reject non-bucket automation inserts");
      helper.assertTrue(fluidBarrel.getItem(0).isEmpty(), "fluid barrel empty-bucket slot should stay empty after rejected insert");
      ItemStack emptyBucketAccepted = fluidBarrelHandler.insertItem(0, new ItemStack(Items.BUCKET), false);
      helper.assertTrue(emptyBucketAccepted.isEmpty(), "fluid barrel empty-bucket slot should accept empty buckets");
      helper.assertTrue(fluidBarrel.getItem(0).is(Items.BUCKET), "fluid barrel empty-bucket slot should store accepted buckets");
      ItemStack filledSlotBlocked = fluidBarrelHandler.insertItem(1, new ItemStack(Items.COBBLESTONE), false);
      helper.assertValueEqual(1, filledSlotBlocked.getCount(), "filled bucket result slot should reject automated insertion");
      helper.assertTrue(fluidBarrel.getItem(1).isEmpty(), "fluid barrel filled bucket slot should remain empty after rejected insert");
      MachineBlockEntity milkingMachine = placeMachine(helper, ModBlocks.SMALL_MILKING_MACHINE, MachineKind.SMALL_MILKING_MACHINE);
      IItemHandler milkingHandler = milkingMachine.itemHandler(Direction.UP);
      helper.assertTrue(milkingHandler != null, "small milking machine should expose an item handler capability");
      ItemStack milkInputBlocked = milkingHandler.insertItem(0, new ItemStack(Items.COBBLESTONE), false);
      helper.assertValueEqual(1, milkInputBlocked.getCount(), "small milking machine bucket input slot should reject non-bucket automation inserts");
      helper.assertTrue(milkingMachine.getItem(0).isEmpty(), "small milking machine bucket input slot should stay empty after rejected insert");
      ItemStack bucketAccepted = milkingHandler.insertItem(0, new ItemStack(Items.BUCKET), false);
      helper.assertTrue(bucketAccepted.isEmpty(), "small milking machine bucket input slot should accept empty buckets");
      helper.assertTrue(milkingMachine.getItem(0).is(Items.BUCKET), "small milking machine bucket input slot should store accepted buckets");
      ItemStack milkSlotBlocked = milkingHandler.insertItem(1, new ItemStack(Items.COBBLESTONE), false);
      helper.assertValueEqual(1, milkSlotBlocked.getCount(), "milk result slot should reject automated insertion");
      helper.assertTrue(milkingMachine.getItem(1).isEmpty(), "small milking machine milk result slot should remain empty after rejected insert");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 220)
   public static void small_milking_machine_outputs_milk_bucket_to_result_slot(GameTestHelper helper) {
      helper.setBlock(TEST_POS, Blocks.AIR);
      helper.setBlock(
         TEST_POS,
         (BlockState)((MachineBlocks.MilkingMachineBlock)ModBlocks.SMALL_MILKING_MACHINE.get())
            .defaultBlockState()
            .setValue(MachineBlocks.HORIZONTAL_FACING, Direction.EAST)
      );
      BlockEntity blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      helper.assertTrue(blockEntity instanceof MachineBlockEntity, "small milking machine should create a machine block entity");
      MachineBlockEntity machine = (MachineBlockEntity)blockEntity;
      machine.setItem(0, new ItemStack(Items.BUCKET));
      helper.spawn(EntityType.COW, TEST_POS.east());
      helper.succeedWhen(() -> {
         tickMachine(helper, machine, 20);
         helper.assertTrue(machine.getItem(0).isEmpty(), "small milking machine should consume one empty bucket from the input slot");
         helper.assertTrue(machine.getItem(1).is(Items.MILK_BUCKET), "small milking machine should place the milk bucket in the milk result slot");
      });
   }

   @GameTest(template = "empty", timeoutTicks = 180)
   public static void small_milking_machine_bucket_output_is_not_blocked_by_full_tank(GameTestHelper helper) {
      helper.assertTrue(NeoForgeMod.MILK.isBound(), "NeoForge milk fluid should be enabled for milking machine tests");
      helper.setBlock(TEST_POS, Blocks.AIR);
      helper.setBlock(
         TEST_POS,
         (BlockState)((MachineBlocks.MilkingMachineBlock)ModBlocks.SMALL_MILKING_MACHINE.get())
            .defaultBlockState()
            .setValue(MachineBlocks.HORIZONTAL_FACING, Direction.EAST)
      );
      BlockEntity fullTankEntity = helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      helper.assertTrue(fullTankEntity instanceof MachineBlockEntity, "small milking machine should create a machine block entity");
      MachineBlockEntity fullTankMachine = (MachineBlockEntity)fullTankEntity;
      IFluidHandler fullTankHandler = fullTankMachine.fluidHandler(Direction.UP);
      helper.assertTrue(fullTankHandler != null, "small milking machine should expose a fluid handler");
      helper.assertValueEqual(
         4000, fullTankHandler.fill(new FluidStack(NeoForgeMod.MILK.value(), 4000), FluidAction.EXECUTE), "test setup should fill the milk tank"
      );
      fullTankMachine.setItem(0, new ItemStack(Items.BUCKET));
      helper.spawn(EntityType.COW, TEST_POS.east());
      tickMachine(helper, fullTankMachine, 120);
      helper.assertTrue(fullTankMachine.getItem(1).is(Items.MILK_BUCKET), "full tank should not block direct bucket milking");
      helper.assertValueEqual(4000, fullTankHandler.getFluidInTank(0).getAmount(), "bucket milking should not overflow or drain the full tank");

      BlockPos blockedPos = TEST_POS.offset(5, 0, 0);
      helper.setBlock(blockedPos, Blocks.AIR);
      helper.setBlock(
         blockedPos,
         (BlockState)((MachineBlocks.MilkingMachineBlock)ModBlocks.SMALL_MILKING_MACHINE.get())
            .defaultBlockState()
            .setValue(MachineBlocks.HORIZONTAL_FACING, Direction.EAST)
      );
      BlockEntity blockedTankEntity = helper.getLevel().getBlockEntity(helper.absolutePos(blockedPos));
      helper.assertTrue(blockedTankEntity instanceof MachineBlockEntity, "small milking machine should create a second machine block entity");
      MachineBlockEntity blockedTankMachine = (MachineBlockEntity)blockedTankEntity;
      IFluidHandler blockedTankHandler = blockedTankMachine.fluidHandler(Direction.UP);
      helper.assertTrue(blockedTankHandler != null, "second small milking machine should expose a fluid handler");
      helper.assertValueEqual(
         3500,
         blockedTankHandler.fill(new FluidStack(NeoForgeMod.MILK.value(), 3500), FluidAction.EXECUTE),
         "test setup should leave less than one bucket of tank space"
      );
      helper.spawn(EntityType.COW, blockedPos.east());
      tickMachine(helper, blockedTankMachine, 120);
      helper.assertValueEqual(3500, blockedTankHandler.getFluidInTank(0).getAmount(), "blocked tank should not accept a partial milk cycle");
      helper.assertTrue(
         !(Boolean)helper.getBlockState(blockedPos).getValue(MachineBlocks.ACTIVE),
         "milking machine should not show active when no bucket or tank output can accept milk"
      );
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 220)
   public static void small_milking_machine_automates_buckets_with_back_and_bottom_inventories(GameTestHelper helper) {
      helper.setBlock(TEST_POS, Blocks.AIR);
      helper.setBlock(TEST_POS.west(), Blocks.CHEST.defaultBlockState());
      helper.setBlock(TEST_POS.below(), Blocks.CHEST.defaultBlockState());
      helper.setBlock(
         TEST_POS,
         (BlockState)((MachineBlocks.MilkingMachineBlock)ModBlocks.SMALL_MILKING_MACHINE.get())
            .defaultBlockState()
            .setValue(MachineBlocks.HORIZONTAL_FACING, Direction.EAST)
      );
      BlockEntity blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      BlockEntity inputEntity = helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS.west()));
      BlockEntity outputEntity = helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS.below()));
      helper.assertTrue(blockEntity instanceof MachineBlockEntity, "small milking machine should create a machine block entity");
      helper.assertTrue(inputEntity instanceof Container, "back chest should expose empty buckets to the milking machine");
      helper.assertTrue(outputEntity instanceof Container, "bottom chest should accept filled milk buckets from the milking machine");
      MachineBlockEntity machine = (MachineBlockEntity)blockEntity;
      Container input = (Container)inputEntity;
      Container output = (Container)outputEntity;
      input.setItem(0, new ItemStack(Items.BUCKET));
      helper.spawn(EntityType.COW, TEST_POS.east());
      helper.succeedWhen(() -> {
         tickMachine(helper, machine, 20);
         helper.assertTrue(input.getItem(0).isEmpty(), "small milking machine should pull an empty bucket from the back inventory");
         helper.assertTrue(machine.getItem(0).isEmpty(), "small milking machine should consume the pulled empty bucket while milking");
         helper.assertTrue(machine.getItem(1).isEmpty(), "small milking machine should push the filled milk bucket out of its result slot");
         helper.assertTrue(output.getItem(0).is(Items.MILK_BUCKET), "small milking machine should insert filled milk buckets into the bottom inventory");
      });
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void small_milking_machine_exposes_milk_fluid_to_pipes(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.SURVIVAL);
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_MILKING_MACHINE, MachineKind.SMALL_MILKING_MACHINE);
      IFluidHandler fluidHandler = machine.fluidHandler(Direction.DOWN);
      helper.assertTrue(fluidHandler != null, "small milking machine should expose a fluid handler");
      helper.assertTrue(NeoForgeMod.MILK.isBound(), "NeoForge milk fluid should be enabled for milking machine pipe output");
      player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MILK_BUCKET));
      boolean handled = machine.handleItemUse(player.getItemInHand(InteractionHand.MAIN_HAND), player, InteractionHand.MAIN_HAND);
      helper.assertTrue(handled, "small milking machine should accept a milk bucket into its internal tank");
      helper.assertTrue(fluidHandler.getFluidInTank(0).is(NeoForgeMod.MILK.value()), "small milking machine fluid handler should expose stored milk");
      helper.assertValueEqual(1000, fluidHandler.getFluidInTank(0).getAmount(), "small milking machine should store one bucket of milk");
      FluidStack drained = fluidHandler.drain(250, FluidAction.EXECUTE);
      helper.assertTrue(drained.is(NeoForgeMod.MILK.value()), "small milking machine fluid handler should drain milk");
      helper.assertValueEqual(250, drained.getAmount(), "small milking machine fluid handler should drain the requested milk amount");
      helper.assertValueEqual(750, fluidHandler.getFluidInTank(0).getAmount(), "small milking machine should keep remaining milk after fluid drain");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 100)
   public static void small_milking_machine_pushes_milk_fluid_to_tank_below(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.SURVIVAL);
      MachineBlockEntity tank = placeMachineAt(helper, TEST_POS.below(), ModBlocks.FLUID_BARREL, MachineKind.FLUID_BARREL);
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_MILKING_MACHINE, MachineKind.SMALL_MILKING_MACHINE);
      IFluidHandler tankHandler = tank.fluidHandler(Direction.UP);
      IFluidHandler machineHandler = machine.fluidHandler(Direction.DOWN);
      helper.assertTrue(tankHandler != null, "fluid barrel below milking machine should expose a fluid handler");
      helper.assertTrue(machineHandler != null, "small milking machine should expose a fluid handler");
      player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MILK_BUCKET));
      helper.assertTrue(
         machine.handleItemUse(player.getItemInHand(InteractionHand.MAIN_HAND), player, InteractionHand.MAIN_HAND),
         "small milking machine should accept milk before pushing to the tank below"
      );
      tickMachine(helper, machine, 20);
      helper.assertTrue(tankHandler.getFluidInTank(0).is(NeoForgeMod.MILK.value()), "tank below should receive milk fluid from the milking machine");
      helper.assertValueEqual(250, tankHandler.getFluidInTank(0).getAmount(), "milking machine should push one fluid transfer interval downward");
      helper.assertValueEqual(750, machineHandler.getFluidInTank(0).getAmount(), "milking machine should keep remaining milk after downward transfer");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void specialized_fluid_machines_reject_wrong_fluid_types(GameTestHelper helper) {
      helper.assertTrue(NeoForgeMod.MILK.isBound(), "NeoForge milk fluid should be enabled for fluid validation");
      MachineBlockEntity milkingMachine = placeMachineAt(helper, TEST_POS, ModBlocks.SMALL_MILKING_MACHINE, MachineKind.SMALL_MILKING_MACHINE);
      IFluidHandler milkingHandler = milkingMachine.fluidHandler(Direction.UP);
      helper.assertTrue(milkingHandler != null, "small milking machine should expose a fluid handler");
      helper.assertTrue(!milkingMachine.canPreviewItemUse(new ItemStack(Items.WATER_BUCKET)), "small milking machine should not preview water insertion");
      helper.assertTrue(!milkingMachine.canPreviewItemUse(new ItemStack(Items.LAVA_BUCKET)), "small milking machine should not preview lava insertion");
      helper.assertTrue(milkingMachine.canPreviewItemUse(new ItemStack(Items.MILK_BUCKET)), "small milking machine should preview milk insertion");
      helper.assertValueEqual(0, milkingHandler.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE), "small milking machine should reject water pipes");
      helper.assertValueEqual(0, milkingHandler.fill(new FluidStack(Fluids.LAVA, 1000), FluidAction.EXECUTE), "small milking machine should reject lava pipes");
      helper.assertValueEqual(
         1000,
         milkingHandler.fill(new FluidStack(NeoForgeMod.MILK.value(), 1000), FluidAction.EXECUTE),
         "small milking machine should accept milk pipes"
      );
      MachineBlockEntity mineralSmelter = placeMachineAt(
         helper, TEST_POS.offset(3, 0, 0), ModBlocks.SMALL_MINERAL_SMELTER, MachineKind.SMALL_MINERAL_SMELTER
      );
      IFluidHandler mineralHandler = mineralSmelter.fluidHandler(thermalRear(mineralSmelter));
      helper.assertTrue(mineralHandler != null, "small mineral smelter should expose a fluid handler");
      helper.assertTrue(!mineralSmelter.canPreviewItemUse(new ItemStack(Items.WATER_BUCKET)), "small mineral smelter should not preview water insertion");
      helper.assertTrue(mineralSmelter.canPreviewItemUse(new ItemStack(Items.LAVA_BUCKET)), "small mineral smelter should preview lava insertion");
      helper.assertValueEqual(0, mineralHandler.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE), "small mineral smelter should reject water pipes");
      helper.assertValueEqual(
         0,
         mineralHandler.fill(new FluidStack(NeoForgeMod.MILK.value(), 1000), FluidAction.EXECUTE),
         "small mineral smelter should reject milk pipes"
      );
      helper.assertValueEqual(1000, mineralHandler.fill(new FluidStack(Fluids.LAVA, 1000), FluidAction.EXECUTE), "small mineral smelter should accept lava pipes");
      MachineBlockEntity accumulator = placeMachineAt(
         helper, TEST_POS.offset(6, 0, 0), ModBlocks.PASSIVE_FLUID_ACCUMULATOR, MachineKind.PASSIVE_FLUID_ACCUMULATOR
      );
      IFluidHandler accumulatorHandler = accumulator.fluidHandler(Direction.UP);
      helper.assertTrue(accumulatorHandler != null, "passive fluid accumulator should expose a fluid handler");
      helper.assertValueEqual(0, accumulatorHandler.fill(new FluidStack(Fluids.LAVA, 1000), FluidAction.EXECUTE), "passive fluid accumulator should reject lava pipes");
      helper.assertValueEqual(
         0,
         accumulatorHandler.fill(new FluidStack(NeoForgeMod.MILK.value(), 1000), FluidAction.EXECUTE),
         "passive fluid accumulator should reject milk pipes"
      );
      helper.assertValueEqual(1000, accumulatorHandler.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE), "passive fluid accumulator should accept water pipes");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void fluid_machine_menus_report_internal_tank_capacity(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      MachineBlockEntity barrel = placeMachine(helper, ModBlocks.FLUID_BARREL, MachineKind.FLUID_BARREL);
      MachineMenu barrelMenu = new MachineMenu(MachineKind.FLUID_BARREL, 1, player.getInventory(), barrel, barrel.dataAccessForTests());
      barrel.dataAccessForTests().set(2, 1000);
      helper.assertValueEqual(1000, barrelMenu.fluidAmount(), "fluid barrel menu should report synced tank amount");
      helper.assertValueEqual(32000, barrelMenu.fluidCapacity(), "fluid barrel menu should expose its full tank capacity");
      barrelMenu.removed(player);
      MachineBlockEntity funnel = placeMachineAt(helper, TEST_POS.offset(3, 0, 0), ModBlocks.SMALL_FLUID_FUNNEL, MachineKind.SMALL_FLUID_FUNNEL);
      MachineMenu funnelMenu = new MachineMenu(MachineKind.SMALL_FLUID_FUNNEL, 2, player.getInventory(), funnel, funnel.dataAccessForTests());
      funnel.dataAccessForTests().set(2, 1000);
      helper.assertValueEqual(1000, funnelMenu.fluidAmount(), "small fluid funnel menu should report synced tank amount");
      helper.assertValueEqual(3000, funnelMenu.fluidCapacity(), "small fluid funnel menu should expose its three-bucket capacity");
      funnelMenu.removed(player);
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void fluid_barrel_fills_bucket_from_gui_slot(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.FLUID_BARREL, MachineKind.FLUID_BARREL);
      IFluidHandler fluidHandler = machine.fluidHandler(Direction.UP);
      helper.assertTrue(fluidHandler != null, "fluid barrel should expose a fluid handler");
      helper.assertValueEqual(
         1000,
         fluidHandler.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE),
         "fluid barrel should accept one bucket of water before filling a bucket item"
      );
      machine.setItem(0, new ItemStack(Items.BUCKET));
      tickMachine(helper, machine, 1);
      helper.assertTrue(machine.getItem(0).isEmpty(), "fluid barrel should consume the empty bucket from slot 0");
      helper.assertTrue(machine.getItem(1).is(Items.WATER_BUCKET), "fluid barrel should place the filled water bucket in result slot 1");
      helper.assertValueEqual(0, fluidHandler.getFluidInTank(0).getAmount(), "fluid barrel should drain one bucket from its internal tank");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void fluid_barrel_creative_direct_empty_bucket_receives_filled_bucket(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.FLUID_BARREL, MachineKind.FLUID_BARREL);
      IFluidHandler fluidHandler = machine.fluidHandler(Direction.UP);
      helper.assertTrue(fluidHandler != null, "fluid barrel should expose a fluid handler");
      helper.assertValueEqual(
         1000,
         fluidHandler.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE),
         "fluid barrel should accept one bucket of water before direct bucket use"
      );
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      player.getAbilities().instabuild = true;
      player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
      boolean handled = machine.handleItemUse(player.getItemInHand(InteractionHand.MAIN_HAND), player, InteractionHand.MAIN_HAND);
      helper.assertTrue(handled, "creative empty bucket use should fill a bucket from the fluid barrel");
      helper.assertTrue(player.getItemInHand(InteractionHand.MAIN_HAND).is(Items.BUCKET), "creative empty bucket use should keep the held empty bucket");
      helper.assertValueEqual(
         1,
         countItem(player.getInventory(), Items.WATER_BUCKET),
         "creative empty bucket use should give the filled water bucket instead of deleting the drained fluid"
      );
      helper.assertValueEqual(0, fluidHandler.getFluidInTank(0).getAmount(), "creative empty bucket use should drain one bucket from the internal tank");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void direct_filled_bucket_use_updates_fluid_block_state(GameTestHelper helper) {
      helper.assertTrue(NeoForgeMod.MILK.isBound(), "NeoForge milk fluid should be enabled for fluid bucket state checks");
      Player player = helper.makeMockPlayer(GameType.SURVIVAL);
      MachineBlockEntity barrel = placeMachine(helper, ModBlocks.FLUID_BARREL, MachineKind.FLUID_BARREL);
      player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
      helper.assertTrue(
         barrel.handleItemUse(player.getItemInHand(InteractionHand.MAIN_HAND), player, InteractionHand.MAIN_HAND),
         "fluid barrel should accept a directly used water bucket"
      );
      helper.assertTrue(player.getItemInHand(InteractionHand.MAIN_HAND).is(Items.BUCKET), "direct water insertion should return an empty bucket");
      helper.assertValueEqual(
         1,
         helper.getBlockState(TEST_POS).getValue(MachineBlocks.LEVEL_0_4),
         "fluid barrel direct bucket insertion should update the visible fluid level"
      );

      BlockPos funnelPos = TEST_POS.offset(3, 0, 0);
      MachineBlockEntity funnel = placeMachineAt(helper, funnelPos, ModBlocks.SMALL_FLUID_FUNNEL, MachineKind.SMALL_FLUID_FUNNEL);
      player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LAVA_BUCKET));
      helper.assertTrue(
         funnel.handleItemUse(player.getItemInHand(InteractionHand.MAIN_HAND), player, InteractionHand.MAIN_HAND),
         "small fluid funnel should accept a directly used lava bucket"
      );
      helper.assertValueEqual(
         1,
         helper.getBlockState(funnelPos).getValue(MachineBlocks.LEVEL_0_3),
         "small fluid funnel direct bucket insertion should update the visible fluid level"
      );

      BlockPos milkingPos = TEST_POS.offset(6, 0, 0);
      MachineBlockEntity milkingMachine = placeMachineAt(
         helper, milkingPos, ModBlocks.SMALL_MILKING_MACHINE, MachineKind.SMALL_MILKING_MACHINE
      );
      player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MILK_BUCKET));
      helper.assertTrue(
         milkingMachine.handleItemUse(player.getItemInHand(InteractionHand.MAIN_HAND), player, InteractionHand.MAIN_HAND),
         "small milking machine should accept a directly used milk bucket"
      );
      helper.assertTrue(
         (Boolean)helper.getBlockState(milkingPos).getValue(MachineBlocks.FILLED),
         "small milking machine direct milk insertion should update the filled block state"
      );
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void fluid_barrel_bucket_preview_matches_stored_fluid_state(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.FLUID_BARREL, MachineKind.FLUID_BARREL);
      IFluidHandler fluidHandler = machine.fluidHandler(Direction.UP);
      helper.assertTrue(fluidHandler != null, "fluid barrel should expose a fluid handler");
      helper.assertTrue(machine.canPreviewItemUse(new ItemStack(Items.WATER_BUCKET)), "empty fluid barrel should preview valid water bucket insertion");
      helper.assertTrue(!machine.canPreviewItemUse(new ItemStack(Items.BUCKET)), "empty fluid barrel should not preview empty bucket extraction");
      helper.assertValueEqual(
         1000,
         fluidHandler.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE),
         "fluid barrel should accept one bucket of water before preview checks"
      );
      helper.assertTrue(machine.canPreviewItemUse(new ItemStack(Items.BUCKET)), "filled fluid barrel should preview empty bucket extraction");
      helper.assertTrue(machine.canPreviewItemUse(new ItemStack(Items.WATER_BUCKET)), "part-filled water barrel should preview matching water insertion");
      helper.assertTrue(!machine.canPreviewItemUse(new ItemStack(Items.LAVA_BUCKET)), "part-filled water barrel should not preview mixed lava insertion");
      helper.assertValueEqual(
         31000, fluidHandler.fill(new FluidStack(Fluids.WATER, 31000), FluidAction.EXECUTE), "fluid barrel should fill the remaining water capacity"
      );
      helper.assertTrue(!machine.canPreviewItemUse(new ItemStack(Items.WATER_BUCKET)), "full fluid barrel should not preview another filled bucket insertion");
      helper.succeed();
   }

   @GameTest(template = "empty")
   public static void small_block_breaker_required_lubricant_profile_is_present(GameTestHelper helper) {
      if (Boolean.getBoolean("iedctr.requireLubricantProfile")) {
         Fluid lubricant = BuiltInRegistries.FLUID.get(ResourceLocation.fromNamespaceAndPath("immersivepetroleum", "lubricant"));
         helper.assertTrue(lubricant != Fluids.EMPTY, "Required IP lubricant profile must not silently skip accelerated tests");
      }
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 140)
   public static void small_block_breaker_lubricant_port_is_strict_and_rotation_safe(GameTestHelper helper) {
      helper.setBlock(
         TEST_POS,
         (BlockState)((MachineBlocks.ActiveHorizontalMachineBlock)ModBlocks.SMALL_BLOCK_BREAKER.get())
            .defaultBlockState().setValue(MachineBlocks.HORIZONTAL_FACING, Direction.NORTH)
      );
      MachineBlockEntity machine = (MachineBlockEntity)helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      IFluidHandler west = machine.fluidHandler(Direction.WEST);
      helper.assertTrue(west != null, "north-facing Breaker should expose its right fluid port on west");
      helper.assertValueEqual(1, west.getTanks(), "the Block Breaker should expose one dedicated tank");
      helper.assertValueEqual(4000, west.getTankCapacity(0), "the dedicated lubricant tank should hold 4,000 mB");
      Direction[] fronts = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
      Direction[] rightPorts = {Direction.WEST, Direction.NORTH, Direction.EAST, Direction.SOUTH};
      for (int i = 0; i < fronts.length; i++) {
         helper.setBlock(TEST_POS,
            ((MachineBlocks.ActiveHorizontalMachineBlock)ModBlocks.SMALL_BLOCK_BREAKER.get()).defaultBlockState()
               .setValue(MachineBlocks.HORIZONTAL_FACING, fronts[i]));
         for (Direction side : Direction.values()) {
            helper.assertTrue((side == rightPorts[i]) == (machine.fluidHandler(side) != null),
               "right-side mapping should match front " + fronts[i] + " at side " + side);
         }
         helper.assertTrue(machine.fluidHandler(null) == null, "unsided fluid capability must be rejected");
      }
      helper.setBlock(TEST_POS,
         ((MachineBlocks.ActiveHorizontalMachineBlock)ModBlocks.SMALL_BLOCK_BREAKER.get()).defaultBlockState()
            .setValue(MachineBlocks.HORIZONTAL_FACING, Direction.NORTH));
      helper.assertValueEqual(0, west.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.SIMULATE),
         "simulation must reject water without changing tank state");
      helper.assertValueEqual(0, west.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE),
         "execution must reject water without changing tank state");
      helper.assertValueEqual(0, west.fill(new FluidStack(Fluids.LAVA, 1000), FluidAction.SIMULATE),
         "simulation must reject lava without changing tank state");
      helper.assertValueEqual(0, west.fill(new FluidStack(Fluids.LAVA, 1000), FluidAction.EXECUTE),
         "the dedicated port must reject every non-lubricant fluid");
      helper.assertValueEqual(0, machine.dataAccessForTests().get(2), "rejected and simulated fills must leave the tank empty");

      Fluid lubricant = BuiltInRegistries.FLUID.get(ResourceLocation.fromNamespaceAndPath("immersivepetroleum", "lubricant"));
      if (lubricant != Fluids.EMPTY) {
         helper.assertValueEqual(4000, west.fill(new FluidStack(lubricant, 5000), FluidAction.SIMULATE),
            "simulation should report only the remaining dedicated capacity");
         helper.assertValueEqual(0, machine.dataAccessForTests().get(2), "simulated lubricant fill must be side-effect free");
         helper.assertValueEqual(4000, west.fill(new FluidStack(lubricant, 5000), FluidAction.EXECUTE),
            "the tank should accept exactly 4,000 mB");
         helper.assertValueEqual(0, west.fill(new FluidStack(lubricant, 1), FluidAction.EXECUTE), "a full tank must reject more lubricant");
         helper.assertTrue(west.drain(10, FluidAction.EXECUTE).isEmpty(), "the external capability must be fill-only");
         helper.assertValueEqual(4000, machine.dataAccessForTests().get(2), "a rejected drain must leave the lubricant amount unchanged");
      }

      helper.setBlock(TEST_POS,
         ((MachineBlocks.ActiveHorizontalMachineBlock)ModBlocks.SMALL_BLOCK_BREAKER.get()).defaultBlockState()
            .setValue(MachineBlocks.HORIZONTAL_FACING, Direction.EAST));
      helper.assertTrue(machine.fluidHandler(Direction.NORTH) != null, "east-facing Breaker should map its right port to north");
      helper.assertValueEqual(0, west.getTanks(), "a previously obtained west handler must stop routing after rotation");
      helper.assertTrue(machine.fluidHandler(Direction.WEST) == null, "west must cease to be the port after rotation");
      helper.succeed();
   }

   @GameTest(template = "empty")
   public static void small_block_breaker_real_ie_pipe_routes_only_to_relative_right_port(GameTestHelper helper) {
      Fluid lubricant = BuiltInRegistries.FLUID.get(ResourceLocation.fromNamespaceAndPath("immersivepetroleum", "lubricant"));
      if (lubricant == Fluids.EMPTY) {
         helper.assertTrue(!Boolean.getBoolean("iedctr.requireLubricantProfile"),
            "the required IP profile must execute actual IE pipe routing rather than skip it");
         helper.succeed();
         return;
      }
      Block pipeBlock = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("immersiveengineering", "fluid_pipe"));
      helper.assertTrue(pipeBlock != Blocks.AIR, "the real IE fluid pipe must be loaded");
      BlockPos center = helper.absolutePos(new BlockPos(3, 3, 3));
      Direction[] fronts = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
      Direction[] rightPorts = {Direction.WEST, Direction.NORTH, Direction.EAST, Direction.SOUTH};
      for (int row = 0; row < fronts.length; row++) {
         Direction right = rightPorts[row];
         BlockPos pipePos = center.relative(right);
         BlockPos wrongPos = center.relative(right.getOpposite());
         helper.getLevel().setBlock(center, Blocks.AIR.defaultBlockState(), 3);
         helper.getLevel().setBlock(center, ModBlocks.SMALL_BLOCK_BREAKER.get().defaultBlockState()
            .setValue(MachineBlocks.HORIZONTAL_FACING, fronts[row]), 3);
         MachineBlockEntity machine = (MachineBlockEntity)helper.getLevel().getBlockEntity(center);
         try {
            helper.getLevel().setBlock(wrongPos, pipeBlock.defaultBlockState(), 3);
            FluidPipeBlockEntity wrongPipe = (FluidPipeBlockEntity)helper.getLevel().getBlockEntity(wrongPos);
            wrongPipe.onNeighborBlockChange(center);
            helper.assertTrue((wrongPipe.getAvailableConnectionByte() & (1 << right.get3DDataValue())) == 0,
               "IE must not detect a fluid route on the left side of front " + fronts[row]);
            IFluidHandler wrongInlet = helper.getLevel().getCapability(FluidHandler.BLOCK, wrongPos, right.getOpposite());
            if (wrongInlet != null) {
               helper.assertValueEqual(0, wrongInlet.fill(new FluidStack(lubricant, 1000), FluidAction.SIMULATE),
                  "wrong-side simulated route must reject lubricant");
               helper.assertValueEqual(0, wrongInlet.fill(new FluidStack(lubricant, 1000), FluidAction.EXECUTE),
                  "wrong-side real route must reject lubricant");
            }
            helper.assertValueEqual(0, machine.dataAccessForTests().get(2), "wrong-side attempts must conserve the empty tank");
            helper.getLevel().setBlock(wrongPos, Blocks.AIR.defaultBlockState(), 3);
            helper.getLevel().setBlock(pipePos, pipeBlock.defaultBlockState(), 3);
            FluidPipeBlockEntity pipe = (FluidPipeBlockEntity)helper.getLevel().getBlockEntity(pipePos);
            pipe.onNeighborBlockChange(center);
            helper.assertTrue((pipe.getAvailableConnectionByte() & (1 << right.getOpposite().get3DDataValue())) != 0,
               "IE must detect the right-side fluid port for front " + fronts[row]);
            IFluidHandler inlet = helper.getLevel().getCapability(FluidHandler.BLOCK, pipePos, right);
            helper.assertTrue(inlet != null, "real IE pipe must expose its external inlet");
            helper.assertValueEqual(0, inlet.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE),
               "real IE route must preserve the Breaker's lubricant-only restriction");
            int transferred = 0;
            for (int attempt = 0; transferred < 1000 && attempt < 100; attempt++) {
               int accepted = inlet.fill(new FluidStack(lubricant, 1000 - transferred), FluidAction.SIMULATE);
               helper.assertTrue(accepted > 0, "real IE pipe route must make progress");
               helper.assertValueEqual(transferred, machine.dataAccessForTests().get(2), "pipe simulation must not mutate the tank");
               int executed = inlet.fill(new FluidStack(lubricant, accepted), FluidAction.EXECUTE);
               helper.assertValueEqual(accepted, executed, "actual transfer must match its preceding simulation");
               transferred += executed;
               helper.assertValueEqual(transferred, machine.dataAccessForTests().get(2), "every actual pipe transfer must be conserved");
            }
            helper.assertValueEqual(1000, transferred, "one actual bucket must traverse IE pipe at each right-side orientation");
         } finally {
            helper.getLevel().setBlock(pipePos, Blocks.AIR.defaultBlockState(), 3);
            helper.getLevel().setBlock(wrongPos, Blocks.AIR.defaultBlockState(), 3);
            helper.getLevel().setBlock(center, Blocks.AIR.defaultBlockState(), 3);
         }
      }
      helper.succeed();
   }

   @GameTest(template = "empty")
   public static void small_block_breaker_duration_preview_rounds_odd_cycles_up(GameTestHelper helper) {
      // Projection-only boundary coverage; the real-block cycle matrix is separate.
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      SimpleContainerData data = new SimpleContainerData(MachineMenu.DATA_COUNT);
      setBlockBreakerTargetData(data, BuiltInRegistries.BLOCK.getId(Blocks.STONE));
      MachineMenu menu = new MachineMenu(MachineKind.SMALL_BLOCK_BREAKER, 41, player.getInventory(),
         new SimpleContainer(MachineMenu.MACHINE_SLOT_COUNT), data);
      float[] hardness = {0.0F, 0.5F, 1.05F, 1.25F, 1.5F, 50.0F};
      int[] normal = {20, 30, 41, 45, 50, 200};
      int[] accelerated = {20, 20, 21, 23, 25, 100};
      for (int row = 0; row < hardness.length; row++) {
         int bits = Float.floatToIntBits(hardness[row]);
         for (int field : new int[]{MachineBlockBreakerDataSync.HARDNESS_LOW_FIELD,
               MachineBlockBreakerDataSync.HARDNESS_MIDDLE_FIELD, MachineBlockBreakerDataSync.HARDNESS_HIGH_FIELD}) {
            data.set(field, MachineBlockBreakerDataSync.hardnessFieldValue(bits, field));
         }
         data.set(2, 9);
         helper.assertValueEqual(normal[row], menu.blockBreakerDurationTicks(), "normal preview below reservation");
         data.set(2, 10);
         helper.assertValueEqual(accelerated[row], menu.blockBreakerDurationTicks(), "accelerated preview must round odd cycles up");
         data.set(3, normal[row]);
         helper.assertValueEqual(normal[row], menu.blockBreakerDurationTicks(), "active synced duration must override idle preview");
         data.set(3, 0);
      }
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 140)
   public static void small_block_breaker_lubricant_duration_and_total_energy_matrix(GameTestHelper helper) {
      Fluid lubricant = BuiltInRegistries.FLUID.get(ResourceLocation.fromNamespaceAndPath("immersivepetroleum", "lubricant"));
      if (lubricant == Fluids.EMPTY) {
         helper.assertTrue(!Boolean.getBoolean("iedctr.requireLubricantProfile"),
            "the required IP profile must execute the duration matrix rather than skip it");
         helper.succeed();
         return;
      }
      Block[] targets = {Blocks.SLIME_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.OAK_PLANKS, Blocks.OBSIDIAN};
      int[] normalDurations = {20, 30, 50, 60, 200};
      int[] acceleratedDurations = {20, 20, 25, 30, 100};
      int[] totalCosts = {160, 240, 400, 480, 8160};
      BlockPos target = TEST_POS.east();
      for (int row = 0; row < targets.length; row++) {
         for (boolean accelerated : new boolean[]{false, true}) {
            String scenario = BuiltInRegistries.BLOCK.getKey(targets[row]) + " accelerated=" + accelerated;
            helper.setBlock(target, Blocks.AIR);
            helper.setBlock(TEST_POS, Blocks.AIR);
            helper.setBlock(TEST_POS,
               ((MachineBlocks.ActiveHorizontalMachineBlock)ModBlocks.SMALL_BLOCK_BREAKER.get()).defaultBlockState()
                  .setValue(MachineBlocks.HORIZONTAL_FACING, Direction.EAST));
            MachineBlockEntity machine = (MachineBlockEntity)helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
            IEnergyStorage energy = machine.energyStorage(Direction.DOWN);
            int remaining = totalCosts[row];
            while (remaining > 0) {
               int accepted = energy.receiveEnergy(remaining, false);
               helper.assertTrue(accepted > 0, "energy preparation must make progress: " + scenario);
               remaining -= accepted;
               if (remaining > 0) tickMachine(helper, machine, 1); // No target while charging.
            }
            helper.assertValueEqual(totalCosts[row], energy.getEnergyStored(), "exact FE budget: " + scenario);
            if (accelerated) {
               helper.assertValueEqual(20, machine.fluidHandler(Direction.NORTH)
                  .fill(new FluidStack(lubricant, 20), FluidAction.EXECUTE), "fill real right-side capability: " + scenario);
            }
            helper.setBlock(target, targets[row]);
            int duration = accelerated ? acceleratedDurations[row] : normalDurations[row];
            tickMachine(helper, machine, 1);
            helper.assertValueEqual(duration, machine.dataAccessForTests().get(3), "latched work duration: " + scenario);
            helper.assertTrue(((machine.dataAccessForTests().get(4) & 2) != 0) == accelerated,
               "latched mode must match the reservation: " + scenario);
            tickMachine(helper, machine, duration - 2);
            helper.assertTrue(helper.getBlockState(target).is(targets[row]), "no premature destruction: " + scenario);
            helper.assertValueEqual(duration - 1, machine.dataAccessForTests().get(1), "last work tick still required: " + scenario);
            int lastTickCost = totalCosts[row] - (int)((long)totalCosts[row] * (duration - 1) / duration);
            helper.assertValueEqual(lastTickCost, energy.getEnergyStored(), "exact cumulative FE before success: " + scenario);
            helper.assertValueEqual(accelerated ? 20 : 0, machine.dataAccessForTests().get(2),
               "no lubricant debit before success: " + scenario);
            tickMachine(helper, machine, 1);
            helper.assertTrue(helper.getBlockState(target).isAir(), "destruction at exact duration: " + scenario);
            helper.assertValueEqual(0, energy.getEnergyStored(), "both modes must consume the same full FE budget: " + scenario);
            helper.assertValueEqual(accelerated ? 10 : 0, machine.dataAccessForTests().get(2),
               "exactly 10 mB consumed only by successful accelerated cycle: " + scenario);
            helper.assertValueEqual(12, machine.dataAccessForTests().get(5), "cooldown remains separate from work duration: " + scenario);
            tickMachine(helper, machine, 12);
            helper.assertValueEqual(accelerated ? 10 : 0, machine.dataAccessForTests().get(2),
               "cooldown must not consume more lubricant: " + scenario);
         }
      }
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 100)
   public static void small_block_breaker_latches_accelerated_mode_across_output_pause_and_reload(GameTestHelper helper) {
      helper.setBlock(
         TEST_POS,
         (BlockState)((MachineBlocks.ActiveHorizontalMachineBlock)ModBlocks.SMALL_BLOCK_BREAKER.get())
            .defaultBlockState().setValue(MachineBlocks.HORIZONTAL_FACING, Direction.EAST)
      );
      MachineBlockEntity machine = (MachineBlockEntity)helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      Fluid lubricant = BuiltInRegistries.FLUID.get(ResourceLocation.fromNamespaceAndPath("immersivepetroleum", "lubricant"));
      if (lubricant == Fluids.EMPTY) {
         helper.succeed();
         return;
      }
      BlockPos target = TEST_POS.east();
      helper.setBlock(target, Blocks.DIRT);
      IFluidHandler port = machine.fluidHandler(Direction.NORTH);
      helper.assertValueEqual(10, port.fill(new FluidStack(lubricant, 10), FluidAction.EXECUTE),
         "10 mB should reserve acceleration without an upfront debit");
      machine.energyStorage(Direction.DOWN).receiveEnergy(240, false);
      tickMachine(helper, machine, 1);
      helper.assertValueEqual(20, machine.dataAccessForTests().get(3), "a 30-tick dirt cycle should latch a 20-tick accelerated duration");
      helper.assertValueEqual(10, machine.dataAccessForTests().get(2), "starting an accelerated cycle must not debit lubricant");
      helper.assertTrue((machine.dataAccessForTests().get(4) & 2) != 0, "the active accelerated mode should synchronize through field 4");

      machine.setItem(0, new ItemStack(Items.COBBLESTONE, 64));
      tickMachine(helper, machine, 1);
      helper.assertValueEqual(1, machine.dataAccessForTests().get(1), "output blockage should preserve the active cycle progress");
      helper.assertValueEqual(10, machine.dataAccessForTests().get(2), "output blockage must not consume reserved lubricant");
      CompoundTag saved = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
      machine.loadWithComponents(saved, helper.getLevel().registryAccess());
      helper.assertValueEqual(1, machine.dataAccessForTests().get(1), "reload should preserve active-cycle progress");
      helper.assertTrue((machine.dataAccessForTests().get(4) & 2) != 0, "reload should preserve the latched accelerated mode");
      machine.setItem(0, ItemStack.EMPTY);
      tickMachine(helper, machine, 18);
      helper.assertTrue(helper.getBlockState(target).is(Blocks.DIRT), "the last accelerated work tick should still be required");
      helper.assertValueEqual(12, machine.energyStorage(Direction.DOWN).getEnergyStored(), "19 accelerated ticks should charge 228 of 240 FE");
      tickMachine(helper, machine, 1);
      helper.assertTrue(helper.getBlockState(target).isAir(), "the accelerated cycle should destroy the target on its twentieth tick");
      helper.assertTrue(machine.getItem(0).is(Items.DIRT), "the accelerated break should place its drop in the real output slot");
      helper.assertValueEqual(12, machine.dataAccessForTests().get(5), "the successful accelerated break should retain the separate 12-tick cooldown");
      helper.assertValueEqual(0, machine.energyStorage(Direction.DOWN).getEnergyStored(), "accelerated mode must preserve the exact normal 240 FE cost");
      helper.assertValueEqual(0, machine.dataAccessForTests().get(2), "success should consume exactly the reserved 10 mB");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 100)
   public static void small_block_breaker_does_not_accelerate_below_reservation_or_after_cycle_start(GameTestHelper helper) {
      helper.setBlock(TEST_POS,
         ((MachineBlocks.ActiveHorizontalMachineBlock)ModBlocks.SMALL_BLOCK_BREAKER.get()).defaultBlockState()
            .setValue(MachineBlocks.HORIZONTAL_FACING, Direction.EAST));
      MachineBlockEntity machine = (MachineBlockEntity)helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      Fluid lubricant = BuiltInRegistries.FLUID.get(ResourceLocation.fromNamespaceAndPath("immersivepetroleum", "lubricant"));
      if (lubricant == Fluids.EMPTY) {
         helper.succeed();
         return;
      }
      helper.setBlock(TEST_POS.east(), Blocks.DIRT);
      IFluidHandler port = machine.fluidHandler(Direction.NORTH);
      helper.assertValueEqual(9, port.fill(new FluidStack(lubricant, 9), FluidAction.EXECUTE), "less than the reservation should still be accepted");
      machine.energyStorage(Direction.DOWN).receiveEnergy(240, false);
      tickMachine(helper, machine, 1);
      helper.assertValueEqual(30, machine.dataAccessForTests().get(3), "a new cycle with only 9 mB must use normal duration");
      helper.assertTrue((machine.dataAccessForTests().get(4) & 2) == 0, "less than 10 mB must not latch acceleration");
      helper.assertValueEqual(1, port.fill(new FluidStack(lubricant, 1), FluidAction.EXECUTE), "the tank may fill during an active normal cycle");
      tickMachine(helper, machine, 28);
      helper.assertValueEqual(29, machine.dataAccessForTests().get(1), "mid-cycle filling must not change normal progress duration");
      helper.assertTrue((machine.dataAccessForTests().get(4) & 2) == 0, "mid-cycle filling must not accelerate the latched cycle");
      tickMachine(helper, machine, 1);
      helper.assertTrue(helper.getBlockState(TEST_POS.east()).isAir(), "the normal cycle should finish at its original 30-tick duration");
      helper.assertValueEqual(10, machine.dataAccessForTests().get(2), "a normal cycle must not consume lubricant");
      helper.assertValueEqual(0, machine.energyStorage(Direction.DOWN).getEnergyStored(), "normal mode should retain the exact 240 FE cost");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 100)
   public static void small_block_breaker_resets_progress_when_facing_a_same_hardness_target_elsewhere(GameTestHelper helper) {
      helper.setBlock(
         TEST_POS,
         (BlockState)((MachineBlocks.ActiveHorizontalMachineBlock)ModBlocks.SMALL_BLOCK_BREAKER.get())
            .defaultBlockState().setValue(MachineBlocks.HORIZONTAL_FACING, Direction.EAST)
      );
      MachineBlockEntity machine = (MachineBlockEntity)helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      helper.setBlock(TEST_POS.east(), Blocks.DIRT);
      machine.energyStorage(Direction.DOWN).receiveEnergy(240, false);
      tickMachine(helper, machine, 2);
      helper.assertValueEqual(2, machine.dataAccessForTests().get(1), "initial target should accumulate two ticks");
      helper.setBlock(TEST_POS, ((MachineBlocks.ActiveHorizontalMachineBlock)ModBlocks.SMALL_BLOCK_BREAKER.get()).defaultBlockState()
         .setValue(MachineBlocks.HORIZONTAL_FACING, Direction.SOUTH));
      helper.setBlock(TEST_POS.south(), Blocks.DIRT);
      tickMachine(helper, machine, 1);
      helper.assertValueEqual(1, machine.dataAccessForTests().get(1), "same-hardness block at a new target position must start a fresh cycle");
      helper.assertTrue(helper.getBlockState(TEST_POS.south()).is(Blocks.DIRT), "the replacement target must not inherit the previous target's completed work");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void small_block_breaker_resumes_legacy_normal_cycle(GameTestHelper helper) {
      helper.setBlock(TEST_POS,
         ((MachineBlocks.ActiveHorizontalMachineBlock)ModBlocks.SMALL_BLOCK_BREAKER.get()).defaultBlockState()
            .setValue(MachineBlocks.HORIZONTAL_FACING, Direction.EAST));
      MachineBlockEntity machine = (MachineBlockEntity)helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      BlockPos target = TEST_POS.east();
      helper.setBlock(target, Blocks.DIRT);

      CompoundTag legacy = new CompoundTag();
      legacy.putInt("Progress", 29);
      legacy.putInt("ProcessTimeNeeded", 30);
      legacy.putInt("Energy", 8);
      machine.loadWithComponents(legacy, helper.getLevel().registryAccess());
      helper.assertValueEqual(8, machine.energyStorage(Direction.DOWN).getEnergyStored(), "legacy state should contain the final 8 FE");

      tickMachine(helper, machine, 1);
      helper.assertTrue(helper.getBlockState(target).isAir(), "legacy dirt cycle should finish on the next tick");
      helper.assertValueEqual(0, machine.energyStorage(Direction.DOWN).getEnergyStored(), "resume should charge only the remaining 8 FE");
      helper.assertTrue(machine.getItem(0).is(Items.DIRT), "resumed cycle should buffer the target drop");

      helper.setBlock(target, Blocks.OBSIDIAN);
      legacy.putInt("Progress", 199);
      legacy.putInt("ProcessTimeNeeded", 200);
      legacy.putInt("Energy", 41);
      machine.loadWithComponents(legacy, helper.getLevel().registryAccess());
      tickMachine(helper, machine, 1);
      helper.assertTrue(helper.getBlockState(target).isAir(), "legacy obsidian cycle should finish on its last tick");
      helper.assertValueEqual(0, machine.energyStorage(Direction.DOWN).getEnergyStored(), "the last tick should charge 41 FE, not the first tick's 40 FE");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void small_block_breaker_legacy_and_invalid_lubricant_saves_are_quarantined(GameTestHelper helper) {
      helper.setBlock(TEST_POS,
         ((MachineBlocks.ActiveHorizontalMachineBlock)ModBlocks.SMALL_BLOCK_BREAKER.get()).defaultBlockState()
            .setValue(MachineBlocks.HORIZONTAL_FACING, Direction.EAST));
      MachineBlockEntity machine = (MachineBlockEntity)helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      CompoundTag legacy = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
      legacy.remove("BlockBreakerLubricant");
      legacy.remove("BlockBreakerCycleTarget");
      legacy.remove("BlockBreakerCyclePosition");
      legacy.remove("BlockBreakerCycleAccelerated");
      legacy.remove("BlockBreakerCycleEnergyCost");
      legacy.putInt("Progress", 5);
      legacy.putInt("ProcessTimeNeeded", 30);
      machine.loadWithComponents(legacy, helper.getLevel().registryAccess());
      helper.assertValueEqual(0, machine.dataAccessForTests().get(2), "legacy saves should default to an empty lubricant tank");
      tickMachine(helper, machine, 1);
      helper.assertValueEqual(0, machine.dataAccessForTests().get(1), "legacy progress without a breakable target should reset on tick");
      helper.assertTrue((machine.dataAccessForTests().get(4) & 2) == 0, "legacy saves should default to normal mode");

      helper.setBlock(TEST_POS.east(), Blocks.DIRT);
      legacy.putInt("Progress", 29);
      legacy.putInt("ProcessTimeNeeded", 31);
      legacy.putInt("Energy", 8);
      machine.loadWithComponents(legacy, helper.getLevel().registryAccess());
      tickMachine(helper, machine, 1);
      helper.assertValueEqual(1, machine.dataAccessForTests().get(1), "a different target duration should start a new cycle");
      helper.assertTrue(helper.getBlockState(TEST_POS.east()).is(Blocks.DIRT), "incompatible legacy progress must not break the target");

      legacy.putInt("ProcessTimeNeeded", 30);
      legacy.putInt("BlockBreakerCycleEnergyCost", 240);
      machine.loadWithComponents(legacy, helper.getLevel().registryAccess());
      helper.assertValueEqual(0, machine.dataAccessForTests().get(1), "incomplete modern cycle metadata should not qualify as legacy");

      legacy.remove("BlockBreakerCycleEnergyCost");
      legacy.putLong("Progress", (1L << 32) + 29);
      machine.loadWithComponents(legacy, helper.getLevel().registryAccess());
      helper.assertValueEqual(0, machine.dataAccessForTests().get(1), "a wrongly typed progress tag should not qualify as legacy");

      CompoundTag invalid = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
      CompoundTag invalidFluid = new CompoundTag();
      invalidFluid.putString("id", "missingmod:lubricant");
      invalidFluid.putInt("amount", 12000);
      invalid.put("BlockBreakerLubricant", invalidFluid);
      machine.loadWithComponents(invalid, helper.getLevel().registryAccess());
      IFluidHandler port = machine.fluidHandler(Direction.NORTH);
      helper.assertValueEqual(0, port.getTanks(), "unavailable or oversized saved fluid should quarantine the tank");
      CompoundTag preserved = machine.saveWithFullMetadata(helper.getLevel().registryAccess()).getCompound("BlockBreakerLubricant");
      helper.assertTrue("missingmod:lubricant".equals(preserved.getString("id")), "quarantine should preserve unknown fluid data without coercion");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void small_block_breaker_rejects_accelerated_cycle_without_valid_reservation(GameTestHelper helper) {
      helper.setBlock(TEST_POS,
         ((MachineBlocks.ActiveHorizontalMachineBlock)ModBlocks.SMALL_BLOCK_BREAKER.get()).defaultBlockState()
            .setValue(MachineBlocks.HORIZONTAL_FACING, Direction.EAST));
      MachineBlockEntity machine = (MachineBlockEntity)helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      helper.setBlock(TEST_POS.east(), Blocks.DIRT);
      String[] fluidIds = {null, "minecraft:water", "immersivepetroleum:lubricant"};
      int[] fluidAmounts = {0, 1000, 9};
      for (int i = 0; i < fluidIds.length; i++) {
         CompoundTag saved = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
         saved.putInt("Progress", 1);
         saved.putInt("ProcessTimeNeeded", 20);
         saved.put("BlockBreakerCycleTarget", NbtUtils.writeBlockState(Blocks.DIRT.defaultBlockState()));
         saved.putLong("BlockBreakerCyclePosition", machine.getBlockPos().relative(Direction.EAST).asLong());
         saved.putBoolean("BlockBreakerCycleAccelerated", true);
         saved.putInt("BlockBreakerCycleEnergyCost", 240);
         if (fluidIds[i] == null) {
            saved.remove("BlockBreakerLubricant");
         } else {
            CompoundTag fluid = new CompoundTag();
            fluid.putString("id", fluidIds[i]);
            fluid.putInt("amount", fluidAmounts[i]);
            saved.put("BlockBreakerLubricant", fluid);
         }
         machine.loadWithComponents(saved, helper.getLevel().registryAccess());
         helper.assertValueEqual(0, machine.dataAccessForTests().get(1), "an accelerated save without 10 mB must reset progress");
         helper.assertValueEqual(0, machine.dataAccessForTests().get(3), "a rejected accelerated save must clear its duration");
         helper.assertTrue((machine.dataAccessForTests().get(4) & 6) == 0,
            "a rejected accelerated save must clear both mode and active-cycle sync flags");
         CompoundTag sanitized = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
         helper.assertTrue(!sanitized.contains("BlockBreakerCycleTarget"), "a rejected cycle must not be written back as active");
         if (fluidIds[i] != null) {
            helper.assertTrue(fluidIds[i].equals(sanitized.getCompound("BlockBreakerLubricant").getString("id")),
               "invalid or underfilled fluid data must remain unchanged while the cycle is reset");
         }
      }
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 140)
   public static void small_block_breaker_requires_fe_and_syncs_target_hardness(GameTestHelper helper) {
      helper.setBlock(TEST_POS, Blocks.AIR);
      helper.setBlock(
         TEST_POS,
         (BlockState)((MachineBlocks.ActiveHorizontalMachineBlock)ModBlocks.SMALL_BLOCK_BREAKER.get())
            .defaultBlockState()
            .setValue(MachineBlocks.HORIZONTAL_FACING, Direction.EAST)
      );
      BlockEntity blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      helper.assertTrue(blockEntity instanceof MachineBlockEntity, "small block breaker should create a machine block entity");
      MachineBlockEntity machine = (MachineBlockEntity)blockEntity;
      BlockPos target = TEST_POS.east();
      helper.setBlock(target, Blocks.DIRT);
      tickMachine(helper, machine, 30);
      helper.assertTrue(helper.getBlockState(target).is(Blocks.DIRT), "small block breaker must not break a target without its required FE policy");
      helper.assertValueEqual(2, machine.dataAccessForTests().get(6), "small block breaker should report that it is waiting for FE");
      helper.assertValueEqual(0, machine.dataAccessForTests().get(1), "unpaid work must not advance progress");
      helper.assertValueEqual(30, machine.dataAccessForTests().get(3), "dirt hardness should still synchronize its existing work time");
      IEnergyStorage input = machine.energyStorage(Direction.DOWN);
      helper.assertTrue(input != null, "Block Breaker should expose its approved underside FE input");
      helper.assertTrue(machine.energyStorage(Direction.UP) == null, "Block Breaker should not expose FE input on top");
      helper.assertTrue(machine.energyStorage(Direction.NORTH) == null, "Block Breaker should not expose FE input on its front");
      helper.assertTrue(machine.energyStorage(Direction.SOUTH) == null, "Block Breaker should not expose FE input on its rear");
      helper.assertTrue(machine.energyStorage(null) == null, "Block Breaker should not expose unsided FE input");
      helper.assertValueEqual(32000, input.getMaxEnergyStored(), "Block Breaker should use the approved 32,000 FE capacity");
      helper.assertTrue(input.canReceive(), "Block Breaker FE input should accept energy");
      helper.assertValueEqual(160, MachineBlockEntity.blockBreakerEnergyCostPerBlock(0.0F), "zero-hardness cost should include the 160 FE base");
      helper.assertValueEqual(240, MachineBlockEntity.blockBreakerEnergyCostPerBlock(0.5F), "dirt hardness should cost 240 FE per block");
      helper.assertValueEqual(400, MachineBlockEntity.blockBreakerEnergyCostPerBlock(1.5F), "stone hardness should cost 400 FE per block");
      AABB dropSearch = new AABB(helper.absolutePos(TEST_POS)).inflate(3.0);
      helper.assertTrue(
         helper.getLevel().getEntitiesOfClass(ItemEntity.class, dropSearch, item -> item.getItem().is(Items.DIRT)).isEmpty(),
         "small block breaker should not spawn buffered drops into the world"
      );
      helper.setBlock(target, Blocks.STONE);
      tickMachine(helper, machine, 1);
      helper.assertTrue(helper.getBlockState(target).is(Blocks.STONE), "small block breaker must wait rather than break without FE");
      float synchronizedHardness = MachineBlockBreakerDataSync.hardnessFromFields(
         machine.dataAccessForTests().get(MachineBlockBreakerDataSync.HARDNESS_LOW_FIELD),
         machine.dataAccessForTests().get(MachineBlockBreakerDataSync.HARDNESS_MIDDLE_FIELD),
         machine.dataAccessForTests().get(MachineBlockBreakerDataSync.HARDNESS_HIGH_FIELD)
      );
      helper.assertTrue(
         Float.floatToIntBits(1.5F) == Float.floatToIntBits(synchronizedHardness),
         "stone hardness should synchronize exactly as 1.50"
      );
      helper.assertValueEqual(
         400,
         MachineBlockEntity.blockBreakerEnergyCostPerBlock(synchronizedHardness),
         "stone menu cost should match server billing for synchronized hardness"
      );
      helper.assertValueEqual(50, machine.dataAccessForTests().get(3), "stone should require more work than dirt");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 180)
   public static void small_block_breaker_caps_underside_energy_input_and_stores_32000_fe(GameTestHelper helper) {
      helper.setBlock(
         TEST_POS,
         (BlockState)((MachineBlocks.ActiveHorizontalMachineBlock)ModBlocks.SMALL_BLOCK_BREAKER.get())
            .defaultBlockState()
            .setValue(MachineBlocks.HORIZONTAL_FACING, Direction.EAST)
      );
      MachineBlockEntity machine = (MachineBlockEntity)helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      IEnergyStorage input = machine.energyStorage(Direction.DOWN);
      helper.assertValueEqual(256, input.receiveEnergy(1024, false), "the underside input should cap each machine tick at 256 FE");
      helper.assertValueEqual(0, input.receiveEnergy(1, false), "additional same-tick input must not exceed 256 FE");
      helper.assertValueEqual(0, input.receiveEnergy(256, true), "simulated input beyond the current tick budget should report no available transfer");
      helper.assertValueEqual(256, input.getEnergyStored(), "the first tick should store only the transfer limit");

      for (int tick = 1; tick < 125; tick++) {
         tickMachine(helper, machine, 1);
         helper.assertValueEqual(256, input.receiveEnergy(256, false), "each new machine tick should reset the input budget");
      }
      helper.assertValueEqual(32000, input.getEnergyStored(), "125 ticks of 256 FE should fill the approved reserve exactly");
      helper.assertValueEqual(0, input.receiveEnergy(256, false), "a full 32,000 FE reserve should reject more energy");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 100)
   public static void small_block_breaker_spends_exact_hardness_cost_while_working(GameTestHelper helper) {
      helper.setBlock(
         TEST_POS,
         (BlockState)((MachineBlocks.ActiveHorizontalMachineBlock)ModBlocks.SMALL_BLOCK_BREAKER.get())
            .defaultBlockState()
            .setValue(MachineBlocks.HORIZONTAL_FACING, Direction.EAST)
      );
      MachineBlockEntity machine = (MachineBlockEntity)helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      BlockPos target = TEST_POS.east();
      helper.setBlock(target, Blocks.DIRT);
      tickMachine(helper, machine, 1);
      IEnergyStorage input = machine.energyStorage(Direction.DOWN);
      helper.assertValueEqual(240, input.receiveEnergy(240, false), "dirt should be chargeable with the exact 240 FE block cost");

      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      MachineMenu menu = new MachineMenu(MachineKind.SMALL_BLOCK_BREAKER, 1, player.getInventory(), machine, machine.dataAccessForTests());
      helper.assertValueEqual(240, menu.energyStored(), "Block Breaker energy sync should preserve exact FE values");
      helper.assertValueEqual(32000, menu.energyCapacity(), "Block Breaker menu should show the full FE capacity");
      helper.assertValueEqual(240, menu.blockBreakerEnergyCostPerBlock(), "Block Breaker menu should display the target's FE/block cost");

      tickMachine(helper, machine, 29);
      helper.assertTrue(helper.getLevel().getBlockState(helper.absolutePos(target)).is(Blocks.DIRT), "the target should remain until all hardness-scaled work is complete");
      helper.assertValueEqual(
         29,
         machine.dataAccessForTests().get(1),
         "29 of 30 dirt work ticks should leave one tick of progress (energy="
            + input.getEnergyStored()
            + ", status="
            + machine.dataAccessForTests().get(6)
            + ", work="
            + machine.dataAccessForTests().get(3)
            + ")"
      );
      helper.assertValueEqual(8, input.getEnergyStored(), "the first 29 work ticks should consume 232 of 240 FE");
      tickMachine(helper, machine, 1);
      helper.assertTrue(helper.getLevel().getBlockState(helper.absolutePos(target)).isAir(), "the Block Breaker should remove dirt after the last paid work tick");
      helper.assertTrue(machine.getItem(0).is(Items.DIRT), "the resulting dirt drop should occupy the single output slot");
      helper.assertValueEqual(0, input.getEnergyStored(), "a completed dirt break should consume exactly 240 FE");
      menu.removed(player);
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 100)
   public static void small_block_breaker_pauses_for_full_output_without_extra_fe_and_skips_unbreakable_targets(GameTestHelper helper) {
      helper.setBlock(
         TEST_POS,
         (BlockState)((MachineBlocks.ActiveHorizontalMachineBlock)ModBlocks.SMALL_BLOCK_BREAKER.get())
            .defaultBlockState()
            .setValue(MachineBlocks.HORIZONTAL_FACING, Direction.EAST)
      );
      MachineBlockEntity machine = (MachineBlockEntity)helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      BlockPos target = TEST_POS.east();
      helper.setBlock(target, Blocks.DIRT);
      IEnergyStorage input = machine.energyStorage(Direction.DOWN);
      helper.assertValueEqual(240, input.receiveEnergy(240, false), "test setup should charge exactly one dirt break");
      machine.setItem(0, new ItemStack(Items.COBBLESTONE, 64));

      tickMachine(helper, machine, 1);
      helper.assertTrue(helper.getLevel().getBlockState(helper.absolutePos(target)).is(Blocks.DIRT), "a full output must stop the breaker before work starts");
      helper.assertValueEqual(240, input.getEnergyStored(), "a full output must not spend FE before work begins");
      helper.assertValueEqual(3, machine.dataAccessForTests().get(6), "a full output should report the blocked status");

      machine.setItem(0, ItemStack.EMPTY);
      tickMachine(helper, machine, 1);
      helper.assertValueEqual(232, input.getEnergyStored(), "one active work tick should consume its proportional 8 FE");
      helper.assertValueEqual(1, machine.dataAccessForTests().get(1), "one active work tick should advance progress once");
      machine.setItem(0, new ItemStack(Items.COBBLESTONE, 64));
      tickMachine(helper, machine, 1);
      helper.assertValueEqual(232, input.getEnergyStored(), "a newly full output should pause work without further FE loss");
      helper.assertValueEqual(1, machine.dataAccessForTests().get(1), "output blockage should preserve already completed work");

      machine.setItem(0, ItemStack.EMPTY);
      helper.setBlock(target, Blocks.BEDROCK);
      tickMachine(helper, machine, 1);
      helper.assertValueEqual(232, input.getEnergyStored(), "an unbreakable target must not consume FE");
      helper.assertValueEqual(6, machine.dataAccessForTests().get(6), "an unbreakable target should report its distinct status");
      helper.assertTrue(helper.getLevel().getBlockState(helper.absolutePos(target)).is(Blocks.BEDROCK), "an unbreakable target must remain intact");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void small_block_breaker_preserves_legacy_inventory_when_output_is_full(GameTestHelper helper) {
      helper.setBlock(TEST_POS, Blocks.AIR);
      helper.setBlock(
         TEST_POS,
         (BlockState)((MachineBlocks.ActiveHorizontalMachineBlock)ModBlocks.SMALL_BLOCK_BREAKER.get())
            .defaultBlockState()
            .setValue(MachineBlocks.HORIZONTAL_FACING, Direction.EAST)
      );
      BlockEntity blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      helper.assertTrue(blockEntity instanceof MachineBlockEntity, "small block breaker should create a machine block entity");
      MachineBlockEntity machine = (MachineBlockEntity)blockEntity;

      for (int slot = 0; slot < 27; slot++) {
         machine.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
      }
      IEnergyStorage input = machine.energyStorage(Direction.DOWN);
      helper.assertValueEqual(256, input.receiveEnergy(1024, false), "test setup should fill the per-tick FE budget");

      BlockPos target = TEST_POS.east();
      helper.setBlock(target, Blocks.DIRT);
      tickMachine(helper, machine, 31);
      helper.assertTrue(helper.getBlockState(target).is(Blocks.DIRT), "a full output must leave the target block intact");
      helper.assertBlockProperty(TEST_POS, MachineBlocks.ACTIVE, false);
      helper.assertValueEqual(3, machine.dataAccessForTests().get(6), "small block breaker should report a full output");
      helper.assertValueEqual(0, machine.dataAccessForTests().get(1), "a blocked output must not accumulate progress");
      helper.assertValueEqual(30, machine.dataAccessForTests().get(3), "target work time remains visible while the machine is blocked");
      helper.assertValueEqual(256, input.getEnergyStored(), "a full output must leave stored FE untouched");
      for (int slot = 0; slot < 27; slot++) {
         helper.assertValueEqual(64, machine.getItem(slot).getCount(), "upgrade must preserve every legacy inventory stack");
      }
      AABB dropSearch = new AABB(helper.absolutePos(TEST_POS)).inflate(3.0);
      helper.assertTrue(
         helper.getLevel().getEntitiesOfClass(ItemEntity.class, dropSearch, item -> item.getItem().is(Items.DIRT)).isEmpty(),
         "full drop buffer should not spill blocked target drops into the world"
      );
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void small_block_breaker_new_drops_use_only_the_visible_output_slot(GameTestHelper helper) {
      helper.setBlock(
         TEST_POS,
         (BlockState)((MachineBlocks.ActiveHorizontalMachineBlock)ModBlocks.SMALL_BLOCK_BREAKER.get())
            .defaultBlockState()
            .setValue(MachineBlocks.HORIZONTAL_FACING, Direction.EAST)
      );
      MachineBlockEntity machine = (MachineBlockEntity)helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      BlockPos target = helper.absolutePos(TEST_POS.east());
      helper.setBlock(TEST_POS.east(), Blocks.DIRT);
      BlockState targetState = helper.getLevel().getBlockState(target);

      helper.assertTrue(
         invokeBlockBreakerPreflight(machine, target, targetState),
         "a fresh breaker should preflight a dirt drop into its empty visible output"
      );
      machine.setItem(0, new ItemStack(Items.COBBLESTONE, 64));
      machine.setItem(1, new ItemStack(Items.DIRT));
      machine.setItem(10, new ItemStack(Items.STONE));
      helper.assertTrue(
         !invokeBlockBreakerPreflight(machine, target, targetState),
         "a full visible output must block new drops even when old hidden backing slots have room"
      );
      helper.assertTrue(
         !invokeBlockBreakerDropStorage(machine, target, targetState),
         "failed output storage must not destroy the target block"
      );
      helper.assertTrue(helper.getLevel().getBlockState(target).is(Blocks.DIRT), "a blocked target must remain intact");
      helper.assertTrue(machine.getItem(1).is(Items.DIRT), "legacy visible-slot contents must not receive new drops");
      helper.assertTrue(machine.getItem(10).is(Items.STONE), "unexposed backing-slot contents must not receive new drops");

      machine.setItem(0, ItemStack.EMPTY);
      helper.assertTrue(
         invokeBlockBreakerDropStorage(machine, target, targetState),
         "with output space available, the target should be destroyed and stored directly in slot 0"
      );
      helper.assertTrue(helper.getLevel().getBlockState(target).isAir(), "successful output storage should destroy the target");
      helper.assertTrue(machine.getItem(0).is(Items.DIRT), "newly collected drops should occupy only visible slot 0");
      helper.assertTrue(machine.getItem(1).is(Items.DIRT), "legacy visible-slot contents should remain separate from new drops");
      helper.assertTrue(machine.getItem(10).is(Items.STONE), "unexposed legacy data should remain untouched");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void small_block_breaker_loot_preview_preserves_labeled_crate_contents(GameTestHelper helper) {
      helper.setBlock(
         TEST_POS,
         (BlockState)((MachineBlocks.ActiveHorizontalMachineBlock)ModBlocks.SMALL_BLOCK_BREAKER.get())
            .defaultBlockState()
            .setValue(MachineBlocks.HORIZONTAL_FACING, Direction.EAST)
      );
      MachineBlockEntity machine = (MachineBlockEntity)helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      BlockPos target = helper.absolutePos(TEST_POS.east());
      helper.setBlock(TEST_POS.east(), ModBlocks.LABELED_CRATE.get());
      MachineBlockEntity crate = (MachineBlockEntity)helper.getLevel().getBlockEntity(target);
      crate.setItem(0, new ItemStack(Items.IRON_INGOT, 4));
      BlockState targetState = helper.getLevel().getBlockState(target);

      helper.assertTrue(invokeBlockBreakerPreflight(machine, target, targetState), "a filled crate should fit in the empty breaker output");
      helper.assertValueEqual(4, crate.getItem(0).getCount(), "checking crate loot should not drain its contents");
      helper.assertTrue(invokeBlockBreakerDropStorage(machine, target, targetState), "the breaker should store the intact crate item");
      helper.assertTrue(machine.getItem(0).is(ModBlocks.LABELED_CRATE.get().asItem()), "the breaker output should contain the labeled crate");
      helper.assertTrue(machine.getItem(0).has(DataComponents.BLOCK_ENTITY_DATA), "the breaker output should preserve the crate inventory data");
      AABB dropSearch = new AABB(target).inflate(3.0);
      helper.assertTrue(
         helper.getLevel().getEntitiesOfClass(ItemEntity.class, dropSearch, item -> item.getItem().is(Items.IRON_INGOT)).isEmpty(),
         "breaking the crate into breaker storage should not spill its contents"
      );
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void small_block_breaker_has_one_vanilla_output_rear_extraction_and_preserved_legacy_slots(GameTestHelper helper) {
      helper.setBlock(
         TEST_POS,
         (BlockState)((MachineBlocks.ActiveHorizontalMachineBlock)ModBlocks.SMALL_BLOCK_BREAKER.get())
            .defaultBlockState()
            .setValue(MachineBlocks.HORIZONTAL_FACING, Direction.EAST)
      );
      MachineBlockEntity machine = (MachineBlockEntity)helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      helper.setBlock(TEST_POS.east(), Blocks.DIRT);
      machine.setItem(1, new ItemStack(Items.DIRT));
      machine.setItem(9, new ItemStack(Items.STONE));
      machine.setItem(26, new ItemStack(Items.COBBLESTONE));

      CompoundTag saved = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
      MachineBlockEntity reloaded = new MachineBlockEntity(machine.getBlockPos(), machine.getBlockState());
      reloaded.loadWithComponents(saved, helper.getLevel().registryAccess());
      helper.assertTrue(reloaded.getItem(1).is(Items.DIRT), "legacy collection slot 1 must survive NBT load before it is drained");
      helper.assertTrue(reloaded.getItem(9).is(Items.STONE), "legacy visible I/O slot 9 must survive NBT load before it is drained");
      helper.assertTrue(reloaded.getItem(26).is(Items.COBBLESTONE), "unexposed backing slot 26 must survive NBT load unchanged");

      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      MachineMenu menu = new MachineMenu(MachineKind.SMALL_BLOCK_BREAKER, 3, player.getInventory(), machine, machine.dataAccessForTests());
      int synchronizedTargetId = machine.dataAccessForTests().get(11)
         | (machine.dataAccessForTests().get(12) << 15)
         | (machine.dataAccessForTests().get(13) << 30);
      helper.assertValueEqual(
         BuiltInRegistries.BLOCK.getId(Blocks.DIRT),
         synchronizedTargetId,
         "the target block registry id should synchronize through signed-short-safe menu data fields"
      );
      helper.assertTrue(menu.blockBreakerTargetStack().is(Items.DIRT), "the server menu should resolve its synchronized target icon");
      SimpleContainerData remoteData = new SimpleContainerData(MachineMenu.DATA_COUNT);
      setBlockBreakerTargetData(remoteData, BuiltInRegistries.BLOCK.getId(Blocks.DIRT));
      MachineMenu remoteMenu = new MachineMenu(
         MachineKind.SMALL_BLOCK_BREAKER, 4, player.getInventory(), new SimpleContainer(MachineMenu.MACHINE_SLOT_COUNT), remoteData
      );
      helper.assertTrue(remoteMenu.blockBreakerTargetStack().is(Items.DIRT), "a client-style menu without a block entity should still show the target icon");
      helper.assertValueEqual(
         net.minecraft.network.chat.Component.translatable(Blocks.DIRT.getDescriptionId()).getString(),
         remoteMenu.blockBreakerTargetName(),
         "a client-style menu should resolve the synchronized target name"
      );
      setBlockBreakerTargetData(remoteData, BuiltInRegistries.BLOCK.getId(Blocks.STONE));
      helper.assertTrue(remoteMenu.blockBreakerTargetStack().is(Items.STONE), "target icon should update when synchronized menu data changes");
      setBlockBreakerTargetData(remoteData, -1);
      helper.assertTrue(remoteMenu.blockBreakerTargetStack().isEmpty(), "invalid target registry ids should safely render as no target");
      setBlockBreakerTargetData(remoteData, 0x7FFFFFFF);
      helper.assertTrue(remoteMenu.blockBreakerTargetStack().isEmpty(), "oversized registry ids should safely render as no target");
      remoteMenu.removed(player);
      helper.assertValueEqual(1, menu.visibleMachineSlots(), "menu should expose exactly one machine output slot");
      helper.assertValueEqual(37, menu.slots.size(), "menu should contain one output plus the player's 27 inventory and 9 hotbar slots");
      helper.assertTrue(!menu.slots.get(0).mayPlace(new ItemStack(Items.COBBLESTONE)), "the output slot must reject player insertion");
      player.getInventory().setItem(0, new ItemStack(Items.COBBLESTONE));
      helper.assertTrue(menu.quickMoveStack(player, 28).isEmpty(), "shift-click from player inventory must not insert into the output");
      helper.assertTrue(player.getInventory().getItem(0).is(Items.COBBLESTONE), "failed player shift-click must retain the source stack");

      tickMachine(helper, machine, 1);
      helper.assertTrue(machine.getItem(0).is(Items.DIRT), "legacy collection slot 1 should drain to the visible output first");
      ItemStack quickMoved = menu.quickMoveStack(player, 0);
      helper.assertTrue(quickMoved.is(Items.DIRT), "shift-click should take the vanilla output into player inventory");
      helper.assertTrue(machine.getItem(0).isEmpty(), "taking the output should clear only its visible slot");

      tickMachine(helper, machine, 1);
      helper.assertTrue(machine.getItem(0).is(Items.STONE), "legacy slot 9 should drain to the visible output after slot 1");
      helper.assertTrue(machine.getItem(1).isEmpty() && machine.getItem(9).isEmpty(), "drained legacy slots should clear after their items move to output");
      for (Direction side : Direction.values()) {
         if (side != Direction.WEST) {
            helper.assertTrue(machine.itemHandler(side) == null, "item capability must be absent from non-rear side " + side);
            helper.assertValueEqual(0, machine.getSlotsForFace(side).length, "vanilla sided container must hide output from non-rear side " + side);
         }
      }
      helper.assertTrue(machine.itemHandler(null) == null, "unsided item capability must not bypass the rear port");
      helper.assertValueEqual(0, machine.getSlotsForFace(null).length, "unsided vanilla container access must not bypass the rear port");

      IItemHandler rear = machine.itemHandler(Direction.WEST);
      helper.assertTrue(rear != null, "the rear should expose the passive output capability");
      helper.assertValueEqual(1, rear.getSlots(), "rear capability should expose one vanilla output slot");
      helper.assertValueEqual(1, machine.getSlotsForFace(Direction.WEST).length, "the rear sided-container view should expose one output slot");
      helper.assertValueEqual(0, machine.getSlotsForFace(Direction.WEST)[0], "the rear sided-container view should map to output slot zero");
      helper.assertTrue(
         machine.canTakeItemThroughFace(0, new ItemStack(Items.STONE), Direction.WEST),
         "the rear sided-container view should allow output extraction"
      );
      helper.assertTrue(
         !machine.canTakeItemThroughFace(0, new ItemStack(Items.STONE), Direction.DOWN),
         "the bottom sided-container view should not allow item extraction"
      );
      helper.assertTrue(
         !machine.canPlaceItemThroughFace(0, new ItemStack(Items.COBBLESTONE), Direction.WEST),
         "the rear sided-container view must remain output-only"
      );
      ItemStack simulated = rear.extractItem(0, 1, true);
      helper.assertTrue(simulated.is(Items.STONE) && machine.getItem(0).is(Items.STONE), "simulated extraction must not mutate the output");
      ItemStack rejected = rear.insertItem(0, new ItemStack(Items.COBBLESTONE), false);
      helper.assertTrue(rejected.is(Items.COBBLESTONE), "rear output capability must reject insertion");
      helper.assertTrue(rear.extractItem(0, 1, false).is(Items.STONE), "rear extraction should remove only the exposed output stack");
      helper.assertTrue(machine.getItem(0).isEmpty(), "rear extraction should clear the output slot");
      tickMachine(helper, machine, 1);
      helper.assertTrue(machine.getItem(0).isEmpty(), "an unexposed backing item must not be migrated to the visible output");
      helper.assertTrue(machine.getItem(26).is(Items.COBBLESTONE), "unexposed backing data must remain preserved, not treated as a queue");
      menu.removed(player);
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void small_block_breaker_output_respects_rear_for_factory_hopper_transfer(GameTestHelper helper) {
      helper.setBlock(
         TEST_POS,
         (BlockState)((MachineBlocks.ActiveHorizontalMachineBlock)ModBlocks.SMALL_BLOCK_BREAKER.get())
            .defaultBlockState()
            .setValue(MachineBlocks.HORIZONTAL_FACING, Direction.EAST)
      );
      MachineBlockEntity breaker = (MachineBlockEntity)helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      breaker.setItem(0, new ItemStack(Items.STONE));

      BlockPos sideHopperPos = TEST_POS.north();
      helper.setBlock(
         sideHopperPos,
         ModBlocks.FACTORY_HOPPER.get().defaultBlockState().setValue(MachineBlocks.FACING, Direction.NORTH)
      );
      MachineBlockEntity sideHopper = (MachineBlockEntity)helper.getLevel().getBlockEntity(helper.absolutePos(sideHopperPos));
      invokeFactoryHopperPull(sideHopper, Direction.SOUTH);
      helper.assertTrue(breaker.getItem(0).is(Items.STONE), "Factory Hopper pull from a non-rear side must leave Block Breaker output intact");
      helper.assertTrue(sideHopper.getItem(0).isEmpty(), "Factory Hopper must not receive output through a forbidden face");

      BlockPos rearHopperPos = TEST_POS.west();
      helper.setBlock(
         rearHopperPos,
         ModBlocks.FACTORY_HOPPER.get().defaultBlockState().setValue(MachineBlocks.FACING, Direction.WEST)
      );
      MachineBlockEntity rearHopper = (MachineBlockEntity)helper.getLevel().getBlockEntity(helper.absolutePos(rearHopperPos));
      invokeFactoryHopperPull(rearHopper, Direction.EAST);
      helper.assertTrue(breaker.getItem(0).isEmpty(), "Factory Hopper pull from the rear should extract the visible output");
      helper.assertTrue(rearHopper.getItem(0).is(Items.STONE), "rear Factory Hopper pull should transfer the output stack exactly once");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 40)
   public static void tree_single_output_menu_and_all_automation_routes(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_TREE_CUTTER, MachineKind.SMALL_TREE_CUTTER);
      Player player = helper.makeMockPlayer(GameType.SURVIVAL);
      MachineMenu menu = new MachineMenu(MachineKind.SMALL_TREE_CUTTER, 1, player.getInventory(), machine, machine.dataAccessForTests());
      helper.assertValueEqual(37, menu.slots.size(), "one output plus 36 player slots");
      helper.assertTrue(!menu.treeCutterV3ReferencePresentation(), "server menu must not use client reference coordinates");
      helper.assertValueEqual(122, menu.getSlot(0).x, "server output x remains authoritative layout");
      helper.assertValueEqual(42, menu.getSlot(0).y, "server output y remains authoritative layout");
      helper.assertTrue(!menu.getSlot(0).mayPlace(new ItemStack(Items.OAK_LOG)), "output rejects manual insertion");
      machine.setItem(0, new ItemStack(Items.OAK_LOG, 5));
      machine.setItem(26, new ItemStack(Items.DIAMOND, 7));
      for (int face = -1; face < Direction.values().length; face++) {
         Direction side = face < 0 ? null : Direction.values()[face];
         IItemHandler handler = machine.itemHandler(side);
         helper.assertValueEqual(1, handler.getSlots(), "all existing faces and unsided expose one output");
         helper.assertValueEqual(2, handler.insertItem(0, new ItemStack(Items.OAK_LOG, 2), false).getCount(), "automation rejects insertion");
         helper.assertValueEqual(5, handler.extractItem(0, 64, true).getCount(), "simulation sees output");
         helper.assertTrue(handler.extractItem(26, 64, false).isEmpty(), "hidden storage is inaccessible");
         helper.assertValueEqual(5, machine.getItem(0).getCount(), "simulation leaves output unchanged");
         if (side != null) {
            helper.assertValueEqual(1, machine.getSlotsForFace(side).length, "vanilla sided slot count");
            helper.assertTrue(machine.canTakeItemThroughFace(0, machine.getItem(0), side), "vanilla output extraction");
            helper.assertTrue(!machine.canTakeItemThroughFace(26, machine.getItem(26), side), "no hidden extraction");
         }
      }
      helper.assertTrue(!machine.canTakeItem(new SimpleContainer(1), 26, machine.getItem(26)), "unsided container cannot bypass hidden storage");
      helper.assertValueEqual(5, menu.quickMoveStack(player, 0).getCount(), "shift-click extracts output");
      tickMachine(helper, machine, 1);
      helper.assertTrue(machine.getItem(0).is(Items.DIAMOND) && machine.getItem(0).getCount() == 7, "next tick exposes preserved legacy items");
      helper.assertTrue(machine.getItem(26).isEmpty(), "legacy transfer consumes original exactly once");
      menu.removed(player);
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 40)
   public static void tree_legacy_all_positions_reload_and_component_safe_drain(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_TREE_CUTTER, MachineKind.SMALL_TREE_CUTTER);
      helper.setBlock(TEST_POS.south(), Blocks.REDSTONE_BLOCK);
      for (int slot = 0; slot < 27; slot++) {
         ItemStack stack = new ItemStack(slot == 26 ? Items.ENDER_PEARL : Items.OAK_LOG, slot == 26 ? 16 : slot + 1);
         stack.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("legacy-" + slot));
         machine.setItem(slot, stack);
      }
      CompoundTag saved = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
      machine.loadWithComponents(saved, helper.getLevel().registryAccess());
      for (int slot = 0; slot < 27; slot++) {
         helper.assertValueEqual(slot == 26 ? 16 : slot + 1, machine.getItem(slot).getCount(), "reload retains every saved position");
      }
      IItemHandler output = machine.itemHandler(null);
      for (int slot = 0; slot < 27; slot++) {
         tickMachine(helper, machine, 1);
         ItemStack extracted = output.extractItem(0, 64, false);
         helper.assertValueEqual("legacy-" + slot, extracted.getHoverName().getString(), "components prevent merging and preserve ascending recovery order");
         helper.assertValueEqual(slot == 26 ? 16 : slot + 1, extracted.getCount(), "recover each stack once at its own stack limit");
         // Exercise repeated mid-drain saves, not merely an initial migration.
         saved = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
         machine.loadWithComponents(saved, helper.getLevel().registryAccess());
      }
      tickMachine(helper, machine, 1);
      helper.assertTrue(machine.isEmpty(), "no duplicate after complete recovery and reload");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 40)
   public static void tree_legacy_partial_merge_and_pending_backpressure(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_TREE_CUTTER, MachineKind.SMALL_TREE_CUTTER);
      machine.setItem(0, new ItemStack(Items.ENDER_PEARL, 15));
      machine.setItem(1, new ItemStack(Items.ENDER_PEARL, 4));
      machine.setItem(9, new ItemStack(Items.OAK_LOG, 3));
      BlockPos target = TEST_POS.relative(machine.getBlockState().getValue(MachineBlocks.HORIZONTAL_FACING));
      helper.setBlock(target, Blocks.OAK_LOG);
      tickMachine(helper, machine, 80);
      helper.assertValueEqual(16, machine.getItem(0).getCount(), "respect sixteen-item output capacity");
      helper.assertValueEqual(3, machine.getItem(1).getCount(), "preserve exact partial remainder");
      helper.assertTrue(helper.getBlockState(target).is(Blocks.OAK_LOG), "pending legacy items pause new harvesting");
      machine.itemHandler(null).extractItem(0, 64, false);
      tickMachine(helper, machine, 1);
      helper.assertValueEqual(3, machine.getItem(0).getCount(), "remaining pearls are recoverable");
      helper.assertTrue(machine.getItem(9).is(Items.OAK_LOG), "incompatible old I/O stack remains retained");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 40)
   public static void tree_harvest_requires_complete_single_slot_capacity(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_TREE_CUTTER, MachineKind.SMALL_TREE_CUTTER);
      BlockPos target = TEST_POS.relative(machine.getBlockState().getValue(MachineBlocks.HORIZONTAL_FACING));
      helper.setBlock(target, Blocks.OAK_LOG);
      machine.setItem(0, new ItemStack(Items.OAK_LOG, 64));
      tickMachine(helper, machine, 40);
      helper.assertTrue(helper.getBlockState(target).is(Blocks.OAK_LOG), "full output leaves log intact");
      machine.setItem(0, new ItemStack(Items.BIRCH_LOG));
      tickMachine(helper, machine, 40);
      helper.assertTrue(helper.getBlockState(target).is(Blocks.OAK_LOG), "mixed species leaves log intact");
      machine.setItem(0, new ItemStack(Items.OAK_LOG, 63));
      tickMachine(helper, machine, 40);
      helper.assertTrue(helper.getBlockState(target).isAir(), "one available place permits one log");
      helper.assertValueEqual(64, machine.getItem(0).getCount(), "harvest fills sole output exactly");
      for (int slot = 1; slot < 27; slot++) helper.assertTrue(machine.getItem(slot).isEmpty(), "new harvest never enters legacy storage");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 40)
   public static void tree_multi_stack_drop_preflight_is_atomic(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_TREE_CUTTER, MachineKind.SMALL_TREE_CUTTER);
      try {
         var method = MachineBlockEntity.class.getDeclaredMethod("canInsertAllIntoSlots", List.class, int[].class);
         method.setAccessible(true);
         helper.assertTrue(!(boolean)method.invoke(machine, List.of(new ItemStack(Items.OAK_LOG), new ItemStack(Items.BIRCH_LOG)), new int[]{0}), "incompatible loot cannot fit one output");
         helper.assertTrue(!(boolean)method.invoke(machine, List.of(new ItemStack(Items.OAK_LOG, 40), new ItemStack(Items.OAK_LOG, 25)), new int[]{0}), "combined loot cannot overflow output");
         helper.assertTrue((boolean)method.invoke(machine, List.of(new ItemStack(Items.OAK_LOG, 40), new ItemStack(Items.OAK_LOG, 24)), new int[]{0}), "compatible loot fits exact capacity");
         helper.assertTrue(machine.isEmpty(), "all preflights leave inventory unchanged");
      } catch (ReflectiveOperationException exception) {
         throw new AssertionError(exception);
      }
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 40)
   public static void tree_break_drops_visible_and_all_legacy_positions_once(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_TREE_CUTTER, MachineKind.SMALL_TREE_CUTTER);
      for (int slot = 0; slot < 27; slot++) machine.setItem(slot, new ItemStack(Items.DIAMOND, slot + 1));
      helper.setBlock(TEST_POS, Blocks.AIR);
      int total = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(TEST_POS)).inflate(2), entity -> entity.getItem().is(Items.DIAMOND))
         .stream().mapToInt(entity -> entity.getItem().getCount()).sum();
      helper.assertValueEqual(378, total, "block removal spills all 27 positions exactly once");
      helper.setBlock(TEST_POS, Blocks.AIR);
      int repeated = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(TEST_POS)).inflate(2), entity -> entity.getItem().is(Items.DIAMOND))
         .stream().mapToInt(entity -> entity.getItem().getCount()).sum();
      helper.assertValueEqual(total, repeated, "repeated removal adds no duplicate");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 40)
   public static void tree_vanilla_hopper_extracts_only_visible_output(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_TREE_CUTTER, MachineKind.SMALL_TREE_CUTTER);
      machine.setItem(0, new ItemStack(Items.DIAMOND, 2));
      machine.setItem(26, new ItemStack(Items.EMERALD, 3));
      helper.setBlock(TEST_POS.below(), Blocks.HOPPER);
      var hopper = (net.minecraft.world.level.block.entity.HopperBlockEntity)helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS.below()));
      helper.assertTrue(net.minecraft.world.level.block.entity.HopperBlockEntity.suckInItems(helper.getLevel(), hopper), "real vanilla hopper extracts output");
      helper.assertValueEqual(1, machine.getItem(0).getCount(), "hopper removes one visible item");
      helper.assertValueEqual(3, machine.getItem(26).getCount(), "hopper never removes hidden items");
      machine.removeItem(0, 64);
      helper.assertTrue(!net.minecraft.world.level.block.entity.HopperBlockEntity.suckInItems(helper.getLevel(), hopper), "hopper cannot bypass empty output before recovery tick");
      tickMachine(helper, machine, 1);
      helper.assertTrue(net.minecraft.world.level.block.entity.HopperBlockEntity.suckInItems(helper.getLevel(), hopper), "hopper extracts recovered output next tick");
      helper.assertValueEqual(2, machine.getItem(0).getCount(), "recovered remainder retained");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 40)
   public static void tree_unversioned_log_migration_is_narrow_and_runs_once(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_TREE_CUTTER, MachineKind.SMALL_TREE_CUTTER);
      helper.setBlock(TEST_POS.south(), Blocks.REDSTONE_BLOCK);
      machine.setItem(0, new ItemStack(Items.OAK_LOG, 10));
      machine.setItem(9, new ItemStack(Items.BIRCH_LOG, 12));
      machine.setItem(26, new ItemStack(Items.DIAMOND, 3));
      ItemStack named = new ItemStack(Items.OAK_LOG, 2);
      named.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("keep me"));
      machine.setItem(10, named.copy());
      CompoundTag old = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
      old.remove("TreeInventoryVersion");
      machine.loadWithComponents(old, helper.getLevel().registryAccess());
      CompoundTag beforeTick = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
      helper.assertTrue(!beforeTick.contains("TreeInventoryVersion"), "save before migration must not mark it completed");
      helper.assertValueEqual(10, machine.getItem(0).getCount(), "load alone does not delete items");
      machine.loadWithComponents(beforeTick, helper.getLevel().registryAccess());
      tickMachine(helper, machine, 1);
      helper.assertTrue(ItemStack.matches(named, machine.getItem(0)), "customized vanilla logs are retained and recoverable");
      helper.assertTrue(machine.getItem(9).isEmpty(), "plain legacy logs removed from former I/O position");
      helper.assertValueEqual(3, machine.getItem(26).getCount(), "nonlogs remain retained");
      CompoundTag migrated = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
      helper.assertValueEqual(1, migrated.getInt("TreeInventoryVersion"), "completed migration persisted");
      machine.clearContent();
      machine.setItem(0, new ItemStack(Items.OAK_LOG, 13));
      for (int reload = 0; reload < 3; reload++) {
         machine.loadWithComponents(machine.saveWithFullMetadata(helper.getLevel().registryAccess()), helper.getLevel().registryAccess());
         tickMachine(helper, machine, 1);
         helper.assertValueEqual(13, machine.getItem(0).getCount(), "post-migration logs survive repeated save/reload");
      }
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 40)
   public static void tree_new_and_unknown_version_inventories_do_not_discard_logs(GameTestHelper helper) {
      MachineBlockEntity machine = placeMachine(helper, ModBlocks.SMALL_TREE_CUTTER, MachineKind.SMALL_TREE_CUTTER);
      machine.setItem(0, new ItemStack(Items.OAK_LOG, 11));
      tickMachine(helper, machine, 1);
      helper.assertValueEqual(11, machine.getItem(0).getCount(), "fresh entity never discards new logs");
      CompoundTag saved = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
      saved.putInt("TreeInventoryVersion", 99);
      machine.loadWithComponents(saved, helper.getLevel().registryAccess());
      tickMachine(helper, machine, 1);
      helper.assertValueEqual(11, machine.getItem(0).getCount(), "unknown future version is not treated as legacy");
      helper.assertValueEqual(99, machine.saveWithFullMetadata(helper.getLevel().registryAccess()).getInt("TreeInventoryVersion"), "future version retained");
      saved.putString("TreeInventoryVersion", "unknown");
      machine.loadWithComponents(saved, helper.getLevel().registryAccess());
      tickMachine(helper, machine, 1);
      helper.assertValueEqual(11, machine.getItem(0).getCount(), "malformed version conservatively preserves logs");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 120)
   public static void small_tree_cutter_routes_log_drops_into_internal_buffer(GameTestHelper helper) {
      helper.setBlock(TEST_POS, Blocks.AIR);
      helper.setBlock(
         TEST_POS,
         (BlockState)((MachineBlocks.ActiveHorizontalMachineBlock)ModBlocks.SMALL_TREE_CUTTER.get())
            .defaultBlockState()
            .setValue(MachineBlocks.HORIZONTAL_FACING, Direction.EAST)
      );
      BlockEntity blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      helper.assertTrue(blockEntity instanceof MachineBlockEntity, "small tree cutter should create a machine block entity");
      MachineBlockEntity machine = (MachineBlockEntity)blockEntity;
      BlockPos target = TEST_POS.east();
      helper.setBlock(target, Blocks.OAK_LOG);
      helper.setBlock(target.above(), Blocks.OAK_LOG);
      tickMachine(helper, machine, 41);
      helper.assertTrue(helper.getBlockState(target).isAir(), "small tree cutter should remove the first log");
      helper.assertTrue(helper.getBlockState(target.above()).isAir(), "small tree cutter should remove connected logs above the first one");
      helper.assertValueEqual(
         2,
         countItems(machine, Items.OAK_LOG, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9),
         "small tree cutter should route log drops into its internal drop buffer"
      );
      AABB dropSearch = new AABB(helper.absolutePos(TEST_POS)).inflate(4.0);
      helper.assertTrue(
         helper.getLevel().getEntitiesOfClass(ItemEntity.class, dropSearch, item -> item.getItem().is(Items.OAK_LOG)).isEmpty(),
         "small tree cutter should not spawn buffered log drops into the world"
      );
      helper.assertBlockProperty(TEST_POS, MachineBlocks.ACTIVE, true);
      helper.setBlock(TEST_POS.south(), Blocks.REDSTONE_BLOCK);
      tickMachine(helper, machine, 1);
      helper.assertBlockProperty(TEST_POS, MachineBlocks.ACTIVE, false);
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 40)
   public static void fluid_barrel_default_placement_is_standing(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      Block block = (Block)ModBlocks.FLUID_BARREL.get();
      BlockPos absolutePos = helper.absolutePos(TEST_POS);
      BlockHitResult hit = new BlockHitResult(
         new Vec3(absolutePos.getX() + 0.5, absolutePos.getY() + 0.5, absolutePos.getZ() + 0.5), Direction.NORTH, absolutePos, false
      );
      BlockPlaceContext context = new BlockPlaceContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, new ItemStack(block), hit);
      BlockState state = block.getStateForPlacement(context);
      helper.assertTrue(state != null, "fluid barrel placement state should not be null");
      helper.assertValueEqual(
         Direction.UP, (Direction)state.getValue(MachineBlocks.FACING), "fluid barrel should stand upright unless the player uses secondary placement"
      );
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 40)
   public static void labeled_crate_secondary_placement_controls_label_direction(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      Block block = (Block)ModBlocks.LABELED_CRATE.get();
      BlockPos absolutePos = helper.absolutePos(TEST_POS);
      BlockHitResult hit = new BlockHitResult(
         new Vec3(absolutePos.getX() + 0.5, absolutePos.getY() + 0.5, absolutePos.getZ() + 0.5), Direction.NORTH, absolutePos, false
      );
      BlockPlaceContext normalContext = new BlockPlaceContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, new ItemStack(block), hit);
      BlockState normalState = block.getStateForPlacement(normalContext);
      helper.assertTrue(normalState != null, "labeled crate normal placement state should not be null");
      helper.assertValueEqual(
         normalContext.getHorizontalDirection().getOpposite(),
         (Direction)normalState.getValue(MachineBlocks.HORIZONTAL_FACING),
         "normal labeled crate placement should face the label back toward the player"
      );
      BlockPlaceContext secondaryContext = new BlockPlaceContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, new ItemStack(block), hit) {
         public boolean isSecondaryUseActive() {
            return true;
         }
      };
      BlockState secondaryState = block.getStateForPlacement(secondaryContext);
      helper.assertTrue(secondaryState != null, "labeled crate secondary placement state should not be null");
      helper.assertValueEqual(
         secondaryContext.getHorizontalDirection(),
         (Direction)secondaryState.getValue(MachineBlocks.HORIZONTAL_FACING),
         "secondary labeled crate placement should face the label in the player look direction"
      );
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 100)
   public static void standing_fluid_barrel_transfers_to_tank_below(GameTestHelper helper) {
      MachineBlockEntity lowerBarrel = placeMachineAt(helper, TEST_POS, ModBlocks.FLUID_BARREL, MachineKind.FLUID_BARREL);
      helper.setBlock(
         TEST_POS.above(),
         (BlockState)((MachineBlocks.LevelDirectionalMachineBlock)ModBlocks.FLUID_BARREL.get())
            .defaultBlockState()
            .setValue(MachineBlocks.FACING, Direction.UP)
      );
      BlockEntity upperEntity = helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS.above()));
      helper.assertTrue(upperEntity instanceof MachineBlockEntity, "upper fluid barrel should create a machine block entity");
      MachineBlockEntity upperBarrel = (MachineBlockEntity)upperEntity;
      IFluidHandler lowerHandler = lowerBarrel.fluidHandler(Direction.UP);
      IFluidHandler upperHandler = upperBarrel.fluidHandler(Direction.UP);
      helper.assertTrue(lowerHandler != null, "lower fluid barrel should expose a fluid handler");
      helper.assertTrue(upperHandler != null, "upper fluid barrel should expose a fluid handler");
      helper.assertValueEqual(
         1000, upperHandler.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE), "standing fluid barrel should accept water before gravity transfer"
      );
      tickMachine(helper, upperBarrel, 40);
      helper.assertTrue(lowerHandler.getFluidInTank(0).is(Fluids.WATER), "standing fluid barrel should transfer water into a tank below");
      helper.assertValueEqual(250, lowerHandler.getFluidInTank(0).getAmount(), "standing fluid barrel should transfer one interval of water downward");
      helper.assertValueEqual(750, upperHandler.getFluidInTank(0).getAmount(), "standing fluid barrel should keep remaining water after downward transfer");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 100)
   public static void small_fluid_funnel_transfers_to_tank_below(GameTestHelper helper) {
      MachineBlockEntity barrel = placeMachineAt(helper, TEST_POS, ModBlocks.FLUID_BARREL, MachineKind.FLUID_BARREL);
      MachineBlockEntity funnel = placeMachineAt(helper, TEST_POS.above(), ModBlocks.SMALL_FLUID_FUNNEL, MachineKind.SMALL_FLUID_FUNNEL);
      IFluidHandler barrelHandler = barrel.fluidHandler(Direction.UP);
      IFluidHandler funnelHandler = funnel.fluidHandler(Direction.UP);
      helper.assertTrue(barrelHandler != null, "fluid barrel should expose a fluid handler");
      helper.assertTrue(funnelHandler != null, "small fluid funnel should expose a fluid handler");
      helper.assertValueEqual(
         1000, funnelHandler.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE), "small fluid funnel should accept water before gravity transfer"
      );
      tickMachine(helper, funnel, 40);
      helper.assertTrue(barrelHandler.getFluidInTank(0).is(Fluids.WATER), "small fluid funnel should transfer water into a tank below");
      helper.assertValueEqual(250, barrelHandler.getFluidInTank(0).getAmount(), "small fluid funnel should transfer one interval of water downward");
      helper.assertValueEqual(750, funnelHandler.getFluidInTank(0).getAmount(), "small fluid funnel should keep remaining water after downward transfer");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 120)
   public static void factory_hopper_transfer_respects_target_item_stack_limit(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      helper.setBlock(TEST_POS, Blocks.AIR);
      helper.setBlock(TEST_POS.east(), Blocks.CHEST.defaultBlockState());
      helper.setBlock(
         TEST_POS,
         (BlockState)((MachineBlocks.DirectionalMachineBlock)ModBlocks.FACTORY_HOPPER.get()).defaultBlockState().setValue(MachineBlocks.FACING, Direction.EAST)
      );
      BlockEntity blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      BlockEntity targetEntity = helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS.east()));
      helper.assertTrue(blockEntity instanceof MachineBlockEntity, "factory hopper should create a machine block entity");
      helper.assertTrue(targetEntity instanceof Container, "target chest should expose a vanilla container");
      MachineBlockEntity machine = (MachineBlockEntity)blockEntity;
      Container target = (Container)targetEntity;
      MachineMenu menu = new MachineMenu(MachineKind.FACTORY_HOPPER, 6, player.getInventory(), machine, machine.dataAccessForTests());
      attachTestMenu(helper, player, menu, TEST_POS);
      machine.setItem(0, new ItemStack(Items.SNOWBALL, 16));
      menu.handleAction(player, 2, 32, 0);
      menu.handleAction(player, 5, 1, 0);
      tickMachine(helper, machine, 12);
      int targetSlot0 = target.getItem(0).getCount();
      int remaining = machine.getItem(0).getCount();
      helper.assertTrue(
         targetSlot0 == 16,
         "factory hopper should transfer one legal snowball stack without overfilling target slot 0; slot0=" + targetSlot0 + ", remaining=" + remaining
      );
      helper.assertTrue(
         remaining == 0,
         "factory hopper should not lose or retain items from a legal snowball stack transfer; slot0=" + targetSlot0 + ", remaining=" + remaining
      );
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 120)
   public static void factory_hopper_vertical_placement_extracts_from_inventory_above_and_outputs_down(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      BlockPos barrelPos = helper.absolutePos(TEST_POS);
      BlockPos hopperPos = barrelPos.above();
      BlockPos sourcePos = hopperPos.above();
      helper.setBlock(TEST_POS, Blocks.BARREL.defaultBlockState());
      helper.setBlock(TEST_POS.above(2), Blocks.CHEST.defaultBlockState());
      Block hopperBlock = (Block)ModBlocks.FACTORY_HOPPER.get();
      BlockHitResult topHit = new BlockHitResult(
         new Vec3(barrelPos.getX() + 0.5, barrelPos.getY() + 1.0, barrelPos.getZ() + 0.5), Direction.UP, barrelPos, false
      );
      BlockPlaceContext topContext = new BlockPlaceContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, new ItemStack(hopperBlock), topHit);
      BlockState placedState = hopperBlock.getStateForPlacement(topContext);
      helper.assertTrue(placedState != null, "factory hopper placement on a block top should produce a state");
      helper.assertValueEqual(Direction.DOWN, placedState.getValue(MachineBlocks.FACING), "factory hopper placed on a top face should point down like a vanilla hopper");

      BlockHitResult undersideHit = new BlockHitResult(
         new Vec3(sourcePos.getX() + 0.5, sourcePos.getY(), sourcePos.getZ() + 0.5), Direction.DOWN, sourcePos, false
      );
      BlockPlaceContext undersideContext = new BlockPlaceContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, new ItemStack(hopperBlock), undersideHit);
      BlockState undersideState = hopperBlock.getStateForPlacement(undersideContext);
      helper.assertTrue(undersideState != null, "factory hopper placement against a block underside should produce a state");
      helper.assertValueEqual(Direction.DOWN, undersideState.getValue(MachineBlocks.FACING), "factory hopper placed on an underside should keep its output pointing down");

      helper.setBlock(TEST_POS.above(), placedState);
      BlockEntity hopperEntity = helper.getLevel().getBlockEntity(hopperPos);
      BlockEntity sourceEntity = helper.getLevel().getBlockEntity(sourcePos);
      BlockEntity targetEntity = helper.getLevel().getBlockEntity(barrelPos);
      helper.assertTrue(hopperEntity instanceof MachineBlockEntity, "factory hopper should create a machine block entity");
      helper.assertTrue(sourceEntity instanceof Container, "inventory above the hopper should expose a container");
      helper.assertTrue(targetEntity instanceof Container, "barrel below the hopper should expose a container");
      Container source = (Container)sourceEntity;
      Container target = (Container)targetEntity;
      source.setItem(0, new ItemStack(Items.COBBLESTONE));

      MachineBlockEntity hopper = (MachineBlockEntity)hopperEntity;
      hopper.handleGuiAction(player, 3, 4, 0);
      tickMachine(helper, hopper, 12);
      helper.assertTrue(source.getItem(0).isEmpty(), "factory hopper should extract from the inventory above its wide intake");
      helper.assertTrue(target.getItem(0).is(Items.COBBLESTONE), "factory hopper should transfer the extracted item downward");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 120)
   public static void factory_hopper_does_not_extract_when_internal_inventory_is_full(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      BlockPos hopperPos = helper.absolutePos(TEST_POS);
      BlockPos sourcePos = hopperPos.above();
      helper.setBlock(TEST_POS.below(), Blocks.STONE);
      helper.setBlock(TEST_POS.above(), Blocks.CHEST);
      helper.setBlock(
         TEST_POS,
         ((MachineBlocks.DirectionalMachineBlock)ModBlocks.FACTORY_HOPPER.get()).defaultBlockState().setValue(MachineBlocks.FACING, Direction.DOWN)
      );

      BlockEntity hopperEntity = helper.getLevel().getBlockEntity(hopperPos);
      BlockEntity sourceEntity = helper.getLevel().getBlockEntity(sourcePos);
      helper.assertTrue(hopperEntity instanceof MachineBlockEntity, "factory hopper should create a machine block entity");
      helper.assertTrue(sourceEntity instanceof Container, "inventory above the hopper should expose a container");
      MachineBlockEntity hopper = (MachineBlockEntity)hopperEntity;
      Container source = (Container)sourceEntity;
      source.setItem(0, new ItemStack(Items.COBBLESTONE));
      for (int slot = 0; slot < hopper.getContainerSize(); slot++) {
         hopper.setItem(slot, new ItemStack(Items.DIRT, 64));
      }

      hopper.handleGuiAction(player, 3, 4, 0);
      tickMachine(helper, hopper, 12);
      helper.assertValueEqual(1, source.getItem(0).getCount(), "factory hopper should leave source items untouched when its inventory has no capacity");
      for (int slot = 0; slot < hopper.getContainerSize(); slot++) {
         helper.assertValueEqual(64, hopper.getItem(slot).getCount(), "full internal inventory should remain unchanged after a failed pull");
         helper.assertTrue(hopper.getItem(slot).is(Items.DIRT), "failed pull should not replace any full internal slot");
      }
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 120)
   public static void factory_hopper_collection_updates_adjacent_comparator(GameTestHelper helper) {
      BlockPos comparatorPos = TEST_POS.east();
      helper.setBlock(TEST_POS, Blocks.AIR);
      helper.setBlock(comparatorPos.below(), Blocks.STONE);
      helper.setBlock(comparatorPos, (BlockState)Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.WEST));
      helper.setBlock(
         TEST_POS,
         (BlockState)((MachineBlocks.DirectionalMachineBlock)ModBlocks.FACTORY_HOPPER.get()).defaultBlockState().setValue(MachineBlocks.FACING, Direction.UP)
      );
      BlockEntity blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      helper.assertTrue(blockEntity instanceof MachineBlockEntity, "factory hopper should create a machine block entity");
      MachineBlockEntity machine = (MachineBlockEntity)blockEntity;
      helper.assertValueEqual(
         0,
         helper.getLevel().getSignal(helper.absolutePos(comparatorPos), Direction.EAST),
         "empty factory hopper should start with no comparator signal"
      );
      BlockPos itemPos = helper.absolutePos(TEST_POS.below(2));
      ItemEntity looseItem = new ItemEntity(
         helper.getLevel(), itemPos.getX() + 0.5, itemPos.getY() + 0.5, itemPos.getZ() + 0.5, new ItemStack(Items.COBBLESTONE)
      );
      looseItem.setOnGround(true);
      helper.getLevel().addFreshEntity(looseItem);
      tickMachine(helper, machine, 10);
      helper.assertTrue(machine.getItem(0).is(Items.COBBLESTONE), "factory hopper should collect the loose item into inventory");
      helper.runAfterDelay(4L, () -> {
         helper.assertTrue(machine.getItem(0).is(Items.COBBLESTONE), "factory hopper should collect the loose item into inventory");
         BlockEntity comparatorEntity = helper.getLevel().getBlockEntity(helper.absolutePos(comparatorPos));
         helper.assertTrue(comparatorEntity instanceof ComparatorBlockEntity, "factory hopper test comparator should keep its block entity");
         helper.assertTrue(((ComparatorBlockEntity)comparatorEntity).getOutputSignal() > 0, "factory hopper collection should refresh adjacent comparator output");
         helper.succeed();
      });
   }

   @GameTest(template = "empty", timeoutTicks = 120)
   public static void factory_hopper_pulse_mode_collects_without_a_redstone_edge(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      helper.setBlock(TEST_POS, Blocks.AIR);
      helper.setBlock(
         TEST_POS,
         (BlockState)((MachineBlocks.DirectionalMachineBlock)ModBlocks.FACTORY_HOPPER.get()).defaultBlockState().setValue(MachineBlocks.FACING, Direction.UP)
      );
      BlockEntity blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      helper.assertTrue(blockEntity instanceof MachineBlockEntity, "factory hopper should create a machine block entity");
      MachineBlockEntity machine = (MachineBlockEntity)blockEntity;
      MachineMenu menu = new MachineMenu(MachineKind.FACTORY_HOPPER, 7, player.getInventory(), machine, machine.dataAccessForTests());
      menu.handleAction(player, 3, 0, 0);
      BlockPos itemPos = helper.absolutePos(TEST_POS.below(2));
      ItemEntity looseItem = new ItemEntity(
         helper.getLevel(), itemPos.getX() + 0.5, itemPos.getY() + 0.5, itemPos.getZ() + 0.5, new ItemStack(Items.COBBLESTONE)
      );
      looseItem.setOnGround(true);
      helper.getLevel().addFreshEntity(looseItem);
      tickMachine(helper, machine, 20);
      helper.assertTrue(machine.getItem(0).is(Items.COBBLESTONE), "original pulse mode collects independently of output edges");
      helper.assertTrue(!looseItem.isAlive(), "collected item must be removed exactly once");
      menu.handleAction(player, 5, 1, 0);
      tickMachine(helper, machine, 12);
      helper.assertTrue(machine.getItem(0).is(Items.COBBLESTONE), "factory hopper manual trigger should collect loose items before transfer");
      helper.assertTrue(!looseItem.isAlive(), "factory hopper manual trigger should remove the collected loose item entity");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 160)
   public static void factory_hopper_pulse_mode_collects_but_requires_edge_for_output(GameTestHelper helper) {
      Player player = helper.makeMockPlayer(GameType.CREATIVE);
      helper.setBlock(TEST_POS, ModBlocks.FACTORY_HOPPER.get().defaultBlockState().setValue(MachineBlocks.FACING, Direction.UP));
      helper.setBlock(TEST_POS.above(), Blocks.BARREL);
      MachineBlockEntity machine = (MachineBlockEntity)helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS));
      Container target = (Container)helper.getLevel().getBlockEntity(helper.absolutePos(TEST_POS.above()));
      machine.handleGuiAction(player, 3, 0, 0);
      BlockPos itemPos = helper.absolutePos(TEST_POS.below(2));
      ItemEntity looseItem = new ItemEntity(helper.getLevel(), itemPos.getX()+0.5, itemPos.getY()+0.5,
         itemPos.getZ()+0.5, new ItemStack(Items.COBBLESTONE, 3));
      looseItem.setOnGround(true);
      helper.getLevel().addFreshEntity(looseItem);
      tickMachine(helper, machine, 20);
      helper.assertValueEqual(3, machine.getItem(0).getCount(), "pulse input collects without power");
      helper.assertTrue(target.isEmpty(), "pulse output requires its first rising edge");
      helper.setBlock(TEST_POS.south(), Blocks.REDSTONE_BLOCK);
      tickMachine(helper, machine, 12);
      helper.assertValueEqual(1, target.getItem(0).getCount(), "one item sent on rising edge");
      tickMachine(helper, machine, 30);
      helper.assertValueEqual(1, target.getItem(0).getCount(), "held power must not repeat output");
      helper.setBlock(TEST_POS.south(), Blocks.AIR);
      tickMachine(helper, machine, 12);
      helper.assertValueEqual(1, target.getItem(0).getCount(), "normal falling edge must not output");
      helper.setBlock(TEST_POS.south(), Blocks.REDSTONE_BLOCK);
      tickMachine(helper, machine, 12);
      helper.assertValueEqual(2, target.getItem(0).getCount(), "next rising edge sends next item");
      helper.assertValueEqual(1, machine.getItem(0).getCount(), "items conserved");
      helper.succeed();
   }

   @GameTest(template = "empty", timeoutTicks = 80)
   public static void fluid_machines_expose_modded_fluid_handler_capability(GameTestHelper helper) {
      placeMachine(helper, ModBlocks.FLUID_BARREL, MachineKind.FLUID_BARREL);
      IFluidHandler handler = (IFluidHandler)helper.getLevel().getCapability(FluidHandler.BLOCK, helper.absolutePos(TEST_POS), Direction.UP);
      helper.assertTrue(handler != null, "fluid barrel should expose a fluid handler capability for modded pipes");
      helper.assertValueEqual(1, handler.getTanks(), "fluid barrel should expose one tank");
      helper.assertValueEqual(32000, handler.getTankCapacity(0), "fluid barrel tank should expose its internal capacity");
      helper.assertValueEqual(
         1000, handler.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE), "fluid barrel should accept water through the fluid capability"
      );
      helper.assertTrue(handler.getFluidInTank(0).is(Fluids.WATER), "fluid barrel should store inserted water");
      helper.assertValueEqual(250, handler.drain(250, FluidAction.EXECUTE).getAmount(), "fluid barrel should drain through the fluid capability");
      helper.assertValueEqual(750, handler.getFluidInTank(0).getAmount(), "fluid barrel should keep remaining water after drain");
      helper.assertValueEqual(
         0, handler.fill(new FluidStack(Fluids.LAVA, 1000), FluidAction.EXECUTE), "fluid barrel should reject mixing lava into stored water"
      );
      IFluidHandler passiveAccumulator = placeMachine(helper, ModBlocks.PASSIVE_FLUID_ACCUMULATOR, MachineKind.PASSIVE_FLUID_ACCUMULATOR)
         .fluidHandler(Direction.UP);
      helper.assertTrue(passiveAccumulator != null, "passive fluid accumulator should expose a direct fluid handler");
      helper.assertValueEqual(
         1000,
         passiveAccumulator.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE),
         "passive fluid accumulator should accept water through the fluid capability"
      );
      helper.assertTrue(passiveAccumulator.getFluidInTank(0).is(Fluids.WATER), "passive fluid accumulator should report inserted water");
      helper.succeed();
   }

   private static void assertRecipe(GameTestHelper helper, String name) {
      ResourceLocation id = ResourceLocation.fromNamespaceAndPath("immersive_engineer_decor_controls_tool_reforged", name);
      helper.assertTrue(helper.getLevel().getRecipeManager().byKey(id).isPresent(), "missing recipe " + id);
   }

   private static void assertLabeledCrateLabelBehavior(GameTestHelper helper, MachineBlockEntity machine) {
      String longLine = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
      machine.setLabeledCrateLabel("Bolts", longLine);
      helper.assertValueEqual("Bolts", machine.labelLine(0), "labeled crate should store first label line");
      helper.assertValueEqual(longLine.substring(0, 24), machine.labelLine(1), "labeled crate should trim long label lines safely");
      CompoundTag saved = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
      MachineBlockEntity loaded = new MachineBlockEntity(machine.getBlockPos(), machine.getBlockState());
      loaded.loadWithComponents(saved, helper.getLevel().registryAccess());
      helper.assertValueEqual(machine.labelLine(0), loaded.labelLine(0), "labeled crate should reload first label line from saved NBT");
      helper.assertValueEqual(machine.labelLine(1), loaded.labelLine(1), "labeled crate should reload second label line from saved NBT");
      CompoundTag updateTag = machine.getUpdateTag(helper.getLevel().registryAccess());
      MachineBlockEntity synced = new MachineBlockEntity(machine.getBlockPos(), machine.getBlockState());
      synced.loadWithComponents(updateTag, helper.getLevel().registryAccess());
      helper.assertValueEqual(machine.labelLine(0), synced.labelLine(0), "labeled crate update tag should sync first label line");
      helper.assertValueEqual(machine.labelLine(1), synced.labelLine(1), "labeled crate update tag should sync second label line");
      BlockPos pos = TEST_POS;
      BlockState state = (BlockState)((MachineBlocks.LabeledCrateBlock)ModBlocks.LABELED_CRATE.get())
         .defaultBlockState()
         .setValue(MachineBlocks.HORIZONTAL_FACING, Direction.NORTH);
      BlockHitResult labelHit = new BlockHitResult(new Vec3(pos.getX() + 0.5, pos.getY() + 0.47, pos.getZ()), Direction.NORTH, pos, false);
      BlockHitResult outsideHit = new BlockHitResult(new Vec3(pos.getX() + 0.1, pos.getY() + 0.47, pos.getZ()), Direction.NORTH, pos, false);
      BlockHitResult wrongFaceHit = new BlockHitResult(new Vec3(pos.getX() + 0.5, pos.getY() + 0.47, pos.getZ() + 1.0), Direction.SOUTH, pos, false);
      helper.assertTrue(MachineBlocks.LabeledCrateBlock.isLabelHit(state, labelHit), "label plate hit should open label editing");
      helper.assertTrue(!MachineBlocks.LabeledCrateBlock.isLabelHit(state, outsideHit), "outside crate face hit should keep normal crate behavior");
      helper.assertTrue(!MachineBlocks.LabeledCrateBlock.isLabelHit(state, wrongFaceHit), "non-label face hit should keep normal crate behavior");
   }

   private static void assertMenuEnergyCapacity(
      GameTestHelper helper,
      Player player,
      BlockPos pos,
      DeferredBlock<? extends MachineBlocks.MachineBlock> block,
      MachineKind kind,
      int expectedCapacity
   ) {
      MachineBlockEntity machine = placeMachineAt(helper, pos, block, kind);
      MachineMenu menu = new MachineMenu(kind, 1, player.getInventory(), machine,
         kind == MachineKind.SMALL_MINERAL_SMELTER ? machine.mineralSmelterUiDataAccessForTests() : machine.dataAccessForTests());
      helper.assertValueEqual(expectedCapacity, menu.energyCapacity(), kind.registryName() + " menu should expose its full FE capacity");
      menu.removed(player);
   }

   private static void assertMenuEnergyStored(
      GameTestHelper helper,
      Player player,
      BlockPos pos,
      DeferredBlock<? extends MachineBlocks.MachineBlock> block,
      MachineKind kind,
      int storedEnergy
   ) {
      MachineBlockEntity machine = placeMachineAt(helper, pos, block, kind);
      IEnergyStorage energyStorage = machine.energyStorage(null);
      helper.assertTrue(energyStorage != null, kind.registryName() + " should expose FE storage");
      helper.assertValueEqual(storedEnergy, energyStorage.receiveEnergy(storedEnergy, false), kind.registryName() + " test setup should charge FE storage");
      MachineMenu menu = new MachineMenu(kind, 1, player.getInventory(), machine,
         kind == MachineKind.SMALL_MINERAL_SMELTER ? machine.mineralSmelterUiDataAccessForTests() : machine.dataAccessForTests());
      helper.assertValueEqual(storedEnergy, menu.energyStored(), kind.registryName() + " menu should expose its synced stored FE");
      menu.removed(player);
   }

   private static void assertMenuProgress(
      GameTestHelper helper,
      Player player,
      BlockPos pos,
      DeferredBlock<? extends MachineBlocks.MachineBlock> block,
      MachineKind kind,
      int elapsed,
      int total,
      int expectedPercent
   ) {
      MachineBlockEntity machine = placeMachineAt(helper, pos, block, kind);
      MachineMenu menu;
      if (kind == MachineKind.SMALL_MINERAL_SMELTER) {
         SimpleContainerData guiData = new SimpleContainerData(MachineMenu.SMALL_MINERAL_SMELTER_V05_DATA_COUNT);
         guiData.set(MachineMenu.SMS_UI_FLAGS, 3);
         guiData.set(MachineMenu.SMS_UI_BATCH_PROGRESS, elapsed);
         menu = new MachineMenu(kind, 1, player.getInventory(), machine, guiData);
      } else {
         menu = new MachineMenu(kind, 1, player.getInventory(), machine, machine.dataAccessForTests());
         switch (kind) {
            case SMALL_LAB_FURNACE, SMALL_ELECTRICAL_FURNACE -> {
               machine.dataAccessForTests().set(2, elapsed);
               machine.dataAccessForTests().set(3, total);
            }
            case SMALL_BLOCK_BREAKER -> {
               machine.dataAccessForTests().set(1, elapsed);
               machine.dataAccessForTests().set(3, total);
            }
            case SMALL_FREEZER -> machine.dataAccessForTests().set(1, elapsed);
            default -> throw new IllegalArgumentException("Unsupported progress test kind " + kind);
         }
      }

      helper.assertValueEqual(expectedPercent, menu.progress(), kind.registryName() + " menu should report normalized progress percent");
      menu.removed(player);
   }

   private static MachineBlockEntity placeMachine(GameTestHelper helper, DeferredBlock<? extends MachineBlocks.MachineBlock> block, MachineKind kind) {
      return placeMachineAt(helper, TEST_POS, block, kind);
   }

   private static MachineBlockEntity placeMachineAt(
      GameTestHelper helper, BlockPos pos, DeferredBlock<? extends MachineBlocks.MachineBlock> block, MachineKind kind
   ) {
      helper.setBlock(pos, Blocks.AIR);
      helper.setBlock(pos, ((MachineBlocks.MachineBlock)block.get()).defaultBlockState());
      BlockEntity blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
      helper.assertTrue(blockEntity instanceof MachineBlockEntity, kind.registryName() + " should create a machine block entity");
      return (MachineBlockEntity)blockEntity;
   }

   private static void attachTestMenu(GameTestHelper helper, Player player, MachineMenu menu, BlockPos machinePos) {
      BlockPos absolutePos = helper.absolutePos(machinePos);
      player.setPos(absolutePos.getX() + 0.5, absolutePos.getY() + 0.5, absolutePos.getZ() + 0.5);
      player.containerMenu = menu;
      helper.assertTrue(menu.stillValid(player), "the simulated player should have the active, in-range machine menu");
   }

   private static Direction thermalRear(MachineBlockEntity machine) {
      return machine.getBlockState().getValue(MachineBlocks.HORIZONTAL_FACING).getOpposite();
   }

   private static void tickMachine(GameTestHelper helper, MachineBlockEntity machine, int times) {
      for (int i = 0; i < times; i++) {
         MachineBlockEntity.serverTick(helper.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
      }
   }

   private static void setBlockBreakerTargetData(SimpleContainerData data, int blockId) {
      int safeBlockId = Math.max(0, blockId);
      data.set(11, safeBlockId & 0x7FFF);
      data.set(12, (safeBlockId >>> 15) & 0x7FFF);
      data.set(13, safeBlockId >>> 30);
   }

   private static boolean invokeBlockBreakerPreflight(MachineBlockEntity machine, BlockPos target, BlockState targetState) {
      return invokeBlockBreakerStorageMethod(machine, "canBlockBreakerStoreDrops", target, targetState);
   }

   private static boolean invokeBlockBreakerDropStorage(MachineBlockEntity machine, BlockPos target, BlockState targetState) {
      return invokeBlockBreakerStorageMethod(machine, "destroyBlockIntoDropBuffer", target, targetState);
   }

   private static boolean invokeBlockBreakerStorageMethod(MachineBlockEntity machine, String methodName, BlockPos target, BlockState targetState) {
      try {
         java.lang.reflect.Method method = MachineBlockEntity.class.getDeclaredMethod(methodName, BlockPos.class, BlockState.class);
         if (!method.trySetAccessible()) {
            throw new AssertionError("Could not access Block Breaker storage method " + methodName);
         }
         return (boolean)method.invoke(machine, target, targetState);
      } catch (ReflectiveOperationException exception) {
         throw new AssertionError("Could not run Block Breaker storage method " + methodName, exception);
      }
   }

   private static void invokeFactoryHopperPull(MachineBlockEntity hopper, Direction sourceDirection) {
      try {
         java.lang.reflect.Method method = MachineBlockEntity.class.getDeclaredMethod("pullItems", Direction.class, int.class);
         if (!method.trySetAccessible()) {
            throw new AssertionError("Could not access Factory Hopper item transfer");
         }
         method.invoke(hopper, sourceDirection, 1);
      } catch (ReflectiveOperationException exception) {
         throw new AssertionError("Could not run Factory Hopper item transfer", exception);
      }
   }

   private static int countItems(MachineBlockEntity machine, Item item, int... slots) {
      int count = 0;

      for (int slot : slots) {
         ItemStack stack = machine.getItem(slot);
         if (stack.is(item)) {
            count += stack.getCount();
         }
      }

      return count;
   }

   private static int countItem(Inventory inventory, Item item) {
      int count = 0;

      for (int i = 0; i < inventory.getContainerSize(); i++) {
         ItemStack stack = inventory.getItem(i);
         if (stack.is(item)) {
            count += stack.getCount();
         }
      }

      return count;
   }

   private record MachineEntry(DeferredBlock<? extends MachineBlocks.MachineBlock> block, MachineKind kind, int expectedSlots, String textureName) {
   }
}
