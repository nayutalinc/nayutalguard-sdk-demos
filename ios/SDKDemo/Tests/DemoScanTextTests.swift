import XCTest
import Network
import NayutalSDK
@testable import DemoScanKit

/// The words this demo puts beside a finding, read from the functions the app itself calls.
@MainActor
final class DemoScanTextTests: XCTestCase {

    private func unmeasured(_ mechanism: MechanismId, _ reason: String, observations: [String] = []) -> Finding {
        Finding(mechanism: mechanism, status: .unavailable, statusReason: reason, rawSeverity: .none, rawScore: nil,
                adjustedSeverity: .none, threats: [], observations: observations)
    }

    private func refusedCertificate(_ namesSite: Bool?, mechanism: MechanismId = .d3) -> Finding {
        Finding(mechanism: mechanism, status: .measured, statusReason: nil, rawSeverity: .critical, rawScore: nil,
                adjustedSeverity: .critical,
                threats: [SdkThreat(category: .untrustedCertificate, severity: .critical, codes: ["a_code"],
                                    subject: "bank.example", certificateNamesSite: namesSite)])
    }

    func testNoOutsideAnswerReadsAsCouldNotCheck_withWhatTheCheckSaw_andNoPass() {
        let text = DemoScan.findingText(unmeasured(.d2, "no_outside_answer", observations: ["private_redirect:bank.example"]))
        XCTAssertTrue(text.contains("UNAVAILABLE: no_outside_answer (could not check: nothing outside this network answered; not a threat, not a pass)"), text)
        XCTAssertTrue(text.contains("observation: private_redirect:bank.example"), text)
        // A check that did not measure never says it found nothing.
        XCTAssertFalse(text.contains("no threats"), text)
    }

    func testAPrivateAnswerNotProvedReadsAsCouldNotCheck_withWhatTheCheckSaw_andNoPass() {
        let text = DemoScan.findingText(unmeasured(.d2, "private answer not proved", observations: ["private_ip_from_system:bank.example"]))
        XCTAssertTrue(text.contains("UNAVAILABLE: private answer not proved (could not check: a checked site was sent to a private address, and nothing in this scan proved that answer wrong; not a threat, not a pass)"), text)
        XCTAssertTrue(text.contains("observation: private_ip_from_system:bank.example"), text)
        XCTAssertFalse(text.contains("no threats"), text)
    }

    func testAHoldBehindASignInPageKeepsItsOwnWords() {
        let text = DemoScan.findingText(unmeasured(.d2, "captive_portal"))
        XCTAssertTrue(text.contains("UNAVAILABLE: captive_portal (held behind a sign-in page; not a threat, not a pass)"), text)
    }

    func testAnotherReasonIsShownAsItIs() {
        let text = DemoScan.findingText(unmeasured(.d4, "offline"))
        XCTAssertTrue(text.components(separatedBy: "\n").contains("UNAVAILABLE: offline"), text)
    }

    func testARefusedCertificateSaysWhetherItNamesTheSite_andNotReadIsNeverNo() {
        let yes = DemoScan.findingText(refusedCertificate(true))
        let no = DemoScan.findingText(refusedCertificate(false))
        let unread = DemoScan.findingText(refusedCertificate(nil))
        XCTAssertTrue(yes.contains("certificateNamesSite=true (it names this site)"), yes)
        XCTAssertTrue(no.contains("certificateNamesSite=false (it names other hosts only, as a sign-in page's own certificate does)"), no)
        XCTAssertTrue(unread.contains("certificateNamesSite=nil (its names could not be read; treat it as one that names the site)"), unread)
        // The threat itself is shown the same whichever it is: the fact changes no severity.
        for text in [yes, no, unread] { XCTAssertTrue(text.contains("* UNTRUSTED_CERTIFICATE critical [bank.example]"), text) }
    }

    func testAThreatThatIsNotAboutACertificateHasNoSuchLine() {
        let text = DemoScan.findingText(refusedCertificate(nil, mechanism: .d2))
        XCTAssertTrue(text.contains("a_code"), text)
        XCTAssertFalse(text.contains("certificateNamesSite"), text)
    }

    /// A second network line means the SDK measured again after a network change (`refreshEnvironment`).
    func testTheSecondNetworkLineSaysTheScanMeasuredAgain() {
        XCTAssertEqual(DemoScan.networkLine("HOME (multiplier 1.0)", seenBefore: false), "network: HOME (multiplier 1.0)")
        XCTAssertEqual(DemoScan.networkLine("UNKNOWN (multiplier 1.0)", seenBefore: true),
                       "network changed during the scan; measured again on: UNKNOWN (multiplier 1.0)")
    }

    /// The closure the demo gives the SDK has 2 seconds to answer; a later answer is dropped and nothing is measured again.
    /// The reading is compared with a started path monitor's own. Not asserted: anything about the network this runs on;
    /// with no network at all both read "Unknown".
    func testTheEnvironmentNamesTheNetworkThePhoneIsOn_withinTheTimeTheSdkGivesTheHost() async {
        let expected: String = await withCheckedContinuation { continuation in
            let monitor = NWPathMonitor()
            monitor.pathUpdateHandler = { path in
                monitor.pathUpdateHandler = nil
                monitor.cancel()
                continuation.resume(returning: path.usesInterfaceType(.wifi) ? "WIFI"
                    : path.usesInterfaceType(.wiredEthernet) ? "ETHERNET"
                    : path.usesInterfaceType(.cellular) ? "CELLULAR" : "Unknown")
            }
            monitor.start(queue: .main)
        }
        let start = Date()
        let environment = await DemoScan.gatherEnvironment()
        XCTAssertLessThan(Date().timeIntervalSince(start), 2)
        XCTAssertEqual(environment.networkType, expected, "a path monitor that was never started always reads no network")
    }
}
