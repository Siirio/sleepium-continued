package org.embeddedt.embeddium.extras.bakedbe.renderer.entity.ext;

import org.embeddedt.embeddium.extras.bakedbe.renderer.misc.RenderModeManager;

public interface EntityExt {
   boolean embbe$isSupported();

   void embbe$isSupported(boolean var1);

   RenderModeManager.RenderMode embbe$renderMode();

   void embbe$renderMode(RenderModeManager.RenderMode var1);

   RenderModeManager.RenderMode embbe$renderModeDelayed();

   void embbe$renderModeDelayed(RenderModeManager.RenderMode var1);

   boolean embbe$hasSpecialRenderer();

   void embbe$hasSpecialRenderer(boolean var1);

   boolean embbe$isTimerFinished();

   void embbe$setTimer(long var1, int var3);

   boolean embbe$isEnabled();

   void embbe$isEnabled(boolean var1);

   boolean embbe$shouldSkipRendering();

   void embbe$shouldSkipRendering(boolean var1);

   void embbe$shouldSkipRenderingAndUpdate(boolean var1);

   boolean embbe$forceEntity();

   void embbe$forceEntity(boolean var1);
}
