package dev.chainline

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

// Main-thread access only. All activities and reminder receivers share this instance.
class Vault private constructor(context: Context) {
    companion object {
        private var instance: Vault? = null
        fun get(context: Context) = instance ?: Vault(context.applicationContext).also { instance = it }
    }

    private val file = AtomicFile(File(context.noBackupFilesDir, "chainline.enc"))
    private val key: SecretKey
    private var state = JSONObject()

    init {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val alias = "chainline.local.1"
        key = store.getKey(alias, null) as? SecretKey ?: run {
            check(!file.baseFile.exists())
            val generator = KeyGenerator.getInstance("AES", "AndroidKeyStore")
            generator.init(KeyGenParameterSpec.Builder(alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes("GCM").setEncryptionPaddings("NoPadding").setKeySize(256).build())
            generator.generateKey()
        }
        val old = context.getSharedPreferences("goals", Context.MODE_PRIVATE)
        if (file.baseFile.exists()) {
            state = JSONObject(String(Backup.open(key, file.readFully()), Charsets.UTF_8))
        } else {
            val imported = JSONObject()
            old.all.forEach { (name, value) ->
                imported.put(name, if (value is Set<*>) JSONArray(value.toList()) else value)
            }
            write(imported)
            check(Backup.open(key, file.readFully()).contentEquals(bytes(imported)))
        }
        if (old.all.isNotEmpty()) old.edit().clear().commit()
    }

    private fun bytes(value: JSONObject) = value.toString().toByteArray(Charsets.UTF_8)

    private fun write(next: JSONObject) {
        val encrypted = Backup.seal(key, bytes(next))
        val stream = file.startWrite()
        try {
            stream.write(encrypted)
            file.finishWrite(stream)
            state = next
        } catch (e: Exception) {
            file.failWrite(stream)
            throw e
        }
    }

    val keys get() = state.keys().asSequence().toList()
    fun contains(name: String) = state.has(name)
    fun getString(name: String, fallback: String?) = state.opt(name) as? String ?: fallback
    fun text(name: String) = getString(name, "")!!
    fun getBoolean(name: String, fallback: Boolean) = state.optBoolean(name, fallback)
    fun getLong(name: String, fallback: Long) = state.optLong(name, fallback)
    fun days(name: String): Set<String> {
        val values = state.optJSONArray(name) ?: return emptySet()
        return (0 until values.length()).map { values.getString(it) }.toSet()
    }

    fun edit() = Editor(JSONObject(state.toString()))
    inner class Editor(private val next: JSONObject) {
        fun putString(name: String, value: String?) = apply { next.put(name, value) }
        fun putBoolean(name: String, value: Boolean) = apply { next.put(name, value) }
        fun putLong(name: String, value: Long) = apply { next.put(name, value) }
        fun putStringSet(name: String, value: Set<String>) = apply { next.put(name, JSONArray(value.toList())) }
        fun remove(name: String) = apply { next.remove(name) }
        fun apply() = write(next)
        fun commit() = runCatching { write(next) }.isSuccess
    }

    private fun portable(k: String) = k.startsWith("goal:") ||
        k in listOf("name","bio","avatar","photo","selected")

    fun snapshot(): ByteArray {
        val out = JSONObject().put("version", 1)
        keys.filter(::portable).forEach { out.put(it, state.get(it)) }
        return bytes(out)
    }

    fun validate(data: ByteArray): JSONObject {
        val doc = JSONObject(String(data, Charsets.UTF_8))
        require(doc.getInt("version") == 1)
        doc.remove("version")
        doc.keys().forEach { k ->
            require(portable(k))
            if (k.startsWith("goal:")) {
                require(k.length in 6..65 && k.drop(5).isNotBlank())
                val days = doc.getJSONArray(k)
                for (i in 0 until days.length()) require(days.getString(i).toLong() in 0L..3650000L)
            } else {
                val limit = when (k) { "photo" -> 300000; "bio" -> 160; else -> 60 }
                require(doc.get(k) is String && doc.getString(k).length <= limit)
            }
        }
        if (doc.has("selected")) require(doc.has("goal:" + doc.getString("selected")))
        return doc
    }

    fun replace(doc: JSONObject) {
        val next = JSONObject(state.toString())
        keys.filter(::portable).forEach { next.remove(it) }
        doc.keys().forEach { next.put(it, doc.get(it)) }
        write(next)
    }
}
