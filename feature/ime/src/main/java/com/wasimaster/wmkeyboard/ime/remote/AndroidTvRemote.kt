package com.wasimaster.wmkeyboard.ime.remote

import android.content.Context
import com.wasimaster.wmkeyboard.core.netlog.NetCall
import com.wasimaster.wmkeyboard.core.netlog.NetLog
import com.wasimaster.wmkeyboard.core.netlog.NetSource
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.math.BigInteger
import java.net.InetSocketAddress
import java.security.MessageDigest
import java.security.interfaces.RSAPublicKey
import javax.net.ssl.SSLSocket

/**
 * One TLS link to an Android TV, client certificate presented, framed as the
 * TV frames everything: a varint length, then a protocol buffers message.
 * Its bytes are counted into the network activity log as one row for as long
 * as the link is up.
 */
internal class AtvLink private constructor(
    private val socket: SSLSocket,
    private val call: NetCall,
    val trust: RemoteLan.PinningTrust,
) {
    private val input: InputStream = call.countIn(socket.inputStream)
    private val output: OutputStream = call.countOut(socket.outputStream)

    fun read(): ProtoMessage? = readFrame(input)?.let { parseProto(it) }

    @Synchronized
    fun write(message: ByteArray) = writeFrame(output, message)

    fun close() {
        runCatching { socket.close() }
        call.end()
    }

    companion object {
        /** Connects and shakes hands; [pin] blank trusts and reports the TV's certificate. */
        fun open(context: Context, host: String, port: Int, pin: String, onSeen: (String) -> Unit, readTimeoutMs: Int): AtvLink {
            val identity = AtvIdentity.get(context)
            val trust = RemoteLan.PinningTrust(pin, onSeen)
            val call = NetLog.callTo(NetSource.REMOTE, method = "TLS", scheme = "tls", host = host, port = port, route = null, live = false)
            try {
                val tls = RemoteLan.tlsContext(identity.keyManagers, trust)
                val socket = tls.socketFactory.createSocket() as SSLSocket
                socket.connect(InetSocketAddress(host, port), CONNECT_TIMEOUT_MS)
                socket.soTimeout = readTimeoutMs
                socket.startHandshake()
                return AtvLink(socket, call, trust)
            } catch (t: Throwable) {
                call.fail(t)
                call.end()
                throw t
            }
        }

        private const val CONNECT_TIMEOUT_MS = 4000
    }
}

/**
 * The remote service on port 6466 once paired (remotemessage.proto):
 * RemoteMessage { 1 remote_configure, 2 remote_set_active, 8 ping_request,
 * 9 ping_response, 10 remote_key_inject, 40 remote_start }. The TV opens with
 * a configure, which is answered with the features wanted; a set-active is
 * answered the same way; pings are answered at once, or the TV hangs up after
 * three. Keys are Android key codes, sent as a short press.
 */
class AndroidTvRemote(private val context: Context, private val device: RemoteDevice, private val learn: RemoteLearn) : RemoteSession {

    override val keys: Set<RemoteKey> = RemoteKey.entries.toSet()

    @Volatile private var link: AtvLink? = null
    private var reader: Thread? = null

    override suspend fun open() = withContext(Dispatchers.IO) {
        close()
        val ready = CompletableDeferred<Unit>()
        val opened = try {
            AtvLink.open(
                context,
                device.host,
                REMOTE_PORT,
                pin = device.certSha256,
                // The remote port's certificate, pinned the first time it is seen.
                onSeen = { sha -> if (device.certSha256.isEmpty()) learn { it.copy(certSha256 = sha) } },
                readTimeoutMs = 0,
            )
        } catch (e: javax.net.ssl.SSLException) {
            // A TV that does not know this certificate ends the handshake.
            throw RemoteException(RemoteException.Reason.NOT_PAIRED, cause = e)
        } catch (e: IOException) {
            throw RemoteException(RemoteException.Reason.UNREACHABLE, cause = e)
        }
        link = opened
        reader = Thread({ loop(opened, ready) }, "wmkb-atv-remote").apply {
            isDaemon = true
            start()
        }
        try {
            withTimeout(READY_TIMEOUT_MS) { ready.await() }
        } catch (e: TimeoutCancellationException) {
            close()
            throw RemoteException(RemoteException.Reason.NOT_PAIRED, cause = e)
        } catch (e: RemoteException) {
            close()
            throw e
        }
    }

    private fun loop(opened: AtvLink, ready: CompletableDeferred<Unit>) {
        try {
            while (true) {
                val incoming = opened.read() ?: break
                when {
                    incoming.has(1) -> {
                        val supported = incoming.message(1)?.long(1) ?: FEATURES
                        opened.write(
                            ProtoWriter().message(1) {
                                varint(1, FEATURES and supported)
                                message(2) {
                                    varint(3, 1)
                                    string(4, "1")
                                    string(5, PACKAGE)
                                    string(6, VERSION)
                                }
                            }.toByteArray(),
                        )
                    }
                    incoming.has(2) -> {
                        opened.write(ProtoWriter().message(2) { varint(1, FEATURES) }.toByteArray())
                        ready.complete(Unit)
                    }
                    incoming.has(8) -> {
                        val value = incoming.message(8)?.long(1) ?: 0L
                        opened.write(ProtoWriter().message(9) { varint(1, value) }.toByteArray())
                    }
                    incoming.has(40) -> ready.complete(Unit)
                }
            }
            ready.completeExceptionally(RemoteException(RemoteException.Reason.NOT_PAIRED))
        } catch (e: IOException) {
            ready.completeExceptionally(RemoteException(RemoteException.Reason.UNREACHABLE, cause = e))
        } finally {
            if (link === opened) link = null
            opened.close()
        }
    }

    override suspend fun press(key: RemoteKey) {
        if (link == null) open()
        val live = link ?: throw RemoteException(RemoteException.Reason.UNREACHABLE)
        withContext(Dispatchers.IO) {
            try {
                live.write(ProtoWriter().message(10) { varint(1, keyCode(key).toLong()); varint(2, DIRECTION_SHORT) }.toByteArray())
            } catch (e: IOException) {
                link = null
                throw RemoteException(RemoteException.Reason.UNREACHABLE, cause = e)
            }
        }
    }

    override fun close() {
        link?.close()
        link = null
        reader = null
    }

    companion object {
        const val REMOTE_PORT = 6466
        private const val READY_TIMEOUT_MS = 8_000L
        private const val DIRECTION_SHORT = 3L
        private const val PACKAGE = "atvremote"
        private const val VERSION = "1.0.0"

        /** Ping, keys, power and volume: 1 | 2 | 32 | 64. */
        private const val FEATURES = 99L

        /** Android's own key codes, the ones the TV's input system takes. */
        fun keyCode(key: RemoteKey): Int = when (key) {
            RemoteKey.POWER -> 26
            RemoteKey.VOL_UP -> 24
            RemoteKey.VOL_DOWN -> 25
            RemoteKey.MUTE -> 164
            RemoteKey.CH_UP -> 166
            RemoteKey.CH_DOWN -> 167
            RemoteKey.INPUT -> 178
            RemoteKey.UP -> 19
            RemoteKey.DOWN -> 20
            RemoteKey.LEFT -> 21
            RemoteKey.RIGHT -> 22
            RemoteKey.OK -> 23
            RemoteKey.BACK -> 4
            RemoteKey.HOME -> 3
            RemoteKey.MENU -> 82
        }
    }
}
