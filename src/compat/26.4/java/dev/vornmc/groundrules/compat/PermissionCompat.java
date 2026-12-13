package dev.vornmc.groundrules.compat;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.permissions.PermissionCheck;

import java.util.function.Predicate;

public final class PermissionCompat {
    private PermissionCompat() {
    }

    public static Predicate<CommandSourceStack> require(PermissionCheck check) {
        return Commands.hasPermission(check).cast();
    }
}
