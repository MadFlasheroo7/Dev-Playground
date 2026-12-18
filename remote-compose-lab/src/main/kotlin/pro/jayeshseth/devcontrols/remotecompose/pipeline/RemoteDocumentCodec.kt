package pro.jayeshseth.devcontrols.remotecompose.pipeline

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream

/**
 * Binary wire format specifications and bytecode codec for Remote Compose documents (`.rc`).
 */
object RemoteDocumentCodec {
    const val MAGIC_BYTE_1: Byte = 0x52 // 'R'
    const val MAGIC_BYTE_2: Byte = 0x43 // 'C'
    const val CURRENT_API_LEVEL: Int = 1

    // Opcodes
    const val OP_ROOT: Int = 0x00
    const val OP_CONTAINER_START: Int = 0x01
    const val OP_CONTAINER_END: Int = 0x02
    const val OP_FITBOX: Int = 0x03
    const val OP_TEXT: Int = 0x10
    const val OP_BUTTON: Int = 0x11
    const val OP_IMAGE: Int = 0x12
    const val OP_MUTABLE_INT: Int = 0x20
    const val OP_MUTABLE_FLOAT: Int = 0x21
    const val OP_ANIMATE_FLOAT: Int = 0x22
    const val OP_RPN_EXPRESSION: Int = 0x30
    const val OP_COMBINED_ACTION: Int = 0x40

    // Container types
    const val CONTAINER_BOX: Int = 1
    const val CONTAINER_COLUMN: Int = 2
    const val CONTAINER_ROW: Int = 3
    const val CONTAINER_FITBOX: Int = 4

    // FitBox scaling modes
    const val FIT_FILL: Int = 1
    const val FIT_FIT: Int = 2
    const val FIT_CROP: Int = 3

    data class Header(
        val magic: String,
        val apiLevel: Int,
        val flags: Int,
        val width: Int,
        val height: Int,
        val opCount: Int
    )

    data class DisassembledOp(
        val offset: Int,
        val opcode: Int,
        val name: String,
        val payloadSize: Int,
        val details: String
    )

    data class DisassembledDocument(
        val header: Header,
        val operations: List<DisassembledOp>,
        val rawBytes: ByteArray
    )

    /**
     * Builder to synthesize a valid Remote Compose binary payload.
     */
    class DocumentBuilder(
        val width: Int = 400,
        val height: Int = 300,
        val apiLevel: Int = CURRENT_API_LEVEL
    ) {
        private val opsBuffer = ByteArrayOutputStream()
        private val dos = DataOutputStream(opsBuffer)
        private var opCount = 0

        fun startContainer(type: Int, paddingDp: Int = 16, backgroundColorInt: Int = 0): DocumentBuilder {
            dos.writeByte(OP_CONTAINER_START)
            dos.writeByte(type)
            dos.writeInt(paddingDp)
            dos.writeInt(backgroundColorInt)
            opCount++
            return this
        }

        fun endContainer(): DocumentBuilder {
            dos.writeByte(OP_CONTAINER_END)
            opCount++
            return this
        }

        fun addFitBox(scaleMode: Int, targetWidth: Int, targetHeight: Int): DocumentBuilder {
            dos.writeByte(OP_FITBOX)
            dos.writeByte(scaleMode)
            dos.writeInt(targetWidth)
            dos.writeInt(targetHeight)
            opCount++
            return this
        }

        fun addText(
            text: String,
            fontSizeSp: Float = 16f,
            colorInt: Int = 0xFFFFFFFF.toInt(),
            isBold: Boolean = false
        ): DocumentBuilder {
            dos.writeByte(OP_TEXT)
            dos.writeUTF(text)
            dos.writeFloat(fontSizeSp)
            dos.writeInt(colorInt)
            dos.writeBoolean(isBold)
            opCount++
            return this
        }

        fun addButton(
            label: String,
            actionId: String,
            bgColorInt: Int = 0xFF6200EE.toInt()
        ): DocumentBuilder {
            dos.writeByte(OP_BUTTON)
            dos.writeUTF(label)
            dos.writeUTF(actionId)
            dos.writeInt(bgColorInt)
            opCount++
            return this
        }

        fun addImage(
            name: String,
            widthDp: Int = 48,
            heightDp: Int = 48,
            tintColorInt: Int = 0xFFFFFFFF.toInt()
        ): DocumentBuilder {
            dos.writeByte(OP_IMAGE)
            dos.writeUTF(name)
            dos.writeInt(widthDp)
            dos.writeInt(heightDp)
            dos.writeInt(tintColorInt)
            opCount++
            return this
        }

        fun addMutableInt(id: Int, initialValue: Int): DocumentBuilder {
            dos.writeByte(OP_MUTABLE_INT)
            dos.writeInt(id)
            dos.writeInt(initialValue)
            opCount++
            return this
        }

        fun addAnimateFloat(
            stateId: Int,
            durationMs: Int,
            colorFromInt: Int,
            colorToInt: Int
        ): DocumentBuilder {
            dos.writeByte(OP_ANIMATE_FLOAT)
            dos.writeInt(stateId)
            dos.writeInt(durationMs)
            dos.writeInt(colorFromInt)
            dos.writeInt(colorToInt)
            opCount++
            return this
        }

        fun addRpnExpression(
            targetStateId: Int,
            rpnTokens: List<String>
        ): DocumentBuilder {
            dos.writeByte(OP_RPN_EXPRESSION)
            dos.writeInt(targetStateId)
            dos.writeInt(rpnTokens.size)
            rpnTokens.forEach { dos.writeUTF(it) }
            opCount++
            return this
        }

        fun addCombinedAction(
            valueChangeStateId: Int,
            valueDelta: Int,
            hostActionId: String
        ): DocumentBuilder {
            dos.writeByte(OP_COMBINED_ACTION)
            dos.writeInt(valueChangeStateId)
            dos.writeInt(valueDelta)
            dos.writeUTF(hostActionId)
            opCount++
            return this
        }

        fun build(): ByteArray {
            dos.flush()
            val opsBytes = opsBuffer.toByteArray()

            val out = ByteArrayOutputStream()
            val headerDos = DataOutputStream(out)
            headerDos.writeByte(MAGIC_BYTE_1.toInt())
            headerDos.writeByte(MAGIC_BYTE_2.toInt())
            headerDos.writeByte(apiLevel)
            headerDos.writeByte(0) // flags
            headerDos.writeInt(width)
            headerDos.writeInt(height)
            headerDos.writeInt(opCount)
            headerDos.flush()
            out.write(opsBytes)
            return out.toByteArray()
        }
    }

    /**
     * Validates and disassembles a `.rc` binary document into inspectable operations.
     */
    fun disassemble(bytes: ByteArray): DisassembledDocument {
        if (bytes.size < 16) {
            throw IllegalArgumentException("Payload too short for Remote Compose document (${bytes.size} bytes)")
        }

        val bais = ByteArrayInputStream(bytes)
        val dis = DataInputStream(bais)

        val m1 = dis.readByte()
        val m2 = dis.readByte()
        if (m1 != MAGIC_BYTE_1 || m2 != MAGIC_BYTE_2) {
            throw IllegalArgumentException("Invalid magic header: 0x${m1.toUByte().toString(16)} 0x${m2.toUByte().toString(16)}")
        }

        val apiLevel = dis.readByte().toInt()
        val flags = dis.readByte().toInt()
        val width = dis.readInt()
        val height = dis.readInt()
        val opCount = dis.readInt()

        val header = Header(
            magic = "RC",
            apiLevel = apiLevel,
            flags = flags,
            width = width,
            height = height,
            opCount = opCount
        )

        val ops = mutableListOf<DisassembledOp>()

        while (dis.available() > 0 && ops.size < opCount) {
            val offset = bytes.size - dis.available()
            val opcode = dis.readByte().toInt() and 0xFF
            when (opcode) {
                OP_CONTAINER_START -> {
                    val type = dis.readByte().toInt()
                    val pad = dis.readInt()
                    val bg = dis.readInt()
                    val typeName = when (type) {
                        CONTAINER_BOX -> "Box"
                        CONTAINER_COLUMN -> "Column"
                        CONTAINER_ROW -> "Row"
                        CONTAINER_FITBOX -> "FitBox"
                        else -> "Unknown($type)"
                    }
                    ops.add(DisassembledOp(offset, opcode, "OP_CONTAINER_START", 9, "Type=$typeName, Pad=${pad}dp, BG=#${bg.toUInt().toString(16)}"))
                }
                OP_CONTAINER_END -> {
                    ops.add(DisassembledOp(offset, opcode, "OP_CONTAINER_END", 0, "Close container scope"))
                }
                OP_FITBOX -> {
                    val mode = dis.readByte().toInt()
                    val tw = dis.readInt()
                    val th = dis.readInt()
                    val modeName = when (mode) {
                        FIT_FILL -> "Fill"
                        FIT_FIT -> "Fit"
                        FIT_CROP -> "Crop"
                        else -> "Mode($mode)"
                    }
                    ops.add(DisassembledOp(offset, opcode, "OP_FITBOX", 9, "Mode=$modeName, Target=${tw}x${th}"))
                }
                OP_TEXT -> {
                    val text = dis.readUTF()
                    val size = dis.readFloat()
                    val color = dis.readInt()
                    val bold = dis.readBoolean()
                    ops.add(DisassembledOp(offset, opcode, "OP_TEXT", text.length + 11, "\"$text\", Size=${size}sp, Color=#${color.toUInt().toString(16)}, Bold=$bold"))
                }
                OP_BUTTON -> {
                    val label = dis.readUTF()
                    val action = dis.readUTF()
                    val bg = dis.readInt()
                    ops.add(DisassembledOp(offset, opcode, "OP_BUTTON", label.length + action.length + 8, "Label=\"$label\", Action=\"$action\", BG=#${bg.toUInt().toString(16)}"))
                }
                OP_IMAGE -> {
                    val name = dis.readUTF()
                    val w = dis.readInt()
                    val h = dis.readInt()
                    val tint = dis.readInt()
                    ops.add(DisassembledOp(offset, opcode, "OP_IMAGE", name.length + 14, "Asset=\"$name\", Size=${w}x${h}dp, Tint=#${tint.toUInt().toString(16)}"))
                }
                OP_MUTABLE_INT -> {
                    val id = dis.readInt()
                    val initial = dis.readInt()
                    ops.add(DisassembledOp(offset, opcode, "OP_MUTABLE_INT", 8, "StateId=$id, Init=$initial"))
                }
                OP_MUTABLE_FLOAT -> {
                    val id = dis.readInt()
                    val initial = dis.readFloat()
                    ops.add(DisassembledOp(offset, opcode, "OP_MUTABLE_FLOAT", 8, "StateId=$id, Init=$initial"))
                }
                OP_ANIMATE_FLOAT -> {
                    val id = dis.readInt()
                    val dur = dis.readInt()
                    val cFrom = dis.readInt()
                    val cTo = dis.readInt()
                    ops.add(DisassembledOp(offset, opcode, "OP_ANIMATE_FLOAT", 16, "StateId=$id, Dur=${dur}ms, Tween=#${cFrom.toUInt().toString(16)}->#${cTo.toUInt().toString(16)}"))
                }
                OP_RPN_EXPRESSION -> {
                    val id = dis.readInt()
                    val tokenCount = dis.readInt()
                    val tokens = mutableListOf<String>()
                    for (i in 0 until tokenCount) {
                        tokens.add(dis.readUTF())
                    }
                    ops.add(DisassembledOp(offset, opcode, "OP_RPN_EXPRESSION", 8 + tokens.sumOf { it.length + 2 }, "TargetId=$id, Stack=[${tokens.joinToString(" ")}]"))
                }
                OP_COMBINED_ACTION -> {
                    val id = dis.readInt()
                    val delta = dis.readInt()
                    val hostAction = dis.readUTF()
                    ops.add(DisassembledOp(offset, opcode, "OP_COMBINED_ACTION", 8 + hostAction.length + 2, "StateId=$id += $delta & Emit(\"$hostAction\")"))
                }
                else -> {
                    ops.add(DisassembledOp(offset, opcode, "OP_UNKNOWN_0x${opcode.toString(16)}", 0, "Unknown opcode"))
                }
            }
        }

        return DisassembledDocument(header, ops, bytes)
    }

    /**
     * Formats a byte array as a hex dump (offset, hex octets, ASCII).
     */
    fun formatHexDump(bytes: ByteArray, maxBytes: Int = 512): String {
        val sb = StringBuilder()
        val limit = minOf(bytes.size, maxBytes)
        for (i in 0 until limit step 16) {
            sb.append(String.format("%08x: ", i))
            val chunk = minOf(16, limit - i)
            for (j in 0 until 16) {
                if (j < chunk) {
                    sb.append(String.format("%02x ", bytes[i + j]))
                } else {
                    sb.append("   ")
                }
                if (j == 7) sb.append(" ")
            }
            sb.append(" |")
            for (j in 0 until chunk) {
                val b = bytes[i + j].toInt() and 0xFF
                if (b in 32..126) {
                    sb.append(b.toChar())
                } else {
                    sb.append('.')
                }
            }
            sb.append("|\n")
        }
        if (bytes.size > maxBytes) {
            sb.append("... [${bytes.size - maxBytes} additional bytes omitted]")
        }
        return sb.toString()
    }
}
