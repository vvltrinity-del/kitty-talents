package com.kittytalents.util;

import java.util.function.UnaryOperator;

/** Is the game running in an Android launcher (Mojo Launcher, PojavLauncher and their relatives)? */
public final class Android {
    private static final boolean IS = detect(System::getProperty, System::getenv);

    private Android() {}

    public static boolean is() { return IS; }

    /** They call the system "Linux" and give the Android version as the system's version. The rest is for those that don't. */
    static boolean detect(UnaryOperator<String> property, UnaryOperator<String> environment) {
        String version = property.apply("os.version");
        return version != null && version.startsWith("Android")
                || property.apply("mojo.path.game") != null || property.apply("pojav.path.minecraft") != null
                || environment.apply("POJAV_NATIVEDIR") != null || environment.apply("MOD_ANDROID_RUNTIME") != null;
    }
}
