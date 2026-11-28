package com.reiux.moonpair.usb

import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import com.reiux.moonpair.bluetooth.PeEqCodec
import kotlin.math.roundToInt

/**
 * Official Moondrop SPV USB HID protocol (derived from Lzv4; / Lcg5; / Lvh5; / Lo07; in moondrop_apk).
 * Used by: DAWN PRO 2, MOONRIVER 3, FreeDSP Pro, FreeDSP Mini, Rays, Marigold,
 * Position, DHA15, BLUE ROSE, ddHiFi DSP IEM - Memory, E.S.combo.
 *
 * Frame (64-byte HID report):
 *   [0] = 0x4B ('K', Report ID)
 *   [1] = 0x01 (write) / 0x80 (read)
 *   [2] = command byte
 *   [3] = payload length (0..60)
 *   [4..] = payload
 *
 * Supports all 3 official transports:
 *   - HID_INTERRUPT: interrupt OUT/IN endpoints via bulkTransfer
 *   - HID_CONTROL:   SET_REPORT (0x21/0x09/0x024B) & GET_REPORT (0xA1/0x01/0x014B)
 *   - VENDOR_EP0:    controlTransfer OUT (0x40/0x51) & IN (0xC0/0x52) (MD-QT-072 0x35D8:0x012F)
 */
object SpvUsbProtocol {

    enum class Transport {
        HID_INTERRUPT,
        HID_CONTROL,
        VENDOR_EP0,
    }

    /**
     * Wire format for SPV / JieliUSB PEQ writes (CMD 0x09), verified against
     * official Moondrop Link (Lcg5.B) and hub.moondroplab.com (Es / EW / ch):
     *   - STANDARD_BIQUAD:            [4..7]=hdr, [8..27]=Q2.30 biquad, [28..34]=params, [36]=0x07 + CMD 0x0A
     *   - COMPACT_OMIT_COEFF:         [4..7]=hdr, [8..14]=params (len=11, GM01 Pro / Gaming Maestro)
     *   - LONG_ZERO_BIQUAD_COMMIT_60: [4..7]=hdr, [8..27]=0, [28..34]=params (len=31) + CMD 0x60 (Echo-BP)
     */
    enum class PeqWriteMode {
        STANDARD_BIQUAD,
        COMPACT_OMIT_COEFF,
        LONG_ZERO_BIQUAD_COMMIT_60,
    }

    class Session(
        val connection: UsbDeviceConnection,
        val transport: Transport,
        val hidInterfaceId: Int,
        val inEndpoint: UsbEndpoint?,
        val outEndpoint: UsbEndpoint?,
        val isStillConnected: () -> Boolean = { true },
    )

    private const val PACKET_SIZE = 64
    private const val REPORT_ID: Byte = 0x4B
    private const val DIR_WRITE: Byte = 0x01
    private const val DIR_READ: Byte = 0x80.toByte()

    private const val CMD_SAVE_PEQ_FLASH: Byte = 0x01
    private const val CMD_ADC_MIC_GAIN: Byte = 0x02
    private const val CMD_DAC_GAIN: Byte = 0x03
    private const val CMD_SAVE_DAC_ADC_FLASH: Byte = 0x04
    private const val CMD_RESET_EQ: Byte = 0x05
    private const val CMD_PEQ_BAND: Byte = 0x09
    private const val CMD_UPDATE_EQ_REG: Byte = 0x0A
    private const val CMD_FW_VERSION: Byte = 0x0C
    private const val CMD_EQ_PRESET: Byte = 0x0F
    private const val CMD_CS43131_FILTER: Byte = 0x11
    private const val CMD_FACTORY_RESET: Byte = 0x17
    private const val CMD_DAC_LED: Byte = 0x18
    private const val CMD_CS43131_WORK_MODE: Byte = 0x1D
    private const val CMD_PRE_GAIN: Byte = 0x23
    private const val CMD_PRESET_GAIN: Byte = 0x26
    private const val CMD_EQ_POST_GAIN: Byte = 0x37
    private const val CMD_EQ_POST_GAIN_SWITCH: Byte = 0x38
    private const val CMD_EQ_COMMIT_WEB: Byte = 0x60

    private fun buildFrame(dir: Byte, cmd: Byte, payload: ByteArray = ByteArray(0)): ByteArray {
        val len = payload.size.coerceAtMost(PACKET_SIZE - 4)
        return ByteArray(PACKET_SIZE).apply {
            this[0] = REPORT_ID
            this[1] = dir
            this[2] = cmd
            this[3] = len.toByte()
            if (len > 0) payload.copyInto(this, destinationOffset = 4, startIndex = 0, endIndex = len)
        }
    }

    private fun sendRaw(session: Session, frame: ByteArray): Boolean {
        if (!session.isStillConnected()) return false
        val packet = if (frame.size == PACKET_SIZE) frame else frame.copyOf(PACKET_SIZE)
        return when (session.transport) {
            Transport.HID_INTERRUPT -> {
                val ep = session.outEndpoint ?: return false
                repeat(3) { attempt ->
                    if (!session.isStillConnected()) return false
                    val sent = session.connection.bulkTransfer(ep, packet, PACKET_SIZE, 1000)
                    if (sent == PACKET_SIZE) return true
                    if (attempt < 2) sleepQuietly(50L)
                }
                false
            }
            Transport.HID_CONTROL -> {
                val res = session.connection.controlTransfer(
                    0x21,
                    0x09,
                    0x024B,
                    session.hidInterfaceId,
                    packet,
                    PACKET_SIZE,
                    1000,
                )
                res == PACKET_SIZE
            }
            Transport.VENDOR_EP0 -> {
                val res = session.connection.controlTransfer(
                    0x40,
                    0x51,
                    0x0000,
                    0x0000,
                    packet,
                    PACKET_SIZE,
                    1000,
                )
                res == PACKET_SIZE
            }
        }
    }

    private fun exchange(session: Session, request: ByteArray, expectedCmd: Byte): ByteArray? {
        if (!session.isStillConnected() || !sendRaw(session, request)) return null
        return when (session.transport) {
            Transport.HID_INTERRUPT -> {
                val ep = session.inEndpoint ?: return null
                val buf = ByteArray(PACKET_SIZE)
                var ioErrors = 0
                repeat(4) {
                    if (!session.isStillConnected()) return null
                    val read = session.connection.bulkTransfer(ep, buf, PACKET_SIZE, 1000)
                    if (read < 0) {
                        ioErrors++
                        if (ioErrors >= 2) return null
                    } else {
                        ioErrors = 0
                        if (read >= 4 && buf[0] == REPORT_ID && buf[1] == DIR_READ && buf[2] == expectedCmd) {
                            return buf.copyOf(read)
                        }
                    }
                }
                null
            }
            Transport.HID_CONTROL -> {
                val deadline = System.currentTimeMillis() + 1800L
                val buf = ByteArray(PACKET_SIZE)
                var ioErrors = 0
                while (System.currentTimeMillis() < deadline) {
                    if (!session.isStillConnected()) return null
                    sleepQuietly(30L)
                    if (!session.isStillConnected()) return null
                    val read = session.connection.controlTransfer(
                        0xA1,
                        0x01,
                        0x014B,
                        session.hidInterfaceId,
                        buf,
                        PACKET_SIZE,
                        1000,
                    )
                    if (read < 0) {
                        ioErrors++
                        if (ioErrors >= 3) return null
                    } else {
                        ioErrors = 0
                        if (read >= 4 && buf[0] == REPORT_ID && buf[1] == DIR_READ && buf[2] == expectedCmd) {
                            return buf.copyOf(read)
                        }
                    }
                }
                null
            }
            Transport.VENDOR_EP0 -> {
                val deadline = System.currentTimeMillis() + 1800L
                val buf = ByteArray(PACKET_SIZE)
                var ioErrors = 0
                while (System.currentTimeMillis() < deadline) {
                    if (!session.isStillConnected()) return null
                    sleepQuietly(30L)
                    if (!session.isStillConnected()) return null
                    val read = session.connection.controlTransfer(
                        0xC0,
                        0x52,
                        0x0000,
                        0x0000,
                        buf,
                        PACKET_SIZE,
                        1000,
                    )
                    if (read < 0) {
                        ioErrors++
                        if (ioErrors >= 3) return null
                    } else {
                        ioErrors = 0
                        if (read >= 4 && buf[0] == REPORT_ID && buf[1] == DIR_READ && buf[2] == expectedCmd) {
                            return buf.copyOf(read)
                        }
                    }
                }
                null
            }
        }
    }

    private fun extractPayload(rx: ByteArray?, cmd: Byte): ByteArray? {
        if (rx == null || rx.size < 4) return null
        val declaredLen = rx[3].toInt() and 0xFF
        val available = (rx.size - 4).coerceAtLeast(0)
        if (declaredLen > available) return null
        if (declaredLen in 1..available) {
            return rx.copyOfRange(4, 4 + declaredLen)
        }
        // Official Moondrop quirk (Lzv4.u): some SPV firmwares return len=0 for 0x0F / 0x26
        // even though byte[4] holds the single value byte, or put payload bytes after header.
        if (declaredLen == 0 && available > 0) {
            if (cmd == CMD_EQ_PRESET || cmd == CMD_PRESET_GAIN) {
                return byteArrayOf(rx[4])
            }
            if (rx.drop(4).any { it != 0.toByte() }) {
                return rx.copyOfRange(4, rx.size)
            }
        }
        return ByteArray(0)
    }

    private fun readCmd(session: Session, cmd: Byte, reqPayload: ByteArray = ByteArray(0)): ByteArray? {
        val req = buildFrame(DIR_READ, cmd, reqPayload)
        val rx = exchange(session, req, cmd) ?: return null
        return extractPayload(rx, cmd)
    }

    private fun writeCmd(session: Session, cmd: Byte, payload: ByteArray = ByteArray(0), delayMs: Long = 30L): Boolean {
        val req = buildFrame(DIR_WRITE, cmd, payload)
        val ok = sendRaw(session, req)
        if (ok && delayMs > 0L) sleepQuietly(delayMs)
        return ok
    }

    private fun readQ88(bytes: ByteArray, offset: Int): Float? {
        if (offset + 1 >= bytes.size) return null
        val raw = (bytes[offset].toInt() and 0xFF) or ((bytes[offset + 1].toInt() and 0xFF) shl 8)
        val signed = if (raw >= 0x8000) raw - 0x10000 else raw
        return signed / 256f
    }

    private fun writeQ88(db: Double): ByteArray {
        val safeDb = if (db.isFinite()) db else 0.0
        val q88 = (safeDb * 256.0).roundToInt().coerceIn(-32768, 32767)
        return byteArrayOf((q88 and 0xFF).toByte(), ((q88 ushr 8) and 0xFF).toByte())
    }

    fun readFirmwareVersion(session: Session): String? {
        val payload = readCmd(session, CMD_FW_VERSION) ?: return null
        if (payload.isEmpty()) return null
        val end = payload.indexOfFirst { it == 0.toByte() }.let { if (it < 0) payload.size else it }
        val ver = String(payload, 0, end, Charsets.US_ASCII)
            .filter { it.isLetterOrDigit() || it == '.' || it == '-' || it == '_' }
            .trim()
        return ver.ifEmpty { null }
    }

    fun readCs43131Filter(session: Session): Int? {
        val payload = readCmd(session, CMD_CS43131_FILTER) ?: return null
        val v = payload.firstOrNull()?.toInt()?.and(0xFF) ?: return null
        return if (v in 1..5) v else null
    }

    fun setCs43131Filter(session: Session, filter1To5: Int): Boolean {
        val clamped = filter1To5.coerceIn(1, 5)
        return writeCmd(session, CMD_CS43131_FILTER, byteArrayOf(clamped.toByte()))
    }

    fun readCs43131WorkMode(session: Session): Int? {
        val payload = readCmd(session, CMD_CS43131_WORK_MODE) ?: return null
        val v = payload.firstOrNull()?.toInt()?.and(0xFF) ?: return null
        return if (v in 0..1) v else null
    }

    fun setCs43131WorkMode(session: Session, mode0ClassH1ClassAB: Int): Boolean {
        val clamped = mode0ClassH1ClassAB.coerceIn(0, 1)
        return writeCmd(session, CMD_CS43131_WORK_MODE, byteArrayOf(clamped.toByte()))
    }

    fun readDacLedEnabled(session: Session): Boolean? {
        val payload = readCmd(session, CMD_DAC_LED) ?: return null
        val v = payload.firstOrNull()?.toInt()?.and(0xFF) ?: return null
        return v != 0
    }

    fun setDacLedEnabled(session: Session, enabled: Boolean): Boolean {
        return writeCmd(session, CMD_DAC_LED, byteArrayOf(if (enabled) 0x01 else 0x00))
    }

    fun readPresetGain(session: Session): Int? {
        val payload = readCmd(session, CMD_PRESET_GAIN) ?: return null
        val v = payload.firstOrNull()?.toInt()?.and(0xFF) ?: return null
        return if (v in 0..2) v else null
    }

    fun setPresetGain(session: Session, index0Low1Mid2High: Int): Boolean {
        val clamped = index0Low1Mid2High.coerceIn(0, 2)
        return writeCmd(session, CMD_PRESET_GAIN, byteArrayOf(clamped.toByte()))
    }

    fun readMicGainDb(session: Session): Float? {
        val payload = readCmd(session, CMD_ADC_MIC_GAIN) ?: return null
        return readQ88(payload, 0)?.coerceIn(-12f, 12f)
    }

    fun setMicGainDb(session: Session, gainDb: Float): Boolean {
        val clamped = if (gainDb.isFinite()) gainDb.coerceIn(-12f, 12f) else 0f
        val ok = writeCmd(session, CMD_ADC_MIC_GAIN, writeQ88(clamped.toDouble()), delayMs = 30L)
        if (!ok) return false
        return saveDacAdcToFlash(session)
    }

    fun readDacGainDb(session: Session): Float? {
        val payload = readCmd(session, CMD_DAC_GAIN) ?: return null
        return readQ88(payload, 0)?.coerceIn(-12f, 12f)
    }

    fun setDacGainDb(session: Session, gainDb: Float): Boolean {
        val clamped = if (gainDb.isFinite()) gainDb.coerceIn(-12f, 12f) else 0f
        val ok = writeCmd(session, CMD_DAC_GAIN, writeQ88(clamped.toDouble()), delayMs = 100L)
        if (!ok) return false
        return saveDacAdcToFlash(session)
    }

    fun saveDacAdcToFlash(session: Session): Boolean {
        return writeCmd(session, CMD_SAVE_DAC_ADC_FLASH, ByteArray(0), delayMs = 100L)
    }

    fun readPreGainDb(session: Session): Float? {
        val payload = readCmd(session, CMD_PRE_GAIN) ?: return null
        return readQ88(payload, 0)?.coerceIn(-12f, 12f)
    }

    fun setPreGainDb(session: Session, preGainDb: Float, saveToFlash: Boolean = true): Boolean {
        val clamped = if (preGainDb.isFinite()) preGainDb.coerceIn(-12f, 12f) else 0f
        val ok = writeCmd(session, CMD_PRE_GAIN, writeQ88(clamped.toDouble()), delayMs = 100L)
        return if (saveToFlash) ok && saveDacAdcToFlash(session) else ok
    }

    fun readEqPostGainDb(session: Session): Float? {
        val payload = readCmd(session, CMD_EQ_POST_GAIN) ?: return null
        val raw = payload.firstOrNull()?.toInt()?.and(0xFF) ?: return null
        return if (raw in 0..150) raw / 10f else null
    }

    fun setEqPostGainDb(session: Session, db: Float): Boolean {
        val safeDb = if (db.isFinite()) db.coerceIn(0f, 15f) else 0f
        val tenths = (safeDb * 10f).roundToInt().coerceIn(0, 150)
        return writeCmd(session, CMD_EQ_POST_GAIN, byteArrayOf(tenths.toByte()), delayMs = 40L)
    }

    fun readEqPostGainEnabled(session: Session): Boolean? {
        val payload = readCmd(session, CMD_EQ_POST_GAIN_SWITCH) ?: return null
        val raw = payload.firstOrNull()?.toInt()?.and(0xFF) ?: return null
        return if (raw in 0..1) raw == 1 else null
    }

    fun setEqPostGainEnabled(session: Session, enabled: Boolean): Boolean {
        return writeCmd(session, CMD_EQ_POST_GAIN_SWITCH, byteArrayOf(if (enabled) 1 else 0), delayMs = 40L)
    }

    fun readSelectedEqPreset(session: Session): Int? {
        val payload = readCmd(session, CMD_EQ_PRESET) ?: return null
        val raw = payload.firstOrNull()?.toInt()?.and(0xFF) ?: return null
        return if (raw in 0..7) raw else null
    }

    fun selectEqPreset(session: Session, presetIndex: Int, saveToFlash: Boolean = true): Boolean {
        val clamped = presetIndex.coerceIn(0, 7)
        val ok = writeCmd(session, CMD_EQ_PRESET, byteArrayOf(clamped.toByte()), delayMs = 30L)
        return if (saveToFlash) ok && savePeqToFlash(session) else ok
    }

    /**
     * Reads all [bandCount] PEQ bands directly from the SPV device (matching Lcg5.l & Lzv4.E).
     * Tries legacy 2-byte query [0x00, band] first, then falls back to 4-byte [0x00, band, 0x00, 0x00].
     * Decodes SPV field order: freq (u16le), q (Q8.8 s16le), gain (Q8.8 s16le), filterType (1..5).
     */
    fun readPeqProfile(
        session: Session,
        bandCount: Int = 8,
        supportsPreGain: Boolean = true,
    ): PeEqCodec.Profile? {
        val count = bandCount.coerceIn(1, 32)
        val defaultBands = PeEqCodec.defaultPreviewProfile(count).bands
        val bands = ArrayList<PeEqCodec.Band>(count)
        var anyDecoded = false
        for (i in 0 until count) {
            if (!session.isStillConnected()) return null
            val band = readSinglePeqBand(session, i)
            if (!session.isStillConnected()) return null
            if (band != null) {
                anyDecoded = true
                bands.add(band)
            } else {
                val fallbackFreq = defaultBands.getOrNull(i)?.freq ?: 1000
                bands.add(PeEqCodec.Band(freq = fallbackFreq, gainDb = 0f, q = 0.707f))
            }
            if (i < count - 1) sleepQuietly(20L)
        }
        if (!anyDecoded || !session.isStillConnected()) return null
        val preGain = if (supportsPreGain) readPreGainDb(session) ?: 0f else 0f
        if (!session.isStillConnected()) return null
        return PeEqCodec.Profile(preampDb = preGain, bands = bands)
    }

    private fun readSinglePeqBand(session: Session, bandIdx: Int): PeEqCodec.Band? {
        if (!session.isStillConnected()) return null
        val shortReq = buildFrame(DIR_READ, CMD_PEQ_BAND, byteArrayOf(0x00, bandIdx.toByte()))
        val rx1 = exchange(session, shortReq, CMD_PEQ_BAND)
        decodePeqBandPacket(rx1, bandIdx)?.let { return it }

        if (!session.isStillConnected()) return null
        val fullReq = buildFrame(DIR_READ, CMD_PEQ_BAND, byteArrayOf(0x00, bandIdx.toByte(), 0x00, 0x00))
        val rx2 = exchange(session, fullReq, CMD_PEQ_BAND)
        return decodePeqBandPacket(rx2, bandIdx)
    }

    private fun decodePeqBandPacket(rx: ByteArray?, expectedBandIdx: Int): PeEqCodec.Band? {
        if (rx == null || rx.size < 15) return null
        if ((rx[5].toInt() and 0xFF) != expectedBandIdx) return null
        val declaredLen = rx[3].toInt() and 0xFF
        // Official Lzv4.v preference: only try full-format (offset 28) when declared length covers
        // offset 28..34 (len >= 31) or is omitted (0), preventing trailing buffer garbage reads
        // on COMPACT_OMIT_COEFF devices (GM01 Pro / Gaming Maestro, valid payload is 11 bytes at offset 8).
        if (declaredLen == 0 || declaredLen >= 31) {
            decodePeqAtOffset(rx, 28)?.let { return it }
        }
        return decodePeqAtOffset(rx, 8)
    }

    private fun decodePeqAtOffset(rx: ByteArray, offset: Int): PeEqCodec.Band? {
        if (rx.size <= offset + 6) return null
        val freq = (rx[offset].toInt() and 0xFF) or ((rx[offset + 1].toInt() and 0xFF) shl 8)
        val q = readQ88(rx, offset + 2) ?: return null
        val gain = readQ88(rx, offset + 4) ?: return null
        val filterWire = rx[offset + 6].toInt() and 0xFF
        if (freq !in 20..20000 || q <= 0f || q > 30f || gain < -24f || gain > 24f || filterWire !in 1..5) {
            return null
        }
        return PeEqCodec.Band(
            freq = freq,
            gainDb = gain.coerceIn(-12f, 12f),
            q = q.coerceIn(0.2f, 12f),
            filterType = PeEqCodec.filterTypeFromSpvWire(filterWire),
        )
    }

    internal fun buildPeqBandWriteFrame(
        bandIdx: Int,
        rawBand: PeEqCodec.Band,
        writeMode: PeqWriteMode = PeqWriteMode.STANDARD_BIQUAD,
    ): ByteArray {
        val freq = rawBand.freq.coerceIn(20, 20000)
        val safeQ = if (rawBand.q.isFinite()) rawBand.q.coerceIn(0.2f, 12f) else 0.707f
        val safeGain = if (rawBand.gainDb.isFinite()) rawBand.gainDb.coerceIn(-12f, 12f) else 0f
        val band = rawBand.copy(freq = freq, gainDb = safeGain, q = safeQ)
        val qBytes = writeQ88(safeQ.toDouble())
        val gainBytes = writeQ88(safeGain.toDouble())
        val filterWire = PeEqCodec.walkPlayFilterWireCode(band.filterType)

        val pkt = ByteArray(PACKET_SIZE)
        pkt[0] = REPORT_ID
        pkt[1] = DIR_WRITE
        pkt[2] = CMD_PEQ_BAND
        pkt[4] = 0x00
        pkt[5] = (bandIdx and 0xFF).toByte()
        pkt[6] = 0x00
        pkt[7] = 0x00

        when (writeMode) {
            PeqWriteMode.STANDARD_BIQUAD -> {
                pkt[3] = 33.toByte() // bytes [4..36] = 33 bytes
                val biquad = PeEqCodec.encodeSpvBiquad(band)
                biquad.copyInto(pkt, destinationOffset = 8)
                pkt[28] = (freq and 0xFF).toByte()
                pkt[29] = ((freq ushr 8) and 0xFF).toByte()
                pkt[30] = qBytes[0]
                pkt[31] = qBytes[1]
                pkt[32] = gainBytes[0]
                pkt[33] = gainBytes[1]
                pkt[34] = filterWire.toByte()
                pkt[35] = 0x00
                pkt[36] = 0x07
            }
            PeqWriteMode.COMPACT_OMIT_COEFF -> {
                pkt[3] = 11.toByte() // bytes [4..14] = 11 bytes (EW peqPayloadOffset=0)
                pkt[8] = (freq and 0xFF).toByte()
                pkt[9] = ((freq ushr 8) and 0xFF).toByte()
                pkt[10] = qBytes[0]
                pkt[11] = qBytes[1]
                pkt[12] = gainBytes[0]
                pkt[13] = gainBytes[1]
                pkt[14] = filterWire.toByte()
            }
            PeqWriteMode.LONG_ZERO_BIQUAD_COMMIT_60 -> {
                pkt[3] = 31.toByte() // bytes [4..34] = 31 bytes (ch peqPayloadOffset=20)
                pkt[28] = (freq and 0xFF).toByte()
                pkt[29] = ((freq ushr 8) and 0xFF).toByte()
                pkt[30] = qBytes[0]
                pkt[31] = qBytes[1]
                pkt[32] = gainBytes[0]
                pkt[33] = gainBytes[1]
                pkt[34] = filterWire.toByte()
            }
        }
        return pkt
    }

    /**
     * Writes all bands + optional pre-gain and latches them into SPV / JieliUSB DSP registers.
     */
    fun writePeqToRegisters(
        session: Session,
        profile: PeEqCodec.Profile,
        supportsPreGain: Boolean = true,
        writeMode: PeqWriteMode = PeqWriteMode.STANDARD_BIQUAD,
    ): Boolean {
        val bands = profile.bands.take(32)
        if (bands.isEmpty()) return false
        for (i in bands.indices) {
            val pkt = buildPeqBandWriteFrame(i, bands[i], writeMode)
            if (!sendRaw(session, pkt)) return false
            sleepQuietly(15L)
        }

        if (supportsPreGain) {
            val safePreamp = if (profile.preampDb.isFinite()) profile.preampDb.coerceIn(-12f, 12f) else 0f
            writeCmd(session, CMD_PRE_GAIN, writeQ88(safePreamp.toDouble()), delayMs = 30L)
        }

        return when (writeMode) {
            PeqWriteMode.STANDARD_BIQUAD -> {
                // Latch to DSP register (0x0A): [0x00, 0x00, enableMask, enableMask]
                val mask = if (bands.size >= 8) 0xFF else ((1 shl bands.size) - 1)
                val regPayload = byteArrayOf(0x00, 0x00, mask.toByte(), mask.toByte())
                writeCmd(session, CMD_UPDATE_EQ_REG, regPayload, delayMs = 30L)
            }
            PeqWriteMode.COMPACT_OMIT_COEFF -> {
                // JieliUSB EW (GM01 Pro / Gaming Maestro): enableAllPEQ is a no-op
                true
            }
            PeqWriteMode.LONG_ZERO_BIQUAD_COMMIT_60 -> {
                // JieliUSB Echo-BP (ch): commit via CMD 0x60 (finishWebPeqWrite / EQ_COMMIT)
                writeCmd(session, CMD_EQ_COMMIT_WEB, ByteArray(0), delayMs = 30L)
            }
        }
    }

    fun savePeqToFlash(session: Session): Boolean {
        val ok = writeCmd(session, CMD_SAVE_PEQ_FLASH, ByteArray(0), delayMs = 80L)
        return ok && saveDacAdcToFlash(session)
    }

    fun resetEq(session: Session): Boolean {
        return writeCmd(session, CMD_RESET_EQ, byteArrayOf(0x03), delayMs = 100L)
    }

    fun factoryReset(session: Session): Boolean {
        return writeCmd(session, CMD_FACTORY_RESET, ByteArray(0), delayMs = 100L)
    }

    private fun sleepQuietly(ms: Long) {
        try {
            Thread.sleep(ms)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
    }
}
