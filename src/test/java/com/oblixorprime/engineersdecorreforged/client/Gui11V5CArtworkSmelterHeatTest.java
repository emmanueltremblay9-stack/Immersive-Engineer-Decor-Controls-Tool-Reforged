package com.oblixorprime.engineersdecorreforged.client;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Targeted state-to-effect checks for the Small Mineral Smelter chamber glow. */
public final class Gui11V5CArtworkSmelterHeatTest {
   @Test
   public void idleSyncMarkerDoesNotShowTheHeatChamber() {
      assertFalse(Gui11V5CArtwork.mineralSmelterEffectActive("heat-chamber", 7, 0, 0, 1));
   }

   @Test
   public void onlyCurrentHeatingWithActualFeDrawShowsTheHeatChamber() {
      assertTrue(Gui11V5CArtwork.mineralSmelterEffectActive("heat-chamber", 1, 16, 0, 1));
      assertFalse(Gui11V5CArtwork.mineralSmelterEffectActive("heat-chamber", 1, 0, 0, 1));
      assertFalse(Gui11V5CArtwork.mineralSmelterEffectActive("heat-chamber", 3, 0, 0, 1));
   }

   @Test
   public void residualProgressDoesNotKeepHeatVisibleAndOtherSmelterEffectsKeepTheirGate() {
      // Cooling can retain progress and temperature; neither is a current heat source.
      assertFalse(Gui11V5CArtwork.mineralSmelterEffectActive("heat-chamber", 2, 0, 73, 1));

      // Copper and pipe reflections intentionally retain their previous shared predicate.
      assertTrue(Gui11V5CArtwork.mineralSmelterEffectActive("chamber-copper-reflection", 7, 0, 0, 1));
      assertTrue(Gui11V5CArtwork.mineralSmelterEffectActive("warm-pipe-reflection", 7, 0, 1, 0));
      assertFalse(Gui11V5CArtwork.mineralSmelterEffectActive("chamber-copper-reflection", 7, 0, 0, 0));
   }
}
