package com.example.engine

import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature
import com.example.core.RouterConfig
import java.util.concurrent.Executor

data class ProxyApplyState(
    val isSupported: Boolean,
    val isApplied: Boolean,
    val appliedProxy: String,
    val message: String,
)

/**
 * Enforces strict loopback I2P HTTP proxy rules on Android WebView via androidx.webkit.ProxyController.
 * Never installs direct/clearnet bypass rules.
 */
object WebProxyEnforcer {
    @Volatile
    private var lastAppliedSignature: String = ""

    fun applyI2pProxy(
        config: RouterConfig,
        onResult: (ProxyApplyState) -> Unit,
    ) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            onResult(
                ProxyApplyState(
                    isSupported = false,
                    isApplied = false,
                    appliedProxy = "",
                    message = "System WebView does not support proxy override. Fail-closed mode active.",
                ),
            )
            return
        }

        val proxyUrl = "http://${config.sanitizedHost}:${config.httpPort}"
        val signature = "$proxyUrl|console=${config.allowRouterConsole}"
        if (lastAppliedSignature == signature) {
            onResult(
                ProxyApplyState(
                    isSupported = true,
                    isApplied = true,
                    appliedProxy = proxyUrl,
                    message = "WebView locked to $proxyUrl",
                ),
            )
            return
        }

        val builder = ProxyConfig.Builder()
            .addProxyRule(proxyUrl, ProxyConfig.MATCH_HTTP)
            .addProxyRule(proxyUrl, ProxyConfig.MATCH_HTTPS)

        if (config.allowRouterConsole) {
            // Only bypass explicit loopback console ports when opted in by user
            builder.addBypassRule("127.0.0.1:${config.consolePort}")
            builder.addBypassRule("127.0.0.1:${config.secondaryConsolePort}")
            builder.addBypassRule("localhost:${config.consolePort}")
            builder.addBypassRule("localhost:${config.secondaryConsolePort}")
        }
        // Always remove implicit <local> bypass rules so no other local hosts bypass the proxy
        builder.removeImplicitRules()

        val directExecutor = Executor { runnable -> runnable.run() }
        runCatching {
            ProxyController.getInstance().setProxyOverride(
                builder.build(),
                directExecutor,
            ) {
                lastAppliedSignature = signature
                onResult(
                    ProxyApplyState(
                        isSupported = true,
                        isApplied = true,
                        appliedProxy = proxyUrl,
                        message = "WebView locked to $proxyUrl",
                    ),
                )
            }
        }.onFailure { err ->
            onResult(
                ProxyApplyState(
                    isSupported = true,
                    isApplied = false,
                    appliedProxy = "",
                    message = "Could not lock WebView proxy: ${err.message ?: "unknown error"}",
                ),
            )
        }
    }

    fun resetSignatureForKillSwitch() {
        lastAppliedSignature = ""
        if (WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            runCatching {
                ProxyController.getInstance().clearProxyOverride(Executor { it.run() }) {}
            }
        }
    }
}
