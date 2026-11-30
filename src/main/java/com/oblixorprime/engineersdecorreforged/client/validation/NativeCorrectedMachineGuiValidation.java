package com.oblixorprime.engineersdecorreforged.client.validation;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import com.oblixorprime.engineersdecorreforged.ModBlocks;
import com.oblixorprime.engineersdecorreforged.client.MachineScreen;
import com.oblixorprime.engineersdecorreforged.client.ThermalVerticalScreen;
import com.oblixorprime.engineersdecorreforged.menu.MachineMenu;
import com.oblixorprime.engineersdecorreforged.utility.Gui11V5CRuntimeGeometry;
import com.oblixorprime.engineersdecorreforged.utility.MachineBlockEntity;
import com.oblixorprime.engineersdecorreforged.utility.MachineBlocks;
import com.oblixorprime.engineersdecorreforged.utility.MachineKind;
import com.oblixorprime.engineersdecorreforged.utility.MachineLayout;
import com.oblixorprime.engineersdecorreforged.utility.FreezerReferenceGeometry;
import com.oblixorprime.engineersdecorreforged.utility.ThermalVerticalGeometry;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.BufferUtils;

/**
 * Native integrated-client captures for seven registered machine menus.
 * The current Freezer is the thermal vertical screen; it is not a MachineScreen.
 * Tree Cutter V3 is qualified independently by tree-cutter-v3-native.yml; this suite
 * deliberately makes no claim about that screen or the superseded legacy badge.
 */
final class NativeCorrectedMachineGuiValidation {
   private static final String SUITE = "native-corrected-machine-gui-v1";
   private static final BlockPos POS = new BlockPos(0, 80, 0);
   private static final List<Spec> SPECS = List.of(
      new Spec(MachineKind.FLUID_BARREL, "fluid_barrel", ModBlocks.FLUID_BARREL.get(), Fluids.WATER),
      new Spec(MachineKind.SMALL_MILKING_MACHINE, "small_milking_machine", ModBlocks.SMALL_MILKING_MACHINE.get(), null),
      new Spec(MachineKind.SMALL_BLOCK_BREAKER, "small_block_breaker", ModBlocks.SMALL_BLOCK_BREAKER.get(), null),
      new Spec(MachineKind.SMALL_SOLAR_PANEL, "small_solar_panel", ModBlocks.SMALL_SOLAR_PANEL.get(), null),
      new Spec(MachineKind.SMALL_FREEZER, "small_freezer", ModBlocks.SMALL_FREEZER.get(), null),
      new Spec(MachineKind.SMALL_FLUID_FUNNEL, "small_fluid_funnel", ModBlocks.SMALL_FLUID_FUNNEL.get(), Fluids.WATER),
      new Spec(MachineKind.PASSIVE_FLUID_ACCUMULATOR, "passive_fluid_accumulator", ModBlocks.PASSIVE_FLUID_ACCUMULATOR.get(), Fluids.WATER)
   );
   private static final String[] STATES = {"empty", "mid", "full"};

   private enum Stage {
      WAIT_SETUP, WAIT_MENU, WAIT_STATE, WAIT_PANEL_CAPTURE, WAIT_FREEZER_NEAR_END, WAIT_FREEZER_CAPTURE, WAIT_HOVER,
      WAIT_MILKING_INPUT, WAIT_MILKING_INPUT_CAPTURE, WAIT_MILKING_OUTPUT,
      WAIT_MILKING_OUTPUT_CAPTURE, WAIT_MILKING_TRANSFER, DONE
   }

   private static Stage stage;
   private static CompletableFuture<?> pending;
   // Owned by the integrated server thread; only this isolated fixture freezes ticking.
   private static boolean freezerSnapshotHeld;
   private static boolean freezerPreviouslyFrozen;
   private static int ticks;
   private static int specIndex;
   private static int stateIndex;
   private static MachineBlockEntity serverMachine;
   private static int serverMenuId = -1;
   private static String serverMenuIdentity = "";
   private static Path gameDirectory;
   private static Path screenshots;
   private static String nonce;
   private static String executedSourceSha;
   private static String pullRequestHeadSha;
   private static String language;
   private static JsonObject milkingCaseProof;
   private static JsonObject milkingInputTransfer;
   private static JsonObject milkingOutputTransfer;
   private static final Consumer<ScreenEvent.Render.Post> MILKING_FRAME_OBSERVER =
      NativeCorrectedMachineGuiValidation::observeMilkingFrame;
   private static Screen renderedMilkingScreen;
   private static int renderedMilkingAmount;
   private static final JsonArray CAPTURES = new JsonArray();
   private static final JsonArray CASES = new JsonArray();

   private NativeCorrectedMachineGuiValidation() {}

   static void begin(Minecraft mc, Path directory, String runNonce) {
      require(mc.getSingleplayerServer() != null && mc.player != null,
         "Corrected GUI fixture requires an integrated player");
      require("false".equals(System.getProperty("iedctr.dev.barrelV5Reference")),
         "Corrected GUI Barrel coverage requires explicit legacy diagnostic selection");
      require("false".equals(System.getProperty("iedctr.dev.solarV2Reference")),
         "Corrected GUI Solar coverage requires explicit legacy diagnostic selection");
      require("false".equals(System.getProperty(MachineMenu.DEV_FREEZER_LIVE_ENERGY_PROPERTY))
         && System.getProperty(MachineMenu.DEV_FREEZER_REFERENCE_PROPERTY) == null,
         "Corrected GUI Freezer coverage requires explicit legacy diagnostic selection and no exact snapshot");
      gameDirectory = directory;
      nonce = runNonce;
      executedSourceSha = System.getProperty("iedctr.executedSourceSha", "");
      pullRequestHeadSha = System.getProperty("iedctr.pullRequestHeadSha", "");
      language = System.getProperty("iedctr.machineGuiLanguage", "");
      require(executedSourceSha.matches("[0-9a-f]{40}"), "Fixture requires the executed source SHA");
      require(pullRequestHeadSha.matches("[0-9a-f]{40}"), "Fixture requires the exact PR head SHA");
      require(language.equals("en_us") || language.equals("fr_fr"), "Fixture language must be en_us or fr_fr");
      screenshots = gameDirectory.resolve("corrected-machine-gui-screenshots");
      require(!Files.exists(screenshots), "Refusing stale corrected-machine GUI screenshots");
      while (CAPTURES.size() > 0) CAPTURES.remove(CAPTURES.size() - 1);
      while (CASES.size() > 0) CASES.remove(CASES.size() - 1);
      specIndex = 0;
      stateIndex = 0;
      ticks = 0;
      serverMachine = null;
      serverMenuId = -1;
      serverMenuIdentity = "";
      milkingCaseProof = null;
      milkingInputTransfer = null;
      milkingOutputTransfer = null;
      scheduleMachine(mc, 0);
      stage = Stage.WAIT_SETUP;
      NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, ScreenEvent.Render.Post.class, MILKING_FRAME_OBSERVER);
   }

   private static void observeMilkingFrame(ScreenEvent.Render.Post event) {
      if (stage == Stage.WAIT_PANEL_CAPTURE && event.getScreen() instanceof MachineScreen.SmallMilkingMachineScreen screen
         && screen.isSuppressTooltipsForPanelCapture() && Minecraft.getInstance().getOverlay() == null) {
         renderedMilkingScreen = screen;
         renderedMilkingAmount = ((MachineMenu)screen.getMenu()).fluidAmount();
      }
   }

   static boolean tick(Minecraft mc, Path directory, String runNonce) throws Exception {
      require(nonce.equals(runNonce) && directory.equals(gameDirectory), "Corrected GUI fixture identity changed");
      switch (stage) {
         case WAIT_SETUP -> {
            if (++ticks > 300) throw new IllegalStateException("Integrated server did not prepare a corrected GUI");
            if (!pending.isDone()) return false;
            pending.join();
            ticks = 0;
            stage = Stage.WAIT_MENU;
            return false;
         }
         case WAIT_MENU -> {
            Spec spec = SPECS.get(specIndex);
            if (++ticks > 300) throw new IllegalStateException("Real corrected machine screen did not open for "
               + spec.id() + " (" + spec.kind() + "): " + describeClientMenu(mc, spec));
            MachineMenu menu = currentExpectedMenu(mc, spec);
            if (menu == null) return false;
            verifyMenuGeometry(mc, menu, spec);
            if (ticks < 15) return false;
            stateIndex = 0;
            scheduleState(mc, 0);
            stage = Stage.WAIT_STATE;
            ticks = 0;
            return false;
         }
         case WAIT_STATE -> {
            if (++ticks > 300) throw new IllegalStateException("Corrected GUI live state did not synchronize");
            if (!pending.isDone()) return false;
            pending.join();
            Spec spec = SPECS.get(specIndex);
            MachineMenu menu = currentExpectedMenu(mc, spec);
            if (menu == null) return false;
            if (!stateIsVisible(menu, SPECS.get(specIndex), stateIndex)) return false;
            if (SPECS.get(specIndex).kind() == MachineKind.SMALL_FREEZER && stateIndex == 1
               && menu.freezerProgressTicks() < 30) return false;
            if (ticks < 6) return false;
            if (mc.screen instanceof MachineScreen screen) screen.setSuppressTooltipsForPanelCapture(true);
            moveCursorOutsidePanel(mc);
            renderedMilkingScreen = null;
            stage = Stage.WAIT_PANEL_CAPTURE;
            ticks = 0;
            return false;
         }
         case WAIT_PANEL_CAPTURE -> {
            if (++ticks > 300) throw new IllegalStateException("No frame rendered the synchronized panel state");
            if (ticks < 3) return false;
            Spec spec = SPECS.get(specIndex);
            MachineMenu menu = currentExpectedMenu(mc, spec);
            if (menu == null || !stateIsVisible(menu, spec, stateIndex)) {
               throw new IllegalStateException("Corrected GUI changed before its clean panel capture");
            }
            if (menu.kind() == MachineKind.SMALL_MILKING_MACHINE
               && (renderedMilkingScreen != mc.screen || renderedMilkingAmount != menu.fluidAmount())) return false;
            String state = stateIndex == 2 ? "full-hover" : STATES[stateIndex];
            JsonObject capture = captureCurrentScreen(mc, menu, spec, state);
            if (menu.kind() == MachineKind.SMALL_MILKING_MACHINE) {
               capture.addProperty("rendered_fluid_amount", renderedMilkingAmount);
            }
            if (stateIndex == 2) {
               if (mc.screen instanceof MachineScreen screen) screen.setSuppressTooltipsForPanelCapture(false);
               moveCursorToFirstSlot(mc, menu, spec);
               stage = Stage.WAIT_HOVER;
               ticks = 0;
               return false;
            }
            if (menu.kind() == MachineKind.SMALL_FREEZER && stateIndex == 1) {
               scheduleFreezerNearEnd(mc);
               stage = Stage.WAIT_FREEZER_NEAR_END;
               ticks = 0;
               return false;
            }
            stateIndex++;
            scheduleState(mc, stateIndex);
            stage = Stage.WAIT_STATE;
            ticks = 0;
            return false;
         }
         case WAIT_FREEZER_NEAR_END -> {
            if (++ticks > 60) throw new IllegalStateException("Freezer near-end GUI state did not synchronize");
            if (!pending.isDone()) return false;
            pending.join();
            MachineMenu menu = currentExpectedMenu(mc, SPECS.get(specIndex));
            if (menu == null || menu.kind() != MachineKind.SMALL_FREEZER) return false;
            if (menu.freezerProgressTicks() < MachineBlockEntity.FREEZER_PROCESS_TICKS - 2) return false;
            require(menu.freezerProgressTicks() < MachineBlockEntity.FREEZER_PROCESS_TICKS,
               "Freezer fixture completed before its near-end frame could be captured");
            stage = Stage.WAIT_FREEZER_CAPTURE;
            ticks = 0;
            return false;
         }
         case WAIT_FREEZER_CAPTURE -> {
            // Wait for rendered frames after the synchronized fields arrive.
            if (++ticks < 3) return false;
            MachineMenu menu = currentExpectedMenu(mc, SPECS.get(specIndex));
            require(menu != null, "Freezer snapshot screen/menu disappeared: " + describeClientMenu(mc, SPECS.get(specIndex)));
            require(menu.kind() == MachineKind.SMALL_FREEZER && menu.containerId == serverMenuId
               && menu.freezerProgressTicks() >= MachineBlockEntity.FREEZER_PROCESS_TICKS - 2
               && menu.freezerProgressTicks() < MachineBlockEntity.FREEZER_PROCESS_TICKS,
               "Freezer snapshot changed before capture");
            captureCurrentScreen(mc, menu, SPECS.get(specIndex), "near-end");
            restoreFreezerSnapshot(mc);
            stateIndex++;
            scheduleState(mc, stateIndex);
            stage = Stage.WAIT_STATE;
            ticks = 0;
            return false;
         }
         case WAIT_HOVER -> {
            if (++ticks < 6) return false;
            Spec spec = SPECS.get(specIndex);
            MachineMenu menu = currentExpectedMenu(mc, spec);
            if (menu == null || !stateIsVisible(menu, spec, 2)) {
               throw new IllegalStateException("Corrected GUI changed before its hover capture");
            }
            int targetX, targetY;
            if (spec.kind() == MachineKind.SMALL_FREEZER) {
               var target = ThermalVerticalGeometry.slot(0, spec.kind());
               targetX = target.x(); targetY = target.y();
            } else {
               var target = expectedMachineAnchor(menu, 0);
               targetX = target.x(); targetY = target.y();
            }
            JsonObject hover = new JsonObject();
            hover.addProperty("slot_index", menu.getSlot(0).getSlotIndex());
            hover.addProperty("slot_local_x", targetX);
            hover.addProperty("slot_local_y", targetY);
            double centerX, centerY;
            boolean hoverVerified;
            if (mc.screen instanceof ThermalVerticalScreen thermal && spec.kind() == MachineKind.SMALL_FREEZER) {
               var view = FreezerReferenceGeometry.fitCanvas(mc.getWindow().getGuiScaledWidth(),
                  mc.getWindow().getGuiScaledHeight(), ThermalVerticalGeometry.CANVAS_WIDTH,
                  ThermalVerticalGeometry.CANVAS_HEIGHT, 0.78F);
               centerX = view.screenX(targetX + 8); centerY = view.screenY(targetY + 8);
               hoverVerified = thermal.validationSlotHoveredAt(0, centerX, centerY);
            } else if (mc.screen instanceof MachineScreen screen) {
               var view = panelView(screen, menu);
               centerX = view.screenX(targetX + 8);
               centerY = view.screenY(targetY + 8);
               hoverVerified = screen.isMachineSlotHoveredAt(0, centerX, centerY);
            } else {
               throw new IllegalStateException("Expected GUI class disappeared before hover: " + describeClientMenu(mc, spec));
            }
            hover.addProperty("slot_hitbox_center_verified", hoverVerified);
            require(hover.get("slot_hitbox_center_verified").getAsBoolean(), "First machine slot does not hover at its center");
            JsonObject panelCapture = CAPTURES.get(CAPTURES.size() - 1).getAsJsonObject();
            captureHoverWindow(mc, panelCapture, hover);
            JsonObject result = spec.kind() == MachineKind.SMALL_FREEZER
               ? thermalCaseProof(mc, (ThermalVerticalScreen)mc.screen, menu, spec)
               : caseProof(mc, (MachineScreen)mc.screen, menu, spec);
            if (menu.kind() == MachineKind.SMALL_MILKING_MACHINE) {
               milkingCaseProof = result;
               scheduleMilkingInput(mc);
               stage = Stage.WAIT_MILKING_INPUT;
               ticks = 0;
               return false;
            }
            CASES.add(result);
            specIndex++;
            if (specIndex >= SPECS.size()) {
               writeProof(mc, runNonce);
               stage = Stage.DONE;
               return true;
            }
            scheduleMachine(mc, specIndex);
            stage = Stage.WAIT_SETUP;
            ticks = 0;
            return false;
         }
         case WAIT_MILKING_INPUT -> {
            if (++ticks > 300) throw new IllegalStateException("Milking input quick-move did not synchronize");
            if (!pending.isDone()) return false;
            pending.join();
            if (!(mc.screen instanceof MachineScreen screen)
               || !(mc.player.containerMenu instanceof MachineMenu menu)
               || menu.kind() != MachineKind.SMALL_MILKING_MACHINE || menu.containerId != serverMenuId) return false;
            if (!milkingInputVisible(menu, mc.player.getInventory()) || ticks < 6) return false;
            screen.setSuppressTooltipsForPanelCapture(true);
            moveCursorOutsidePanel(mc);
            stage = Stage.WAIT_MILKING_INPUT_CAPTURE;
            ticks = 0;
            return false;
         }
         case WAIT_MILKING_INPUT_CAPTURE -> {
            if (++ticks < 3) return false;
            if (!(mc.screen instanceof MachineScreen screen)
               || !(mc.player.containerMenu instanceof MachineMenu menu)
               || menu.kind() != MachineKind.SMALL_MILKING_MACHINE || menu.containerId != serverMenuId
               || !milkingInputVisible(menu, mc.player.getInventory())) {
               throw new IllegalStateException("Milking input ItemStack changed before its native capture");
            }
            capture(mc, screen, menu, SPECS.get(specIndex), "input-occupied");
            scheduleMilkingOutput(mc);
            stage = Stage.WAIT_MILKING_OUTPUT;
            ticks = 0;
            return false;
         }
         case WAIT_MILKING_OUTPUT -> {
            if (++ticks > 300) throw new IllegalStateException("Milking output ItemStack did not synchronize");
            if (!pending.isDone()) return false;
            pending.join();
            if (!(mc.screen instanceof MachineScreen screen)
               || !(mc.player.containerMenu instanceof MachineMenu menu)
               || menu.kind() != MachineKind.SMALL_MILKING_MACHINE || menu.containerId != serverMenuId) return false;
            if (!milkingOutputVisible(menu, mc.player.getInventory()) || ticks < 6) return false;
            stage = Stage.WAIT_MILKING_OUTPUT_CAPTURE;
            ticks = 0;
            return false;
         }
         case WAIT_MILKING_OUTPUT_CAPTURE -> {
            if (++ticks < 3) return false;
            if (!(mc.screen instanceof MachineScreen screen)
               || !(mc.player.containerMenu instanceof MachineMenu menu)
               || menu.kind() != MachineKind.SMALL_MILKING_MACHINE || menu.containerId != serverMenuId
               || !milkingOutputVisible(menu, mc.player.getInventory())) {
               throw new IllegalStateException("Milking output ItemStack changed before its native capture");
            }
            capture(mc, screen, menu, SPECS.get(specIndex), "output-occupied");
            scheduleMilkingOutputTransfer(mc);
            stage = Stage.WAIT_MILKING_TRANSFER;
            ticks = 0;
            return false;
         }
         case WAIT_MILKING_TRANSFER -> {
            if (++ticks > 300) throw new IllegalStateException("Milking output quick-move did not synchronize");
            if (!pending.isDone()) return false;
            pending.join();
            if (!(mc.player.containerMenu instanceof MachineMenu menu)
               || menu.kind() != MachineKind.SMALL_MILKING_MACHINE || menu.containerId != serverMenuId) return false;
            if (!milkingTransferVisible(menu, mc.player.getInventory()) || ticks < 6) return false;
            require(milkingCaseProof != null && milkingInputTransfer != null && milkingOutputTransfer != null,
               "Milking real-item quick-move proof is incomplete");
            JsonArray capturedStates = milkingCaseProof.getAsJsonArray("captured_states");
            capturedStates.add("input-occupied");
            capturedStates.add("output-occupied");
            JsonObject itemTransfers = new JsonObject();
            itemTransfers.add("player_to_machine_input", milkingInputTransfer.deepCopy());
            itemTransfers.add("machine_output_to_player", milkingOutputTransfer.deepCopy());
            milkingCaseProof.add("slot_item_transfers", itemTransfers);
            CASES.add(milkingCaseProof);
            milkingCaseProof = null;
            milkingInputTransfer = null;
            milkingOutputTransfer = null;
            specIndex++;
            if (specIndex >= SPECS.size()) {
               writeProof(mc, runNonce);
               stage = Stage.DONE;
               return true;
            }
            scheduleMachine(mc, specIndex);
            stage = Stage.WAIT_SETUP;
            ticks = 0;
            return false;
         }
         case DONE -> { return true; }
      }
      throw new IllegalStateException("Unexpected corrected GUI fixture stage: " + stage);
   }

   private static void scheduleMachine(Minecraft mc, int index) {
      scheduleMachine(mc, SPECS.get(index));
   }

   private static MachineMenu currentExpectedMenu(Minecraft mc, Spec spec) {
      if (mc.player == null || !(mc.player.containerMenu instanceof MachineMenu menu)
         || menu.kind() != spec.kind() || menu.containerId != serverMenuId
         || !menu.getClass().getName().equals(serverMenuIdentity)) return null;
      boolean expectedScreen = spec.kind() == MachineKind.SMALL_FREEZER
         ? mc.screen instanceof ThermalVerticalScreen
         : mc.screen instanceof MachineScreen;
      return expectedScreen ? menu : null;
   }

   private static String describeClientMenu(Minecraft mc, Spec expected) {
      String screen = mc.screen == null ? "<none>" : mc.screen.getClass().getName();
      if (mc.player == null || mc.player.containerMenu == null)
         return "expected=" + expected.id() + ", clientScreen=" + screen + ", clientMenu=<none>, serverMenuId=" + serverMenuId;
      var client = mc.player.containerMenu;
      String kind = client instanceof MachineMenu menu ? menu.kind().name() : "<not-machine-menu>";
      String clientId = Integer.toString(client.containerId);
      return "expected=" + expected.id() + "/" + expected.kind()
         + ", clientScreen=" + screen + ", clientMenu=" + client.getClass().getName()
         + ", clientKind=" + kind + ", clientMenuId=" + clientId
         + ", serverMenu=" + serverMenuIdentity + ", serverMenuId=" + serverMenuId;
   }

   private static void verifyMenuGeometry(Minecraft mc, MachineMenu menu, Spec spec) {
      if (spec.kind() == MachineKind.SMALL_FREEZER) {
         require(mc.screen instanceof ThermalVerticalScreen,
            "Current Freezer must open ThermalVerticalScreen: " + describeClientMenu(mc, spec));
         verifyThermalMenuGeometry(menu);
         return;
      }
      require(mc.screen instanceof MachineScreen,
         "Expected registered MachineScreen for " + spec.id() + ": " + describeClientMenu(mc, spec));
      verifyMenuGeometry((MachineScreen)mc.screen, menu, spec);
   }

   private static void verifyThermalMenuGeometry(MachineMenu menu) {
      MachineKind kind = MachineKind.SMALL_FREEZER;
      ThermalVerticalGeometry.validate(kind);
      require(menu.thermalVerticalPresentation() && menu.visibleMachineSlots() == 3 && menu.slots.size() == 39,
         "Thermal Freezer protocol lattice must retain 39 menu entries with reserved index 1 hidden");
      require(!menu.getSlot(1).isActive() && !menu.getSlot(1).mayPlace(new ItemStack(Items.STONE)),
         "Thermal Freezer reserved slot must stay hidden and reject insertion");
      HashSet<String> positions = new HashSet<>();
      int visible = 0;
      for (int menuIndex = 0; menuIndex < menu.slots.size(); menuIndex++) {
         var actual = menu.getSlot(menuIndex);
         if (menuIndex == 1) continue;
         var expected = ThermalVerticalGeometry.slot(menuIndex, kind);
         int backingIndex = menuIndex < 3 ? menuIndex
            : menuIndex < 30 ? 9 + menuIndex - 3 : menuIndex - 30;
         require(actual.isActive() && actual.getSlotIndex() == backingIndex
            && actual.x == expected.x() && actual.y == expected.y()
            && actual.x >= 0 && actual.y >= 0
            && actual.x + 16 <= ThermalVerticalGeometry.CANVAS_WIDTH
            && actual.y + 16 <= ThermalVerticalGeometry.CANVAS_HEIGHT,
            "Thermal Freezer slot differs from vertical art anchor at menu index " + menuIndex);
         require(positions.add(actual.x + ":" + actual.y),
            "Thermal Freezer repeats a visible 16x16 slot at menu index " + menuIndex);
         visible++;
      }
      require(visible == ThermalVerticalGeometry.VISIBLE_SLOTS,
         "Thermal Freezer must expose exactly 38 unique 16x16 item slots");
   }

   private static void scheduleMachine(Minecraft mc, Spec spec) {
      UUID playerId = mc.player.getUUID();
      var server = mc.getSingleplayerServer();
      pending = server.submit(() -> {
         ServerPlayer player = server.getPlayerList().getPlayer(playerId);
         require(player != null, "Integrated server player disappeared before GUI setup");
         player.closeContainer();
         var level = player.serverLevel();
         player.setGameMode(GameType.CREATIVE);
         player.getInventory().clearContent();
         player.getInventory().setItem(0, new ItemStack(Items.BUCKET));
         player.connection.teleport(POS.getX() + 0.5, POS.getY() + 1.0, POS.getZ() + 3.5, 180.0F, 0.0F);
         level.setBlock(POS.below(), Blocks.STONE.defaultBlockState(), 3);
         level.setBlock(POS, Blocks.AIR.defaultBlockState(), 3);
         level.setBlock(POS, spec.block().defaultBlockState(), 3);
         if (!(level.getBlockEntity(POS) instanceof MachineBlockEntity machine)
            || machine.kind() != spec.kind()) {
            throw new IllegalStateException("Fixture failed to place " + spec.kind());
         }
         if (spec.kind() == MachineKind.SMALL_SOLAR_PANEL) level.setDayTime(18000L);
         serverMachine = machine;
         setState(machine, spec, 0);
         if (player.openMenu(machine).isEmpty()) throw new IllegalStateException("Server refused " + spec.kind() + " menu");
         if (!(player.containerMenu instanceof MachineMenu menu)
            || menu.kind() != spec.kind() || !menu.stillValid(player)
            || menu.visibleMachineSlots() != menu.layout().machineSlots().size()
            || menu.slots.size() != menu.visibleMachineSlots() + 36) {
            throw new IllegalStateException("Server opened the wrong menu or slot lattice for " + spec.kind());
         }
         serverMenuId = menu.containerId;
         serverMenuIdentity = menu.getClass().getName();
         menu.broadcastChanges();
      });
   }

   private static void scheduleState(Minecraft mc, int nextState) {
      UUID playerId = mc.player.getUUID();
      Spec spec = SPECS.get(specIndex);
      var server = mc.getSingleplayerServer();
      pending = server.submit(() -> {
         ServerPlayer player = server.getPlayerList().getPlayer(playerId);
         require(player != null && serverMachine != null, "Server fixture lost its live machine");
         setState(serverMachine, spec, nextState);
         if (spec.kind() == MachineKind.SMALL_FREEZER && nextState == 1) {
            require(serverMachine.canPlaceItem(0, new ItemStack(Items.WATER_BUCKET)),
               "Freezer fixture water bucket is not a valid recipe input");
            serverMachine.setItem(0, new ItemStack(Items.WATER_BUCKET));
         }
         if (spec.kind() == MachineKind.SMALL_FREEZER && nextState == 2) {
            serverMachine.setItem(0, ItemStack.EMPTY);
            serverMachine.dataAccessForTests().set(1, 0);
         }
         if (player.containerMenu instanceof MachineMenu menu) menu.broadcastChanges();
      });
   }

   private static void scheduleFreezerNearEnd(Minecraft mc) {
      UUID playerId = mc.player.getUUID();
      var server = mc.getSingleplayerServer();
      pending = server.submit(() -> {
         ServerPlayer player = server.getPlayerList().getPlayer(playerId);
         require(player != null && serverMachine != null, "Freezer fixture lost its live machine");
         require(!freezerSnapshotHeld, "Freezer snapshot already held");
         freezerPreviouslyFrozen = server.tickRateManager().isFrozen();
         freezerSnapshotHeld = true;
         server.tickRateManager().setFrozen(true);
         // Match the real tickFreezer projection at progress 178: its synchronized
         // phase block-state is progress / 45 (3), and the energy bar is nearly empty.
         // Freezing this fixture otherwise left a contradictory phase-0/178 snapshot.
         int nearEndProgress = MachineBlockEntity.FREEZER_PROCESS_TICKS - 2;
         serverMachine.dataAccessForTests().set(1, nearEndProgress);
         serverMachine.dataAccessForTests().set(3, 8);
         var freezerState = serverMachine.getBlockState();
         require(freezerState.hasProperty(MachineBlocks.PHASE_0_4),
            "Freezer snapshot block is missing its synchronized phase property");
         serverMachine.getLevel().setBlock(serverMachine.getBlockPos(),
            freezerState.setValue(MachineBlocks.PHASE_0_4, Math.min(4, nearEndProgress / 45)), 3);
         serverMachine.setChanged();
         if (player.containerMenu instanceof MachineMenu menu) menu.broadcastChanges();
      });
   }

   static void restoreFreezerSnapshot(Minecraft mc) throws Exception {
      var server = mc.getSingleplayerServer();
      if (server == null) return;
      // Queue after any pending setup, and acknowledge restoration before shutdown.
      server.submit(() -> {
         if (freezerSnapshotHeld) {
            server.tickRateManager().setFrozen(freezerPreviouslyFrozen);
            freezerSnapshotHeld = false;
         }
      }).get(5, java.util.concurrent.TimeUnit.SECONDS);
   }

   private static void scheduleMilkingInput(Minecraft mc) {
      UUID playerId = mc.player.getUUID();
      var server = mc.getSingleplayerServer();
      pending = server.submit(() -> {
         ServerPlayer player = server.getPlayerList().getPlayer(playerId);
         require(player != null && serverMachine != null, "Milking input fixture lost its live machine");
         require(player.containerMenu instanceof MachineMenu, "Milking input fixture lost its live menu");
         MachineMenu menu = (MachineMenu)player.containerMenu;
         require(menu.kind() == MachineKind.SMALL_MILKING_MACHINE && menu.visibleMachineSlots() == 2,
            "Milking input fixture opened the wrong menu");
         setState(serverMachine, SPECS.get(specIndex), 0);
         require(serverMachine.getItem(0).isEmpty() && serverMachine.getItem(1).isEmpty(),
            "Milking input fixture started with a nonempty machine slot");
         player.getInventory().setItem(0, new ItemStack(Items.BUCKET, 3));
         int sourceMenuIndex = menu.visibleMachineSlots() + 27;
         require(menu.getSlot(sourceMenuIndex).getSlotIndex() == 0
            && menu.getSlot(sourceMenuIndex).getItem().is(Items.BUCKET)
            && menu.getSlot(sourceMenuIndex).getItem().getCount() == 3,
            "Milking fixture bucket stack is not in hotbar slot zero");
         ItemStack moved = menu.quickMoveStack(player, sourceMenuIndex);
         ItemStack input = serverMachine.getItem(0);
         require(moved.is(Items.BUCKET) && moved.getCount() == 3
            && input.is(Items.BUCKET) && input.getCount() == 3
            && player.getInventory().getItem(0).isEmpty() && serverMachine.getItem(1).isEmpty(),
            "Milking bucket quick-move did not place all three real items in the input slot");
         milkingInputTransfer = new JsonObject();
         milkingInputTransfer.addProperty("source_menu_index", sourceMenuIndex);
         milkingInputTransfer.addProperty("source_player_inventory_index", 0);
         milkingInputTransfer.addProperty("destination_container_index", 0);
         milkingInputTransfer.addProperty("item_id", itemId(moved));
         milkingInputTransfer.addProperty("source_count_before", 3);
         milkingInputTransfer.addProperty("moved_count", moved.getCount());
         milkingInputTransfer.addProperty("source_count_after", player.getInventory().getItem(0).getCount());
         milkingInputTransfer.addProperty("destination_item_id", itemId(input));
         milkingInputTransfer.addProperty("destination_count_after", input.getCount());
         milkingInputTransfer.addProperty("quick_move_succeeded", true);
         serverMachine.setChanged();
         menu.broadcastChanges();
      });
   }

   private static void scheduleMilkingOutput(Minecraft mc) {
      UUID playerId = mc.player.getUUID();
      var server = mc.getSingleplayerServer();
      pending = server.submit(() -> {
         ServerPlayer player = server.getPlayerList().getPlayer(playerId);
         require(player != null && serverMachine != null, "Milking output fixture lost its live machine");
         require(player.containerMenu instanceof MachineMenu, "Milking output fixture lost its live menu");
         MachineMenu menu = (MachineMenu)player.containerMenu;
         require(menu.kind() == MachineKind.SMALL_MILKING_MACHINE
            && serverMachine.getItem(0).is(Items.BUCKET) && serverMachine.getItem(0).getCount() == 3
            && serverMachine.getItem(1).isEmpty(), "Milking output fixture changed its input slot");
         serverMachine.setItem(1, new ItemStack(Items.MILK_BUCKET));
         serverMachine.setChanged();
         menu.broadcastChanges();
      });
   }

   private static void scheduleMilkingOutputTransfer(Minecraft mc) {
      UUID playerId = mc.player.getUUID();
      var server = mc.getSingleplayerServer();
      pending = server.submit(() -> {
         ServerPlayer player = server.getPlayerList().getPlayer(playerId);
         require(player != null && serverMachine != null, "Milking output transfer lost its live machine");
         require(player.containerMenu instanceof MachineMenu, "Milking output transfer lost its live menu");
         MachineMenu menu = (MachineMenu)player.containerMenu;
         require(menu.kind() == MachineKind.SMALL_MILKING_MACHINE
            && serverMachine.getItem(0).is(Items.BUCKET) && serverMachine.getItem(0).getCount() == 3
            && serverMachine.getItem(1).is(Items.MILK_BUCKET) && serverMachine.getItem(1).getCount() == 1
            && countInventoryItem(player.getInventory(), Items.MILK_BUCKET) == 0,
            "Milking output transfer fixture did not start with one real milk bucket");
         ItemStack moved = menu.quickMoveStack(player, 1);
         int inventorySlot = findInventorySlot(player.getInventory(), Items.MILK_BUCKET);
         int menuSlot = findMenuItemSlot(menu, Items.MILK_BUCKET);
         require(moved.is(Items.MILK_BUCKET) && moved.getCount() == 1
            && serverMachine.getItem(1).isEmpty()
            && countInventoryItem(player.getInventory(), Items.MILK_BUCKET) == 1
            && inventorySlot >= 0 && menuSlot >= menu.visibleMachineSlots(),
            "Milking milk-bucket quick-move did not transfer the real output stack to player inventory");
         milkingOutputTransfer = new JsonObject();
         milkingOutputTransfer.addProperty("source_menu_index", 1);
         milkingOutputTransfer.addProperty("source_container_index", 1);
         milkingOutputTransfer.addProperty("destination_player_inventory_index", inventorySlot);
         milkingOutputTransfer.addProperty("destination_menu_index", menuSlot);
         milkingOutputTransfer.addProperty("item_id", itemId(moved));
         milkingOutputTransfer.addProperty("source_count_before", 1);
         milkingOutputTransfer.addProperty("moved_count", moved.getCount());
         milkingOutputTransfer.addProperty("source_count_after", serverMachine.getItem(1).getCount());
         milkingOutputTransfer.addProperty("destination_inventory_count_after",
            countInventoryItem(player.getInventory(), Items.MILK_BUCKET));
         milkingOutputTransfer.addProperty("quick_move_succeeded", true);
         serverMachine.setChanged();
         menu.broadcastChanges();
      });
   }

   private static void setState(MachineBlockEntity machine, Spec spec, int state) {
      int fraction = switch (state) { case 0 -> 0; case 1 -> 1; case 2 -> 2; default -> throw new IllegalArgumentException("Unknown GUI state"); };
      if (spec.fluid() != null || spec.kind() == MachineKind.SMALL_MILKING_MACHINE) {
         var handler = machine.fluidHandler(Direction.UP);
         require(handler != null && handler.getTanks() > 0, "Fixture has no fluid tank for " + spec.kind());
         handler.drain(Integer.MAX_VALUE, FluidAction.EXECUTE);
         Fluid fluid = spec.kind() == MachineKind.FLUID_BARREL ? barrelFixtureFluid()
            : spec.fluid() != null ? spec.fluid() : milkFluid();
         int capacity = handler.getTankCapacity(0);
         int amount = fraction == 0 ? 0 : fraction == 1 ? capacity / 2 : capacity;
         if (amount > 0) require(handler.fill(new FluidStack(fluid, amount), FluidAction.EXECUTE) == amount,
            "Fixture could not set " + spec.kind() + " tank to state " + state);
      } else if (spec.kind() == MachineKind.SMALL_SOLAR_PANEL) {
         int amount = fraction * 64000 / 2;
         machine.dataAccessForTests().set(3, amount / 100);
      } else if (spec.kind() == MachineKind.SMALL_BLOCK_BREAKER) {
         machine.dataAccessForTests().set(10, fraction * 32000 / 2);
      } else if (spec.kind() == MachineKind.SMALL_FREEZER) {
         int amount = fraction * 16000 / 2;
         machine.dataAccessForTests().set(3, amount);
      }
      machine.setChanged();
   }

   private static Fluid milkFluid() {
      require(NeoForgeMod.MILK.isBound(), "Milk fluid is not registered in the native GUI fixture");
      return NeoForgeMod.MILK.value();
   }

   private static Fluid barrelFixtureFluid() {
      return switch (System.getProperty("iedctr.barrelFixtureFluid", "water")) {
         case "water" -> Fluids.WATER;
         case "lava" -> Fluids.LAVA;
         case "milk" -> milkFluid();
         default -> throw new IllegalArgumentException("Unknown Barrel fixture fluid");
      };
   }

   private static boolean stateIsVisible(MachineMenu menu, Spec spec, int state) {
      int expected = state == 0 ? 0 : state == 1 ? (spec.fluid() != null || spec.kind() == MachineKind.SMALL_MILKING_MACHINE
         ? menu.fluidCapacity() / 2 : menu.energyCapacity() / 2) : (spec.fluid() != null || spec.kind() == MachineKind.SMALL_MILKING_MACHINE
         ? menu.fluidCapacity() : menu.energyCapacity());
      int visible = spec.fluid() != null || spec.kind() == MachineKind.SMALL_MILKING_MACHINE
         ? menu.fluidAmount() : menu.energyStored();
      if (spec.kind() == MachineKind.SMALL_FREEZER && state == 1) return visible > 0 && menu.freezerProgressTicks() >= 30;
      return visible == expected && (spec.kind() != MachineKind.FLUID_BARREL
         || menu.storedFluid() == (state == 0 ? Fluids.EMPTY : barrelFixtureFluid()));
   }

   private static boolean milkingInputVisible(MachineMenu menu, Inventory inventory) {
      return menu.getSlot(0).getItem().is(Items.BUCKET) && menu.getSlot(0).getItem().getCount() == 3
         && menu.getSlot(1).getItem().isEmpty() && countInventoryItem(inventory, Items.BUCKET) == 0;
   }

   private static boolean milkingOutputVisible(MachineMenu menu, Inventory inventory) {
      return menu.getSlot(0).getItem().is(Items.BUCKET) && menu.getSlot(0).getItem().getCount() == 3
         && countInventoryItem(inventory, Items.BUCKET) == 0
         && menu.getSlot(1).getItem().is(Items.MILK_BUCKET) && menu.getSlot(1).getItem().getCount() == 1
         && countInventoryItem(inventory, Items.MILK_BUCKET) == 0;
   }

   private static boolean milkingTransferVisible(MachineMenu menu, Inventory inventory) {
      return menu.getSlot(0).getItem().is(Items.BUCKET) && menu.getSlot(0).getItem().getCount() == 3
         && menu.getSlot(1).getItem().isEmpty() && countInventoryItem(inventory, Items.MILK_BUCKET) == 1;
   }

   private static int countInventoryItem(Inventory inventory, Item item) {
      int count = 0;
      for (int index = 0; index < inventory.getContainerSize(); index++) {
         ItemStack stack = inventory.getItem(index);
         if (stack.is(item)) count += stack.getCount();
      }
      return count;
   }

   private static int findInventorySlot(Inventory inventory, Item item) {
      for (int index = 0; index < inventory.getContainerSize(); index++) {
         if (inventory.getItem(index).is(item)) return index;
      }
      return -1;
   }

   private static int findMenuItemSlot(MachineMenu menu, Item item) {
      for (int index = menu.visibleMachineSlots(); index < menu.slots.size(); index++) {
         if (menu.getSlot(index).getItem().is(item)) return index;
      }
      return -1;
   }

   private static String itemId(ItemStack stack) {
      return BuiltInRegistries.ITEM.getKey(stack.isEmpty() ? Items.AIR : stack.getItem()).toString();
   }

   private static JsonArray machineSlotItems(MachineMenu menu) {
      JsonArray result = new JsonArray();
      for (int index = 0; index < menu.visibleMachineSlots(); index++) {
         ItemStack stack = menu.getSlot(index).getItem();
         JsonObject proof = new JsonObject();
         proof.addProperty("container_index", menu.getSlot(index).getSlotIndex());
         proof.addProperty("item_id", itemId(stack));
         proof.addProperty("count", stack.getCount());
         proof.addProperty("empty", stack.isEmpty());
         result.add(proof);
      }
      return result;
   }

   private static Gui11V5CRuntimeGeometry.Point expectedMachineAnchor(MachineMenu menu, int index) {
      var slot = menu.layout().machineSlots().get(index);
      if (menu.gui11V5CPresentation()) {
         return Gui11V5CRuntimeGeometry.machineSlot(menu.kind(), index, slot.containerIndex());
      }
      return new Gui11V5CRuntimeGeometry.Point(slot.x(), slot.y());
   }

   private static FreezerReferenceGeometry.ViewTransform panelView(MachineScreen screen, MachineMenu menu) {
      if (menu.gui11V5CPresentation()) {
         return FreezerReferenceGeometry.fitCanvas(screen.width, screen.height,
            Gui11V5CRuntimeGeometry.width(menu.kind()), Gui11V5CRuntimeGeometry.height(menu.kind()));
      }
      return new FreezerReferenceGeometry.ViewTransform(1.0F, screen.getGuiLeft(), screen.getGuiTop());
   }

   private static void verifyMenuGeometry(MachineScreen screen, MachineMenu menu, Spec spec) {
      MachineLayout layout = menu.layout();
      boolean v5c = menu.gui11V5CPresentation();
      String variant = v5c ? "gui11-v5c" : "legacy";
      int panelWidth = v5c ? Gui11V5CRuntimeGeometry.width(spec.kind()) : layout.imageWidth();
      int panelHeight = v5c ? Gui11V5CRuntimeGeometry.height(spec.kind()) : layout.imageHeight();
      require(screen.getClass().getName().contains("MachineScreen$"), "Fixture did not open the registered MachineScreen");
      var view = panelView(screen, menu);
      if (v5c) {
         var bounds = view.screenBounds(0, 0, panelWidth, panelHeight);
         require(bounds.left() >= 0 && bounds.top() >= 0 && bounds.right() <= screen.width && bounds.bottom() <= screen.height
            && screen.getGuiLeft() == bounds.left() && screen.getGuiTop() == bounds.top()
            && screen.getXSize() == bounds.right() - bounds.left() && screen.getYSize() == bounds.bottom() - bounds.top(),
            "Live fitted panel bounds differ from " + variant + " artwork for " + spec.id());
      } else {
         require(screen.getXSize() == panelWidth && screen.getYSize() == panelHeight,
            "Live panel dimensions differ from " + variant + " artwork for " + spec.id());
      }
      int machineSlots = layout.machineSlots().size();
      require(menu.visibleMachineSlots() == machineSlots, "Visible machine slot count differs from layout");
      for (int i = 0; i < menu.slots.size(); i++) {
         var actual = menu.getSlot(i);
         Gui11V5CRuntimeGeometry.Point expected;
         int backingIndex;
         if (i < machineSlots) {
            expected = expectedMachineAnchor(menu, i);
            backingIndex = layout.machineSlots().get(i).containerIndex();
         } else {
            int playerIndex = i - machineSlots;
            int column = playerIndex % 9;
            backingIndex = playerIndex < 27 ? playerIndex + 9 : playerIndex - 27;
            expected = v5c ? Gui11V5CRuntimeGeometry.playerSlot(spec.kind(), i)
               : playerIndex < 27
                  ? new Gui11V5CRuntimeGeometry.Point(layout.playerSlotX(column), layout.playerSlotY(playerIndex / 9))
                  : new Gui11V5CRuntimeGeometry.Point(layout.hotbarSlotX(column), layout.hotbarY());
         }
         require(expected != null && actual.getSlotIndex() == backingIndex && actual.isActive()
            && actual.x == expected.x() && actual.y == expected.y(),
            "Live slot geometry differs from " + variant + " artwork layout for " + spec.id() + " index " + i);
         require(actual.x >= 0 && actual.y >= 0 && actual.x + 16 <= panelWidth && actual.y + 16 <= panelHeight,
            "Slot hitbox falls outside its panel: " + spec.id() + " index " + i);
      }
   }

   private static void moveCursorToFirstSlot(Minecraft mc, MachineMenu menu, Spec spec) {
      int guiWidth = mc.getWindow().getGuiScaledWidth();
      int guiHeight = mc.getWindow().getGuiScaledHeight();
      double scaleX = mc.getWindow().getScreenWidth() / (double)guiWidth;
      double scaleY = mc.getWindow().getScreenHeight() / (double)guiHeight;
      double guiX, guiY;
      if (spec.kind() == MachineKind.SMALL_FREEZER) {
         require(mc.screen instanceof ThermalVerticalScreen, "Thermal Freezer screen disappeared before hover");
         var target = ThermalVerticalGeometry.slot(0, spec.kind());
         var view = ((ThermalVerticalScreen)mc.screen).validationViewTransform();
         guiX = view.screenX(target.x() + 8);
         guiY = view.screenY(target.y() + 8);
      } else {
         var screen = (MachineScreen)mc.screen;
         var target = expectedMachineAnchor(menu, 0);
         var view = panelView(screen, menu);
         guiX = view.screenX(target.x() + 8);
         guiY = view.screenY(target.y() + 8);
      }
      double x = guiX * scaleX;
      double y = guiY * scaleY;
      GLFW.glfwSetCursorPos(mc.getWindow().getWindow(), x, y);
   }

   private static void moveCursorOutsidePanel(Minecraft mc) {
      GLFW.glfwSetCursorPos(mc.getWindow().getWindow(), mc.getWindow().getScreenWidth() - 3,
         mc.getWindow().getScreenHeight() - 3);
   }

   private static JsonObject capture(Minecraft mc, MachineScreen screen, MachineMenu menu, Spec spec, String state) throws Exception {
      boolean v5c = menu.gui11V5CPresentation();
      int guiWidth = mc.getWindow().getGuiScaledWidth();
      int guiHeight = mc.getWindow().getGuiScaledHeight();
      var cursorX = BufferUtils.createDoubleBuffer(1);
      var cursorY = BufferUtils.createDoubleBuffer(1);
      GLFW.glfwGetCursorPos(mc.getWindow().getWindow(), cursorX, cursorY);
      double cursorGuiX = cursorX.get(0) * guiWidth / mc.getWindow().getScreenWidth();
      double cursorGuiY = cursorY.get(0) * guiHeight / mc.getWindow().getScreenHeight();
      require(screen.isSuppressTooltipsForPanelCapture(), "Panel crop did not suppress pointer tooltips");
      require(screen.isPanelPointerOutsideAt(cursorGuiX, cursorGuiY),
         "Panel crop cursor is still over the machine GUI");
      double scaleX = mc.getWindow().getWidth() / (double)guiWidth;
      double scaleY = mc.getWindow().getHeight() / (double)guiHeight;
      var view = panelView(screen, menu);
      int panelX = (int)Math.round(view.originX() * scaleX);
      int panelY = (int)Math.round(view.originY() * scaleY);
      if (spec.kind() == MachineKind.FLUID_BARREL) {
         require(!v5c && panelX == barrelCaptureOrigin(guiWidth, screen.getXSize(), scaleX)
            && panelY == barrelCaptureOrigin(guiHeight, screen.getYSize(), scaleY), "Legacy Barrel pixel origin differs");
      }
      int panelRight = v5c ? (int)Math.round(view.screenX(Gui11V5CRuntimeGeometry.width(spec.kind())) * scaleX)
         : panelX + (int)Math.round(screen.getXSize() * scaleX);
      int panelBottom = v5c ? (int)Math.round(view.screenY(Gui11V5CRuntimeGeometry.height(spec.kind())) * scaleY)
         : panelY + (int)Math.round(screen.getYSize() * scaleY);
      int cropX = panelX;
      int cropY = panelY;
      int cropWidth = panelRight - cropX;
      int cropHeight = panelBottom - cropY;
      String name = spec.id() + "-" + state + ".png";
      Files.createDirectories(screenshots);
      Path output = screenshots.resolve(name);
      require(!Files.exists(output), "Refusing to overwrite a corrected GUI capture");
      JsonObject tankPixels = null;
      JsonObject barrelFluidPixels = null;
      try (NativeImage full = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
         require(cropX >= 0 && cropY >= 0 && cropX + cropWidth <= full.getWidth()
            && cropY + cropHeight <= full.getHeight(), "GUI-only screenshot crop exceeds the live framebuffer");
         try (NativeImage crop = new NativeImage(cropWidth, cropHeight, false)) {
            for (int py = 0; py < cropHeight; py++) {
               for (int px = 0; px < cropWidth; px++) {
                  crop.setPixelRGBA(px, py, full.getPixelRGBA(cropX + px, cropY + py));
               }
            }
            if (spec.kind() == MachineKind.SMALL_MILKING_MACHINE) {
               tankPixels = milkingTankPixels(crop, view, v5c, scaleX, scaleY, cropX, cropY);
            }
            if (spec.kind() == MachineKind.FLUID_BARREL) {
               barrelFluidPixels = barrelFluidPixels(mc, menu, crop, scaleX, scaleY);
            }
            crop.writeToFile(output);
         }
      }
      JsonObject capture = new JsonObject();
      capture.addProperty("name", name);
      capture.addProperty("state", state);
      capture.addProperty("capture_mode", "gui_panel");
      if (v5c) {
         capture.addProperty("crop_x", cropX);
         capture.addProperty("crop_y", cropY);
      }
      capture.addProperty("panel_cursor_outside", screen.isPanelPointerOutsideAt(cursorGuiX, cursorGuiY));
      capture.addProperty("panel_cursor_gui_x", cursorGuiX);
      capture.addProperty("panel_cursor_gui_y", cursorGuiY);
      capture.addProperty("panel_tooltips_suppressed", screen.isSuppressTooltipsForPanelCapture());
      capture.addProperty("sha256", HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(output))));
      capture.addProperty("width", cropWidth);
      capture.addProperty("height", cropHeight);
      capture.addProperty("kind", spec.kind().name());
      capture.addProperty("screen_identity", screen.getClass().getName());
      capture.addProperty("menu_id", menu.containerId);
      capture.addProperty("server_menu_id", serverMenuId);
      capture.addProperty("fluid_amount", menu.fluidAmount());
      if (spec.kind() == MachineKind.FLUID_BARREL) capture.add("barrel_fluid_pixels", barrelFluidPixels);
      capture.addProperty("energy", menu.energyStored());
      capture.addProperty("progress", menu.progress());
      if (menu.kind() == MachineKind.SMALL_FREEZER) {
         capture.addProperty("freezer_progress_ticks", menu.freezerProgressTicks());
         capture.addProperty("freezer_phase", menu.freezerPhase());
      }
      if (menu.kind() == MachineKind.SMALL_MILKING_MACHINE) {
         capture.add("machine_slot_items", machineSlotItems(menu));
         capture.add("tank_pixels", tankPixels);
      }
      CAPTURES.add(capture);
      return capture;
   }

   private static JsonObject captureCurrentScreen(Minecraft mc, MachineMenu menu, Spec spec, String state) throws Exception {
      if (mc.screen instanceof MachineScreen screen) return capture(mc, screen, menu, spec, state);
      if (mc.screen instanceof ThermalVerticalScreen screen && spec.kind() == MachineKind.SMALL_FREEZER)
         return captureThermalFreezer(mc, screen, menu, spec, state);
      throw new IllegalStateException("Unexpected screen during native panel capture: " + describeClientMenu(mc, spec));
   }

   private static JsonObject captureThermalFreezer(Minecraft mc, ThermalVerticalScreen screen,
                                                    MachineMenu menu, Spec spec, String state) throws Exception {
      int guiWidth = mc.getWindow().getGuiScaledWidth();
      int guiHeight = mc.getWindow().getGuiScaledHeight();
      var view = screen.validationViewTransform();
      double physicalScaleX = mc.getWindow().getScreenWidth() / (double)guiWidth;
      double physicalScaleY = mc.getWindow().getScreenHeight() / (double)guiHeight;
      var cursorX = BufferUtils.createDoubleBuffer(1);
      var cursorY = BufferUtils.createDoubleBuffer(1);
      GLFW.glfwGetCursorPos(mc.getWindow().getWindow(), cursorX, cursorY);
      double cursorGuiX = cursorX.get(0) * guiWidth / mc.getWindow().getScreenWidth();
      double cursorGuiY = cursorY.get(0) * guiHeight / mc.getWindow().getScreenHeight();
      boolean pointerOutside = cursorGuiX < view.originX() || cursorGuiX >= view.originX()
         + ThermalVerticalGeometry.CANVAS_WIDTH * view.scale()
         || cursorGuiY < view.originY() || cursorGuiY >= view.originY()
         + ThermalVerticalGeometry.CANVAS_HEIGHT * view.scale();
      require(pointerOutside, "Thermal Freezer panel capture has a cursor overlay");
      int cropX = Math.round(view.originX() * (float)physicalScaleX);
      int cropY = Math.round(view.originY() * (float)physicalScaleY);
      int cropWidth = Math.round(ThermalVerticalGeometry.CANVAS_WIDTH * view.scale() * (float)physicalScaleX);
      int cropHeight = Math.round(ThermalVerticalGeometry.CANVAS_HEIGHT * view.scale() * (float)physicalScaleY);
      String name = spec.id() + "-" + state + ".png";
      Files.createDirectories(screenshots);
      Path output = screenshots.resolve(name);
      require(!Files.exists(output), "Refusing to overwrite a corrected GUI capture");
      try (NativeImage full = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
         require(cropX >= 0 && cropY >= 0 && cropX + cropWidth <= full.getWidth()
            && cropY + cropHeight <= full.getHeight(), "Thermal Freezer crop exceeds the live framebuffer");
         try (NativeImage crop = new NativeImage(cropWidth, cropHeight, false)) {
            for (int py = 0; py < cropHeight; py++) for (int px = 0; px < cropWidth; px++)
               crop.setPixelRGBA(px, py, full.getPixelRGBA(cropX + px, cropY + py));
            crop.writeToFile(output);
         }
      }
      JsonObject capture = new JsonObject();
      capture.addProperty("name", name);
      capture.addProperty("state", state);
      capture.addProperty("capture_mode", "native_thermal_canvas_crop");
      capture.addProperty("panel_cursor_outside", pointerOutside);
      capture.addProperty("panel_tooltips_suppressed", false);
      capture.addProperty("sha256", HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(output))));
      capture.addProperty("width", cropWidth);
      capture.addProperty("height", cropHeight);
      capture.addProperty("kind", spec.kind().name());
      capture.addProperty("screen_identity", screen.getClass().getName());
      capture.addProperty("menu_id", menu.containerId);
      capture.addProperty("server_menu_id", serverMenuId);
      capture.addProperty("panel_width", ThermalVerticalGeometry.CANVAS_WIDTH);
      capture.addProperty("panel_height", ThermalVerticalGeometry.CANVAS_HEIGHT);
      capture.addProperty("framebuffer_width", mc.getWindow().getScreenWidth());
      capture.addProperty("framebuffer_height", mc.getWindow().getScreenHeight());
      capture.addProperty("crop_x", cropX);
      capture.addProperty("crop_y", cropY);
      capture.addProperty("view_scale", view.scale());
      capture.addProperty("origin_x", view.originX());
      capture.addProperty("origin_y", view.originY());
      capture.addProperty("gui_width", guiWidth);
      capture.addProperty("gui_height", guiHeight);
      capture.addProperty("fluid_amount", menu.fluidAmount());
      capture.addProperty("energy", menu.energyStored());
      capture.addProperty("energy_capacity", menu.energyCapacity());
      capture.addProperty("progress", menu.progress());
      capture.addProperty("freezer_progress_ticks", menu.freezerProgressTicks());
      capture.addProperty("freezer_phase", menu.freezerPhase());
      CAPTURES.add(capture);
      return capture;
   }

   private static int barrelCaptureOrigin(int guiSize, int panelSize, double scale) {
      return (int)Math.round(((guiSize - panelSize) / 2) * scale);
   }

   /** Sample only the fluid, excluding glass highlights, edges, meniscus and amount labels. */
   private static JsonObject barrelFluidPixels(Minecraft mc, MachineMenu menu, NativeImage image,
                                               double scaleX, double scaleY) {
      int fill = Math.clamp((long)menu.fluidAmount() * 70 / Math.max(1, menu.fluidCapacity()), 0, 70);
      int top = fill == 0 ? 38 : 108 - fill;
      int x = (int)Math.round(99 * scaleX);
      int y = (int)Math.round(top * scaleY);
      int right = (int)Math.round(115 * scaleX);
      int bottom = (int)Math.round(107 * scaleY);
      require(x >= 0 && y >= 0 && right <= image.getWidth() && bottom <= image.getHeight()
         && right > x && bottom > y, "Barrel fluid sample exceeds its native panel");
      var colors = new HashSet<Integer>();
      for (int py = y; py < bottom; py++) {
         for (int px = x; px < right; px++) colors.add(image.getPixelRGBA(px, py));
      }
      JsonObject result = new JsonObject();
      result.addProperty("x", x);
      result.addProperty("y", y);
      result.addProperty("width", right - x);
      result.addProperty("height", bottom - y);
      result.addProperty("distinct_rgba_colors", colors.size());
      result.addProperty("fluid_id", BuiltInRegistries.FLUID.getKey(menu.storedFluid()).toString());
      if (fill == 0) {
         require(menu.storedFluid() == Fluids.EMPTY && colors.size() == 1 && colors.contains(0xFF282014),
            "Empty Barrel fluid interior is not the untextured dark backing");
      } else {
         require(menu.storedFluid() == barrelFixtureFluid(), "Barrel fixture has not synchronized its requested fluid identity");
         var stack = new FluidStack(menu.storedFluid(), menu.fluidAmount());
         var properties = IClientFluidTypeExtensions.of(stack.getFluid());
         var still = properties.getStillTexture(stack);
         require(still != null, "Barrel fluid extension has no still texture");
         var sprite = mc.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(still);
         require(sprite != null && sprite.contents().name().equals(still), "Barrel still sprite is not in the block atlas");
         require(colors.size() > 1, "Barrel fluid interior is a flat fill instead of the native fluid sprite");
         result.addProperty("still_texture", still.toString());
         result.addProperty("tint_argb", String.format(Locale.ROOT, "%08x", properties.getTintColor(stack)));
      }
      return result;
   }

   /** Hash framebuffer pixels, not the fluid data or the amount label outside the tank. */
   private static JsonObject milkingTankPixels(NativeImage image, FreezerReferenceGeometry.ViewTransform view,
                                                boolean v5c, double scaleX, double scaleY, int cropX, int cropY) throws Exception {
      // Same V5C glass-only region as the independent packaged Milking test.
      int x = (int)Math.round(view.screenX(v5c ? 130 : 104) * scaleX) - cropX;
      int y = (int)Math.round(view.screenY(v5c ? 64 : 49) * scaleY) - cropY;
      int width = (int)Math.round(view.screenX(v5c ? 159 : 126) * scaleX) - cropX - x;
      int height = (int)Math.round(view.screenY(v5c ? 116 : 100) * scaleY) - cropY - y;
      require(x >= 0 && y >= 0 && width > 0 && height > 0
         && x + width <= image.getWidth() && y + height <= image.getHeight(),
         "Milking tank pixel region exceeds its native capture");
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      for (int py = y; py < y + height; py++) {
         for (int px = x; px < x + width; px++) {
            int pixel = image.getPixelRGBA(px, py);
            // NativeImage's ABGR integer, serialized low byte first: R, G, B, A.
            for (int shift = 0; shift < 32; shift += 8) digest.update((byte)(pixel >>> shift));
         }
      }
      JsonObject result = new JsonObject();
      result.addProperty("x", x);
      result.addProperty("y", y);
      result.addProperty("width", width);
      result.addProperty("height", height);
      result.addProperty("encoding", "rgba8-row-major");
      result.addProperty("sha256", HexFormat.of().formatHex(digest.digest()));
      return result;
   }

   private static void verifyMilkingTankPixelStates() {
      java.util.Set<String> hashes = new java.util.HashSet<>();
      for (String state : List.of("empty", "mid", "full-hover")) {
         String name = "small_milking_machine-" + state + ".png";
         JsonObject found = null;
         for (int index = 0; index < CAPTURES.size(); index++) {
            JsonObject candidate = CAPTURES.get(index).getAsJsonObject();
            if (name.equals(candidate.get("name").getAsString())) found = candidate;
         }
         require(found != null && found.has("tank_pixels"), "Missing Milking native tank pixels for " + state);
         String hash = found.getAsJsonObject("tank_pixels").get("sha256").getAsString();
         require(hashes.add(hash), "Milking empty/mid/full tank pixels must be three distinct native renderings");
      }
   }

   private static void captureHoverWindow(Minecraft mc, JsonObject panelCapture, JsonObject hover) throws Exception {
      String tooltipName = SPECS.get(specIndex).id() + "-full-hover-window.png";
      Path output = screenshots.resolve(tooltipName);
      require(!Files.exists(output), "Refusing to overwrite a corrected GUI hover capture");
      try (NativeImage full = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
         full.writeToFile(output);
      }
      panelCapture.addProperty("tooltip_name", tooltipName);
      panelCapture.addProperty("tooltip_capture_mode", "full_window_tooltip");
      panelCapture.addProperty("tooltip_sha256", HexFormat.of().formatHex(
         MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(output))));
      panelCapture.addProperty("tooltip_width", mc.getWindow().getWidth());
      panelCapture.addProperty("tooltip_height", mc.getWindow().getHeight());
      panelCapture.add("hover", hover);
   }

   private static JsonObject caseProof(Minecraft mc, MachineScreen screen, MachineMenu menu, Spec spec) {
      JsonObject result = new JsonObject();
      result.addProperty("machine_id", spec.id());
      result.addProperty("machine_kind", spec.kind().name());
      result.addProperty("screen_identity", screen.getClass().getName());
      result.addProperty("client_menu_identity", menu.getClass().getName());
      result.addProperty("server_menu_identity", serverMenuIdentity);
      result.addProperty("client_menu_id", menu.containerId);
      result.addProperty("server_menu_id", serverMenuId);
      result.addProperty("menu_context_matches", menu.containerId == serverMenuId
         && menu.getClass().getName().equals(serverMenuIdentity));
      result.addProperty("visible_machine_slots", menu.visibleMachineSlots());
      result.addProperty("total_slots", menu.slots.size());
      result.addProperty("presentation", menu.gui11V5CPresentation() ? "gui11-v5c" : "legacy");
      boolean v5c = menu.gui11V5CPresentation();
      result.addProperty("panel_width", v5c ? Gui11V5CRuntimeGeometry.width(spec.kind()) : screen.getXSize());
      result.addProperty("panel_height", v5c ? Gui11V5CRuntimeGeometry.height(spec.kind()) : screen.getYSize());
      if (v5c) {
         JsonArray bounds = new JsonArray();
         bounds.add(screen.getGuiLeft());
         bounds.add(screen.getGuiTop());
         bounds.add(screen.getGuiLeft() + screen.getXSize());
         bounds.add(screen.getGuiTop() + screen.getYSize());
         result.add("screen_bounds", bounds);
      }
      result.addProperty("gui_width", mc.getWindow().getGuiScaledWidth());
      result.addProperty("gui_height", mc.getWindow().getGuiScaledHeight());
      result.addProperty("geometry_matches_layout", true);
      result.addProperty("fluid_amount", menu.fluidAmount());
      result.addProperty("fluid_capacity", menu.fluidCapacity());
      result.addProperty("energy", menu.energyStored());
      result.addProperty("energy_capacity", menu.energyCapacity());
      result.addProperty("progress", menu.progress());
      result.addProperty("freezer_progress_ticks", menu.freezerProgressTicks());
      result.addProperty("language", language);
      JsonArray stateNames = new JsonArray();
      stateNames.add("empty");
      stateNames.add("mid");
      stateNames.add("full-hover");
      result.add("captured_states", stateNames);
      JsonArray slots = new JsonArray();
      var view = panelView(screen, menu);
      for (int index = 0; index < menu.visibleMachineSlots(); index++) {
         var layoutSlot = expectedMachineAnchor(menu, index);
         var liveSlot = menu.getSlot(index);
         JsonObject slot = new JsonObject();
         slot.addProperty("container_index", liveSlot.getSlotIndex());
         slot.addProperty("x", liveSlot.x);
         slot.addProperty("y", liveSlot.y);
         slot.addProperty("layout_x", layoutSlot.x());
         slot.addProperty("layout_y", layoutSlot.y());
         slot.addProperty("active", liveSlot.isActive());
         slot.addProperty("insertion_allowed", liveSlot.mayPlace(new ItemStack(Items.STONE)));
         double centerX = view.screenX(layoutSlot.x() + 8);
         double centerY = view.screenY(layoutSlot.y() + 8);
         slot.addProperty("center_hit_test", screen.isMachineSlotHoveredAt(index, centerX, centerY));
         slots.add(slot);
      }
      result.add("machine_slots", slots);
      return result;
   }

   private static JsonObject thermalCaseProof(Minecraft mc, ThermalVerticalScreen screen,
                                              MachineMenu menu, Spec spec) {
      JsonObject result = new JsonObject();
      var view = screen.validationViewTransform();
      result.addProperty("machine_id", spec.id());
      result.addProperty("machine_kind", spec.kind().name());
      result.addProperty("screen_identity", screen.getClass().getName());
      result.addProperty("client_menu_identity", menu.getClass().getName());
      result.addProperty("server_menu_identity", serverMenuIdentity);
      result.addProperty("client_menu_id", menu.containerId);
      result.addProperty("server_menu_id", serverMenuId);
      result.addProperty("menu_context_matches", menu.containerId == serverMenuId
         && menu.getClass().getName().equals(serverMenuIdentity));
      result.addProperty("visible_machine_slots", 2);
      result.addProperty("visible_screen_slots", ThermalVerticalGeometry.VISIBLE_SLOTS);
      result.addProperty("protocol_machine_slots", menu.visibleMachineSlots());
      result.addProperty("total_slots", menu.slots.size());
      result.addProperty("panel_width", ThermalVerticalGeometry.CANVAS_WIDTH);
      result.addProperty("panel_height", ThermalVerticalGeometry.CANVAS_HEIGHT);
      result.addProperty("gui_width", mc.getWindow().getGuiScaledWidth());
      result.addProperty("gui_height", mc.getWindow().getGuiScaledHeight());
      result.addProperty("view_scale", view.scale());
      result.addProperty("origin_x", view.originX());
      result.addProperty("origin_y", view.originY());
      result.addProperty("geometry_matches_thermal_vertical_geometry", true);
      result.addProperty("reserved_index_1_hidden", !menu.getSlot(1).isActive());
      result.addProperty("fluid_amount", menu.fluidAmount());
      result.addProperty("fluid_capacity", menu.fluidCapacity());
      result.addProperty("energy", menu.energyStored());
      result.addProperty("energy_capacity", menu.energyCapacity());
      result.addProperty("progress", menu.progress());
      result.addProperty("freezer_progress_ticks", menu.freezerProgressTicks());
      result.addProperty("freezer_phase", menu.freezerPhase());
      result.addProperty("language", language);
      JsonArray stateNames = new JsonArray();
      stateNames.add("empty"); stateNames.add("mid"); stateNames.add("full-hover");
      result.add("captured_states", stateNames);
      JsonArray slots = new JsonArray();
      for (int index = 0; index < menu.slots.size(); index++) {
         var liveSlot = menu.getSlot(index);
         JsonObject slot = new JsonObject();
         slot.addProperty("menu_index", index);
         slot.addProperty("container_index", liveSlot.getSlotIndex());
         slot.addProperty("x", liveSlot.x);
         slot.addProperty("y", liveSlot.y);
         slot.addProperty("active", liveSlot.isActive());
         if (index != 1) {
            var anchor = ThermalVerticalGeometry.slot(index, spec.kind());
            slot.addProperty("layout_x", anchor.x());
            slot.addProperty("layout_y", anchor.y());
         }
         slot.addProperty("insertion_allowed", liveSlot.mayPlace(new ItemStack(Items.STONE)));
         slots.add(slot);
      }
      result.add("menu_slots", slots);
      return result;
   }

   private static void writeProof(Minecraft mc, String runNonce) throws Exception {
      NeoForge.EVENT_BUS.unregister(MILKING_FRAME_OBSERVER);
      require(nonce.equals(runNonce) && CASES.size() == SPECS.size()
         && CAPTURES.size() == SPECS.size() * STATES.length + 3
         && hasCapture("small_freezer-near-end.png")
         && hasCapture("small_milking_machine-input-occupied.png")
         && hasCapture("small_milking_machine-output-occupied.png"),
         "Corrected GUI capture matrix is incomplete");
      verifyMilkingTankPixelStates();
      String selectedLanguage = mc.getLanguageManager().getSelected();
      require(language.equals(selectedLanguage), "Minecraft did not load the requested GUI language");
      JsonObject proof = new JsonObject();
      require("false".equals(System.getProperty("iedctr.dev.barrelV5Reference")), "Legacy selector changed during run");
      proof.addProperty("barrel_legacy_selector", "iedctr.dev.barrelV5Reference=" + System.getProperty("iedctr.dev.barrelV5Reference"));
      proof.addProperty("barrel_qualification", "legacy-diagnostic-only");
      require("false".equals(System.getProperty("iedctr.dev.solarV2Reference")), "Solar legacy selector changed during run");
      proof.addProperty("solar_legacy_selector", "iedctr.dev.solarV2Reference=" + System.getProperty("iedctr.dev.solarV2Reference"));
      proof.addProperty("solar_qualification", "legacy-diagnostic-only");
      require("false".equals(System.getProperty(MachineMenu.DEV_FREEZER_LIVE_ENERGY_PROPERTY))
         && System.getProperty(MachineMenu.DEV_FREEZER_REFERENCE_PROPERTY) == null, "Freezer diagnostic selector changed during run");
      proof.addProperty("freezer_legacy_selector", "iedctr.dev.freezerV5LiveEnergy=false");
      proof.addProperty("freezer_qualification", "legacy-diagnostic-only");
      proof.addProperty("suite", SUITE);
      proof.addProperty("schema_version", 3);
      proof.addProperty("coverage_scope", "seven-registered-machine-menus-including-thermal-vertical-freezer-excluding-tree-cutter");
      proof.addProperty("tree_cutter_qualification", "independent:tree-cutter-v3-native.yml");
      proof.addProperty("nonce", nonce);
      proof.addProperty("status", "passed");
      proof.addProperty("actual_integrated_world", mc.getSingleplayerServer() != null
         && mc.player.connection.getConnection().isMemoryConnection());
      proof.addProperty("executed_source_sha", executedSourceSha);
      proof.addProperty("pull_request_head_sha", pullRequestHeadSha);
      proof.addProperty("language", language);
      proof.addProperty("selected_language", selectedLanguage);
      proof.addProperty("barrel_fixture_fluid", BuiltInRegistries.FLUID.getKey(barrelFixtureFluid()).toString());
      proof.addProperty("window_width", mc.getWindow().getWidth());
      proof.addProperty("window_height", mc.getWindow().getHeight());
      proof.addProperty("screenshot_method", "Native Minecraft panel crops with cursor outside and separate full-window hover captures");
      proof.addProperty("fixture_state_source", "Live MachineBlockEntity fluid handlers and test data synced through the registered MachineMenu");
      proof.add("cases", CASES.deepCopy());
      proof.add("screenshots", CAPTURES.deepCopy());
      Files.writeString(gameDirectory.resolve("client-corrected-machine-gui-result.json"),
         new GsonBuilder().setPrettyPrinting().create().toJson(proof) + "\n");
   }

   private static void require(boolean condition, String message) {
      if (!condition) throw new IllegalStateException(message);
   }

   private static boolean hasCapture(String name) {
      for (int index = 0; index < CAPTURES.size(); index++) {
         if (CAPTURES.get(index).getAsJsonObject().get("name").getAsString().equals(name)) return true;
      }
      return false;
   }

   private record Spec(MachineKind kind, String id, Block block, Fluid fluid) {}
}

