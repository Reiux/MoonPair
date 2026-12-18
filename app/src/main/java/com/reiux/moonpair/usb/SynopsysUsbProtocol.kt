package com.reiux.moonpair.usb

import android.hardware.usb.UsbDeviceConnection
import com.reiux.moonpair.bluetooth.PeEqCodec
import kotlin.math.roundToInt

/**
 * Official Moondrop Synopsys / Conexant Freeman3 USB HID protocol
 * (derived from FreemanCnxtUsbDevice / CafCmdHelper / CnxtUsbCommand / UsbHelper in moondrop_apk).
 * Used by: MOONDROP ECHO-B, FreeDSP, MAY, DUSK-SP, Starlight, Click (VID 0x35D8, PID 0x1496..0x149C).
 *
 * Transport:
 *   SET_REPORT: controlTransfer(0x21, 0x09, 0x0201, interfaceIndex, msg, msg.size, 1000)
 *   GET_REPORT: controlTransfer(0xA1, 0x01, 0x0101, interfaceIndex, buf, 62, 1000)
 *
 * Packet layout (CnxtUsbCommand.getUSBMessage(reportId=1)):
 *   [0..1] = reportId (u16le, 0x0001)
 *   [2..5] = (num32bWords & 0xFF) | (commandId << 16) | ((reply & 1) << 31)  (u32le)
 *   [6..9] = appModuleId = getCafId("CTRL")                                  (u32le)
 *   [10..] = num32bWords * 4 bytes (u32le words)
 */
object SynopsysUsbProtocol {

    private const val REPORT_ID = 1
    private const val HID_SET_REPORT_VALUE = 0x0201
    private const val HID_GET_REPORT_VALUE = 0x0101
    private const val TIMEOUT_MS = 1000
    private const val RESPONSE_SIZE = 62

    private const val CMD_GET_FW_VERSION = 0x103
    private const val CMD_GET_CUR_SAMPLE_RATE = 0x15A
    private const val CMD_GET_EQ_MODE = 0x15A
    private const val CMD_SWITCH_EQ_MODE = 0x5A
    private const val CMD_GET_EQ_PARAM = 0x1DD
    private const val CMD_SET_EQ_CFG_BYPASS = 0xBB
    private const val CMD_SET_EQ_ENABLE = 0xBC
    private const val CMD_SET_EQ_COEFF = 0xBE
    private const val CMD_SAVE_EQ_FLASH = 0xDC

    private const val PARAM_EQ_MODE_SELECTOR = 0x5AL
    private const val FLASH_SR_INDEX_MIN = 4 // 44100 Hz
    private const val FLASH_SR_INDEX_MAX = 8 // 384000 Hz
    private const val FLASH_BAND_COUNT = 9

    internal val FREQ_SAMPLE_RATE = intArrayOf(
        8000, 16000, 24000, 32000, 44100, 48000, 96000, 192000, 384000, 882000, 176000,
    )

    private val CAF_ID_CTRL: Int = computeCafId('C', 'T', 'R', 'L')

    private fun computeCafId(c0: Char, c1: Char, c2: Char, c3: Char): Int {
        val b0 = (c0.code - 32) shl 8
        val b1 = (c1.code - 32) shl 14
        val b2 = (c2.code - 32) shl 20
        val b3 = (c3.code - 32) shl 26
        return b0 or b1 or b2 or b3
    }

    private fun buildCommandMessage(cmdId: Int, words: LongArray): ByteArray {
        val numWords = words.size
        val out = ByteArray(10 + numWords * 4)
        out[0] = (REPORT_ID and 0xFF).toByte()
        out[1] = ((REPORT_ID ushr 8) and 0xFF).toByte()

        val header = (numWords and 0xFF) or (cmdId shl 16)
        writeInt32LE(out, 2, header)
        writeInt32LE(out, 6, CAF_ID_CTRL)

        for (i in 0 until numWords) {
            writeInt32LE(out, 10 + i * 4, words[i].toInt())
        }
        return out
    }

    private fun executeCommand(
        conn: UsbDeviceConnection,
        hidInterfaceIndex: Int,
        cmdId: Int,
        words: LongArray,
        waitForReply: Boolean = true,
        isStillConnected: () -> Boolean = { true },
    ): ByteArray? {
        if (!isStillConnected()) return null
        val msg = buildCommandMessage(cmdId, words)
        val sent = conn.controlTransfer(
            0x21,
            0x09,
            HID_SET_REPORT_VALUE,
            hidInterfaceIndex,
            msg,
            msg.size,
            TIMEOUT_MS,
        )
        if (sent <= 0) return null

        val rx = ByteArray(RESPONSE_SIZE)
        if (!waitForReply) {
            if (!isStillConnected()) return null
            val read = conn.controlTransfer(
                0xA1,
                0x01,
                HID_GET_REPORT_VALUE,
                hidInterfaceIndex,
                rx,
                rx.size,
                TIMEOUT_MS,
            )
            // Abort immediately on USB stall / I/O error instead of continuing to flash commit.
            if (read < 0 || !isStillConnected()) return null
            if (read >= 10 && isExecuteSuccess(rx, read, cmdId)) {
                return rx.copyOf(read)
            }
            return ByteArray(0)
        }

        val deadline = System.currentTimeMillis() + 1500L
        var ioErrors = 0
        while (System.currentTimeMillis() < deadline) {
            if (!isStillConnected()) return null
            val read = conn.controlTransfer(
                0xA1,
                0x01,
                HID_GET_REPORT_VALUE,
                hidInterfaceIndex,
                rx,
                rx.size,
                TIMEOUT_MS,
            )
            if (read < 0) {
                ioErrors++
                if (ioErrors >= 3) return null
            } else {
                ioErrors = 0
                if (read >= 10 && isExecuteSuccess(rx, read, cmdId)) {
                    return rx.copyOf(read)
                }
            }
            sleepQuietly(15L)
        }
        if (!isStillConnected()) return null
        return null
    }

    private fun isExecuteSuccess(rx: ByteArray, length: Int, expectedCmdId: Int): Boolean {
        if (length < 10 || rx.size < length) return false
        val reportId = (rx[0].toInt() and 0xFF) or ((rx[1].toInt() and 0xFF) shl 8)
        if (reportId != REPORT_ID) return false
        val status = (rx[2].toInt() and 0xFF) or ((rx[3].toInt() and 0xFF) shl 8)
        val signedStatus = if (status >= 0x8000) status - 0x10000 else status
        val replyCmdId = (rx[4].toInt() and 0xFF) or ((rx[5].toInt() and 0x7F) shl 8)
        val replyBit = (rx[5].toInt() and 0x80) ushr 7
        if (replyBit != 1 || signedStatus < 0 || replyCmdId != expectedCmdId) return false
        if (readInt32LE(rx, 6) != CAF_ID_CTRL) return false
        return true
    }

    fun readFirmwareVersion(
        conn: UsbDeviceConnection,
        hidInterfaceIndex: Int,
        isStillConnected: () -> Boolean = { true },
    ): String? {
        val rx = executeCommand(conn, hidInterfaceIndex, CMD_GET_FW_VERSION, LongArray(13), isStillConnected = isStillConnected) ?: return null
        if (rx.size < 26) return null
        val v0 = readInt32LE(rx, 10)
        val v1 = readInt32LE(rx, 14)
        val v2 = readInt32LE(rx, 18)
        val v3 = readInt32LE(rx, 22)
        return "$v0.$v1.$v2.$v3"
    }

    fun readCurrentSampleRate(
        conn: UsbDeviceConnection,
        hidInterfaceIndex: Int,
        isStillConnected: () -> Boolean = { true },
    ): Int {
        val words = LongArray(13).apply { this[0] = 0x3EL }
        val rx = executeCommand(conn, hidInterfaceIndex, CMD_GET_CUR_SAMPLE_RATE, words, isStillConnected = isStillConnected)
        if (rx != null && rx.size >= 18) {
            val idx = readInt32LE(rx, 14)
            if (idx in 4..8) return FREQ_SAMPLE_RATE[idx]
        }
        return 48000
    }

    internal fun buildReadEqModeWords(): LongArray =
        LongArray(13).apply { this[0] = PARAM_EQ_MODE_SELECTOR }

    internal fun buildSwitchEqModeWords(presetIndex: Int): LongArray =
        LongArray(13).apply {
            this[0] = PARAM_EQ_MODE_SELECTOR
            this[1] = presetIndex.coerceIn(0, 7).toLong()
        }

    internal fun buildEnableEqWords(enabled: Boolean = true): LongArray =
        LongArray(13).apply { this[0] = if (enabled) 1L else 0L }

    internal fun buildUnbypassEqWords(): LongArray =
        LongArray(13).apply { this[0] = 0L }

    internal fun buildSaveParamWords(bandIndex1Based: Int, band: PeEqCodec.Band): LongArray {
        val clean = sanitizeBand(band)
        val qQ8 = (clean.q * 256.0).toLong()
        val gQ8 = (clean.gainDb * 256.0).roundToInt().toLong()
        return LongArray(13).apply {
            this[0] = 0L // official FreemanCnxtUsbDevice.saveEQParamsToFlash param record tag
            this[1] = bandIndex1Based.toLong()
            this[2] = clean.freq.toLong()
            this[3] = qQ8
            this[4] = PeEqCodec.freeman3FilterWireCode(clean.filterType).toLong()
            this[5] = gQ8
        }
    }

    internal fun buildSaveCoeffWords(
        sampleRateIndex: Int,
        bandIndex1Based: Int,
        coeff: PeEqCodec.Freeman3BiquadCoeffs,
    ): LongArray = LongArray(13).apply {
        this[0] = sampleRateIndex.toLong() // 4..8 = 44100..384000 Hz
        this[1] = bandIndex1Based.toLong()
        this[2] = coeff.gainShift.toLong()
        this[3] = coeff.b0.toLong()
        this[4] = coeff.b1.toLong()
        this[5] = coeff.b2.toLong()
        this[6] = coeff.a0.toLong()
        this[7] = coeff.a1.toLong()
    }

    internal fun buildSaveCommitWords(): LongArray =
        LongArray(13).apply { this[0] = 0xFFL }

    fun readEqMode(
        conn: UsbDeviceConnection,
        hidInterfaceIndex: Int,
        isStillConnected: () -> Boolean = { true },
    ): Int? {
        val rx = executeCommand(conn, hidInterfaceIndex, CMD_GET_EQ_MODE, buildReadEqModeWords(), isStillConnected = isStillConnected) ?: return null
        if (rx.size < 18) return null
        val mode = readInt32LE(rx, 14)
        return if (mode in 0..7) mode else null
    }

    fun switchEqMode(
        conn: UsbDeviceConnection,
        hidInterfaceIndex: Int,
        presetIndex: Int,
        isStillConnected: () -> Boolean = { true },
    ): Boolean {
        return executeCommand(
            conn,
            hidInterfaceIndex,
            CMD_SWITCH_EQ_MODE,
            buildSwitchEqModeWords(presetIndex),
            isStillConnected = isStillConnected,
        ) != null
    }

    fun commitEqToFlash(
        conn: UsbDeviceConnection,
        hidInterfaceIndex: Int,
        isStillConnected: () -> Boolean = { true },
    ): Boolean = executeCommand(
        conn,
        hidInterfaceIndex,
        CMD_SAVE_EQ_FLASH,
        buildSaveCommitWords(),
        isStillConnected = isStillConnected,
    ) != null

    fun setEqEnabled(
        conn: UsbDeviceConnection,
        hidInterfaceIndex: Int,
        enabled: Boolean,
        isStillConnected: () -> Boolean = { true },
    ): Boolean = executeCommand(
        conn,
        hidInterfaceIndex,
        CMD_SET_EQ_ENABLE,
        buildEnableEqWords(enabled),
        isStillConnected = isStillConnected,
    ) != null

    fun readEqProfileFromFlash(
        conn: UsbDeviceConnection,
        hidInterfaceIndex: Int,
        bandCount: Int = 9,
        isStillConnected: () -> Boolean = { true },
    ): PeEqCodec.Profile? {
        val count = bandCount.coerceIn(1, 9)
        val bands = ArrayList<PeEqCodec.Band>(count)
        for (i in 0 until count) {
            val words = LongArray(13).apply { this[0] = (i + 1).toLong() }
            val rx = executeCommand(conn, hidInterfaceIndex, CMD_GET_EQ_PARAM, words, isStillConnected = isStillConnected) ?: return null
            if (rx.size < 34) return null
            val freq = readInt32LE(rx, 18).coerceIn(20, 20000)
            val q = (readInt32LE(rx, 22) / 256f).coerceIn(0.2f, 12f)
            val filterWire = readInt32LE(rx, 26)
            val rawGain = readInt32LE(rx, 30)
            val signedGain24 = (rawGain shl 8) shr 8
            val gainDb = (signedGain24 / 256f).coerceIn(-12f, 18f)
            bands.add(
                PeEqCodec.Band(
                    freq = freq,
                    gainDb = gainDb,
                    q = q,
                    filterType = PeEqCodec.filterTypeFromFreeman3Wire(filterWire),
                ),
            )
        }
        return PeEqCodec.Profile(preampDb = 0f, bands = bands)
    }

    private fun sanitizeBand(band: PeEqCodec.Band): PeEqCodec.Band = band.copy(
        freq = band.freq.coerceIn(20, 20000),
        gainDb = if (band.gainDb.isFinite()) band.gainDb.coerceIn(-12f, 18f) else 0f,
        q = if (band.q.isFinite()) band.q.coerceIn(0.2f, 12f) else 0.707f,
    )

    fun writeEqLive(
        conn: UsbDeviceConnection,
        hidInterfaceIndex: Int,
        profile: PeEqCodec.Profile,
        bandCount: Int = 9,
        isStillConnected: () -> Boolean = { true },
    ): Boolean {
        // Match Freeman3 live write sequence: enable EQ (0xBC=1), clear CFG bypass (0xBB=0),
        // then write live biquad coefficients (0xBE) for all 9 DSP slots (padding unused slots flat).
        if (!isStillConnected()) return false
        if (executeCommand(conn, hidInterfaceIndex, CMD_SET_EQ_ENABLE, buildEnableEqWords(true), isStillConnected = isStillConnected) == null) {
            return false
        }
        if (executeCommand(conn, hidInterfaceIndex, CMD_SET_EQ_CFG_BYPASS, buildUnbypassEqWords(), isStillConnected = isStillConnected) == null) {
            return false
        }

        val activeCount = bandCount.coerceIn(1, FLASH_BAND_COUNT)
        val fitted = PeEqCodec.fitBandCount(profile, activeCount)
        val paddedBands = ArrayList<PeEqCodec.Band>(FLASH_BAND_COUNT).apply {
            addAll(fitted.bands.take(activeCount))
            while (size < FLASH_BAND_COUNT) {
                add(PeEqCodec.Band(freq = 1000, gainDb = 0f, q = 1.0f))
            }
        }
        val sampleRate = readCurrentSampleRate(conn, hidInterfaceIndex, isStillConnected).toDouble()
        for (i in paddedBands.indices) {
            val band = sanitizeBand(paddedBands[i])
            val coeff = PeEqCodec.encodeFreeman3Biquad(band, sampleRate)
            val words = LongArray(13).apply {
                this[0] = 0L
                this[1] = (i + 5).toLong() // shiftEQBandForFreeman3 = band + 5
                this[2] = coeff.gainShift.toLong()
                this[3] = coeff.b0.toLong()
                this[4] = coeff.b1.toLong()
                this[5] = coeff.b2.toLong()
                this[6] = coeff.a0.toLong()
                this[7] = coeff.a1.toLong()
            }
            if (executeCommand(conn, hidInterfaceIndex, CMD_SET_EQ_COEFF, words, isStillConnected = isStillConnected) == null) {
                return false
            }
        }
        return isStillConnected()
    }

    fun saveEqToFlash(
        conn: UsbDeviceConnection,
        hidInterfaceIndex: Int,
        profile: PeEqCodec.Profile,
        bandCount: Int = 9,
        isStillConnected: () -> Boolean = { true },
    ): Boolean {
        val activeCount = bandCount.coerceIn(1, FLASH_BAND_COUNT)
        val fitted = PeEqCodec.fitBandCount(profile, activeCount)
        // Always write all 9 flash slots so unused bands (e.g. 6..9 on 5-band models) are cleared
        // to unity and the firmware observes the expected final record at band == 9, srIdx == 8.
        val paddedBands = ArrayList<PeEqCodec.Band>(FLASH_BAND_COUNT).apply {
            addAll(fitted.bands.take(activeCount))
            while (size < FLASH_BAND_COUNT) {
                add(PeEqCodec.Band(freq = 1000, gainDb = 0f, q = 1.0f))
            }
        }

        // 1. Write user EQ parameters for all 9 bands (words[0] = 0L)
        for (i in paddedBands.indices) {
            val words = buildSaveParamWords(bandIndex1Based = i + 1, band = paddedBands[i])
            if (executeCommand(conn, hidInterfaceIndex, CMD_SAVE_EQ_FLASH, words, isStillConnected = isStillConnected) == null) return false
        }

        // 2. Write computed biquad coefficients across all 5 Freeman3 sample rates (4..8: 44.1..384 kHz)
        for (i in paddedBands.indices) {
            val band = sanitizeBand(paddedBands[i])
            for (srIdx in FLASH_SR_INDEX_MIN..FLASH_SR_INDEX_MAX) {
                val sampleRate = FREQ_SAMPLE_RATE[srIdx].toDouble()
                val coeff = PeEqCodec.encodeFreeman3Biquad(band, sampleRate)
                val words = buildSaveCoeffWords(srIdx, i + 1, coeff)
                val isLastCoeff = (i == paddedBands.lastIndex && srIdx == FLASH_SR_INDEX_MAX)
                if (executeCommand(conn, hidInterfaceIndex, CMD_SAVE_EQ_FLASH, words, waitForReply = isLastCoeff, isStillConnected = isStillConnected) == null) {
                    return false
                }
            }
        }

        // 3. Commit flash write (words[0] = 0xFFL)
        return commitEqToFlash(conn, hidInterfaceIndex, isStillConnected)
    }

    private fun writeInt32LE(buf: ByteArray, offset: Int, v: Int) {
        buf[offset] = (v and 0xFF).toByte()
        buf[offset + 1] = ((v ushr 8) and 0xFF).toByte()
        buf[offset + 2] = ((v ushr 16) and 0xFF).toByte()
        buf[offset + 3] = ((v ushr 24) and 0xFF).toByte()
    }

    private fun readInt32LE(buf: ByteArray, offset: Int): Int =
        (buf[offset].toInt() and 0xFF) or
            ((buf[offset + 1].toInt() and 0xFF) shl 8) or
            ((buf[offset + 2].toInt() and 0xFF) shl 16) or
            ((buf[offset + 3].toInt() and 0xFF) shl 24)

    private fun sleepQuietly(ms: Long) {
        try {
            Thread.sleep(ms)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
    }
}
