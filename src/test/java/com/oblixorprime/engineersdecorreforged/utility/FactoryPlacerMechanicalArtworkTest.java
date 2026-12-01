package com.oblixorprime.engineersdecorreforged.utility;

import org.junit.Test;
import static org.junit.Assert.*;

public final class FactoryPlacerMechanicalArtworkTest {
   @Test public void originalTilesReplaceTransparentCutoutsWithoutChangingAlpha() throws Exception {
      var original = Gui11V5CArtworkChecks.panel("gui11_v5c/04.png",
         "d7bce151b9baad808b69954ffa574b174534a3cefceff8aed76bb65060d8700c", 1254, 1254);
      var base = Gui11V5CArtworkChecks.panel("gui11_v5c/04_mechanical_r1/base.png",
         "2c9eeaaeb75c8e3390a14d88e14675e7d13cc4135763a20e4652c0a3e6d28f18", 1254, 1254);
      String[] ids = {"manual", "redstone", "cycle"};
      String[] hashes = {
         "7d25c8a9b05b39828c9d709d82ce73ca636bc41dea57b36af7f20951ed5ec474",
         "01f290871ab1aec3ad32c1972a09372fac631babaf640693686d522abb05bb43",
         "5ab6c561a7f2826dca6fa1a3c10acf65bea31d406e53063453006d45d52afba9"
      };
      int[][] crops = {{713,455,109,104}, {848,455,111,104}, {985,455,112,104}};
      for (int i = 0; i < ids.length; i++) {
         int[] crop = crops[i];
         var atlas = Gui11V5CArtworkChecks.panel("gui11_v5c/04_mechanical_r1/" + ids[i] + ".png",
            hashes[i], crop[2] * 4, crop[3]);
         for (int y = 0; y < crop[3]; y++) {
            for (int x = 0; x < crop[2]; x++) {
               int source = original.getRGB(crop[0] + x, crop[1] + y);
               assertEquals("Cutout must not double-blend " + ids[i], 0,
                  base.getRGB(crop[0] + x, crop[1] + y) >>> 24);
               assertEquals("Rest keeps original RGBA " + ids[i], source, atlas.getRGB(x, y));
               for (int stage = 0; stage < 4; stage++) {
                  assertEquals("Stroke must preserve alpha " + ids[i], source >>> 24,
                     atlas.getRGB(stage * crop[2] + x, y) >>> 24);
               }
               base.setRGB(crop[0] + x, crop[1] + y, atlas.getRGB(x, y));
            }
         }
      }
      assertArrayEquals("S0 composition must reproduce the complete original",
         original.getRGB(0, 0, 1254, 1254, null, 0, 1254),
         base.getRGB(0, 0, 1254, 1254, null, 0, 1254));
   }
}
