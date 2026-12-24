package io.github.petrf22.vernostnikarta.share

/** RFC 9285: two bytes in three characters of the QR alphanumeric alphabet. */
object Base45 {
    private const val ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ $%*+-./:"

    fun encode(data: ByteArray): String = buildString {
        for (i in data.indices step 2) {
            val high = data[i].toInt() and 0xFF
            val pair = i + 1 < data.size
            var value = if (pair) high * 256 + (data[i + 1].toInt() and 0xFF) else high
            repeat(if (pair) 3 else 2) {
                append(ALPHABET[value % 45])
                value /= 45
            }
        }
    }

    /** @throws IllegalArgumentException when [text] is not valid Base45 */
    fun decode(text: String): ByteArray {
        require(text.length % 3 != 1) { "Invalid length" }
        val out = ArrayList<Byte>(text.length / 3 * 2 + 1)
        for (chunk in text.chunked(3)) {
            val value = chunk.foldRight(0) { char, acc ->
                val digit = ALPHABET.indexOf(char)
                require(digit >= 0) { "Invalid character" }
                acc * 45 + digit
            }
            if (chunk.length == 3) {
                require(value <= 0xFFFF) { "Invalid value" }
                out.add((value shr 8).toByte())
            } else {
                require(value <= 0xFF) { "Invalid value" }
            }
            out.add(value.toByte())
        }
        return out.toByteArray()
    }
}
