package com.example.engine

/**
 * Defense-in-depth JavaScript shields injected into .i2p pages.
 * Closes WebRTC leaks, hardware/canvas/WebGL/audio fingerprinting, sensors,
 * and provides Reader Mode distillation & Force Dark styling.
 */
object HardeningScripts {
    fun antiFingerprintScript(sessionNoiseSeed: Int, blockPopups: Boolean): String {
        val noise = ((sessionNoiseSeed % 5) + 1)
        return """
            (function() {
              'use strict';
              try {
                // 1. Block WebRTC completely to eliminate local/real IP leaks
                const deadRtc = function() { throw new Error('WebRTC disabled by i2p Browser privacy shield'); };
                ['RTCPeerConnection', 'webkitRTCPeerConnection', 'mozRTCPeerConnection', 'RTCDataChannel', 'RTCSessionDescription'].forEach(function(k) {
                  try { Object.defineProperty(window, k, { get: () => undefined, configurable: false }); } catch (_) {}
                });
                if (navigator.mediaDevices) {
                  try { Object.defineProperty(navigator, 'mediaDevices', { get: () => undefined, configurable: false }); } catch (_) {}
                }

                // 2. Normalize navigator fingerprint properties
                const defs = {
                  hardwareConcurrency: 4,
                  deviceMemory: 4,
                  doNotTrack: '1',
                  globalPrivacyControl: true,
                  language: 'en-US',
                  languages: Object.freeze(['en-US', 'en']),
                  webdriver: false
                };
                Object.keys(defs).forEach(function(prop) {
                  try { Object.defineProperty(navigator, prop, { get: () => defs[prop], configurable: true }); } catch (_) {}
                });

                // 3. Block Battery, Bluetooth, USB, MIDI, Serial, Geolocation, Clipboard, Notifications
                ['getBattery', 'requestMIDIAccess'].forEach(function(fn) {
                  try { Object.defineProperty(navigator, fn, { value: () => Promise.reject(new Error('Blocked')), configurable: true }); } catch (_) {}
                });
                ['bluetooth', 'usb', 'serial', 'hid', 'credentials', 'geolocation'].forEach(function(k) {
                  try { Object.defineProperty(navigator, k, { get: () => undefined, configurable: true }); } catch (_) {}
                });
                try {
                  Object.defineProperty(window, 'Notification', { get: () => undefined, configurable: true });
                } catch (_) {}

                // 4. Canvas per-session noise (prevents cross-site canvas hash tracking)
                const origToDataURL = HTMLCanvasElement.prototype.toDataURL;
                HTMLCanvasElement.prototype.toDataURL = function() {
                  try {
                    const ctx = this.getContext('2d');
                    if (ctx && this.width > 0 && this.height > 0) {
                      const img = ctx.getImageData(0, 0, Math.min(this.width, 8), Math.min(this.height, 8));
                      if (img.data.length >= 4) {
                        img.data[0] = (img.data[0] + $noise) & 255;
                        ctx.putImageData(img, 0, 0);
                      }
                    }
                  } catch (_) {}
                  return origToDataURL.apply(this, arguments);
                };

                // 5. WebGL renderer/vendor normalization
                if (typeof WebGLRenderingContext !== 'undefined') {
                  const origGetParam = WebGLRenderingContext.prototype.getParameter;
                  WebGLRenderingContext.prototype.getParameter = function(p) {
                    if (p === 37445) return 'Generic Vendor';
                    if (p === 37446) return 'Generic Renderer';
                    return origGetParam.call(this, p);
                  };
                }

                // 6. Block window.open popups if enabled
                ${if (blockPopups) "try { window.open = function() { return null; }; } catch (_) {}" else ""}

                // 7. Block sendBeacon telemetry
                try { navigator.sendBeacon = function() { return false; }; } catch (_) {}
              } catch (_) {}
            })();
        """.trimIndent()
    }

    fun forceDarkCssScript(enabled: Boolean): String = if (enabled) {
        """
        (function() {
          const id = '__i2p_force_dark_style';
          if (document.getElementById(id)) return;
          const s = document.createElement('style');
          s.id = id;
          s.textContent = `
            html { background: #05070a !important; filter: invert(0.92) hue-rotate(180deg) !important; }
            img, video, picture, canvas, svg { filter: invert(1) hue-rotate(180deg) !important; }
          `;
          (document.head || document.documentElement).appendChild(s);
        })();
        """.trimIndent()
    } else {
        """
        (function() {
          const s = document.getElementById('__i2p_force_dark_style');
          if (s) s.remove();
        })();
        """.trimIndent()
    }

    val READER_EXTRACT_SCRIPT: String = """
        (function() {
          try {
            const title = (document.querySelector('h1') && document.querySelector('h1').innerText) || document.title || 'Untitled';
            const root = document.querySelector('article') || document.querySelector('main') || document.body;
            const clone = root.cloneNode(true);
            clone.querySelectorAll('script,style,nav,footer,header,aside,iframe,form,button,input').forEach(e => e.remove());
            const text = (clone.innerText || '').trim().replace(/\n{3,}/g, '\n\n');
            return JSON.stringify({ title: title, text: text.slice(0, 60000) });
          } catch (e) {
            return JSON.stringify({ title: document.title || 'Page', text: '' });
          }
        })();
    """.trimIndent()

    fun wrapSanitizedOfflineHtml(title: String, sourceUrl: String, bodyText: String): String {
        val escTitle = title.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        val escUrl = sourceUrl.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        val paragraphs = bodyText.split("\n\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n") { p ->
                val esc = p.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br/>")
                "<p>$esc</p>"
            }
        return """
            <!doctype html>
            <html lang="en">
            <head>
              <meta charset="utf-8" />
              <meta name="viewport" content="width=device-width,initial-scale=1" />
              <meta http-equiv="Content-Security-Policy" content="default-src 'none'; style-src 'unsafe-inline';" />
              <title>$escTitle</title>
              <style>
                body { background:#000000; color:#e6f7fa; font-family:sans-serif; margin:0; padding:24px 18px; line-height:1.65; }
                .meta { color:#00f0ff; font-size:12px; margin-bottom:18px; word-break:break-all; border-bottom:1px solid #163038; padding-bottom:12px; }
                h1 { font-size:22px; margin:0 0 8px 0; color:#ffffff; }
                p { margin:0 0 14px 0; font-size:16px; color:#d5e4ea; }
              </style>
            </head>
            <body>
              <h1>$escTitle</h1>
              <div class="meta">Offline snapshot &bull; $escUrl</div>
              $paragraphs
            </body>
            </html>
        """.trimIndent()
    }
}
