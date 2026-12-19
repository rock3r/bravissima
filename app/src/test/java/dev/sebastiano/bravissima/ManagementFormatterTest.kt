package dev.sebastiano.bravissima

import dev.sebastiano.bravissima.ui.ManagementFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ManagementFormatterTest {
    @Test
    fun formatsHttpManagementValuesIntoPlainEnglishRows() {
        val rows = ManagementFormatter.displayRows(
            mapOf(
                "network.connectiontype" to "wireless",
                "network.internet" to "ok",
                "wlan.strength" to "Excellent",
                "ssid.name" to "Home LAN",
                "ssid.auth" to "wpa_wpa2_wpa3",
                "inet4.dhcp" to "on",
                "inet4.ipaddress" to "192.0.2.24",
                "inet4.gateway" to "192.0.2.1",
                "inet6.enabled" to "on",
                "network.macaddress_wired" to "02:00:00:00:00:02",
                "airplay.accessoryname_status" to "ok",
                "system.version" to "001.441",
            ),
        ).toMap()
        assertEquals("Wi-Fi", rows["Management connection"])
        assertEquals("Online", rows["Internet status"])
        assertEquals("Excellent", rows["Wi-Fi signal"])
        assertEquals("WPA / WPA2 / WPA3", rows["Wi-Fi security"])
        assertEquals("On", rows["DHCP"])
        assertEquals("192.0.2.24", rows["IPv4 address"])
        assertEquals("Enabled", rows["IPv6"])
        assertEquals("Ready", rows["AirPlay status"])
        assertTrue("non-allowlisted keys are ignored", "Model" !in rows)
    }

    @Test
    fun dropsRefusedAndBlankValues() {
        val rows = ManagementFormatter.displayRows(
            mapOf("network.connectiontype" to "ERR", "inet4.dhcp" to "NAK", "wlan.strength" to " "),
        )
        assertTrue(rows.isEmpty())
    }
}
