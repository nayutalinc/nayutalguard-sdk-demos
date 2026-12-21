package com.nayutal.sdkdemo

import com.nayutal.sdk.DnsBaseline
import com.nayutal.sdk.NayutalSdkConfig

/**
 * The configuration this demo hands the SDK. Only [baseUrl] and [apiKey] are required; the fields below are optional
 * (three from SDK 1.8.0, `describeOwnVpn` from 1.18.0) and are written out so an integrator can see them. Its unit test
 * reads this function back.
 */
fun demoSdkConfig(baseUrl: String, apiKey: String) = NayutalSdkConfig(
    baseUrl = baseUrl,
    apiKey = apiKey,
    // The DNS baseline the DNS check compares against: exactly two plain DNS servers as IP literals, run by different
    // operators, and one DNS-over-HTTPS endpoint answering the JSON API. These are the SDK's built-in values (one
    // Google and one Cloudflare server, Cloudflare DNS-over-HTTPS). Naming a baseline differs from leaving it unset in
    // one way: a named server that is the phone's own DNS server is not queried in that scan. Leave the field unset
    // to use the built-in baseline.
    dnsBaseline = DnsBaseline(
        udpServers = listOf("8.8.8.8", "1.1.1.1"),
        dohEndpoint = "https://1.1.1.1/dns-query",
    ),
    // The certificate check stays on (the default). Off, it reports SKIPPED on every scan and an interception of a
    // pinned service goes unreported; this demo never turns it off (scripts/check-certificate-check.mjs).
    certificateCheck = true,
    // Headers the SDK adds to its calls to baseUrl and the feed URL only, never to another host. Authorization and
    // X-API-Key stay the SDK's own. A fixed, non-identifying test header: a real host would send its own token here.
    requestHeaders = { mapOf("X-Demo-Client" to "nayutal-sdk-demo") },
    // Off by default. On, the SDK describes the VPNs that are on (Finding.tunnels), names the exit's network operator
    // (Finding.exitOperator) and says whether the network stayed the same for the whole scan (networkHeld). The values
    // stay in the result: the SDK neither logs nor sends them. Leave it off unless your app uses them.
    describeOwnVpn = true,
)
