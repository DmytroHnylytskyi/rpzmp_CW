package ua.kpi.receptariy.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

/** Інтерфейс перевірки доступності мережевого з'єднання. */
interface NetworkAvailabilityProvider {
    fun isOnline(): Boolean
}

/** Реалізація моніторингу мережі через системний ConnectivityManager Android. */
class AndroidNetworkMonitor(
    private val context: Context
) : NetworkAvailabilityProvider {

    override fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}
