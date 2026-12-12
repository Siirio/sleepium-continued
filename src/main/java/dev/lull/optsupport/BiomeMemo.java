package dev.lull.optsupport;

/** ClientBiomeMemoMixin: the client level's noise-biome memo. */
public interface BiomeMemo {
    void sleep$biomesChanged();

    String sleep$biomeReport();

    /** counts up with every change of the chunk data the memo answers from */
    int sleep$biomeEpoch();
}
