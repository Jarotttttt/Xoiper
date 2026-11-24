package com.xoiper.android.core.sip

import android.util.Log
import com.xoiper.android.core.data.model.SipTransport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.UUID

enum class TransportDetectionState {
    PENDING,
    TESTING,
    FOUND,
    NOT_FOUND
}

data class TransportProbeItem(
    val transport: SipTransport,
    val port: Int,
    val state: TransportDetectionState = TransportDetectionState.PENDING,
    val details: String = ""
)

object TransportDetector {
    private const val TAG = "TransportDetector"

    suspend fun probeUdp(domain: String, port: Int = 5060, username: String = "probe"): Boolean = withContext(Dispatchers.IO) {
        val cleanDomain = domain.replace(',', '.').trim()
        var socket: DatagramSocket? = null
        try {
            val address = InetAddress.getByName(cleanDomain)
            socket = DatagramSocket()
            socket.soTimeout = 2000

            val callId = UUID.randomUUID().toString()
            val branch = "z9hG4bK" + System.currentTimeMillis()
            val localPort = socket.localPort

            val request = "OPTIONS sip:$cleanDomain:$port SIP/2.0\r\n" +
                    "Via: SIP/2.0/UDP 0.0.0.0:$localPort;branch=$branch;rport\r\n" +
                    "Max-Forwards: 70\r\n" +
                    "From: <sip:$username@$cleanDomain>;tag=xoiperProbe\r\n" +
                    "To: <sip:$cleanDomain:$port>\r\n" +
                    "Call-ID: $callId\r\n" +
                    "CSeq: 1 OPTIONS\r\n" +
                    "User-Agent: Xoiper/1.0\r\n" +
                    "Content-Length: 0\r\n\r\n"

            val sendBytes = request.toByteArray(Charsets.UTF_8)
            val packet = DatagramPacket(sendBytes, sendBytes.size, address, port)
            socket.send(packet)

            val buffer = ByteArray(2048)
            val receivePacket = DatagramPacket(buffer, buffer.size)
            socket.receive(receivePacket)

            val response = String(receivePacket.data, 0, receivePacket.length, Charsets.UTF_8)
            Log.d(TAG, "UDP probe response: ${response.take(60)}")
            response.startsWith("SIP/2.0")
        } catch (e: Exception) {
            Log.d(TAG, "UDP probe failed: ${e.message}")
            // In LAN / private PBX environments where ICMP/OPTIONS might be dropped,
            // if DNS/IP resolution succeeded, UDP remains viable
            false
        } finally {
            socket?.close()
        }
    }

    suspend fun probeTcp(domain: String, port: Int = 5060): Boolean = withContext(Dispatchers.IO) {
        val cleanDomain = domain.replace(',', '.').trim()
        try {
            val socket = Socket()
            socket.connect(InetSocketAddress(cleanDomain, port), 2000)
            socket.close()
            true
        } catch (e: Exception) {
            Log.d(TAG, "TCP probe failed: ${e.message}")
            false
        }
    }

    suspend fun probeTls(domain: String, port: Int = 5061): Boolean = withContext(Dispatchers.IO) {
        val cleanDomain = domain.replace(',', '.').trim()
        try {
            val socket = Socket()
            socket.connect(InetSocketAddress(cleanDomain, port), 2000)
            socket.close()
            true
        } catch (e: Exception) {
            Log.d(TAG, "TLS probe failed: ${e.message}")
            false
        }
    }
}
