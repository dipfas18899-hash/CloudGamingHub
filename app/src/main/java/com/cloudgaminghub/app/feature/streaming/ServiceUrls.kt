package com.cloudgaminghub.app.feature.streaming

import com.cloudgaminghub.app.core.data.model.CloudProvider

object StreamingScripts {
    // Desktop Chrome User-Agent so Xbox Cloud, GeForce NOW, OnePlay, and JioGames serve WebRTC directly
    const val DESKTOP_CHROME_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    /**
     * Injected at document start to hook RTCPeerConnection.getStats() every 1000ms
     * and bridge real HTML5 Gamepad vibrationActuator calls into Kotlin's HapticsEngine.
     */
    val TELEMETRY_AND_RUMBLE_BRIDGE_JS = """
        (function() {
            if (window.__cghBridgeInstalled) return;
            window.__cghBridgeInstalled = true;

            const pcs = new Set();
            const OriginalPC = window.RTCPeerConnection || window.webkitRTCPeerConnection;
            if (OriginalPC) {
                const WrappedPC = function(...args) {
                    const pc = new OriginalPC(...args);
                    pcs.add(pc);
                    pc.addEventListener('connectionstatechange', () => {
                        if (pc.connectionState === 'closed' || pc.connectionState === 'failed') {
                            pcs.delete(pc);
                        }
                    });
                    return pc;
                };
                WrappedPC.prototype = OriginalPC.prototype;
                Object.setPrototypeOf(WrappedPC, OriginalPC);
                window.RTCPeerConnection = WrappedPC;
            }

            let prevBytes = 0;
            let prevBytesTs = 0;

            setInterval(async () => {
                if (!window.CghBridge || !window.CghBridge.onWebRtcStats) return;
                for (const pc of pcs) {
                    if (pc.connectionState !== 'connected' && pc.iceConnectionState !== 'connected') continue;
                    try {
                        const stats = await pc.getStats();
                        let rttMs = null, jitterMs = null, packetsLost = null, packetsReceived = null;
                        let fps = null, frameWidth = null, frameHeight = null, bitrateMbps = null, codec = null;
                        let videoCodecId = null;

                        stats.forEach(report => {
                            if (report.type === 'candidate-pair' && report.state === 'succeeded' && report.nominated) {
                                if (typeof report.currentRoundTripTime === 'number') {
                                    rttMs = report.currentRoundTripTime * 1000.0;
                                }
                            }
                            if (report.type === 'inbound-rtp' && (report.kind === 'video' || report.mediaType === 'video')) {
                                if (typeof report.jitter === 'number') jitterMs = report.jitter * 1000.0;
                                if (typeof report.packetsLost === 'number') packetsLost = report.packetsLost;
                                if (typeof report.packetsReceived === 'number') packetsReceived = report.packetsReceived;
                                if (typeof report.framesPerSecond === 'number') fps = report.framesPerSecond;
                                if (typeof report.frameWidth === 'number') frameWidth = report.frameWidth;
                                if (typeof report.frameHeight === 'number') frameHeight = report.frameHeight;
                                if (report.codecId) videoCodecId = report.codecId;
                                if (typeof report.bytesReceived === 'number' && typeof report.timestamp === 'number') {
                                    if (prevBytesTs > 0 && report.timestamp > prevBytesTs && report.bytesReceived >= prevBytes) {
                                        const dtSec = (report.timestamp - prevBytesTs) / 1000.0;
                                        bitrateMbps = ((report.bytesReceived - prevBytes) * 8.0) / (dtSec * 1000000.0);
                                    }
                                    prevBytes = report.bytesReceived;
                                    prevBytesTs = report.timestamp;
                                }
                            }
                        });
                        if (videoCodecId && stats.has(videoCodecId)) {
                            codec = stats.get(videoCodecId).mimeType || null;
                        }
                        if (rttMs !== null || fps !== null || frameWidth !== null) {
                            window.CghBridge.onWebRtcStats(JSON.stringify({
                                rttMs, jitterMs, packetsLost, packetsReceived,
                                fps, frameWidth, frameHeight, bitrateMbps, codec,
                                timestampMs: Date.now()
                            }));
                        }
                    } catch (e) {}
                }
            }, 1000);

            // Bridge HTML5 Gamepad vibrationActuator into native dual-motor rumble
            const origGetGamepads = navigator.getGamepads ? navigator.getGamepads.bind(navigator) : null;
            if (origGetGamepads) {
                const patchedSet = new WeakSet();
                const attachActuator = (gp) => {
                    if (!gp || patchedSet.has(gp)) return;
                    patchedSet.add(gp);
                    try {
                        if (!gp.vibrationActuator) {
                            Object.defineProperty(gp, 'vibrationActuator', {
                                configurable: true,
                                value: {
                                    type: 'dual-rumble',
                                    playEffect: (type, params = {}) => {
                                        if (window.CghBridge && window.CghBridge.onGamepadRumble) {
                                            window.CghBridge.onGamepadRumble(
                                                Number(params.strongMagnitude || 0),
                                                Number(params.weakMagnitude || 0),
                                                Number(params.duration || 120)
                                            );
                                        }
                                        return Promise.resolve('complete');
                                    },
                                    reset: () => {
                                        if (window.CghBridge && window.CghBridge.onGamepadRumble) {
                                            window.CghBridge.onGamepadRumble(0, 0, 0);
                                        }
                                        return Promise.resolve('complete');
                                    }
                                }
                            });
                        }
                    } catch (e) {}
                };
                navigator.getGamepads = function() {
                    const list = origGetGamepads();
                    if (list) {
                        for (let i = 0; i < list.length; i++) attachActuator(list[i]);
                    }
                    return list;
                };
            }
        })();
    """.trimIndent()

    /**
     * Service-specific CSS/JS injected after page load to strip browser chrome, nav bars,
     * mobile app prompts, and cookie/upsell overlays so only the full-screen stream renders.
     */
    fun chromeHidingJs(provider: CloudProvider): String {
        val extraCss = when (provider) {
            CloudProvider.XBOX_CLOUD -> """
                header, footer, [data-testid="edge-banner"], [class*="AppUpsell"], [class*="MobileInstall"] {
                    display: none !important;
                }
                [data-testid="stream-hud"], [class*="StreamHUD"] {
                    opacity: 0 !important; pointer-events: none !important;
                }
            """.trimIndent()
            CloudProvider.GEFORCE_NOW -> """
                nv-header, .gfn-header, .download-banner, .upsell-banner, [class*="app-download"] {
                    display: none !important;
                }
            """.trimIndent()
            CloudProvider.ONEPLAY -> """
                header, nav.navbar, footer, .download-app-banner, .mobile-prompt {
                    display: none !important;
                }
            """.trimIndent()
            CloudProvider.JIOGAMES -> """
                header, footer, .app-download-bar, .sticky-banner, .install-prompt {
                    display: none !important;
                }
            """.trimIndent()
            CloudProvider.NATIVE_ANDROID -> ""
        }

        return """
            (function() {
                const styleId = 'cgh-fullscreen-style';
                if (document.getElementById(styleId)) return;
                const style = document.createElement('style');
                style.id = styleId;
                style.innerHTML = `
                    html, body {
                        background: #0A0B0F !important;
                        overflow: hidden !important;
                        margin: 0 !important;
                        padding: 0 !important;
                        overscroll-behavior: none !important;
                    }
                    ::-webkit-scrollbar { display: none !important; }
                    $extraCss
                `;
                document.head && document.head.appendChild(style);
            })();
        """.trimIndent()
    }
}
