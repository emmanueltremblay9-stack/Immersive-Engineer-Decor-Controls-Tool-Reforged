package com.oblixorprime.engineersdecorreforged.client;

import com.oblixorprime.engineersdecorreforged.menu.MachineMenu;
import com.oblixorprime.engineersdecorreforged.utility.FreezerReferenceGeometry;
import com.oblixorprime.engineersdecorreforged.utility.Gui11V5CRuntimeGeometry;
import com.oblixorprime.engineersdecorreforged.utility.MachineKind;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Client compositor for the owner-selected GUI11-R3 V5-Corrigee runtime panels. */
public final class Gui11V5CArtwork {
   private static final String MOD = "immersive_engineer_decor_controls_tool_reforged";
   private static final ResourceLocation MILK_LAYER = ResourceLocation.fromNamespaceAndPath(
      MOD, "textures/gui/milking_redesign_v1/milk.png");
   private Gui11V5CArtwork() {}

   public static ResourceLocation texture(MachineKind kind) {
      return ResourceLocation.fromNamespaceAndPath(MOD, Gui11V5CRuntimeGeometry.texturePath(kind));
   }

   public static void draw(GuiGraphics graphics, MachineMenu menu) {
      draw(graphics, menu, 0, 0);
   }

   /** Draw at the actual vanilla container origin; fitted custom screens use (0,0). */
   public static void draw(GuiGraphics graphics, MachineMenu menu, int x, int y) {
      draw(graphics, menu, x, y, null);
   }

   static void draw(GuiGraphics graphics, MachineMenu menu, int x, int y, FreezerReferenceGeometry.ViewTransform view) {
      MachineKind kind = menu.kind();
      int width = Gui11V5CRuntimeGeometry.width(kind);
      int height = Gui11V5CRuntimeGeometry.height(kind);
      int sourceWidth = Gui11V5CRuntimeGeometry.sourceWidth(kind);
      int sourceHeight = Gui11V5CRuntimeGeometry.sourceHeight(kind);
      graphics.blit(texture(kind), x, y, width, height, 0, 0,
         sourceWidth, sourceHeight, sourceWidth, sourceHeight);
      drawEnergy(graphics, menu, x, y);
      drawEffects(graphics, menu, false, x, y);
      drawFluidState(graphics, menu, x, y, view);
   }

   /** The glass is inset from the source component; neutral art remains untouched at zero. */
   public static void drawEnergy(GuiGraphics graphics, MachineMenu menu) {
      drawEnergy(graphics, menu, 0, 0);
   }

   public static void drawEnergy(GuiGraphics graphics, MachineMenu menu, int originX, int originY) {
      Gui11V5CRuntimeGeometry.Rect component = Gui11V5CRuntimeGeometry.energy(menu.kind());
      if (component == null || menu.energyCapacity() <= 0 || menu.energyStored() <= 0) return;
      boolean vertical = component.height() > component.width();
      int insetX = vertical ? 3 : 4;
      int insetY = vertical ? 4 : 3;
      int x = component.x() + insetX;
      int y = component.y() + insetY;
      int width = component.width() - insetX * 2;
      int height = component.height() - insetY * 2;
      int filled = energyFillPixels(menu.kind(), menu.energyStored(), menu.energyCapacity());
      if (filled <= 0) return;
      // Contract FE tracks are vertical bottom-up or horizontal left-right. The neutral glass
      // and bezel pixels stay visible around the fill at every energy level.
      if (vertical) graphics.fill(originX + x, originY + y + height - filled, originX + x + width, originY + y + height, 0xFFE4A43C);
      else graphics.fill(originX + x, originY + y, originX + x + filled, originY + y + height, 0xFFE4A43C);
   }

   /** Exact logical fill length used by each measured FE well; zero stays visually inactive. */
   public static int energyFillPixels(MachineKind kind, int stored, int capacity) {
      Gui11V5CRuntimeGeometry.Rect component = Gui11V5CRuntimeGeometry.energy(kind);
      if (component == null || stored <= 0 || capacity <= 0) return 0;
      boolean vertical = component.height() > component.width();
      int length = (vertical ? component.height() : component.width()) - 8; // four pixels at each end
      return (int)((long)Math.min(stored, capacity) * length / capacity);
   }

   public static void drawEffects(GuiGraphics graphics, MachineMenu menu, boolean previewHovered) {
      drawEffects(graphics, menu, previewHovered, 0, 0);
   }

   public static void drawEffects(GuiGraphics graphics, MachineMenu menu, boolean previewHovered, int originX, int originY) {
      for (Gui11V5CRuntimeGeometry.Effect effect : Gui11V5CRuntimeGeometry.effects(menu.kind())) {
         if (effect.key().equals("preview_focus") && !previewHovered) continue;
         if (effect.key().contains("manual-press")) continue; // transient press feedback needs an input edge
         if (effect.key().contains("indicator") || effect.key().contains("feedback")) continue; // driven by the real control renderer
         if (!active(menu, effect.key()) && !effect.key().equals("preview_focus")) continue;
         float pulse = 0.55F + 0.45F * (float)Math.sin(System.currentTimeMillis() / 230.0D);
         int alpha = Math.max(1, Math.min(255, Math.round(255 * effect.maxOpacity() * pulse)));
         Gui11V5CRuntimeGeometry.Rect bounds = effect.bounds();
         int color = (alpha << 24) | effect.rgb();
         graphics.fill(originX + bounds.x(), originY + bounds.y(), originX + bounds.x() + bounds.width(), originY + bounds.y() + bounds.height(), color);
      }
   }

   private static boolean active(MachineMenu menu, String effect) {
      if (menu.kind() == MachineKind.SMALL_LAB_FURNACE) {
         return switch (effect) {
            case "lab-flame" -> menu.field(4) > 0; // synchronized burn state, independent of recipe progress
            case "transfer-arrow-glint" -> menu.progress() > 0;
            default -> false;
         };
      }
      if (menu.kind() == MachineKind.SMALL_ELECTRICAL_FURNACE) {
         return switch (effect) {
            case "heat-wave-relief" -> ElectricalFurnaceArtwork.gui11HeatWaveVisible(menu.field(0), menu.field(7));
            case "active-copper-reflection" -> ElectricalFurnaceArtwork.gui11CopperReflectionVisible(menu.field(7));
            default -> false;
         };
      }
      return switch (menu.kind()) {
         case SMALL_FREEZER -> menu.freezerProgressTicks() > 0 && menu.freezerPhase() > 0;
         case SMALL_MINERAL_SMELTER -> menu.progress() > 0 || (menu.field(MachineMenu.SMS_UI_FLAGS) & 1) != 0;
         case SMALL_BLOCK_BREAKER -> menu.progress() > 0;
         case SMALL_WASTE_INCINERATOR -> menu.activityTicks() > 0;
         case SMALL_TREE_CUTTER, SMALL_MILKING_MACHINE -> menu.activityTicks() > 0;
         default -> false;
      };
   }

   /** Synchronized fluid shown inside the glass opening of each panel. */
   private static void drawFluidState(GuiGraphics graphics, MachineMenu menu, int originX, int originY, FreezerReferenceGeometry.ViewTransform view) {
      int amount = menu.fluidAmount();
      if (amount <= 0 || menu.fluidCapacity() <= 0) return;
      if (menu.kind() == MachineKind.SMALL_MILKING_MACHINE) {
         drawMilk(graphics, originX + 130, originY + 64, amount, menu.fluidCapacity(), view);
         return;
      }
      Gui11V5CRuntimeGeometry.Rect glass = Gui11V5CRuntimeGeometry.fluidDisplay(menu.kind());
      if (glass == null) return;
      int fill = (int)((long)Math.min(amount, menu.fluidCapacity()) * glass.height() / menu.fluidCapacity());
      if (fill <= 0) return;
      int code = menu.kind() == MachineKind.SMALL_FLUID_FUNNEL ? menu.smallFluidFunnelFluidCode() : 1;
      int color = RetainedFluidMachineArtwork.fluidColor(code);
      int top = glass.y() + glass.height() - fill;
      for (int row = top; row < glass.y() + glass.height(); row++) {
         int offset = Math.min(3, Math.min(row - top, glass.y() + glass.height() - 1 - row));
         graphics.fill(originX + glass.x() + offset, originY + row,
            originX + glass.x() + glass.width() - offset, originY + row + 1, color);
      }
   }

   private static void drawMilk(GuiGraphics graphics, int x, int y, int amount, int capacity, FreezerReferenceGeometry.ViewTransform view) {
      // Fit the existing milk sprite inside the beveled opening in V5C panel 12.
      int height = 52;
      int width = 29;
      int fill = RedesignedMachineArtwork.fillPixels(amount, capacity, height);
      if (fill == 0) return;
      for (int band = 0; band < 3; band++) {
         int start = band == 0 ? 0 : band == 1 ? 2 : height - 2;
         int end = band == 0 ? 2 : band == 1 ? height - 2 : height;
         int top = Math.max(start, height - fill);
         if (top >= end) continue;
         int inset = band == 1 ? 0 : 2;
         if (view == null) {
            graphics.enableScissor(x + inset, y + top, x + width - inset, y + end);
            graphics.blit(MILK_LAYER, x, y, width, height, 479F, 228F, 296, 802, 1254, 1254);
            graphics.disableScissor();
         } else {
            // Clip with geometry in the same pose as the artwork. A GUI-unit
            // scissor would round the bevel outward in a reduced window.
            // Express UVs in 1/width and 1/height texel units so the integer
            // source spans preserve the original sampling of the full layer.
            int bandWidth = width - 2 * inset;
            int bandHeight = end - top;
            graphics.blit(MILK_LAYER, x + inset, y + top, bandWidth, bandHeight,
               479F * width + inset * 296, 228F * height + top * 802,
               bandWidth * 296, bandHeight * 802, 1254 * width, 1254 * height);
         }
      }
   }
}
