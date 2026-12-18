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
        val packetSize: Int = PACKET_SIZE,
        val tnHidReadDir: Boolean = false,
        val productName: String? = null,
        val firmwareVersion: String? = null,
    )

    private const val PACKET_SIZE = 64
    private const val REPORT_ID: Byte = 0x4B
    private const val DIR_WRITE: Byte = 0x01
    private const val DIR_READ: Byte = 0x80.toByte()
    private const val DIR_READ_TN: Byte = 0x01
    private const val PRE_GAIN_MUTE_DB = -128.0

    private val MM3A_FW_124_REGEX = Regex("(?i)v?0*1\\.0*2\\.0*4")

    /**
     * Firmware quirk guard: MM3A on FW 1.2.4 requires 0.0 dB pre-gain (0x23).
     */
    internal fun resolvePreGainDbForDevice(
        requestedDb: Float,
        productName: String?,
        firmwareVersion: String?,
    ): Float {
        val safe = if (requestedDb.isFinite()) requestedDb.coerceIn(-12f, 12f) else 0f
        val normName = productName?.trim().orEmpty()
        val isMm3a = normName.equals("MOONDROP MM3A", ignoreCase = true) ||
            normName.equals("MM3A", ignoreCase = true)
        val fw = firmwareVersion?.trim().orEmpty()
        if (isMm3a && MM3A_FW_124_REGEX.matches(fw)) {
            return 0f
        }
        return safe
    }

    /**
     * Detects `tnHid` HID report descriptors (Usage Page 0xFF02 + Report ID 0x4B with 63-byte
     * IN and OUT reports = 504 bits each) which use direction byte 0x01 for standard reads.
     */
    internal fun isTnHidReportDescriptor(descriptor: ByteArray): Boolean {
        if (descriptor.size < 16) return false
        var hasUsagePageFF02 = false
        var hasReportId4B = false
        var has63ByteReport = false
        var i = 0
        while (i < descriptor.size) {
            val b = descriptor[i].toInt() and 0xFF
            val sizeCode = b and 0x03
            val dataLen = if (sizeCode == 3) 4 else sizeCode
            val tagAndType = b and 0xFC
            if (i + 1 + dataLen > descriptor.size) break
            val value = when (dataLen) {
                1 -> descriptor[i + 1].toInt() and 0xFF
                2 -> (descriptor[i + 1].toInt() and 0xFF) or ((descriptor[i + 2].toInt() and 0xFF) shl 8)
                else -> -1
            }
            when (tagAndType) {
                0x04 -> if (value == 0xFF02) hasUsagePageFF02 = true // Usage Page (Vendor 0xFF02)
                0x84 -> if (value == 0x4B) hasReportId4B = true      // Report ID 0x4B
                0x94 -> if (value == 63) has63ByteReport = true      // Report Count 63 (504 bits)
            }
            i += 1 + dataLen
        }
        return hasUsagePageFF02 && hasReportId4B && has63ByteReport
    }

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

    private fun buildFrame(
        dir: Byte,
        cmd: Byte,
        payload: ByteArray = ByteArray(0),
        packetSize: Int = PACKET_SIZE,
    ): ByteArray {
        val pktSize = packetSize.coerceIn(16, PACKET_SIZE)
        val len = payload.size.coerceAtMost(pktSize - 4)
        return ByteArray(pktSize).apply {
            this[0] = REPORT_ID
            this[1] = dir
            this[2] = cmd
            this[3] = len.toByte()
            if (len > 0) payload.copyInto(this, destinationOffset = 4, startIndex = 0, endIndex = len)
        }
    }

    private fun readDirectionFor(session: Session, cmd: Byte): Byte {
        if (!session.tnHidReadDir) return DIR_READ
        // PEQ band read (0x09) and EQ post-gain reads (0x37/0x38) always use 0x80 even on tnHid.
        return when (cmd) {
            CMD_PEQ_BAND, CMD_EQ_POST_GAIN, CMD_EQ_POST_GAIN_SWITCH -> DIR_READ
            else -> DIR_READ_TN
        }
    }

    private fun isValidResponseFrame(
        buf: ByteArray,
        read: Int,
        expectedCmd: Byte,
        reqDir: Byte,
        pktSize: Int,
        requireNonEmptyPayload: Boolean,
    ): Boolean {
        if (read < 4 || buf[0] != REPORT_ID || buf[2] != expectedCmd) return false
        val dirOk = buf[1] == DIR_READ || (reqDir == DIR_READ_TN && buf[1] == DIR_READ_TN)
        if (!dirOk) return false
        val declaredLen = buf[3].toInt() and 0xFF
        val maxPayload = (pktSize - 4).coerceAtLeast(0)
        if (declaredLen > maxPayload || declaredLen + 4 > read) return false
        if (requireNonEmptyPayload && declaredLen == 0) {
            if (expectedCmd == CMD_EQ_PRESET || expectedCmd == CMD_PRESET_GAIN) {
                return read >= 5
            }
            if (expectedCmd == CMD_EQ_POST_GAIN || expectedCmd == CMD_EQ_POST_GAIN_SWITCH) {
                return false
            }
            return (4 until read).any { buf[it] != 0.toByte() }
        }
        return true
    }

    private fun sendRaw(session: Session, frame: ByteArray, retries: Int = 3): Boolean {
        if (!session.isStillConnected()) return false
        val pktSize = session.packetSize.coerceIn(16, PACKET_SIZE)
        val packet = if (frame.size == pktSize) frame else frame.copyOf(pktSize)
        val attempts = retries.coerceIn(1, 3)
        repeat(attempts) { attempt ->
            if (!session.isStillConnected()) return false
            val sent = when (session.transport) {
                Transport.HID_INTERRUPT -> {
                    val ep = session.outEndpoint ?: return false
                    session.connection.bulkTransfer(ep, packet, pktSize, 1000)
                }
                Transport.HID_CONTROL -> {
                    session.connection.controlTransfer(
                        0x21,
                        0x09,
                        0x024B,
                        session.hidInterfaceId,
                        packet,
                        pktSize,
                        1000,
                    )
                }
                Transport.VENDOR_EP0 -> {
                    session.connection.controlTransfer(
                        0x40,
                        0x51,
                        0x0000,
                        0x0000,
                        packet,
                        pktSize,
                        1000,
                    )
                }
            }
            if (sent == pktSize) return true
            if (attempt < attempts - 1) sleepQuietly(100L)
        }
        return false
    }

    private fun exchange(session: Session, request: ByteArray, expectedCmd: Byte): ByteArray? {
        if (!session.isStillConnected() || !sendRaw(session, request)) return null
        val pktSize = session.packetSize.coerceIn(16, PACKET_SIZE)
        val reqDir = request.getOrElse(1) { DIR_READ }
        return when (session.transport) {
            Transport.HID_INTERRUPT -> {
                val ep = session.inEndpoint ?: return null
                val buf = ByteArray(pktSize)
                var ioErrors = 0
                repeat(4) {
                    if (!session.isStillConnected()) return null
                    val read = session.connection.bulkTransfer(ep, buf, pktSize, 1000)
                    if (read < 0) {
                        ioErrors++
                        if (ioErrors >= 2) return null
                    } else {
                        ioErrors = 0
                        if (isValidResponseFrame(buf, read, expectedCmd, reqDir, pktSize, requireNonEmptyPayload = false)) {
                            return buf.copyOf(read)
                        }
                    }
                }
                null
            }
            Transport.HID_CONTROL -> {
                val deadline = System.currentTimeMillis() + 4000L
                val buf = ByteArray(pktSize)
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
                        pktSize,
                        1000,
                    )
                    if (read < 0) {
                        ioErrors++
                        if (ioErrors >= 3) return null
                    } else {
                        ioErrors = 0
                        if (isValidResponseFrame(buf, read, expectedCmd, reqDir, pktSize, requireNonEmptyPayload = true)) {
                            return buf.copyOf(read)
                        }
                    }
                }
                null
            }
            Transport.VENDOR_EP0 -> {
                val deadline = System.currentTimeMillis() + 4000L
                val buf = ByteArray(pktSize)
                var ioErrors = 0
                while (System.currentTimeMillis() < deadline) {
                    if (!session.isStillConnected()) return null
                    sleepQuietly(10L)
                    if (!session.isStillConnected()) return null
                    val read = session.connection.controlTransfer(
                        0xC0,
                        0x52,
                        0x0000,
                        0x0000,
                        buf,
                        pktSize,
                        1000,
                    )
                    if (read < 0) {
                        ioErrors++
                        if (ioErrors >= 3) return null
                    } else {
                        ioErrors = 0
                        if (isValidResponseFrame(buf, read, expectedCmd, reqDir, pktSize, requireNonEmptyPayload = true)) {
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
        // Some SPV firmwares return len=0 for 0x0F / 0x26 even though byte[4] holds the value,
        // or populate trailing bytes. Explicitly exclude 0x37 / 0x38 from len=0 fallback.
        if (declaredLen == 0 && available > 0) {
            if (cmd == CMD_EQ_POST_GAIN || cmd == CMD_EQ_POST_GAIN_SWITCH) {
                return null
            }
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
        val dir = readDirectionFor(session, cmd)
        val req = buildFrame(dir, cmd, reqPayload, session.packetSize)
        val rx = exchange(session, req, cmd) ?: return null
        return extractPayload(rx, cmd)
    }

    private fun writeCmd(session: Session, cmd: Byte, payload: ByteArray = ByteArray(0), delayMs: Long = 30L): Boolean {
        val req = buildFrame(DIR_WRITE, cmd, payload, session.packetSize)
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
        return readQ88(payload, 0)?.coerceIn(-24f, 24f)
    }

    fun setMicGainDb(session: Session, gainDb: Float): Boolean {
        val clamped = if (gainDb.isFinite()) gainDb.coerceIn(-12f, 12f) else 0f
        val ok = writeCmd(session, CMD_ADC_MIC_GAIN, writeQ88(clamped.toDouble()), delayMs = 100L)
        if (!ok) return false
        return saveDacAdcToFlash(session)
    }

    fun readDacGainDb(session: Session): Float? {
        val payload = readCmd(session, CMD_DAC_GAIN) ?: return null
        return readQ88(payload, 0)?.coerceIn(-24f, 24f)
    }

    fun setDacGainDb(session: Session, gainDb: Float, saveToFlash: Boolean = false): Boolean {
        val clamped = if (gainDb.isFinite()) gainDb.coerceIn(-12f, 12f) else 0f
        val ok = writeCmd(session, CMD_DAC_GAIN, writeQ88(clamped.toDouble()), delayMs = 100L)
        if (!ok) return false
        return if (saveToFlash) saveDacAdcToFlash(session) else true
    }

    fun saveDacAdcToFlash(session: Session): Boolean {
        return writeCmd(session, CMD_SAVE_DAC_ADC_FLASH, ByteArray(0), delayMs = 200L)
    }

    fun readPreGainDb(session: Session): Float? {
        val payload = readCmd(session, CMD_PRE_GAIN) ?: return null
        return readQ88(payload, 0)?.coerceIn(-24f, 24f)
    }

    fun setPreGainDb(session: Session, preGainDb: Float, saveToFlash: Boolean = true): Boolean {
        val resolved = resolvePreGainDbForDevice(preGainDb, session.productName, session.firmwareVersion)
        val ok = writeCmd(session, CMD_PRE_GAIN, writeQ88(resolved.toDouble()), delayMs = 100L)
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
        if (!writeCmd(session, CMD_EQ_POST_GAIN, byteArrayOf(tenths.toByte()), delayMs = 30L)) return false
        val readback = readEqPostGainDb(session) ?: return false
        return (readback * 10f).roundToInt() == tenths
    }

    fun readEqPostGainEnabled(session: Session): Boolean? {
        val payload = readCmd(session, CMD_EQ_POST_GAIN_SWITCH) ?: return null
        val raw = payload.firstOrNull()?.toInt()?.and(0xFF) ?: return null
        return if (raw in 0..1) raw == 1 else null
    }

    fun setEqPostGainEnabled(session: Session, enabled: Boolean): Boolean {
        if (!writeCmd(session, CMD_EQ_POST_GAIN_SWITCH, byteArrayOf(if (enabled) 1 else 0), delayMs = 30L)) return false
        val readback = readEqPostGainEnabled(session) ?: return false
        return readback == enabled
    }

    fun readSelectedEqPreset(session: Session): Int? {
        val payload = readCmd(session, CMD_EQ_PRESET) ?: return null
        val raw = payload.firstOrNull()?.toInt()?.and(0xFF) ?: return null
        return if (raw in 0..7) raw else null
    }

    fun selectEqPreset(session: Session, presetIndex: Int, saveToFlash: Boolean = true): Boolean {
        val clamped = presetIndex.coerceIn(0, 7)
        val ok = writeCmd(session, CMD_EQ_PRESET, byteArrayOf(clamped.toByte()), delayMs = 30L)
        // Official Moondrop Link (Lwu5.w / selectSpvEq) only sends CMD_SAVE_PEQ_FLASH (0x01),
        // not CMD_SAVE_DAC_ADC_FLASH (0x04), after selecting an EQ preset.
        return if (saveToFlash) ok && savePeqToFlash(session, saveDacAdc = false) else ok
    }

    /**
     * Reads all [bandCount] PEQ bands directly from the SPV device.
     * Strict full-band contract: returns null if any band fails to decode so partial readbacks
     * can never substitute flat 0 dB defaults into the Factory Vault.
     */
    fun readPeqProfile(
        session: Session,
        bandCount: Int = 8,
        supportsPreGain: Boolean = true,
    ): PeEqCodec.Profile? {
        val count = bandCount.coerceIn(1, 32)
        val bands = ArrayList<PeEqCodec.Band>(count)
        for (i in 0 until count) {
            if (!session.isStillConnected()) return null
            val band = readSinglePeqBand(session, i) ?: return null
            if (!session.isStillConnected()) return null
            bands.add(band)
            if (i < count - 1) sleepQuietly(20L)
        }
        if (!session.isStillConnected()) return null
        val preGain = if (supportsPreGain) readPreGainDb(session) ?: 0f else 0f
        if (!session.isStillConnected()) return null
        return PeEqCodec.Profile(preampDb = preGain, bands = bands)
    }

    private fun readSinglePeqBand(session: Session, bandIdx: Int): PeEqCodec.Band? {
        if (!session.isStillConnected()) return null
        val shortReq = buildFrame(DIR_READ, CMD_PEQ_BAND, byteArrayOf(0x00, bandIdx.toByte()), session.packetSize)
        val rx1 = exchange(session, shortReq, CMD_PEQ_BAND)
        decodePeqBandPacket(rx1, bandIdx)?.let { return it }

        if (!session.isStillConnected()) return null
        val fullReq = buildFrame(DIR_READ, CMD_PEQ_BAND, byteArrayOf(0x00, bandIdx.toByte(), 0x00, 0x00), session.packetSize)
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
        packetSize: Int = PACKET_SIZE,
    ): ByteArray {
        val freq = rawBand.freq.coerceIn(20, 20000)
        val safeQ = if (rawBand.q.isFinite()) rawBand.q.coerceIn(0.2f, 12f) else 0.707f
        val safeGain = if (rawBand.gainDb.isFinite()) rawBand.gainDb.coerceIn(-12f, 12f) else 0f
        val band = rawBand.copy(freq = freq, gainDb = safeGain, q = safeQ)
        val qBytes = writeQ88(safeQ.toDouble())
        val gainBytes = writeQ88(safeGain.toDouble())
        val filterWire = PeEqCodec.walkPlayFilterWireCode(band.filterType)

        val pktSize = if (writeMode == PeqWriteMode.COMPACT_OMIT_COEFF) {
            packetSize.coerceIn(16, PACKET_SIZE)
        } else {
            PACKET_SIZE
        }
        val pkt = ByteArray(pktSize)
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
     * Writes all bands, latches them into SPV / JieliUSB DSP registers, and restores target
     * pre-gain. For standard SPV biquad devices with pre-gain support, temporarily mutes pre-gain
     * to -128.0 dB before band updates to prevent transient pops/clipping and guarantees pre-gain
     * restoration on exit.
     */
    fun writePeqToRegisters(
        session: Session,
        profile: PeEqCodec.Profile,
        supportsPreGain: Boolean = true,
        writeMode: PeqWriteMode = PeqWriteMode.STANDARD_BIQUAD,
    ): Boolean {
        val bands = profile.bands.take(32)
        if (bands.isEmpty()) return false

        val targetPreamp = resolvePreGainDbForDevice(
            profile.preampDb,
            session.productName,
            session.firmwareVersion,
        )
        val muteDuringWrite = supportsPreGain && writeMode == PeqWriteMode.STANDARD_BIQUAD
        var muted = false
        if (muteDuringWrite) {
            muted = writeCmd(session, CMD_PRE_GAIN, writeQ88(PRE_GAIN_MUTE_DB), delayMs = 30L)
        }

        var succeeded = false
        try {
            for (i in bands.indices) {
                val pkt = buildPeqBandWriteFrame(i, bands[i], writeMode, session.packetSize)
                if (!sendRaw(session, pkt, retries = 3)) return false
                sleepQuietly(25L)
            }

            val committed = when (writeMode) {
                PeqWriteMode.STANDARD_BIQUAD -> {
                    // Latch to DSP register (0x0A): [0x00, 0x00, enableMask, enableMask]
                    val mask = if (bands.size >= 8) 0xFF else ((1 shl bands.size) - 1)
                    val regPayload = byteArrayOf(0x00, 0x00, mask.toByte(), mask.toByte())
                    writeCmd(session, CMD_UPDATE_EQ_REG, regPayload, delayMs = 50L)
                }
                PeqWriteMode.COMPACT_OMIT_COEFF -> {
                    true
                }
                PeqWriteMode.LONG_ZERO_BIQUAD_COMMIT_60 -> {
                    writeCmd(session, CMD_EQ_COMMIT_WEB, ByteArray(0), delayMs = 50L)
                }
            }
            if (!committed) return false

            if (supportsPreGain) {
                if (!writeCmd(session, CMD_PRE_GAIN, writeQ88(targetPreamp.toDouble()), delayMs = 100L)) {
                    return false
                }
                muted = false
            }
            succeeded = true
            return true
        } finally {
            // Never leave the DAC muted at -128 dB if an intermediate band write failed.
            if (muted && !succeeded && session.isStillConnected()) {
                writeCmd(session, CMD_PRE_GAIN, writeQ88(targetPreamp.toDouble()), delayMs = 50L)
            }
        }
    }

    fun savePeqToFlash(session: Session, saveDacAdc: Boolean = true): Boolean {
        val ok = writeCmd(session, CMD_SAVE_PEQ_FLASH, ByteArray(0), delayMs = 200L)
        if (!ok) return false
        return if (saveDacAdc) saveDacAdcToFlash(session) else true
    }

    /**
     * Safe flat-EQ reset for SPV devices: writes an explicit flat 0.0 dB PEQ profile + 0.0 dB
     * pre-gain via [writePeqToRegisters] + [savePeqToFlash] instead of raw `0x05 [0x03]`.
     */
    fun resetEqFlatSafely(
        session: Session,
        flatProfile: PeEqCodec.Profile,
        supportsPreGain: Boolean = true,
        writeMode: PeqWriteMode = PeqWriteMode.STANDARD_BIQUAD,
    ): Boolean {
        return writePeqToRegisters(
            session = session,
            profile = flatProfile,
            supportsPreGain = supportsPreGain,
            writeMode = writeMode,
        ) && savePeqToFlash(session, saveDacAdc = supportsPreGain)
    }

    fun factoryReset(session: Session): Boolean {
        return writeCmd(session, CMD_FACTORY_RESET, ByteArray(0), delayMs = 300L)
    }

    private fun sleepQuietly(ms: Long) {
        try {
            Thread.sleep(ms)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
    }
}
