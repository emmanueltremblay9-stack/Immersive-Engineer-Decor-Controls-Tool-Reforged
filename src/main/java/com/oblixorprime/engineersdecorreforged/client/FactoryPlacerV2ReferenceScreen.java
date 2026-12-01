package com.oblixorprime.engineersdecorreforged.client;

import com.oblixorprime.engineersdecorreforged.menu.MachineMenu;
import com.oblixorprime.engineersdecorreforged.utility.FactoryPlacerButtonAnimation;
import com.oblixorprime.engineersdecorreforged.utility.FactoryPlacerV2ReferenceGeometry;
import com.oblixorprime.engineersdecorreforged.utility.FactoryPlacerV2ReferenceState;
import com.oblixorprime.engineersdecorreforged.network.MachineActionPayload;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import java.util.EnumMap;

/** Factory Placer presentation using the original V5C controls with local mechanical feedback. */
public final class FactoryPlacerV2ReferenceScreen extends AbstractContainerScreen<MachineMenu> {
   private static final String PREFIX = "gui.immersive_engineer_decor_controls_tool_reforged.factory_placer.v2.";
   private final EnumMap<FactoryPlacerV2ReferenceGeometry.Control, FactoryPlacerButtonAnimation> buttonAnimations =
      new EnumMap<>(FactoryPlacerV2ReferenceGeometry.Control.class);
   private FactoryPlacerV2ReferenceGeometry.Control capturedButton;
   private FactoryPlacerV2ReferenceGeometry.ViewTransform view = FactoryPlacerV2ReferenceGeometry.fit(323, 323);
   private boolean renderingCanvas;
   private double renderLocalMouseX, renderLocalMouseY;

   public FactoryPlacerV2ReferenceScreen(MachineMenu menu, Inventory inventory, Component title) {
      super(menu, inventory, title);
      if (!menu.factoryPlacerV2ReferencePresentation()) throw new IllegalArgumentException("Factory Placer V2 requires the client-side Factory Placer presentation");
      imageWidth = FactoryPlacerV2ReferenceGeometry.CANVAS_WIDTH;
      imageHeight = FactoryPlacerV2ReferenceGeometry.CANVAS_HEIGHT;
      buttonAnimations.put(FactoryPlacerV2ReferenceGeometry.Control.MANUAL_TRIGGER, new FactoryPlacerButtonAnimation());
      buttonAnimations.put(FactoryPlacerV2ReferenceGeometry.Control.INVERSION, new FactoryPlacerButtonAnimation());
      buttonAnimations.put(FactoryPlacerV2ReferenceGeometry.Control.TRIGGER_MODE, new FactoryPlacerButtonAnimation());
   }

   @Override
   protected void init() {
      super.init();
      leftPos = 0; topPos = 0;
      view = FactoryPlacerV2ReferenceGeometry.fit(width, height);
      resetButtons();
   }

   // NeoForge exposes these bounds to JEI and other screen-space consumers.
   // Internal fields stay on the 323-by-323 logical canvas for vanilla slot input/rendering.
   @Override
   public int getGuiLeft() { return view.guiLeft(); }

   @Override
   public int getGuiTop() { return view.guiTop(); }

   @Override
   public int getXSize() { return view.guiWidth(); }

   @Override
   public int getYSize() { return view.guiHeight(); }

   @Override
   public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      renderBg(graphics, partialTick, mouseX, mouseY);
   }

   @Override
   public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
      if (!minecraft.isWindowActive()) resetButtons();
      else releaseOutsideButton(view.localX(mouseX), view.localY(mouseY));
      graphics.fill(0, 0, width, height, 0xB0000000);
      graphics.pose().pushPose();
      try {
         graphics.pose().translate(view.originX(), view.originY(), 0);
         graphics.pose().scale(view.scale(), view.scale(), 1.0F);
         renderLocalMouseX = view.localX(mouseX); renderLocalMouseY = view.localY(mouseY);
         renderingCanvas = true;
         super.render(graphics, view.renderPointerX(mouseX), view.renderPointerY(mouseY), partialTick);
      } finally {
         renderingCanvas = false;
         graphics.pose().popPose();
      }
      renderTooltip(graphics, mouseX, mouseY);
      var control = FactoryPlacerV2ReferenceGeometry.controlAt(view.localX(mouseX), view.localY(mouseY));
      if (hoveredSlot == null && control != null) {
         var animation = buttonAnimations.get(control);
         // Keep the physical face visible during its stroke. The unchanged synchronized
         // mode tooltip returns as soon as that control rests and the gesture is released.
         if (capturedButton == null && (animation == null || animation.stage(Util.getMillis()) == 0)) {
            renderBoundedTooltip(graphics, controlTooltip(control), mouseX, mouseY);
         }
      } else if (hoveredSlot != null && hoveredSlot.index < 18 && !hoveredSlot.hasItem()) {
         renderBoundedTooltip(graphics, Component.translatable(PREFIX + "slot_tooltip",
            hoveredSlot.index + 1, FactoryPlacerV2ReferenceState.selectedSlot(menu.field(2)) + 1), mouseX, mouseY);
      } else if (hoveredSlot == null && FactoryPlacerV2ReferenceGeometry.HEADER.contains(view.localX(mouseX), view.localY(mouseY))) {
         renderBoundedTooltip(graphics, title, mouseX, mouseY);
      }
   }

   private void renderBoundedTooltip(GuiGraphics graphics, Component text, int mouseX, int mouseY) {
      // Native font splitting preserves translated styles/newlines and prevents long
      // French controls from becoming one oversized line on small/high-scale views.
      graphics.renderTooltip(font, font.split(text, FactoryPlacerV2ReferenceGeometry.tooltipWidth(width)), mouseX, mouseY);
   }

   private Component controlTooltip(FactoryPlacerV2ReferenceGeometry.Control control) {
      return switch (control) {
         case ROW_TOP, ROW_MIDDLE, ROW_BOTTOM -> Component.translatable(PREFIX + "row_tooltip",
            control.ordinal() + 1, FactoryPlacerV2ReferenceState.selectedRow(menu.field(2)) + 1,
            FactoryPlacerV2ReferenceState.selectedSlot(menu.field(2)) + 1);
         case MANUAL_TRIGGER -> Component.translatable(PREFIX + "manual_tooltip",
            Component.translatable(PREFIX + (FactoryPlacerV2ReferenceState.signalActive(menu.field(1)) ? "signal_on" : "signal_off")));
         case INVERSION -> Component.translatable(PREFIX + "redstone_tooltip",
            Component.translatable(PREFIX + "redstone_" + FactoryPlacerV2ReferenceState.redstoneMode(menu.field(0))));
         case TRIGGER_MODE -> Component.translatable(PREFIX + "trigger_tooltip",
            Component.translatable(PREFIX + (FactoryPlacerV2ReferenceState.continuous(menu.field(0)) ? "continuous" : "edge")));
      };
   }

   @Override
   protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
      long now = Util.getMillis();
      FactoryPlacerMechanicalArtwork.draw(graphics,
         buttonAnimations.get(FactoryPlacerV2ReferenceGeometry.Control.MANUAL_TRIGGER).stage(now),
         buttonAnimations.get(FactoryPlacerV2ReferenceGeometry.Control.INVERSION).stage(now),
         buttonAnimations.get(FactoryPlacerV2ReferenceGeometry.Control.TRIGGER_MODE).stage(now));
      var selected = FactoryPlacerV2ReferenceGeometry.anchor(FactoryPlacerV2ReferenceState.selectedSlot(menu.field(2)));
      double guiScale = minecraft.getWindow().getGuiScale();
      if (view.scale() * guiScale >= 1.0D) {
         graphics.renderOutline(selected.x() - 1, selected.y() - 1, 18, 18, FactoryPlacerV2ReferenceState.SELECTED_COLOR);
      } else {
         for (var edge : FactoryPlacerV2ReferenceGeometry.selectionEdges(view, guiScale, selected.menuIndex())) {
            // Keep the existing canvas pose and item pass. Only this state overlay is
            // quantized to physical pixels; its strips lie outside the item footprint.
            double x = view.localX(edge.left() / guiScale), y = view.localY(edge.top() / guiScale);
            double right = view.localX(edge.right() / guiScale), bottom = view.localY(edge.bottom() / guiScale);
            graphics.pose().pushPose();
            try {
               graphics.pose().translate(x, y, 0);
               graphics.pose().scale((float)(right - x), (float)(bottom - y), 1.0F);
               graphics.fill(0, 0, 1, 1, FactoryPlacerV2ReferenceState.SELECTED_COLOR);
            } finally {
               graphics.pose().popPose();
            }
         }
      }
      fill(graphics, FactoryPlacerV2ReferenceGeometry.rowIndicator(FactoryPlacerV2ReferenceState.selectedRow(menu.field(2))),
         FactoryPlacerV2ReferenceState.SELECTED_COLOR);
   }

   private static void fill(GuiGraphics graphics, FactoryPlacerV2ReferenceGeometry.Rect rect, int color) {
      graphics.fill(rect.x(), rect.y(), rect.x() + rect.width(), rect.y() + rect.height(), color);
   }

   @Override
   protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
      // Keep the retained blank plaque and all frame pixels intact. Labels live in tooltips.
   }
   @Override
   protected boolean isHovering(int x, int y, int width, int height, double mouseX, double mouseY) {
      if (renderingCanvas) {
         // Vanilla's render API takes ints, but hit testing must not round a pointer
         // just outside the measured interior back into a highlighted slot.
         mouseX = renderLocalMouseX;
         mouseY = renderLocalMouseY;
      }
      if (!super.isHovering(x, y, width, height, mouseX, mouseY)) return false;
      if (width == 16 && height == 16) {
         for (var anchor : FactoryPlacerV2ReferenceGeometry.SLOT_ANCHORS) {
            if (anchor.x() == x && anchor.y() == y) {
               // Clip only vanilla's extra hover padding to the measured interior;
               // the complete 16x16 item/highlight stays unchanged and fully contained.
               return anchor.containsHover(mouseX - leftPos, mouseY - topPos);
            }
         }
      }
      return true;
   }

   @Override
   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (button == 0 && capturedButton != null) return true;
      var action = FactoryPlacerV2ReferenceState.actionAt(view.localX(mouseX), view.localY(mouseY),
         button, !menu.getCarried().isEmpty(), menu.field(0));
      if (action != null) {
         PacketDistributor.sendToServer(new MachineActionPayload(menu.containerId, action.action(), action.valueA(), 0));
         var control = FactoryPlacerV2ReferenceGeometry.controlAt(view.localX(mouseX), view.localY(mouseY));
         var animation = buttonAnimations.get(control);
         if (animation != null) {
            capturedButton = control;
            animation.press(Util.getMillis());
         }
         // The stroke acknowledges input only. All modes, signal and placement results remain server-owned.
         return true;
      }
      return super.mouseClicked(view.localX(mouseX), view.localY(mouseY), button);
   }

   @Override
   public boolean mouseReleased(double mouseX, double mouseY, int button) {
      if (button == 0 && capturedButton != null) {
         buttonAnimations.get(capturedButton).release(Util.getMillis());
         capturedButton = null;
         return true;
      }
      return super.mouseReleased(view.localX(mouseX), view.localY(mouseY), button);
   }

   @Override
   public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
      if (button == 0 && capturedButton != null) {
         releaseOutsideButton(view.localX(mouseX), view.localY(mouseY));
         return true;
      }
      return super.mouseDragged(view.localX(mouseX), view.localY(mouseY), button,
         view.localDelta(dragX), view.localDelta(dragY));
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      // Wheel values are not pixel deltas and must not be scaled.
      return super.mouseScrolled(view.localX(mouseX), view.localY(mouseY), scrollX, scrollY);
   }

   @Override
   public void mouseMoved(double mouseX, double mouseY) {
      releaseOutsideButton(view.localX(mouseX), view.localY(mouseY));
      super.mouseMoved(view.localX(mouseX), view.localY(mouseY));
   }

   private void releaseOutsideButton(double localX, double localY) {
      if (capturedButton != null && !FactoryPlacerV2ReferenceGeometry.controlRect(capturedButton).contains(localX, localY)) {
         buttonAnimations.get(capturedButton).release(Util.getMillis());
      }
   }

   private void resetButtons() {
      buttonAnimations.values().forEach(FactoryPlacerButtonAnimation::reset);
      capturedButton = null;
   }

   @Override
   public void removed() {
      resetButtons();
      super.removed();
   }

   /** Read-only hooks for native capture and event verification. */
   public FactoryPlacerV2ReferenceGeometry.ViewTransform validationViewTransform() { return view; }
   public int validationButtonStage(FactoryPlacerV2ReferenceGeometry.Control control) {
      var animation = buttonAnimations.get(control);
      return animation == null ? 0 : animation.stage(Util.getMillis());
   }
   public boolean validationSlotHoveredAt(int index, double screenX, double screenY) {
      if (index < 0 || index >= menu.slots.size()) return false;
      var slot = menu.getSlot(index);
      return slot.isActive() && isHovering(slot.x, slot.y, 16, 16, view.localX(screenX), view.localY(screenY));
   }
}
