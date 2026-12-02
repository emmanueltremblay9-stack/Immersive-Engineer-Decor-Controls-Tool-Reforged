package com.oblixorprime.engineersdecorreforged.utility;

/** Local mechanical input feedback; never a machine mode or a placement-success prediction. */
public final class FactoryPlacerButtonAnimation {
   public static final int STAGES = 4;
   public static final long PRESS_MILLIS = 75;
   public static final long RELEASE_MILLIS = 100;
   private boolean active, held;
   private long pressedAt, fullyPressedAt, releaseAt;
   private double initialDepth;

   /** Start once per input edge; a second down event while held cannot restart the stroke. */
   public boolean press(long now) {
      if (held) return false;
      initialDepth = depth(now);
      pressedAt = now;
      fullyPressedAt = now + (long)Math.ceil((1.0D - initialDepth) * PRESS_MILLIS);
      active = true;
      held = true;
      return true;
   }

   /** A short tap completes its downstroke before returning, even between rendered frames. */
   public boolean release(long now) {
      if (!held) return false;
      held = false;
      releaseAt = Math.max(now, fullyPressedAt);
      return true;
   }

   /** Read-only sampling of a monotonic clock, independent of frame rate or server fields. */
   public int stage(long now) {
      return Math.min(STAGES - 1, (int)Math.ceil(depth(now) * (STAGES - 1)));
   }

   private double depth(long now) {
      if (!active) return 0.0D;
      if (now < fullyPressedAt) {
         double elapsed = Math.max(0L, now - pressedAt);
         return initialDepth + (1.0D - initialDepth) * elapsed / (fullyPressedAt - pressedAt);
      }
      if (held || now <= releaseAt) return 1.0D;
      return Math.max(0.0D, 1.0D - (double)(now - releaseAt) / RELEASE_MILLIS);
   }

   /** Screen replacement, resizing or focus loss cancels presentation only. */
   public void reset() {
      active = false;
      held = false;
      initialDepth = 0.0D;
      pressedAt = fullyPressedAt = releaseAt = 0L;
   }
}
