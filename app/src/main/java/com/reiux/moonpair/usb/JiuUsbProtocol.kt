package com.reiux.moonpair.usb

import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import com.reiux.moonpair.bluetooth.PeEqCodec
import kotlin.math.roundToInt

/**
 * Official Moondrop Jiu / CDSP 5-band USB DSP protocol (derived from Lcg5.g / Lcg5.y / Lxg5; in moondrop_apk).
 * Used by: MOONDROP CHU2 DSP, MOONDROP CDSP, MOONDROP JIU, Moondrop Old Fashioned.
 *
 * Transport: 11-byte HID interrupt OUT/IN packets via bulkTransfer (300ms timeout, 3 retries).
 *
 * Frame (11 bytes):
 *   [0] = 0x4B ('K')
 *   [1] = register address:
 *         band i in 0..4 -> gain+freq reg = 0x26 + 2*i, Q reg = 0x27 + 2*i
 *         save regs      -> 0x00
 *   [5] = op: 0x52 ('R') read, 0x57 ('W') write, 0x53 ('S') save to flash
 *
 * Write Gain+Freq (reg = 0x26 + 2*i, op = 'W'):
 *   g10 = round(gainDb * 10)
 *   [7] = g10.toByte()
 *   [8] = if (g10 < 0) 0xFF else 0x00
 *   [9] = freq & 0xFF
 *   [10] = (freq >> 8) & 0xFF
 *
 * Write Q (reg = 0x27 + 2*i, op = 'W'):
 *   q1000 = round(q * 1000)
 *   [7] = q1000 & 0xFF
 *   [8] = (q1000 >> 8) & 0xFF
 */
object JiuUsbProtocol {

    private const val PACKET_LEN = 11
    private const val HEADER: Byte = 0x4B
    private const val OP_READ: Byte = 0x52  // 'R'
    private const val OP_WRITE: Byte = 0x57 // 'W'
    private const val OP_SAVE: Byte = 0x53  // 'S'
    private const val TIMEOUT_MS = 300

    private fun buildFrame(reg: Byte, op: Byte): ByteArray = ByteArray(PACKET_LEN).apply {
        this[0] = HEADER
        this[1] = reg
        this[5] = op
    }

    private fun exchangeWrite(
        conn: UsbDeviceConnection,
        outEp: UsbEndpoint,
        pkt: ByteArray,
        isStillConnected: () -> Boolean = { true },
    ): Boolean {
        var consecutiveErrors = 0
        repeat(3) { attempt ->
            if (!isStillConnected()) return false
            val sent = conn.bulkTransfer(outEp, pkt, PACKET_LEN, TIMEOUT_MS)
            if (sent == PACKET_LEN) return true
            if (sent < 0) {
                consecutiveErrors++
                if (consecutiveErrors >= 2) return false
            } else {
                consecutiveErrors = 0
            }
            if (attempt < 2 && isStillConnected()) sleepQuietly(50L)
        }
        return false
    }

    private fun exchangeRead(
        conn: UsbDeviceConnection,
        inEp: UsbEndpoint,
        outEp: UsbEndpoint,
        reg: Byte,
        isStillConnected: () -> Boolean = { true },
    ): ByteArray? {
        val req = buildFrame(reg, OP_READ)
        val rx = ByteArray(PACKET_LEN)
        var consecutiveErrors = 0
        repeat(20) {
            if (!isStillConnected()) return null
            val sent = conn.bulkTransfer(outEp, req, PACKET_LEN, TIMEOUT_MS)
            if (sent < 0) {
                consecutiveErrors++
                if (consecutiveErrors >= 2) return null
            } else if (sent == PACKET_LEN) {
                if (!isStillConnected()) return null
                val read = conn.bulkTransfer(inEp, rx, PACKET_LEN, TIMEOUT_MS)
                if (read < 0) {
                    consecutiveErrors++
                    if (consecutiveErrors >= 2) return null
                } else {
                    consecutiveErrors = 0
                    if (read == PACKET_LEN && rx[0] == HEADER && rx[1] == reg && rx[5] == OP_READ) {
                        return rx.copyOf()
                    }
                }
            } else {
                consecutiveErrors = 0
            }
            if (!isStillConnected()) return null
            sleepQuietly(30L)
        }
        return null
    }

    internal fun decodeBand(gfRx: ByteArray, qRx: ByteArray): PeEqCodec.Band? {
        if (gfRx.size < PACKET_LEN || qRx.size < 9) return null
        if (gfRx[5] != OP_READ || qRx[5] != OP_READ) return null
        val freq = (((gfRx[10].toInt() and 0xFF) shl 8) or (gfRx[9].toInt() and 0xFF))
            .coerceIn(20, 20000)
        // Official Lcg5.g decodes gain strictly from signed single byte gfRx[7] / 10.0
        val gainDb = (gfRx[7].toInt() / 10f).coerceIn(-12f, 12f)
        val qRaw = ((qRx[8].toInt() and 0xFF) shl 8) or (qRx[7].toInt() and 0xFF)
        val q = (qRaw / 1000f).coerceIn(0.2f, 12f)
        return PeEqCodec.Band(freq = freq, gainDb = gainDb, q = q)
    }

    fun readEqProfile(
        conn: UsbDeviceConnection,
        inEp: UsbEndpoint,
        outEp: UsbEndpoint,
        isStillConnected: () -> Boolean = { true },
    ): PeEqCodec.Profile? {
        val defaultBands = PeEqCodec.defaultPreviewProfile(5).bands
        val bands = ArrayList<PeEqCodec.Band>(5)
        var anyOk = false

        for (i in 0 until 5) {
            if (!isStillConnected()) return null
            val gfReg = (0x26 + i * 2).toByte()
            val qReg = (0x27 + i * 2).toByte()

            val gfRx = exchangeRead(conn, inEp, outEp, gfReg, isStillConnected)
            if (!isStillConnected()) return null
            sleepQuietly(50L)
            if (!isStillConnected()) return null
            val qRx = exchangeRead(conn, inEp, outEp, qReg, isStillConnected)
            if (!isStillConnected()) return null
            sleepQuietly(50L)

            val decoded = if (gfRx != null && qRx != null) decodeBand(gfRx, qRx) else null
            if (decoded != null) {
                anyOk = true
                bands.add(decoded)
            } else {
                bands.add(defaultBands[i])
            }
        }
        return if (anyOk && isStillConnected()) PeEqCodec.Profile(preampDb = 0f, bands = bands) else null
    }

    fun writeEqProfile(
        conn: UsbDeviceConnection,
        outEp: UsbEndpoint,
        profile: PeEqCodec.Profile,
        isStillConnected: () -> Boolean = { true },
    ): Boolean {
        val fitted = PeEqCodec.fitBandCount(profile, 5)
        for (i in 0 until minOf(5, fitted.bands.size)) {
            if (!isStillConnected()) return false
            val band = fitted.bands[i]
            val safeGain = if (band.gainDb.isFinite()) band.gainDb.coerceIn(-12f, 12f) else 0f
            val safeQ = if (band.q.isFinite()) band.q.coerceIn(0.2f, 12f) else 0.707f
            val g10 = (safeGain * 10.0).roundToInt()
            val freq = band.freq.coerceIn(20, 20000)
            val q1000 = (safeQ * 1000.0).roundToInt()

            val gfPkt = buildFrame((0x26 + i * 2).toByte(), OP_WRITE).apply {
                this[7] = (g10 and 0xFF).toByte()
                this[8] = if (g10 < 0) 0xFF.toByte() else 0x00
                this[9] = (freq and 0xFF).toByte()
                this[10] = ((freq ushr 8) and 0xFF).toByte()
            }
            if (!exchangeWrite(conn, outEp, gfPkt, isStillConnected)) return false
            if (!isStillConnected()) return false
            sleepQuietly(100L)

            val qPkt = buildFrame((0x27 + i * 2).toByte(), OP_WRITE).apply {
                this[7] = (q1000 and 0xFF).toByte()
                this[8] = ((q1000 ushr 8) and 0xFF).toByte()
            }
            if (!exchangeWrite(conn, outEp, qPkt, isStillConnected)) return false
            if (!isStillConnected()) return false
            sleepQuietly(100L)
        }
        return isStillConnected()
    }

    fun saveRegistersToFlash(
        conn: UsbDeviceConnection,
        outEp: UsbEndpoint,
        isStillConnected: () -> Boolean = { true },
    ): Boolean {
        val pkt = buildFrame(0x00, OP_SAVE)
        val ok = exchangeWrite(conn, outEp, pkt, isStillConnected)
        if (ok && isStillConnected()) sleepQuietly(80L)
        return ok
    }

    private fun sleepQuietly(ms: Long) {
        try {
            Thread.sleep(ms)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
    }
}
