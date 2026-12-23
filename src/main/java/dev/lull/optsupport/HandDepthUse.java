package dev.lull.optsupport;

/**
 * Whether a shader pipeline's render targets have a program that reads depthtex2, the depth without the hand.
 */
public interface HandDepthUse {
    void sleep$sampled(boolean read);
}
