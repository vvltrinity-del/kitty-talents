package com.kittytalents.util;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AndroidTest {
    private static boolean detect(Map<String, String> properties, Map<String, String> environment) {
        return Android.detect(properties::get, environment::get);
    }

    @Test
    void knowsTheLaunchers() {
        assertTrue(detect(Map.of("os.name", "Linux", "os.version", "Android-14"), Map.of()), "Mojo and PojavLauncher");
        assertTrue(detect(Map.of("os.version", "5.15", "mojo.path.game", "/x"), Map.of()));
        assertTrue(detect(Map.of(), Map.of("POJAV_NATIVEDIR", "/x")));
    }

    @Test
    void computersAreNotPhones() {
        assertFalse(detect(Map.of("os.name", "Windows 11", "os.version", "10.0"), Map.of()));
        assertFalse(detect(Map.of("os.name", "Linux", "os.version", "6.8.0-generic"), Map.of("HOME", "/home/x")));
    }
}
