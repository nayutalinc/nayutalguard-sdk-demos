package com.nayutal.sdkdemo

import com.nayutal.sdk.api.Finding
import com.nayutal.sdk.api.FindingStatus
import com.nayutal.sdk.api.MechanismId
import com.nayutal.sdk.api.VpnTunnel

/** One check's section on the screen. The SDK gives codes and facts; the words are the host's. */
fun findingText(f: Finding): String = buildString {
    appendLine("-- ${f.mechanism} --")
    when (f.status) {
        FindingStatus.MEASURED -> {
            append("raw=${f.rawSeverity}")
            f.rawScore?.let { append(" (score $it)") }
            appendLine("  adjusted=${f.adjustedSeverity}")
            for (t in f.threats) {
                appendLine("  * ${t.category} ${t.severity}${t.subject?.let { " [$it]" } ?: ""}")
                t.codes.take(3).forEach { appendLine("      $it") }
                if (f.mechanism == MechanismId.D3) appendLine("      ${namesSiteText(t.certificateNamesSite)}")
            }
            if (f.threats.isEmpty()) appendLine("  no threats")
            // D3 only: a service this device does not trust but whose pinned certificate completed
            // the handshake. Measured valid, not a threat; shown as information.
            f.trustChainUnverifiedByDevice?.forEach {
                appendLine("  note: ${it.domain} chain not trusted by this device (anchor ${it.anchorSubject}); pinned certificate matched")
            }
        }
        // Not measured is never "safe": show the status and the machine-readable reason.
        else -> appendLine("${f.status}: ${f.statusReason}${reasonText(f.statusReason)}")
    }
    // SDK 1.18.0, filled because DemoSdkConfig.kt turns describeOwnVpn on. Facts, not verdicts.
    if (f.mechanism == MechanismId.D1) append(tunnelsText(f.tunnels))
    f.exitOperator?.let { appendLine("  exit operator: $it") }
    // Non-threat observations: a host copies them into its own report; they never change a severity. On D3,
    // weak_key:<host>; on a D2 check that reads no_outside_answer or
    // "private answer not proved", the codes of what it saw, which are not a warning.
    f.observations.forEach { appendLine("  observation: $it") }
}

/** The demo's words for the four reasons that say why the DNS check (D2) gave no verdict on this network. */
private fun reasonText(reason: String?): String = when (reason) {
    // A sign-in page was found: the check waits and runs once the sign-in completes.
    "captive_portal" -> " (held behind a sign-in page; not a threat, not a pass)"
    // SDK 1.17.0: nothing in this scan proved that the network leads outside, so the answers it gave prove nothing.
    "no_outside_answer" -> " (could not check: nothing outside this network answered; not a threat, not a pass)"
    // SDK 1.19.0: only a site's certificate answered from outside, which does not prove the private address wrong.
    "private answer not proved" -> " (could not check: a checked site was sent to a private address, and nothing in this scan proved that answer wrong; not a threat, not a pass)"
    // SDK 1.18.0: a VPN is on and this app is not inside it (or that could not be read).
    "host outside the VPN" -> " (could not check: this app is outside the VPN, so this says nothing about the apps inside it; not a threat, not a pass)"
    else -> ""
}

/**
 * SDK 1.18.0: the VPNs that are on. An empty list means the SDK looked and none is on; `null` means it could not look,
 * never "no VPN". The addresses, DNS servers and proxy are the user's own: this demo does not put them on the screen.
 */
private fun tunnelsText(tunnels: List<VpnTunnel>?): String = when {
    tunnels == null -> "  vpn: not read\n"
    tunnels.isEmpty() -> "  vpn: none on\n"
    else -> tunnels.joinToString("") {
        "  vpn: ${it.interfaceName ?: "unnamed"} hostInside=${it.hostInside} ownNetworkOnly=${it.ownNetworkOnly}\n"
    }
}

/**
 * SDK 1.17.0, certificate threats only: whether the refused certificate names the site it was shown for. A fact, not a
 * verdict: the threat and its severity are the same whichever it is. A host that hides anything by it hides only on
 * `false`; `null` means the names could not be read, never "it does not name the site".
 */
private fun namesSiteText(namesSite: Boolean?): String = when (namesSite) {
    true -> "certificateNamesSite=true (it names this site)"
    false -> "certificateNamesSite=false (it names other hosts only, as a sign-in page's own certificate does)"
    null -> "certificateNamesSite=null (its names could not be read; treat it as one that names the site)"
}
