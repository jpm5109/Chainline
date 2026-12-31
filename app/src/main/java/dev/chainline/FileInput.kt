package dev.chainline

import java.io.ByteArrayOutputStream
import java.io.InputStream

fun InputStream.bounded(limit: Int): ByteArray {
    val out = ByteArrayOutputStream()
    val buf = ByteArray(8192)
    while (true) {
        val n = read(buf)
        if (n < 0) break
        require(out.size() + n <= limit)
        out.write(buf, 0, n)
    }
    return out.toByteArray()
}
