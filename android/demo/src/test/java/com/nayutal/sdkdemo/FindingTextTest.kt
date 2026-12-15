package com.nayutal.sdkdemo

import com.nayutal.sdk.api.Finding
import com.nayutal.sdk.api.FindingStatus
import com.nayutal.sdk.api.MechanismId
import com.nayutal.sdk.api.SdkSeverity
import com.nayutal.sdk.api.SdkThreat
import com.nayutal.sdk.api.ThreatCategory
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
}
