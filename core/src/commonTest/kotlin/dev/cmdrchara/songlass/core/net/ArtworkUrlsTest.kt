package dev.cmdrchara.songlass.core.net

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ArtworkUrlsTest {
    @Test fun appleHostsAreAccepted() {
        for (url in listOf(
            "https://itunes.apple.com/search?term=daft+punk",
            "https://mzstatic.com/image/thumb/x/600x600bb.jpg",
            "https://is1-ssl.mzstatic.com/image/thumb/x/600x600bb.jpg",
            "https://is5-ssl.mzstatic.com:443/image/thumb/x/100x100bb.png",
            "HTTPS://IS1-SSL.MZSTATIC.COM/image",
        )) {
            assertTrue(ArtworkUrls.isAllowedArtworkUrl(url), url)
        }
    }

    @Test fun otherAndInternalHostsAreRejected() {
        for (url in listOf(
            "https://example.com/cover.jpg",
            "https://127.0.0.1:8443/x/100x100bb.jpg",
            "https://localhost/x.jpg",
            "https://192.168.1.1/x.jpg",
            "https://router.local/x.jpg",
            "https://evil-mzstatic.com/x.jpg",
            "https://mzstatic.com.attacker.example/x.jpg",
            "https://user:pass@is1-ssl.mzstatic.com/x.jpg",
            "http://is1-ssl.mzstatic.com/x.jpg",
            "https:///image/thumb/x.jpg",
        )) {
            assertFalse(ArtworkUrls.isAllowedArtworkUrl(url), url)
        }
    }
}
