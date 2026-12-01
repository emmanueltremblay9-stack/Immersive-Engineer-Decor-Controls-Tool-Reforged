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
   private static final ResourceLocation ROW_SELECTION = texture("row_selection");
   private static final int ROW_WIDTH = 352;
   private static final int ROW_ATLAS_HEIGHT = 232;
   // Native source-pixel crops from GUI04-Row-Selection-Prototype-R1.
   private record RowTile(int x, int y, int height, int atlasY) { }
   private static final RowTile[] ROW_TILES = {
      new RowTile(733, 198, 79, 0), new RowTile(734, 287, 77, 79), new RowTile(734, 373, 76, 156)
   };

   private FactoryPlacerMechanicalArtwork() { }

   private static ResourceLocation texture(String name) {
      return ResourceLocation.fromNamespaceAndPath("immersive_engineer_decor_controls_tool_reforged",
         "textures/gui/gui11_v5c/04_mechanical_r1/" + name + ".png");
   }

   public static void draw(GuiGraphics graphics, int selectedRow, int manualStage, int redstoneStage, int cycleStage) {
      graphics.pose().pushPose();
      try {
         // The rounded runtime canvas is 323, not the source contract's 322.666... .
         // Never position or stretch these tiles using the rounded interaction hitboxes.
         float scale = FactoryPlacerV2ReferenceGeometry.SOURCE_SCALE;
         graphics.pose().scale(scale, scale, 1.0F);
         int width = FactoryPlacerV2ReferenceGeometry.SOURCE_WIDTH;
         int height = FactoryPlacerV2ReferenceGeometry.SOURCE_HEIGHT;
         int nextY = 0;
         for (int i = 0; i < ROW_TILES.length; i++) {
            RowTile row = ROW_TILES[i];
            int right = row.x() + ROW_WIDTH;
            // Keep the exact same base quads in all three states. Repartitioning
            // the pane per selection can change texel rounding elsewhere.
            drawBase(graphics, 0, nextY, width, row.y() - nextY, width, height);
            drawBase(graphics, 0, row.y(), row.x(), row.height(), width, height);
            drawBase(graphics, right, row.y(), width - right, row.height(), width, height);
            if (i == selectedRow) {
               // Replace the cap once to preserve its original translucent alpha.
               graphics.blit(ROW_SELECTION, row.x(), row.y(), ROW_WIDTH, row.height(), 0, row.atlasY(),
                  ROW_WIDTH, row.height(), ROW_WIDTH, ROW_ATLAS_HEIGHT);
            } else {
               drawBase(graphics, row.x(), row.y(), ROW_WIDTH, row.height(), width, height);
            }
            nextY = row.y() + row.height();
         }
         drawBase(graphics, 0, nextY, width, height - nextY, width, height);
         // Original tiles have alpha 253/254. Each replaces one transparent cutout;
         // drawing over the complete original background would compound its alpha.
         drawButton(graphics, MANUAL, 713, 455, 109, 104, manualStage);
         drawButton(graphics, REDSTONE, 848, 455, 111, 104, redstoneStage);
         drawButton(graphics, CYCLE, 985, 455, 112, 104, cycleStage);
      } finally {
         graphics.pose().popPose();
      }
   }

   private static void drawBase(GuiGraphics graphics, int x, int y, int w, int h, int width, int height) {
      graphics.blit(BASE, x, y, w, h, x, y, w, h, width, height);
   }

   private static void drawButton(GuiGraphics graphics, ResourceLocation texture,
                                  int x, int y, int width, int height, int stage) {
      int frame = Math.max(0, Math.min(FactoryPlacerButtonAnimation.STAGES - 1, stage));
      graphics.blit(texture, x, y, width, height, frame * width, 0,
         width, height, width * FactoryPlacerButtonAnimation.STAGES, height);
   }
}
