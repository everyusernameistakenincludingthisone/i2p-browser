package com.example.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.Socket
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

enum class RouterStatus {
    CHECKING,
    CONNECTED,
    DISCONNECTED,
    KILLED,
}

data class RouterConfig(
    val host: String = "127.0.0.1",
    val httpPort: Int = 4444,
    val socksPort: Int = 4447,
    val consolePort: Int = 7657,
    val secondaryConsolePort: Int = 7070,
    val allowRouterConsole: Boolean = false,
) {
    val sanitizedHost: String
        get() = when (host.trim().lowercase()) {
            "localhost", "::1" -> "127.0.0.1"
            else -> if (host.trim().matches(Regex("^127\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}$"))) host.trim() else "127.0.0.1"
        }

    fun consolePolicy(): RouterConsolePolicy = RouterConsolePolicy(
        allowed = allowRouterConsole,
        consolePort = consolePort,
        secondaryConsolePort = secondaryConsolePort,
    )
}

data class RouterProbeResult(
    val status: RouterStatus,
    val httpProxyReachable: Boolean,
    val socksProxyReachable: Boolean,
    val javaConsoleReachable: Boolean,
    val i2pdConsoleReachable: Boolean,
    val detectedRouterLabel: String,
    val latencyMs: Long,
    val checkedAtMs: Long = System.currentTimeMillis(),
)

enum class PowerMode(val label: String, val probeIntervalMs: Long, val animationsEnabled: Boolean, val description: String) {
    FAST("Fast", 6_000L, true, "Quickest checks and full visual motion"),
    BALANCED("Balanced", 18_000L, true, "Smooth browsing with smart battery use"),
    BATTERY_SAVER("Battery Saver", 60_000L, false, "Slower checks, pauses glow animations, saves power"),
}

/**
 * External I2P router connector. NEVER bundles an I2P router inside the app.
 * Uses fail-closed loopback DNS so clearnet names can never be resolved directly.
 */
object RouterConnector {
    private const val MAX_FETCH_BYTES = 2L * 1024L * 1024L // 2 MB cap prevents OOM on huge responses

    private val LOOPBACK_ONLY_DNS = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            val h = hostname.lowercase().trimEnd('.')
            if (h == "127.0.0.1" || h == "localhost") {
                return listOf(InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1)))
            }
            // Hard block all clearnet DNS lookups inside the app process
            throw UnknownHostException("Fail-closed DNS: refusing direct resolution for '$hostname'")
        }
    }

    @Volatile
    private var activeClient: OkHttpClient? = null

    @Volatile
    private var activeSignature: String = ""

    fun getFailClosedClient(config: RouterConfig, powerMode: PowerMode): OkHttpClient {
        val signature = "${config.sanitizedHost}:${config.httpPort}:${powerMode.name}"
        val existing = activeClient
        if (existing != null && activeSignature == signature) return existing

        val connectTimeout = if (powerMode == PowerMode.BATTERY_SAVER) 15L else 10L
        val readTimeout = when (powerMode) {
            PowerMode.FAST -> 60L
            PowerMode.BALANCED -> 45L
            PowerMode.BATTERY_SAVER -> 30L
        }
        val proxy = Proxy(Proxy.Type.HTTP, InetSocketAddress(config.sanitizedHost, config.httpPort))
        val client = OkHttpClient.Builder()
            .proxy(proxy)
            .dns(LOOPBACK_ONLY_DNS)
            .followRedirects(false)
            .followSslRedirects(false)
            .retryOnConnectionFailure(false)
            .connectTimeout(connectTimeout, TimeUnit.SECONDS)
            .readTimeout(readTimeout, TimeUnit.SECONDS)
            .writeTimeout(readTimeout, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val req = chain.request()
                val decision = I2pUrlPolicy.evaluate(req.url.toString(), config.consolePolicy())
                if (!decision.isAllowed) {
                    throw IOException("Blocked by strict .i2p policy: ${decision.reason}")
                }
                val hardened = req.newBuilder()
                    .header("Accept-Language", "en-US,en;q=0.5")
                    .header("DNT", "1")
                    .header("Sec-GPC", "1")
                    .removeHeader("X-Requested-With")
                    .build()
                chain.proceed(hardened)
            }
            .build()

        activeSignature = signature
        activeClient = client
        return client
    }

    fun killAllConnections() {
        val client = activeClient
        activeClient = null
        activeSignature = ""
        runCatching {
            client?.dispatcher?.cancelAll()
            client?.connectionPool?.evictAll()
        }
    }

    suspend fun probeRouter(config: RouterConfig): RouterProbeResult = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        val host = config.sanitizedHost
        val httpOk = isPortOpen(host, config.httpPort, 600)
        val socksOk = isPortOpen(host, config.socksPort, 400)
        val javaConsoleOk = isPortOpen(host, config.consolePort, 350)
        val i2pdConsoleOk = isPortOpen(host, config.secondaryConsolePort, 350)
        val elapsed = System.currentTimeMillis() - start

        val label = when {
            !httpOk -> "No external I2P router detected"
            i2pdConsoleOk -> "i2pd router detected (port ${config.httpPort})"
            javaConsoleOk -> "I2P Java / I2P+ router detected (port ${config.httpPort})"
            else -> "External I2P HTTP proxy ready (port ${config.httpPort})"
        }
        RouterProbeResult(
            status = if (httpOk) RouterStatus.CONNECTED else RouterStatus.DISCONNECTED,
            httpProxyReachable = httpOk,
            socksProxyReachable = socksOk,
            javaConsoleReachable = javaConsoleOk,
            i2pdConsoleReachable = i2pdConsoleOk,
            detectedRouterLabel = label,
            latencyMs = elapsed,
        )
    }

    /**
     * Fetches text/HTML strictly via the configured external I2P HTTP proxy.
     * Fails closed if the URL is non-.i2p or if the proxy cannot be reached.
     */
    suspend fun fetchViaI2p(
        url: String,
        config: RouterConfig,
        powerMode: PowerMode,
        userAgent: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val decision = I2pUrlPolicy.evaluate(url, config.consolePolicy())
            require(decision.isAllowed) { decision.reason }
            val client = getFailClosedClient(config, powerMode)
            val request = Request.Builder()
                .url(decision.normalizedUrl)
                .header("User-Agent", userAgent)
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("HTTP ${response.code}: ${response.message}")
                }
                val body = response.body ?: return@use ""
                val source = body.source()
                source.request(MAX_FETCH_BYTES)
                val limited = source.buffer.copy()
                val bytesToRead = minOf(limited.size, MAX_FETCH_BYTES)
                limited.readUtf8(bytesToRead)
            }
        }
    }

    private fun isPortOpen(host: String, port: Int, timeoutMs: Int): Boolean {
        if (port !in 1..65535) return false
        return runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), timeoutMs)
                true
            }
        }.getOrDefault(false)
    }
}
