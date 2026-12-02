package com.oblixorprime.engineersdecorreforged.utility;

import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class FittedMachineViewportTest {
   @Test
   public void sixTallPanelsFitAtGuiScaleTwoAndRetainTheirSlotAndDragCoordinates() {
      for (var kind : List.of(MachineKind.SMALL_ELECTRICAL_FURNACE, MachineKind.SMALL_WASTE_INCINERATOR,
            MachineKind.SMALL_BLOCK_BREAKER, MachineKind.SMALL_MILKING_MACHINE,
            MachineKind.SMALL_FLUID_FUNNEL, MachineKind.PASSIVE_FLUID_ACCUMULATOR)) {
         int width = Gui11V5CRuntimeGeometry.width(kind);
         int height = Gui11V5CRuntimeGeometry.height(kind);
         var large = FreezerReferenceGeometry.fitCanvas(640, 360, width, height);
         var small = FreezerReferenceGeometry.fitCanvas(480, 270, width, height);
         var tall = FreezerReferenceGeometry.fitCanvas(512, 384, width, height);
         assertEquals(kind.name(), 1.0, large.scale(), 0.00001);
         assertEquals(kind.name(), 258.0 / height, small.scale(), 0.00001);
         assertEquals(kind.name(), 1.0, tall.scale(), 0.00001);
         var bounds = small.screenBounds(0, 0, width, height);
         assertTrue(kind.name(), bounds.left() > 0 && bounds.right() < 480);
         assertTrue(kind.name(), bounds.top() >= 5 && bounds.bottom() <= 265);
         var slots = Gui11V5CRuntimeGeometry.slots(kind);
         var first = slots.get(slots.size() - 9);
         var last = slots.getLast();
         double firstX = first.x() + 8.0;
         double lastX = last.x() + 8.0;
         assertEquals(kind.name(), lastX, small.localX(small.screenX(lastX)), 0.00001);
         assertEquals(kind.name(), last.y() + 8.0, small.localY(small.screenY(last.y() + 8.0)), 0.00001);
         assertEquals(kind.name(), lastX - firstX, small.localDelta(small.screenX(lastX) - small.screenX(firstX)), 0.00001);
      }
   }

   @Test
   public void displayedThermalPanelCoversTheLastHotbarSlotForJei() {
      for (var kind : List.of(MachineKind.SMALL_FREEZER, MachineKind.SMALL_MINERAL_SMELTER)) {
         int width = ThermalVerticalGeometry.canvasWidth(kind);
         int height = ThermalVerticalGeometry.canvasHeight(kind);
         var view = FreezerReferenceGeometry.fitCanvas(480, 270, width, height, 0.78F);
         var panel = view.screenBounds(0, 0, width, height);
         var slot = ThermalVerticalGeometry.slot(38, kind);
         var hit = view.screenBounds(slot.x(), slot.y(), slot.x() + 16, slot.y() + 16);
         assertTrue(panel.left() > 0 && panel.top() > 0);
         assertTrue("The old untransformed JEI bounds end before the last slot", hit.left() > width);
         assertTrue(hit.right() <= panel.right() && hit.bottom() <= panel.bottom());
      }
   }

   @Test
   public void fittedRenderingKeepsMilkScissorAndRecipeZoneOnTheirArtwork() {
      var milk = FreezerReferenceGeometry.fitCanvas(480, 270, 283, 283);
      var clip = milk.screenBounds(132, 112, 157, 116);
      assertEquals((int)Math.floor(milk.screenX(132)), clip.left());
      assertTrue(clip.left() > 132 && clip.top() < 112);
      var furnace = FreezerReferenceGeometry.fitCanvas(480, 270, 291, 284);
      var panel = furnace.screenBounds(0, 0, 291, 284);
      var recipe = furnace.screenBounds(78, 28, 100, 46);
      assertTrue(recipe.left() - panel.left() < 78);
      assertTrue(recipe.right() <= panel.right() && recipe.bottom() <= panel.bottom());
   }
}
