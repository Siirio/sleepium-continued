package dev.lull.optsupport;

import java.util.Set;

/**
 * Embium's mixin groups that another mod switches off in its mods.toml ({@code [mods."sodium:options"]}, as Emberlens does):
 * their classes never apply, so the give-way index must not count them.
 */
public final class DisabledGroups {
    private DisabledGroups() {}

    /**
     * @param disabled keys set to false, as written ({@code mixin.features.render.entity.cull})
     * @param relativeName a mixin's class name below the mixin package ({@code features.render.entity.cull.EntityRendererMixin})
     */
    public static boolean covers(Set<String> disabled, String relativeName) {
        for (String key : disabled)
            if (key.startsWith("mixin.") && relativeName.startsWith(key.substring("mixin.".length()) + ".")) return true;
        return false;
    }
}
