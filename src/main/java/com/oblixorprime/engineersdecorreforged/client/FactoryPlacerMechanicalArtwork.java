package com.oblixorprime.engineersdecorreforged.client;

import com.oblixorprime.engineersdecorreforged.utility.FactoryPlacerButtonAnimation;
import com.oblixorprime.engineersdecorreforged.utility.FactoryPlacerV2ReferenceGeometry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** R1 extracted original controls, sharing one native-pixel transform with the cutout background. */
public final class FactoryPlacerMechanicalArtwork {
   private static final ResourceLocation BASE = texture("base");
   private static final ResourceLocation MANUAL = texture("manual");
   private static final ResourceLocation REDSTONE = texture("redstone");
   private static final ResourceLocation CYCLE = texture("cycle");

   private FactoryPlacerMechanicalArtwork() { }

   private static ResourceLocation texture(String name) {
      return ResourceLocation.fromNamespaceAndPath("immersive_engineer_decor_controls_tool_reforged",
         "textures/gui/gui11_v5c/04_mechanical_r1/" + name + ".png");
   }

   public static void draw(GuiGraphics graphics, int manualStage, int redstoneStage, int cycleStage) {
      graphics.pose().pushPose();
      try {
         // The rounded runtime canvas is 323, not the source contract's 322.666... .
         // Never position or stretch these tiles using the rounded interaction hitboxes.
         float scale = FactoryPlacerV2ReferenceGeometry.SOURCE_SCALE;
         graphics.pose().scale(scale, scale, 1.0F);
         int width = FactoryPlacerV2ReferenceGeometry.SOURCE_WIDTH;
         int height = FactoryPlacerV2ReferenceGeometry.SOURCE_HEIGHT;
         graphics.blit(BASE, 0, 0, width, height, 0, 0, width, height, width, height);
         // Original tiles have alpha 253/254. Each replaces one transparent cutout;
         // drawing over the complete original background would compound its alpha.
         drawButton(graphics, MANUAL, 713, 455, 109, 104, manualStage);
         drawButton(graphics, REDSTONE, 848, 455, 111, 104, redstoneStage);
         drawButton(graphics, CYCLE, 985, 455, 112, 104, cycleStage);
      } finally {
         graphics.pose().popPose();
      }
   }

   private static void drawButton(GuiGraphics graphics, ResourceLocation texture,
                                  int x, int y, int width, int height, int stage) {
      int frame = Math.max(0, Math.min(FactoryPlacerButtonAnimation.STAGES - 1, stage));
      graphics.blit(texture, x, y, width, height, frame * width, 0,
         width, height, width * FactoryPlacerButtonAnimation.STAGES, height);
   }
}
