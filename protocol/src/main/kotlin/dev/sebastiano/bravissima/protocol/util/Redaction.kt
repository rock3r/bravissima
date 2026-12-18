package dev.sebastiano.bravissima.protocol.util

/** Redaction helpers for diagnostics/logs. Never ship device identifiers unredacted. */
object Redaction {
    private val ipv4 = Regex("""\b(?:\d{1,3}\.){3}\d{1,3}\b""")
    private val mac = Regex("""\b(?:[0-9A-Fa-f]{2}[:-]){5}[0-9A-Fa-f]{2}\b""")
    private val longHex = Regex("""\b[0-9A-Fa-f]{16,}\b""")
    private val uuidLike = Regex("""\b[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}\b""")

    /** Feature keys whose values are identifying or household-private. */
    val sensitiveFeatures: Set<String> = setOf(
        "system.serialnumber",
        "system.devicename",
        "network.ipaddress",
        "network.macaddress",
        "system.timezone",
        "ssid.name",
        "ssid.auth",
        "network.devicename",
        "inet4.ipaddress",
        "inet4.subnetmask",
        "inet4.gateway",
        "inet4.dns1",
        "inet4.dns2",
        "network.macaddress_wired",
        "network.macaddress_wireless",
        "airplay.accessoryname",
    )

    fun valueForLog(featureKey: String, value: String): String =
        if (featureKey in sensitiveFeatures || featureKey == "system.devicename") "‹redacted›" else redactText(value)

    fun redactText(input: String): String {
        var out = uuidLike.replace(input, "‹id›")
        out = mac.replace(out, "‹mac›")
        out = ipv4.replace(out, "‹ip›")
        out = longHex.replace(out, "‹hex›")
        return out
    }

    private val jsonPrivateField =
        Regex("""("(?:serial|serialNumber|deviceName|friendlyName)"\s*:\s*)"[^"]*"""")

    /** Redacts common private bits from arbitrary diagnostic text (IPs, MACs, UUIDs/hex). */
    fun redactDiagnostic(input: String): String {
        var out = redactText(input)
        out = jsonPrivateField.replace(out) { m -> m.groupValues[1] + "\"‹redacted›\"" }
        return out
    }
}
