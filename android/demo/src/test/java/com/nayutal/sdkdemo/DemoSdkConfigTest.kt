package com.nayutal.sdkdemo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The configuration this demo hands the SDK, read back from the function the app itself calls.
 *
 * Not asserted here: that the SDK accepts the DNS baseline, or that its values equal the SDK's built-in ones.
 * `NayutalScanner.create` needs an Android Context, and the SDK keeps its built-in values internal. The iOS twin
 * (ios/SDKDemo/Tests/DemoSdkConfigTests.swift) checks both against the SDK; the app shows a refused baseline as
 * "SDK init failed" at startup.
 */
class DemoSdkConfigTest {

    private val config = demoSdkConfig(baseUrl = "https://api.nayutalguard.com/", apiKey = "test-key")

    @Test fun `the demo never turns the certificate check off`() {
        // The certificate check reports SKIPPED on every scan when it is off; an integrator copying this demo must not
        // inherit that. Removing this assertion is deliberate (the source guard, scripts/check-certificate-check.mjs,
        // is its CI twin).
        assertTrue("the demo configuration reads certificateCheck true", config.certificateCheck)
    }

    @Test fun `the header provider returns the demo's fixed header`() {
        val provider = config.requestHeaders
        assertNotNull("the demo configuration sets a request-header provider", provider)
        assertEquals(mapOf("X-Demo-Client" to "nayutal-sdk-demo"), provider!!())
    }

    @Test fun `the demo names a DNS baseline of two servers and an endpoint`() {
        // The shape the SDK requires (exactly two servers, two different addresses, an https endpoint), not the
        // demo's own literals restated.
        val baseline = config.dnsBaseline
        assertNotNull("the demo shows the dnsBaseline field", baseline)
        assertEquals(2, baseline!!.udpServers.size)
        assertEquals(2, baseline.udpServers.toSet().size)
        assertTrue(baseline.dohEndpoint, baseline.dohEndpoint.startsWith("https://"))
    }

    @Test fun `the demo asks the SDK to describe a running VPN`() {
        // Off by default in the SDK: without it, tunnels, exitOperator and networkHeld are null and the demo shows none.
        assertTrue("the demo configuration reads describeOwnVpn true", config.describeOwnVpn)
    }

    @Test fun `the demo asks for neither the malware nor the smishing check`() {
        // Each reads the phone and the first sends app hashes: an integrator copying this demo must choose them, not
        // inherit them. Turning one on here is deliberate, with its permission and its words for the user.
        assertNull(config.malwareCheck)
        assertNull(config.smishingCheck)
    }

    @Test fun `the endpoint and key are the ones the app passes in`() {
        assertEquals("https://api.nayutalguard.com/", config.baseUrl)
        assertEquals("test-key", config.apiKey)
    }
}
