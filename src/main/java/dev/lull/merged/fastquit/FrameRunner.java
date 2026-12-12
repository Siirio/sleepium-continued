package dev.lull.merged.fastquit;

/** the client drawing one frame (FastQuitMinecraftMixin), so that a wait keeps the window alive */
public interface FrameRunner {
    void sleep$frame();
}
