package com.nayutal.sdkdemo

import com.nayutal.sdk.api.Finding
import com.nayutal.sdk.api.FindingStatus
import com.nayutal.sdk.api.MechanismId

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
    // Non-threat observations: a host copies them into its own report; they never change a severity. On D3,
    // weak_key:<host>; on a D2 check that reads no_outside_answer, the codes of what it saw, which are not a warning.
    f.observations.forEach { appendLine("  observation: $it") }
}

/** The demo's words for the two reasons that say why the DNS check (D2) gave no verdict on this network. */
private fun reasonText(reason: String?): String = when (reason) {
    // A sign-in page was found: the check waits and runs once the sign-in completes.
    "captive_portal" -> " (held behind a sign-in page; not a threat, not a pass)"
    // SDK 1.17.0: nothing in this scan proved that the network leads outside, so the answers it gave prove nothing.
    "no_outside_answer" -> " (could not check: nothing outside this network answered; not a threat, not a pass)"
    else -> ""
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
