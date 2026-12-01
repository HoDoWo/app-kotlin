package com.hodowo.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Release builds must never allow plain HTTP (SonarCloud xml:S5332, #159). Debug builds
 * may reach a backend on the developer's machine, and nothing else.
 */
class NetworkSecurityConfigTest {

    private val manifest = File("src/main/AndroidManifest.xml").readText()
    private val releaseConfig = File("src/main/res/xml/network_security_config.xml").readText()
    private val debugConfig = File("src/debug/res/xml/network_security_config.xml").readText()

    @Test
    fun manifestUsesTheConfigInsteadOfAGlobalSwitch() {
        assertTrue(manifest.contains("android:networkSecurityConfig=\"@xml/network_security_config\""))
        // Said explicitly as well (SonarCloud xml:S5332): on Android 7+ the config file decides,
        // so debug builds can still reach a local backend through its domain-config.
        assertTrue(manifest.contains("android:usesCleartextTraffic=\"false\""))
        assertFalse(manifest.contains("usesCleartextTraffic=\"true\""))
    }

    @Test
    fun releaseAllowsHttpsOnly() {
        assertTrue(releaseConfig.contains("<base-config cleartextTrafficPermitted=\"false\">"))
        assertFalse(releaseConfig.contains("cleartextTrafficPermitted=\"true\""))
        assertFalse(releaseConfig.contains("<domain-config"))
    }

    @Test
    fun debugAllowsHttpOnlyToTheLocalMachine() {
        assertTrue(debugConfig.contains("<base-config cleartextTrafficPermitted=\"false\">"))
        val domains = Regex("<domain[^>]*>([^<]+)</domain>").findAll(debugConfig).map { it.groupValues[1] }.toSet()
        assertTrue("only local hosts, got $domains", domains == setOf("10.0.2.2", "localhost", "127.0.0.1"))
    }
}
