package dev.lull;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import java.io.IOException;
import java.nio.file.Path;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.RegisterCommandsEvent;

/** The player's /sleepium: the report, the per-mod measurement and what is asleep. */
public final class UserCommands {
    private UserCommands() {}

    static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("sleepium").requires(s -> s.hasPermission(2))
                .then(Commands.literal("report").executes(ctx -> {   // what Sleepium did to each mod (and the last measurement): config/sleepium-report.md
                    try {
                        Path f = dev.lull.optsupport.ModReport.write();
                        StringBuilder sb = new StringBuilder("Sleepium report: " + f);
                        if (dev.lull.optsupport.ModProfile.ready) {
                            sb.append("\nWhat each mod cost (").append(dev.lull.optsupport.ModProfile.span()).append("):");
                            int n = 0;
                            for (var r : dev.lull.optsupport.ModProfile.results()) {
                                if (n++ == 5 || r.total() < 0.005) break;
                                sb.append("\n  ").append(r.mod()).append(": ").append(r.line());
                            }
                            if (!dev.lull.optsupport.ModProfile.spots().isEmpty()) {
                                sb.append("\nThe costliest chunks:");
                                int k = 0;
                                for (var sp : dev.lull.optsupport.ModProfile.spots()) if (k++ < 5) sb.append("\n  ").append(sp.line());
                            }
                        } else sb.append("\nNo measurement yet: /sleepium profile 15");
                        say(ctx, sb.toString());
                    } catch (IOException e) {
                        say(ctx, "Sleepium report: " + e);
                    }
                    return 1;
                }))
                .then(Commands.literal("profile")   // a recording of what each mod costs (the Mods page's Measure)
                        .executes(ctx -> profile(ctx, 15))
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 300)).executes(ctx -> profile(ctx, IntegerArgumentType.getInteger(ctx, "seconds")))))
                .then(Commands.literal("sleep").executes(ctx -> {   // the sleep engine: block entities and entities asleep
                    String r = dev.lull.optsupport.sleep.SleepEngine.report() + dev.lull.optsupport.sleep.EntitySleep.report()
                            + dev.lull.optsupport.sleep.EntitySleep.census(ctx.getSource().getLevel());
                    SleepMod.LOGGER.info("{}{}", System.lineSeparator(), r);
                    say(ctx, r);
                    return 1;
                }))
                .then(Commands.literal("sleepents").executes(ctx -> {
                    String r = dev.lull.optsupport.sleep.SleepEngine.entityReport(ctx.getSource().getLevel());
                    SleepMod.LOGGER.info("{}{}", System.lineSeparator(), r);
                    return 1;
                })));
    }

    private static int profile(CommandContext<CommandSourceStack> ctx, int seconds) {
        dev.lull.optsupport.ModProfile.start(seconds);
        say(ctx, "Sleepium: measuring what each mod costs for " + seconds + " s - then /sleepium report");
        return 1;
    }

    private static void say(CommandContext<CommandSourceStack> ctx, String msg) {
        ctx.getSource().sendSuccess(() -> Component.literal(msg), true);
    }
}
