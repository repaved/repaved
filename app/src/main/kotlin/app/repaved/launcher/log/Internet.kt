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

private const val NO = "0"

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
 * Writes down when the unit gets a connection and when it loses it.
 * A car's internet often arrives half a minute after the car starts,
 * so the wait is worth knowing.
 *
 * Android tells the app. The app asks nobody and contacts nothing for
 * this. `checked` says whether Android itself found that the
 * connection reaches the internet.
 *
 * Android calls this on a thread of its own, one call at a time.
 */
internal class InternetWatch(
    private val sinceStart: () -> Long,
    private val write: (LogKind, Map<String, String>) -> Unit,
) : ConnectivityManager.NetworkCallback() {
    private var up = false
    private var first = true

    // When the connection was lost, or 0 for the wait since the start.
    private var downSince = 0L

    override fun onCapabilitiesChanged(
        network: Network,
        capabilities: NetworkCapabilities,
    ) {
        if (up) {
            return
        }

        up = true

        val checked =
            capabilities.hasCapability(
                NetworkCapabilities.NET_CAPABILITY_VALIDATED,
            )

        val facts =
            mutableMapOf(
                Fact.LINK to linkOf(capabilities),
                Fact.CHECKED to if (checked) YES else NO,
                Fact.TOOK to (sinceStart() - downSince).toString(),
            )

        if (first) {
            facts[Fact.FIRST] = YES
        }

        first = false

        write(LogKind.INTERNET_UP, facts)
    }

    override fun onLost(network: Network) {
        if (!up) {
            return
        }

        up = false
        downSince = sinceStart()

        write(LogKind.INTERNET_DOWN, emptyMap())
    }
}
