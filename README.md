# Drift 1.4

Android 8 or later. Native Java UI and the installed Android System WebView provider. Drift requests Internet access and, on Android 8 and 9 only, storage access for saving downloads.

## Build

Set ANDROID_HOME to an SDK with platform 35 and build tools 36.0.0. With JDK 17 on PATH, run ./build.ps1 from PowerShell 7. It generates a local development signing key on the first build. Keep local.jks private and retain it for updates. A build with a different key cannot update the existing installation.

## Use

Type a URL or a Google search. Bare domains use HTTPS. Tap the domain to edit the full URL. Loading progress fills the address field. Open Menu for Home and bookmarks or Forward. Home displays saved bookmarks. Forward returns to the current site from Home. The numbered button manages tabs. Use the menu on a site to bookmark or share it.

Tap a download link or long-press a direct HTTP or HTTPS link or image. Choose Download to save to the public Downloads folder with Android Download Manager. Menu → Downloads opens the system list. Choose External app to share the URL with an installed downloader that accepts text links. External apps receive only the URL, which may contain a private access token. Downloads requiring login may need the built-in option. Page-generated blob and data links and downloads requiring a POST request are unsupported.

Tabs are held in memory and are lost when Android removes the process. Each visited tab retains its WebView until closed. Cookies and site storage use WebView defaults. Bookmarks are local. There is no private mode, file picker, or sync. The APK size excludes WebView and its runtime memory and data.

The translucent bottom pill floats over the page and slides away after 24 dp of downward page scrolling. Scroll up 10 dp or return to the top to show it again. Some sites scroll inside a separate panel and may not trigger WebView scroll events.

Drift uses a black Android theme. WebView signals a dark color scheme to websites. Menu → AMOLED page filter controls extra styling independently. It sets dark page backgrounds to black and inverts light pages while compensating for common media elements. Some sites may flash white, block the filter, or show altered colors. Turn off the filter to use only the site's own styling.

