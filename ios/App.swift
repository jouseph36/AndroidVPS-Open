import UIKit
import WebKit

@main
final class AppDelegate: UIResponder, UIApplicationDelegate {
    var window: UIWindow?
    func application(_ application: UIApplication, didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]?) -> Bool {
        let window = UIWindow(frame: UIScreen.main.bounds)
        window.rootViewController = BrowserController()
        window.makeKeyAndVisible()
        self.window = window
        return true
    }
}

final class BrowserController: UIViewController, WKNavigationDelegate, WKUIDelegate {
    private var server: URL?
    private var started = false
    private let endpointKey = "serverEndpoint"
    private var browser: WKWebView!
    override func viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = .black
        let config = WKWebViewConfiguration()
        config.websiteDataStore = .default()
        config.allowsInlineMediaPlayback = true
        config.mediaTypesRequiringUserActionForPlayback = []
        config.preferences.javaScriptCanOpenWindowsAutomatically = true
        let popupFix = WKUserScript(source: """
        (() => {
          const originalOpen = window.open;
          window.open = function(url, target, features) {
            try {
              const next = new URL(url, window.location.href);
              if (next.origin === window.location.origin && next.pathname.startsWith('/screen/')) {
                window.location.assign(next.href);
                return null;
              }
            } catch (_) {}
            return originalOpen.call(window, url, target, features);
          };
        })();
        """, injectionTime: .atDocumentStart, forMainFrameOnly: true)
        config.userContentController.addUserScript(popupFix)
        browser = WKWebView(frame: .zero, configuration: config)
        browser.navigationDelegate = self
        browser.uiDelegate = self
        browser.isOpaque = false
        browser.backgroundColor = .black
        browser.scrollView.backgroundColor = .black
        browser.scrollView.bounces = false
        browser.scrollView.contentInsetAdjustmentBehavior = .never
        browser.translatesAutoresizingMaskIntoConstraints = false
        view.addSubview(browser)
        let retry = UIButton(type: .system)
        retry.setImage(UIImage(systemName: "arrow.clockwise.circle.fill"), for: .normal)
        retry.tintColor = .white
        retry.backgroundColor = UIColor.black.withAlphaComponent(0.7)
        retry.layer.cornerRadius = 22
        retry.accessibilityLabel = "Reconnect"
        retry.addTarget(self, action: #selector(connect), for: .touchUpInside)
        retry.translatesAutoresizingMaskIntoConstraints = false
        view.addSubview(retry)
        let settings = UIButton(type: .system)
        settings.setImage(UIImage(systemName: "gearshape.fill"), for: .normal)
        settings.tintColor = .white
        settings.backgroundColor = UIColor.black.withAlphaComponent(0.7)
        settings.layer.cornerRadius = 22
        settings.accessibilityLabel = "Server settings"
        settings.addTarget(self, action: #selector(chooseServer), for: .touchUpInside)
        settings.translatesAutoresizingMaskIntoConstraints = false
        view.addSubview(settings)
        NSLayoutConstraint.activate([
            browser.topAnchor.constraint(equalTo: view.safeAreaLayoutGuide.topAnchor),
            browser.bottomAnchor.constraint(equalTo: view.bottomAnchor),
            browser.leadingAnchor.constraint(equalTo: view.leadingAnchor),
            browser.trailingAnchor.constraint(equalTo: view.trailingAnchor),
            retry.topAnchor.constraint(equalTo: view.safeAreaLayoutGuide.topAnchor, constant: 5),
            retry.trailingAnchor.constraint(equalTo: view.safeAreaLayoutGuide.trailingAnchor, constant: -5),
            retry.widthAnchor.constraint(equalToConstant: 44),
            retry.heightAnchor.constraint(equalToConstant: 44),
            settings.topAnchor.constraint(equalTo: view.safeAreaLayoutGuide.topAnchor, constant: 5),
            settings.leadingAnchor.constraint(equalTo: view.safeAreaLayoutGuide.leadingAnchor, constant: 5),
            settings.widthAnchor.constraint(equalToConstant: 44),
            settings.heightAnchor.constraint(equalToConstant: 44)
        ])
        server = Self.validEndpoint(UserDefaults.standard.string(forKey: endpointKey) ?? "")
    }

    override func viewDidAppear(_ animated: Bool) {
        super.viewDidAppear(animated)
        if !started {
            started = true
            connect()
        }
    }

    private static func validEndpoint(_ input: String) -> URL? {
        guard let parts = URLComponents(string: input.trimmingCharacters(in: .whitespacesAndNewlines)),
              parts.scheme?.lowercased() == "https",
              let host = parts.host, !host.isEmpty,
              parts.user == nil, parts.password == nil,
              parts.query == nil, parts.fragment == nil,
              (parts.port.map { (1...65535).contains($0) } ?? true) else { return nil }
        return parts.url
    }

    @objc private func chooseServer() { configureServer() }

    private func configureServer(message: String = "Enter the HTTPS address of your own remote-access web gateway.") {
        guard presentedViewController == nil else { return }
        let alert = UIAlertController(title: "Server settings", message: message, preferredStyle: .alert)
        alert.addTextField { field in
            field.placeholder = "https://server.example.com"
            field.text = self.server?.absoluteString
            field.keyboardType = .URL
            field.autocorrectionType = .no
            field.autocapitalizationType = .none
        }
        alert.addAction(UIAlertAction(title: "Cancel", style: .cancel))
        alert.addAction(UIAlertAction(title: "Connect", style: .default) { [weak self, weak alert] _ in
            guard let self = self else { return }
            guard let endpoint = Self.validEndpoint(alert?.textFields?.first?.text ?? "") else {
                DispatchQueue.main.asyncAfter(deadline: .now() + 0.5) { [weak self] in
                    self?.configureServer(message: "Use a valid HTTPS URL without credentials, a query or a fragment.")
                }
                return
            }
            self.browser.stopLoading()
            self.server = endpoint
            UserDefaults.standard.set(endpoint.absoluteString, forKey: self.endpointKey)
            self.connect()
        })
        present(alert, animated: true)
    }

    @objc private func connect() {
        guard let server = server else { configureServer(); return }
        browser.load(URLRequest(url: server, timeoutInterval: 25))
    }

    private func allowed(_ url: URL) -> Bool {
        guard let server = server else { return false }
        return url.scheme?.lowercased() == "https" &&
            url.host?.lowercased() == server.host?.lowercased() &&
            (url.port ?? 443) == (server.port ?? 443) &&
            url.user == nil && url.password == nil
    }
    func webView(_ webView: WKWebView, didFailProvisionalNavigation navigation: WKNavigation!, withError error: Error) {
        showError(error)
    }
    func webView(_ webView: WKWebView, didFail navigation: WKNavigation!, withError error: Error) {
        showError(error)
    }
    func webViewWebContentProcessDidTerminate(_ webView: WKWebView) { connect() }
    private func showError(_ error: Error) {
        guard (error as NSError).code != NSURLErrorCancelled, presentedViewController == nil else { return }
        let alert = UIAlertController(title: "Connection failed", message: "Check your network, VPN if required, and server.\n" + error.localizedDescription, preferredStyle: .alert)
        alert.addAction(UIAlertAction(title: "Reconnect", style: .default) { [weak self] _ in self?.connect() })
        alert.addAction(UIAlertAction(title: "Dismiss", style: .cancel))
        present(alert, animated: true)
    }
    func webView(_ webView: WKWebView, createWebViewWith configuration: WKWebViewConfiguration, for navigationAction: WKNavigationAction, windowFeatures: WKWindowFeatures) -> WKWebView? {
        if let url = navigationAction.request.url, allowed(url) {
            webView.load(navigationAction.request)
        }
        return nil
    }
    func webView(_ webView: WKWebView, decidePolicyFor navigationAction: WKNavigationAction, decisionHandler: @escaping (WKNavigationActionPolicy) -> Void) {
        guard let url = navigationAction.request.url else { decisionHandler(.cancel); return }
        if navigationAction.targetFrame?.isMainFrame == false { decisionHandler(.allow); return }
        decisionHandler(allowed(url) ? .allow : .cancel)
    }
}
