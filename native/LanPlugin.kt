package com.esoccer.game

import android.content.Context
import android.net.wifi.WifiManager
import com.getcapacitor.*
import com.getcapacitor.annotation.CapacitorPlugin
import java.net.*
import java.util.concurrent.Executors
import kotlin.concurrent.thread

@CapacitorPlugin(name = "Lan")
class LanPlugin : Plugin() {
    private var socket: DatagramSocket? = null
    private var lock: WifiManager.MulticastLock? = null
    private val io = Executors.newSingleThreadExecutor()

    @PluginMethod
    fun open(call: PluginCall) {
        socket?.close()
        try {
            val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            if (lock == null) lock = wifi.createMulticastLock("esoccer").apply { acquire() }
            val s = DatagramSocket(null).apply {
                reuseAddress = true
                broadcast = true
                bind(InetSocketAddress(call.getInt("port", 0)!!))
            }
            socket = s
            thread {
                val buf = ByteArray(65507)
                while (!s.isClosed) {
                    try {
                        val p = DatagramPacket(buf, buf.size)
                        s.receive(p)
                        notifyListeners("msg", JSObject()
                            .put("data", String(p.data, 0, p.length))
                            .put("ip", p.address.hostAddress))
                    } catch (_: Exception) {}
                }
            }
            call.resolve()
        } catch (e: Exception) { call.reject(e.message) }
    }

    // An empty ip broadcasts on every interface, which covers both hotspot and router Wi-Fi.
    private fun broadcasts(): List<InetAddress> =
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { it.interfaceAddresses }
            .mapNotNull { it.broadcast } + InetAddress.getByName("255.255.255.255")

    @PluginMethod
    fun send(call: PluginCall) {
        val bytes = call.getString("data", "")!!.toByteArray()
        val ip = call.getString("ip", "")!!
        val port = call.getInt("port", 47777)!!
        io.execute {
            val targets = if (ip.isEmpty()) broadcasts() else listOf(InetAddress.getByName(ip))
            for (t in targets) try { socket?.send(DatagramPacket(bytes, bytes.size, t, port)) } catch (_: Exception) {}
        }
        call.resolve()
    }

    override fun handleOnDestroy() {
        socket?.close()
        lock?.release()
    }
}
