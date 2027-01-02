package app.repaved.launcher.log

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities

/** The kinds of connection, as the log names them. */
const val LINK_WIFI = "wifi"

const val LINK_MOBILE = "mobile"

const val LINK_CABLE = "cable"

const val LINK_OTHER = "other"

private const val YES = "1"

private fun linkOf(capabilities: NetworkCapabilities): String {
    if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
        return LINK_WIFI
    }

    if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
        return LINK_MOBILE
    }

    if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
        return LINK_CABLE
    }

    return LINK_OTHER
}

/**
 * Writes down when the unit gets a connection, when Android finds
 * that the connection reaches the internet, and when it is lost. A
 * car's internet often arrives half a minute after the car starts,
 * so the wait is worth knowing.
 *
 * A connection comes up first and is checked a moment later, so these
 * are two lines with two times. The second is the one that says the
 * map can download. Some units never check, and then only the first
 * line is written.
 *
 * Android tells the app. The app asks nobody and contacts nothing for
 * this.
 *
 * Android calls this on a thread of its own, one call at a time.
 */
internal class InternetWatch(
    private val sinceStart: () -> Long,
    private val write: (LogKind, Map<String, String>) -> Unit,
) : ConnectivityManager.NetworkCallback() {
    private var up = false
    private var works = false
    private var first = true

    // When the connection was lost, or 0 for the wait since the start.
    private var downSince = 0L

    private fun facts(capabilities: NetworkCapabilities): Map<String, String> {
        val facts =
            mutableMapOf(
                Fact.LINK to linkOf(capabilities),
                Fact.TOOK to (sinceStart() - downSince).toString(),
            )

        if (first) {
            facts[Fact.FIRST] = YES
        }

        return facts
    }

    override fun onCapabilitiesChanged(
        network: Network,
        capabilities: NetworkCapabilities,
    ) {
        val checked =
            capabilities.hasCapability(
                NetworkCapabilities.NET_CAPABILITY_VALIDATED,
            )

        if (!up) {
            up = true
            write(LogKind.INTERNET_UP, facts(capabilities))
        }

        if (checked && !works) {
            works = true
            write(LogKind.INTERNET_WORKS, facts(capabilities))
            first = false
        }
    }

    override fun onLost(network: Network) {
        if (!up) {
            return
        }

        up = false
        works = false
        first = false
        downSince = sinceStart()

        write(LogKind.INTERNET_DOWN, emptyMap())
    }
}
