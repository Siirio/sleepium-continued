package net.irisshaders.iris.api.v0;

/** Stand-in for the shader mod's API in the unit checks: ShaderModBridge finds it by name. Not part of the mod. */
public class IrisApi {
    public static boolean packInUse;
    private static final IrisApi INSTANCE = new IrisApi();

    public static IrisApi getInstance() {
        return INSTANCE;
    }

    public boolean isShaderPackInUse() {
        return packInUse;
    }

    public Object openMainIrisScreenObj(Object parent) {
        return null;
    }

    public boolean isRenderingShadowPass() {
        return false;
    }
}
