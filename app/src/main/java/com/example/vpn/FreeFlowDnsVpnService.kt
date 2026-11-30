package com.example.vpn

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.BrowserRepository
import com.example.data.local.FreeFlowDatabase
import com.example.data.local.SettingsPreferences
import com.example.data.model.DnsProvider
import com.example.network.AdBlockFilterEngine
import com.example.network.DohDnsResolver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer

class FreeFlowDnsVpnService : VpnService() {

    companion object {
        const val ACTION_START = "com.example.vpn.START"
        const val ACTION_STOP = "com.example.vpn.STOP"
        private const val CHANNEL_ID = "freeflow_dns_shield"
        private const val NOTIF_ID = 4101

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tunInterface: ParcelFileDescriptor? = null
    private var tunnelJob: Job? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopTunnel()
            stopSelf()
            return START_NOT_STICKY
        }
        startTunnel()
        return START_STICKY
    }

    private fun startTunnel() {
        if (tunnelJob?.isActive == true) return
        createNotificationChannel()
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("FreeFlow DNS VPN Shield")
            .setContentText("Encrypted DoH & Ad/Tracker DNS filtering active")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .build()
        startForeground(NOTIF_ID, notification)

        val builder = Builder()
            .setSession("FreeFlow DNS Shield")
            .addAddress("10.8.0.2", 32)
            .addDnsServer("10.8.0.1")
            .addRoute("10.8.0.1", 32)
        runCatching { builder.addDisallowedApplication(packageName) }

        tunInterface = builder.establish()
        if (tunInterface == null) {
            stopSelf()
            return
        }

        _isRunning.value = true
        val db = FreeFlowDatabase.getInstance(applicationContext)
        val repo = BrowserRepository(db, SettingsPreferences(applicationContext))

        tunnelJob = serviceScope.launch {
            val fd = tunInterface ?: return@launch
            val input = FileInputStream(fd.fileDescriptor)
            val output = FileOutputStream(fd.fileDescriptor)
            val packet = ByteArray(32767)

            while (true) {
                val length = runCatching { input.read(packet) }.getOrElse { -1 }
                if (length <= 0) break
                handleIpPacket(packet, length, output, repo)
            }
        }
    }

    private suspend fun handleIpPacket(
        packet: ByteArray,
        length: Int,
        output: FileOutputStream,
        repo: BrowserRepository
    ) {
        if (length < 28) return
        val version = (packet[0].toInt() ushr 4) and 0xF
        if (version != 4) return
        val ihl = (packet[0].toInt() and 0xF) * 4
        val protocol = packet[9].toInt() and 0xFF
        if (protocol != 17 || length < ihl + 8) return // UDP only

        val dstPort = ((packet[ihl + 2].toInt() and 0xFF) shl 8) or (packet[ihl + 3].toInt() and 0xFF)
        if (dstPort != 53) return

        val dnsOffset = ihl + 8
        val dnsLen = length - dnsOffset
        if (dnsLen < 12) return
        val dnsQuery = packet.copyOfRange(dnsOffset, length)
        val qname = parseDnsQName(dnsQuery)

        val settings = repo.settings.first()
        val dnsResponse: ByteArray? = if (qname != null && settings.dnsFilteringEnabled && AdBlockFilterEngine.shouldBlockDnsHost(qname)) {
            repo.recordDnsFiltered()
            buildNxDomainReply(dnsQuery)
        } else {
            DohDnsResolver.forwardWireDns(dnsQuery, settings.dnsProvider, settings.customDohUrl)
        }

        if (dnsResponse != null) {
            val ipUdpReply = wrapIpv4UdpReply(packet, ihl, dnsResponse)
            runCatching {
                synchronized(output) {
                    output.write(ipUdpReply)
                }
            }
        }
    }

    private fun parseDnsQName(dns: ByteArray): String? {
        var pos = 12
        val labels = mutableListOf<String>()
        while (pos < dns.size) {
            val len = dns[pos].toInt() and 0xFF
            pos++
            if (len == 0) break
            if (len > 63 || pos + len > dns.size) return null
            labels.add(String(dns, pos, len, Charsets.US_ASCII))
            pos += len
        }
        return if (labels.isEmpty()) null else labels.joinToString(".")
    }

    private fun buildNxDomainReply(query: ByteArray): ByteArray {
        val resp = query.copyOf()
        if (resp.size >= 4) {
            resp[2] = ((resp[2].toInt() and 0x01) or 0x81).toByte() // QR=1, RD preserved
            resp[3] = 0x83.toByte() // RA=1, RCODE=3 (NXDOMAIN)
        }
        if (resp.size >= 8) {
            resp[6] = 0
            resp[7] = 0
        }
        return resp
    }

    private fun wrapIpv4UdpReply(reqPacket: ByteArray, reqIhl: Int, dnsPayload: ByteArray): ByteArray {
        val totalLen = 20 + 8 + dnsPayload.size
        val out = ByteArray(totalLen)
        // IPv4 header
        out[0] = 0x45.toByte()
        out[1] = 0x00
        out[2] = ((totalLen ushr 8) and 0xFF).toByte()
        out[3] = (totalLen and 0xFF).toByte()
        out[4] = 0
        out[5] = 1
        out[6] = 0x40
        out[7] = 0
        out[8] = 64 // TTL
        out[9] = 17 // UDP
        // Swap src and dst IP
        System.arraycopy(reqPacket, 16, out, 12, 4)
        System.arraycopy(reqPacket, 12, out, 16, 4)
        // IPv4 checksum
        val ipSum = checksum(out, 0, 20)
        out[10] = ((ipSum ushr 8) and 0xFF).toByte()
        out[11] = (ipSum and 0xFF).toByte()

        // UDP header (swap src/dst ports)
        out[20] = reqPacket[reqIhl + 2]
        out[21] = reqPacket[reqIhl + 3]
        out[22] = reqPacket[reqIhl]
        out[23] = reqPacket[reqIhl + 1]
        val udpLen = 8 + dnsPayload.size
        out[24] = ((udpLen ushr 8) and 0xFF).toByte()
        out[25] = (udpLen and 0xFF).toByte()
        out[26] = 0
        out[27] = 0 // UDP checksum optional on IPv4
        System.arraycopy(dnsPayload, 0, out, 28, dnsPayload.size)
        return out
    }

    private fun checksum(buf: ByteArray, offset: Int, length: Int): Int {
        var sum = 0L
        var i = offset
        while (i < offset + length) {
            val word = ((buf[i].toInt() and 0xFF) shl 8) or (if (i + 1 < offset + length) buf[i + 1].toInt() and 0xFF else 0)
            sum += word
            if ((sum and 0xFFFF0000L) != 0L) {
                sum = (sum and 0xFFFFL) + (sum ushr 16)
            }
            i += 2
        }
        return (sum.inv() and 0xFFFFL).toInt()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(NotificationManager::class.java)
            mgr?.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "FreeFlow DNS Shield",
                    NotificationManager.IMPORTANCE_LOW
                )
            )
        }
    }

    private fun stopTunnel() {
        _isRunning.value = false
        tunnelJob?.cancel()
        tunnelJob = null
        runCatching { tunInterface?.close() }
        tunInterface = null
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    override fun onDestroy() {
        stopTunnel()
        serviceScope.cancel()
        super.onDestroy()
    }
}
