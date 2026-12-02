package com.oblixorprime.engineersdecorreforged.utility;

/** Executes the production timeline with a controlled clock; not a rendered-client proof. */
public final class FactoryPlacerButtonAnimationChecks {
   private static void check(boolean condition, String message) {
      if (!condition) throw new AssertionError(message);
   }

   public static void main(String[] args) {
      var manual = new FactoryPlacerButtonAnimation();
      check(manual.stage(1000) == 0 && !manual.release(1000), "idle release stays idle");
      check(manual.press(1000), "first down accepted");
      check(manual.stage(1001) == 1 && manual.stage(1030) == 2 && manual.stage(1075) == 3,
         "one downstroke traverses original stages");
      check(manual.stage(5000) == 3, "holding never loops or rebounds");
      check(!manual.press(5000) && manual.stage(5001) == 3, "duplicate down cannot restart a held stroke");
      check(manual.release(5000), "release accepted");
      check(manual.stage(5000) == 3 && manual.stage(5034) == 2 && manual.stage(5067) == 1
         && manual.stage(5100) == 0, "release returns to exact rest within 100ms");
      check(!manual.release(5050) && manual.stage(5100) == 0, "repeated outside events cannot extend release");

      // Both events may occur before the next frame; the visible click must survive.
      manual.press(6000);
      manual.release(6000);
      check(manual.stage(6001) == 1 && manual.stage(6030) == 2 && manual.stage(6075) == 3,
         "zero-duration tap still completes its compression");
      check(manual.stage(6174) == 1 && manual.stage(6175) == 0, "tap terminates without a second event");
      check(manual.stage(6075) == 3, "sampling a later frame does not mutate the timeline");

      // A new click during rebound starts at the current depth instead of snapping to rest.
      manual.press(7000);
      manual.release(7075);
      int before = manual.stage(7140);
      check(manual.press(7140) && manual.stage(7140) == before, "repress preserves current depth");
      check(manual.stage(7215) == 3, "repress reaches fully held");
      manual.reset();
      check(manual.stage(7215) == 0 && !manual.release(7215), "screen cancellation clears held capture");
      manual.press(8000);
      manual.release(8080);
      manual.reset();
      check(manual.stage(8100) == 0 && manual.stage(9000) == 0, "cancellation clears a pending return");

      var redstone = new FactoryPlacerButtonAnimation();
      var cycle = new FactoryPlacerButtonAnimation();
      manual.press(10000); manual.release(10000);
      redstone.press(10040); redstone.release(10050);
      cycle.press(10080);
      check(manual.stage(10175) == 0 && redstone.stage(10175) == 2 && cycle.stage(10175) == 3,
         "each original control owns its own timeline");
      redstone.reset();
      check(manual.stage(10175) == 0 && redstone.stage(10175) == 0 && cycle.stage(10175) == 3,
         "resetting one timeline cannot change the others");
      cycle.release(10200);
      check(cycle.stage(1000000) == 0, "long frame gap cannot leave a button stuck");
      System.out.println("PASS: mechanical stages, hold, duplicate down, brief tap, outside/repeated release, rapid repress, cancellation, independent timelines");
   }
}
