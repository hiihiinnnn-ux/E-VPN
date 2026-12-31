# E-VPN

**A VPN client for developers, part of the EL Ecosystem.**

[Website](https://vpn.e-os.space) · [Latest release](https://github.com/hiihiinnnn-ux/E-VPN/releases/latest) · [Android APK](https://github.com/hiihiinnnn-ux/E-VPN/releases/latest/download/E-VPN-Android.apk) · [Windows EXE](https://github.com/hiihiinnnn-ux/E-VPN/releases/latest/download/E-VPN-Windows.exe) · [SHA-256](https://github.com/hiihiinnnn-ux/E-VPN/releases/latest/download/SHA256SUMS.txt)

**0.1.2 · Developer preview** by Ali Raed

E-VPN combines a grayscale connection switch with local network details. Android connects to a WireGuard peer using a profile you supply. Windows controls the official Cloudflare WARP service. The website serves static files. The project operates no VPN gateways of its own.

## 0.1.2

The new circular EL monogram is used on Windows, Android and the website. This visual update preserves the connection behavior and the Android signing identity.

## Android

Requires Android 14 or newer on arm64-v8a or x86_64.

1. Download the APK. Verify its SHA-256 before installing.
2. Get a WireGuard configuration from your network administrator or a provider such as [Proton VPN Free](https://protonvpn.com/support/wireguard-configurations). Choose Android and download the generated .conf file privately.
3. Select **Add VPN profile** and import the file. Tap the switch and approve Android's VPN request.
4. Open **Network details** to inspect addresses, DNS, endpoint, routes, handshake age and transfer counters. The connected indicator requires a handshake within 180 seconds. An idle tunnel may still be up.

For a development subnet, use a profile that routes your private CIDR to an authorized peer. For internet tunneling verify both IPv4 and IPv6 coverage and DNS. A private network between devices needs an appropriately configured gateway or peers. A consumer VPN alone does not create that network.

The imported copy is encrypted locally with AES-GCM using Android Keystore. The original download remains separate. Keep it private. Disconnect before replacing or removing a profile. No profile or secret belongs in this repository.

## iPhone

Open [iPhone setup](https://vpn.e-os.space/iphone/) in Safari on iOS 16.4 or newer. The web app launches a shortcut you create in Apple Shortcuts. It cannot establish a tunnel or report VPN status itself. There is no native iOS package in this release.

1. Configure and test an existing VPN on your iPhone. Examples include [Cloudflare WARP](https://developers.cloudflare.com/warp-client/get-started/ios/) or [WireGuard](https://apps.apple.com/app/id1441195209) with a private profile.
2. Create a shortcut named **E-VPN** with **Set VPN**, select a supported connection and test the shortcut. Review any existing shortcut of the same name first. Use your provider's app if the profile is unavailable in Shortcuts.
3. In Safari choose **Share → Add to Home Screen**. Enable **Open as Web App** if offered. Tap **Run E-VPN** to open the shortcut and verify the result in iOS Settings.

The launcher caches its page, icon and manifest for offline access. It never requests VPN credentials or profiles.

## Windows

Requires x64 Windows 10 or 11, .NET Framework 4.8 and the [official Cloudflare WARP desktop client](https://developers.cloudflare.com/warp-client/get-started/windows/). Finish Cloudflare's onboarding before running the portable executable. The Windows build is unsigned and some application control policies block it. Respect device policy.

The switch invokes the installed warp-cli with fixed arguments. Connecting selects warp+doh. Closing the window keeps the service state unchanged. The app checks service status and looks for an active Cloudflare WARP adapter before it shows Connected. Network details display local adapter information and totals. Managed profiles can restrict mode changes.

## Preview limits

Neither provider is affiliated with E-VPN. Traffic is handled by your chosen provider under its own terms. No bundled credentials, analytics SDK or EL-operated traffic relay. This build has no independent kill switch. The status display does not prove external reachability or leak protection. Live performance, DNS, IPv6, reconnection, background behavior and both device builds need end-to-end testing.

## Repository

- [src](src) contains native Android Java and Windows C# / WPF code.
- [website](website) contains the static download site and preview. The switch on that page only changes the preview.
- [Build instructions](BUILD.md) and [third-party notices](src/NOTICE.txt).

E-VPN هو تطبيق VPN للمطوّرين وجزء من منظومة EL Ecosystem. يعتمد على WireGuard بأندرويد وعلى عميل Cloudflare WARP الرسمي بويندوز.
