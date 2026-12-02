package com.oblixorprime.engineersdecorreforged.client;

import com.oblixorprime.engineersdecorreforged.utility.FactoryPlacerButtonAnimation;
import com.oblixorprime.engineersdecorreforged.utility.FactoryStudyGeometry.Control;
import com.oblixorprime.engineersdecorreforged.utility.MachineKind;
import java.util.List;
import java.util.function.ToIntFunction;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Substitutes only the moving V5C button tiles, in source pixel coordinates. */
final class FactoryStudyButtonArtwork {
   static final List<Control> BUTTONS = List.of(Control.MANUAL, Control.REDSTONE, Control.TRIGGER);
   private static final int TILE_WIDTH = 84;
   private static final int TILE_HEIGHT = 76;
   private static final int TRAVEL_FRAMES = FactoryPlacerButtonAnimation.STAGES - 1;
   private static final FactoryStudyButtonArtwork HOPPER =
      new FactoryStudyButtonArtwork("01", 460, 739, 880, 1016);
   private static final FactoryStudyButtonArtwork DROPPER =
      new FactoryStudyButtonArtwork("02", 488, 701, 932, 1039);

   private final ResourceLocation atlas;
   private final int top;
   private final int[] left;

   private FactoryStudyButtonArtwork(String id, int top, int... left) {
      atlas = ResourceLocation.fromNamespaceAndPath("immersive_engineer_decor_controls_tool_reforged",
         "textures/gui/gui11_v5c/" + id + "_button_press.png");
      this.top = top;
      this.left = left;
   }

   static FactoryStudyButtonArtwork forMachine(MachineKind kind) {
      return switch (kind) {
         case FACTORY_HOPPER -> HOPPER;
         case FACTORY_DROPPER -> DROPPER;
         default -> null;
      };
   }

   void draw(GuiGraphics graphics, ResourceLocation faceplate, int sourceWidth, int sourceHeight,
             ToIntFunction<Control> stage) {
      // Each source pixel is drawn once. The original plates are translucent even
      // inside these tiles, so drawing a pressed tile over the face would alter alpha.
      blitPanel(graphics, faceplate, 0, 0, sourceWidth, top, sourceWidth, sourceHeight);
      int bottom = top + TILE_HEIGHT;
      blitPanel(graphics, faceplate, 0, bottom, sourceWidth, sourceHeight - bottom, sourceWidth, sourceHeight);
      int start = 0;
      for (int index = 0; index < BUTTONS.size(); index++) {
         int frame = stage.applyAsInt(BUTTONS.get(index));
         if (frame == 0) continue;
         int x = left[index];
         blitPanel(graphics, faceplate, start, top, x - start, TILE_HEIGHT, sourceWidth, sourceHeight);
         graphics.blit(atlas, x, top, TILE_WIDTH, TILE_HEIGHT,
            (frame - 1) * TILE_WIDTH, index * TILE_HEIGHT, TILE_WIDTH, TILE_HEIGHT,
            TRAVEL_FRAMES * TILE_WIDTH, BUTTONS.size() * TILE_HEIGHT);
         start = x + TILE_WIDTH;
      }
      blitPanel(graphics, faceplate, start, top, sourceWidth - start, TILE_HEIGHT, sourceWidth, sourceHeight);
   }

   private static void blitPanel(GuiGraphics graphics, ResourceLocation texture, int x, int y, int w, int h,
                                 int textureWidth, int textureHeight) {
      graphics.blit(texture, x, y, w, h, x, y, w, h, textureWidth, textureHeight);
   }
}
