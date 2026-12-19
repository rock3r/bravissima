package dev.sebastiano.bravissima.ui

/** Formats the read-only HTTP 54545 management plane values into plain-English rows. */
object ManagementFormatter {
    val keys: List<String> = listOf(
        "network.connectiontype",
        "network.internet",
        "wlan.strength",
        "ssid.name",
        "ssid.auth",
        "inet4.dhcp",
        "inet4.ipaddress",
        "inet4.subnetmask",
        "inet4.gateway",
        "inet4.dns1",
        "inet4.dns2",
        "inet6.enabled",
        "network.macaddress_wireless",
        "network.macaddress_wired",
        "airplay.accessoryname",
        "airplay.accessoryname_status",
    )

    fun displayRows(raw: Map<String, String>): List<Pair<String, String>> = buildList {
        fun add(label: String, key: String, transform: (String) -> String = { it }) {
            raw[key]?.trim()?.takeIf { it.isNotEmpty() && !it.equals("ERR", true) && !it.equals("NAK", true) }
                ?.let { add(label to transform(it)) }
        }
        add("Management connection", "network.connectiontype") { v ->
            when (v.lowercase()) {
                "wireless" -> "Wi-Fi"
                "wired" -> "Wired LAN"
                else -> v.replaceFirstChar { it.uppercase() }
            }
        }
        add("Internet status", "network.internet") { v ->
            if (v.equals("ok", true)) "Online" else v.replaceFirstChar { it.uppercase() }
        }
        add("Wi-Fi signal", "wlan.strength")
        add("Wi-Fi network", "ssid.name")
        add("Wi-Fi security", "ssid.auth") { v ->
            v.split('_').filter { it.isNotBlank() }.joinToString(" / ") { it.uppercase() }
        }
        add("DHCP", "inet4.dhcp") { v -> if (v.equals("on", true)) "On" else if (v.equals("off", true)) "Off" else v }
        add("IPv4 address", "inet4.ipaddress")
        add("Subnet mask", "inet4.subnetmask")
        add("Gateway", "inet4.gateway")
        add("DNS 1", "inet4.dns1")
        add("DNS 2", "inet4.dns2")
        add("IPv6", "inet6.enabled") { v -> if (v.equals("on", true)) "Enabled" else if (v.equals("off", true)) "Disabled" else v }
        add("Wi-Fi MAC address", "network.macaddress_wireless")
        add("Wired MAC address", "network.macaddress_wired")
        add("AirPlay name", "airplay.accessoryname")
        add("AirPlay status", "airplay.accessoryname_status") { v ->
            if (v.equals("ok", true)) "Ready" else v.replaceFirstChar { it.uppercase() }
        }
    }
}
