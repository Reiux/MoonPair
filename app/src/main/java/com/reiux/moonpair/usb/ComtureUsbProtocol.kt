package com.reiux.moonpair.usb

import android.hardware.usb.UsbDeviceConnection

/**
 * Comture USB-C DAC protocol derived from the official Moondrop app (Lz21; / Lu46; / Lvh5;).
 * Used by: MOONDROP DAWN PRO, DAWN 4.4, DAWN 3.5, Moonriver2 Ti.
 *
 * Transport (7-byte Vendor controlTransfer):
 *   Write: requestType=0x43, request=0xA0, value=0x0000, index=0x09A0, len=7, timeout=100ms
 *   Read:  Write query -> sleep 100ms -> requestType=0xC3, request=0xA1, value=0x0000, index=0x09A0, len=7
 *
 * Commands:
 *   [C0, A5, 01, filter0to4, 00, 00, 00]  -> Set DAC Filter (0=FAST-LL .. 4=NON-OS)
 *   [C0, A5, 02, gain0or1,   00, 00, 00]  -> Set Gain Level (0=Low, 1=High)
 *   [C0, A5, 04, rawVol,     00, 00, 00]  -> Set Volume (vol==0 -> 0xFF else 100-vol)
 *   [C0, A5, 06, led0to2,    00, 00, 00]  -> Set LED State (0=On, 1=Off/Auto-On, 2=Off)
 *   [C0, A5, A3, 00, 00, 00, 00]          -> Query Status: rx[3]=filter, rx[4]=gain, rx[5]=led
 *   [C0, A5, A2, 00, 00, 00, 00]          -> Query Volume: rx[4]=rawVol (0xFF->0 else 100-rawVol)
 */
object ComtureUsbProtocol {

    private const val REQ_TYPE_OUT = 0x43
    private const val REQ_OUT = 0xA0
    private const val REQ_TYPE_IN = 0xC3
    private const val REQ_IN = 0xA1
    private const val VALUE = 0x0000
    private const val INDEX = 0x09A0
    private const val FRAME_LEN = 7
    private const val TIMEOUT_MS = 100

    private const val HEADER_0: Byte = 0xC0.toByte()
    private const val HEADER_1: Byte = 0xA5.toByte()

    private const val CMD_SET_FILTER: Byte = 0x01
    private const val CMD_SET_GAIN: Byte = 0x02
    private const val CMD_SET_VOLUME: Byte = 0x04
    private const val CMD_SET_LED: Byte = 0x06
    private const val CMD_GET_VOLUME: Byte = 0xA2.toByte()
    private const val CMD_GET_STATUS: Byte = 0xA3.toByte()

    data class Status(
        val filterWire1To5: Int?,
        val gainLow0High1: Int?,
        val ledMode0To2: Int?,
    )

    private fun buildFrame(cmd: Byte, arg: Byte = 0): ByteArray = byteArrayOf(
        HEADER_0, HEADER_1, cmd, arg, 0x00, 0x00, 0x00,
    )

    private fun send(
        conn: UsbDeviceConnection,
        frame: ByteArray,
        isStillConnected: () -> Boolean = { true },
    ): Boolean {
        if (!isStillConnected()) return false
        val sent = conn.controlTransfer(REQ_TYPE_OUT, REQ_OUT, VALUE, INDEX, frame, FRAME_LEN, TIMEOUT_MS)
        return sent == FRAME_LEN
    }

    private fun query(
        conn: UsbDeviceConnection,
        queryCmd: Byte,
        isStillConnected: () -> Boolean = { true },
    ): ByteArray? {
        if (!isStillConnected()) return null
        val req = buildFrame(queryCmd)
        if (!send(conn, req, isStillConnected)) return null
        if (!isStillConnected()) return null
        try {
            Thread.sleep(100L)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
            return null
        }
        if (!isStillConnected()) return null
        val rx = ByteArray(FRAME_LEN)
        val received = conn.controlTransfer(REQ_TYPE_IN, REQ_IN, VALUE, INDEX, rx, FRAME_LEN, TIMEOUT_MS)
        if (received != FRAME_LEN) return null
        return rx
    }

    internal fun parseStatusFrame(rx: ByteArray): Status? {
        if (rx.size < 6) return null
        val filter0To4 = rx[3].toInt() and 0xFF
        val gain = rx[4].toInt() and 0xFF
        val led = rx[5].toInt() and 0xFF
        val status = Status(
            filterWire1To5 = if (filter0To4 in 0..4) filter0To4 + 1 else null,
            gainLow0High1 = if (gain in 0..1) gain else null,
            ledMode0To2 = if (led in 0..2) led else null,
        )
        return if (status.filterWire1To5 != null || status.gainLow0High1 != null || status.ledMode0To2 != null) {
            status
        } else {
            null
        }
    }

    fun readStatus(
        conn: UsbDeviceConnection,
        isStillConnected: () -> Boolean = { true },
    ): Status? {
        val rx = query(conn, CMD_GET_STATUS, isStillConnected) ?: return null
        return parseStatusFrame(rx)
    }

    fun readVolume(
        conn: UsbDeviceConnection,
        isStillConnected: () -> Boolean = { true },
    ): Int? {
        val rx = query(conn, CMD_GET_VOLUME, isStillConnected) ?: return null
        val raw = rx[4].toInt() and 0xFF
        if (raw != 0xFF && raw !in 0..100) return null
        return if (raw == 0xFF) 0 else (100 - raw)
    }

    fun setFilter(
        conn: UsbDeviceConnection,
        filterWire1To5: Int,
        isStillConnected: () -> Boolean = { true },
    ): Boolean {
        val wire0To4 = (filterWire1To5 - 1).coerceIn(0, 4)
        return send(conn, buildFrame(CMD_SET_FILTER, wire0To4.toByte()), isStillConnected)
    }

    fun setGain(
        conn: UsbDeviceConnection,
        gainLow0High1: Int,
        isStillConnected: () -> Boolean = { true },
    ): Boolean {
        val clamped = gainLow0High1.coerceIn(0, 1)
        return send(conn, buildFrame(CMD_SET_GAIN, clamped.toByte()), isStillConnected)
    }

    fun setLedMode(
        conn: UsbDeviceConnection,
        ledMode0To2: Int,
        isStillConnected: () -> Boolean = { true },
    ): Boolean {
        val clamped = ledMode0To2.coerceIn(0, 2)
        return send(conn, buildFrame(CMD_SET_LED, clamped.toByte()), isStillConnected)
    }

    fun setVolume(
        conn: UsbDeviceConnection,
        volume0To100: Int,
        isStillConnected: () -> Boolean = { true },
    ): Boolean {
        val clamped = volume0To100.coerceIn(0, 100)
        val wire = if (clamped == 0) 0xFF else (100 - clamped)
        return send(conn, buildFrame(CMD_SET_VOLUME, wire.toByte()), isStillConnected)
    }
}
