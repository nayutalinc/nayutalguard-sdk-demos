package com.nayutal.sdkdemo

import com.nayutal.sdk.api.Finding
import com.nayutal.sdk.api.FindingStatus
import com.nayutal.sdk.api.MechanismId
import com.nayutal.sdk.api.SdkSeverity
import com.nayutal.sdk.api.SdkThreat
import com.nayutal.sdk.api.ThreatCategory
import com.nayutal.sdk.api.VpnTunnel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The words this demo puts beside a finding, read from the function the app itself calls. */
class FindingTextTest {

    private fun unmeasured(mechanism: MechanismId, reason: String, observations: List<String> = emptyList()) = Finding(
        mechanism = mechanism, status = FindingStatus.UNAVAILABLE, statusReason = reason,
        rawSeverity = SdkSeverity.NONE, rawScore = null, adjustedSeverity = SdkSeverity.NONE,
        threats = emptyList(), observations = observations,
    )

    private fun refusedCertificate(namesSite: Boolean?, mechanism: MechanismId = MechanismId.D3) = Finding(
        mechanism = mechanism, status = FindingStatus.MEASURED, statusReason = null,
        rawSeverity = SdkSeverity.CRITICAL, rawScore = null, adjustedSeverity = SdkSeverity.CRITICAL,
        threats = listOf(SdkThreat(ThreatCategory.UNTRUSTED_CERTIFICATE, SdkSeverity.CRITICAL, listOf("a_code"),
            "bank.example", certificateNamesSite = namesSite)),
    )

    @Test fun `no outside answer reads as could not check, with what the check saw and no pass`() {
        val text = findingText(unmeasured(MechanismId.D2, "no_outside_answer", listOf("private_redirect:bank.example")))
        assertTrue(text, text.contains("UNAVAILABLE: no_outside_answer (could not check: nothing outside this network answered; not a threat, not a pass)"))
        assertTrue(text, text.contains("observation: private_redirect:bank.example"))
        // A check that did not measure never says it found nothing.
        assertFalse(text, text.contains("no threats"))
    }

    @Test fun `a private answer not proved reads as could not check, with what the check saw and no pass`() {
        val text = findingText(unmeasured(MechanismId.D2, "private answer not proved", listOf("private_ip_from_system:bank.example")))
        assertTrue(text, text.contains("UNAVAILABLE: private answer not proved (could not check: a checked site was sent to a private address, and nothing in this scan proved that answer wrong; not a threat, not a pass)"))
        assertTrue(text, text.contains("observation: private_ip_from_system:bank.example"))
        assertFalse(text, text.contains("no threats"))
    }

    @Test fun `a hold behind a sign-in page keeps its own words`() {
        val text = findingText(unmeasured(MechanismId.D2, "captive_portal"))
        assertTrue(text, text.contains("UNAVAILABLE: captive_portal (held behind a sign-in page; not a threat, not a pass)"))
    }

    @Test fun `another reason is shown as it is`() {
        val text = findingText(unmeasured(MechanismId.D4, "offline"))
        assertTrue(text, text.lines().contains("UNAVAILABLE: offline"))
    }

    @Test fun `a refused certificate says whether it names the site, and not read is never no`() {
        val yes = findingText(refusedCertificate(true))
        val no = findingText(refusedCertificate(false))
        val unread = findingText(refusedCertificate(null))
        assertTrue(yes, yes.contains("certificateNamesSite=true (it names this site)"))
        assertTrue(no, no.contains("certificateNamesSite=false (it names other hosts only, as a sign-in page's own certificate does)"))
        assertTrue(unread, unread.contains("certificateNamesSite=null (its names could not be read; treat it as one that names the site)"))
        // The threat itself is shown the same whichever it is: the fact changes no severity.
        for (text in listOf(yes, no, unread)) assertTrue(text, text.contains("* UNTRUSTED_CERTIFICATE CRITICAL [bank.example]"))
    }

    @Test fun `a threat that is not about a certificate has no such line`() {
        val text = findingText(refusedCertificate(null, mechanism = MechanismId.D2))
        assertFalse(text, text.contains("certificateNamesSite"))
        assertEquals(1, text.lines().count { it.contains("a_code") })
    }

    @Test fun `a host outside the VPN reads as could not check, never as clean`() {
        val text = findingText(unmeasured(MechanismId.D2, "host outside the VPN"))
        assertTrue(text, text.contains("UNAVAILABLE: host outside the VPN (could not check: this app is outside the VPN, so this says nothing about the apps inside it; not a threat, not a pass)"))
        assertFalse(text, text.contains("no threats"))
    }

    private fun clean(mechanism: MechanismId, tunnels: List<VpnTunnel>? = null, exitOperator: String? = null) = Finding(
        mechanism = mechanism, status = FindingStatus.MEASURED, statusReason = null,
        rawSeverity = SdkSeverity.NONE, rawScore = null, adjustedSeverity = SdkSeverity.NONE,
        threats = emptyList(), tunnels = tunnels, exitOperator = exitOperator,
    )

    @Test fun `a described VPN is shown without its addresses, servers or proxy`() {
        val text = findingText(clean(MechanismId.D1, tunnels = listOf(VpnTunnel(interfaceName = "tun0",
            addresses = listOf("100.64.0.7/32"), dnsServers = listOf("100.100.100.100"),
            httpProxies = listOf("proxy.example:8080"), hostInside = true, ownNetworkOnly = null))))
        assertTrue(text, text.contains("vpn: tun0 hostInside=true ownNetworkOnly=null"))
        for (value in listOf("100.64.0.7", "100.100.100.100", "proxy.example")) assertFalse(text, text.contains(value))
    }

    @Test fun `no VPN on and VPNs not read are different lines`() {
        val none = findingText(clean(MechanismId.D1, tunnels = emptyList()))
        val unread = findingText(clean(MechanismId.D1, tunnels = null))
        assertTrue(none, none.contains("vpn: none on"))
        assertTrue(unread, unread.contains("vpn: not read"))
        // The description belongs to the VPN check only.
        val dns = findingText(clean(MechanismId.D2))
        assertFalse(dns, dns.contains("vpn:"))
    }

    @Test fun `the exit's operator is shown when the SDK names it`() {
        assertTrue(findingText(clean(MechanismId.D4, exitOperator = "Example Net")).contains("exit operator: Example Net"))
        assertFalse(findingText(clean(MechanismId.D4)).contains("exit operator"))
    }
}
