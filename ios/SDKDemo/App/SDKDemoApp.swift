import SwiftUI
import DemoScanKit

/// Minimal HOST app for the Nayutal SDK. The app never imports or links the SDK: it calls DemoScanKit, its own
/// framework, which links the STATIC SDK (Sources/, integration guide "Linking the static XCFramework").
/// The SDK fetches its own data feeds (spec §6.2); this host does NOTHING but gather device facts and render results.
/// Mirror of android/demo's MainActivity.
@main
struct SDKDemoApp: App {
    var body: some Scene {
        WindowGroup { ContentView() }
    }
}

struct ContentView: View {
    @StateObject private var model = ScanModel()

    var body: some View {
        VStack(spacing: 0) {
            Button(model.scanning ? "Scanning…" : "Run Scan") {
                model.runScan()
            }
            .disabled(model.scanning)
            .frame(maxWidth: .infinity)
            .padding()
            .background(Color.accentColor.opacity(0.15))

            ScrollView {
                Text(model.output)
                    .font(.system(size: 13, design: .monospaced))
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding()
            }
        }
        .onAppear {
            // Smoke-test hook: `simctl launch ... --autorun` runs one scan
            // on launch. Interactive use is unchanged.
            if ProcessInfo.processInfo.arguments.contains("--autorun") && !model.scanning {
                model.runScan()
            }
        }
    }
}

@MainActor
final class ScanModel: ObservableObject {
    @Published var output = """
    Press Run Scan.

    This host supplies NOTHING but device facts — the SDK fetches its \
    own feeds from the Nayutal backend (spec §6.2).
    """
    @Published var scanning = false

    // Endpoint and key arrive via Secrets.xcconfig -> Info.plist at build time, never from source.
    private lazy var scan: DemoScan = {
        let info = Bundle.main.infoDictionary ?? [:]
        return DemoScan(baseUrl: info["NayutalBaseUrl"] as? String ?? "",
                        apiKey: info["NayutalApiKey"] as? String ?? "")
    }()

    func runScan() {
        if let error = scan.setupError {
            output = error
            return
        }
        scanning = true
        output = ""
        Task {
            for await text in scan.run() { output = text }
            scanning = false
        }
    }
}
