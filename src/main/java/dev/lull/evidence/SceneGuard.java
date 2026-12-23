package dev.lull.evidence;

/**
 * A frame window is scored only when the terrain was really drawn: earlier runs with the camera in the sky drew 0 regions
 * and their "terrain cost" was something else (Distant Horizons). The numbers come from Embium's TerrainStats
 * (biggest region and draw command count of one pass in the window). No Minecraft class: checked in a plain JVM.
 */
public final class SceneGuard {
    private SceneGuard() {}

    /**
     * @param visibleRegions most regions one terrain pass drew in the window; negative: no reading
     * @param drawCommands   most draw commands one pass issued; negative: no reading
     * @return null when the scene is valid, else one line starting {@code scene invalid: } naming what is missing
     */
    public static String refusal(long visibleRegions, long drawCommands) {
        if (visibleRegions > 0 && drawCommands > 0) return null;
        StringBuilder why = new StringBuilder("scene invalid: ");
        boolean regionsBad = visibleRegions <= 0;
        boolean commandsBad = drawCommands <= 0;
        if (regionsBad) why.append("visible regions ").append(describe(visibleRegions));
        if (regionsBad && commandsBad) why.append(", ");
        if (commandsBad) why.append("draw commands ").append(describe(drawCommands));
        return why.append(" (the camera must see loaded terrain)").toString();
    }

    private static String describe(long count) {
        return count < 0 ? "unknown (no reading)" : "0";
    }
}
