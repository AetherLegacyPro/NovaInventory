package com.NovaInv;

import java.net.URL;
import java.util.Locale;
import net.minecraft.launchwrapper.Launch;

public final class NovaInventoryQuickHotBarANDBackhandCompatibility {
    private static Boolean backhandFamilyPresent;
    private static Boolean quickHotbarPresent;

    private NovaInventoryQuickHotBarANDBackhandCompatibility() {
    }

    public static boolean isBackhandFamilyPresent() {
        if (backhandFamilyPresent == null) {
            backhandFamilyPresent = Boolean.valueOf(classpathContains("battlegear") || classpathContains("backhand"));
        }

        return backhandFamilyPresent.booleanValue();
    }

    public static boolean isQuickHotbarPresent() {
        if (quickHotbarPresent == null) {
            quickHotbarPresent = Boolean.valueOf(classpathContains("quick-hotbar") || classpathContains("quickhotbar"));
        }

        return quickHotbarPresent.booleanValue();
    }

    private static boolean classpathContains(String text) {
        try {
            for (URL source : Launch.classLoader.getSources()) {

                String path = source.toString().toLowerCase(Locale.ROOT);
                if (path.contains(text)) {
                    return true;
                }
            }
        }
        catch (Throwable throwable) {
            System.err.println("[NovaInventory] Compatibility detection failed: " + throwable);
        }

        return false;
    }
}
