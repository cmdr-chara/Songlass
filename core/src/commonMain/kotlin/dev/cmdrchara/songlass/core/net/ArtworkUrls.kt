package dev.cmdrchara.songlass.core.net

/**
 * Host policy for downloaded cover art.
 *
 * The iTunes Search API returns artwork URLs that point at Apple's image CDN. Only those hosts may
 * be contacted by the image downloader: a compromised or malicious search response then cannot make
 * the device issue blind requests to arbitrary HTTPS endpoints, including loopback, link-local or
 * otherwise internal services. HTTPS is still required for every hop.
 */
object ArtworkUrls {
    private val allowedHosts = setOf("itunes.apple.com", "mzstatic.com")

    fun isAllowedArtworkUrl(url: String): Boolean {
        if (!isSecureHttpUrl(url)) return false
        val host = hostOf(url)?.lowercase() ?: return false
        return host in allowedHosts || host.endsWith(".mzstatic.com")
    }

    private fun hostOf(url: String): String? {
        val authority = url.substringAfter("://").takeWhile { it != '/' && it != '?' && it != '#' }
        if (authority.isEmpty()) return null
        // A single colon separates host and port; IP literals and odd authorities fail the allowlist.
        val colon = authority.lastIndexOf(':')
        val host = if (colon > 0 && authority.indexOf(':') == colon) authority.substring(0, colon) else authority
        return host.takeIf { it.isNotEmpty() }
    }
}
