@file:OptIn(kotlin.experimental.ExperimentalObjCRefinement::class)

package fr.pascal.listecourses.json

/*
 * JSON commun à Android et iPhone.
 *
 * Reprend exactement le comportement de org.json d'Android (utilisé jusqu'à la 2.0.9) pour tout ce
 * que l'appli s'en sert : mêmes conversions (optString d'un nombre, optLong d'un texte…), même écriture
 * des nombres (1.0 écrit « 1 ») et des textes (« / » écrit « \/ »). Les fichiers déjà enregistrés sur
 * les téléphones et les messages échangés avec les anciennes versions restent donc compatibles.
 */

// Pas exporté vers Swift : « NULL » y est un mot réservé (et l'appli iPhone n'en a pas besoin).
@kotlin.native.HiddenFromObjC
class JSONException(message: String) : RuntimeException(message)

private object JsonNull {
    override fun toString() = "null"
    override fun equals(other: Any?) = other == null || other === this
    override fun hashCode() = 0
}

/** Valeur rangée dans un objet ou un tableau JSON (comme JSONObject.wrap d'Android). */
private fun wrap(v: Any?): Any = when (v) {
    null -> JsonNull
    is JSONObject, is JSONArray, is String, is Boolean, is Long, is Int -> v
    is Double -> { checkDouble(v); v }
    is Float -> { checkDouble(v.toDouble()); v.toDouble() }
    is Short -> v.toInt()
    is Byte -> v.toInt()
    is Char -> v.toString()
    is Collection<*> -> JSONArray(v)
    is Array<*> -> JSONArray(v.toList())
    is Map<*, *> -> JSONObject().also { o -> v.forEach { (k, x) -> o.put(k.toString(), x) } }
    else -> if (v === JSONObject.NULL) JsonNull else v.toString()
}

private fun checkDouble(d: Double) {
    if (d.isNaN() || d.isInfinite()) throw JSONException("Forbidden numeric value: $d")
}

private fun asString(v: Any?): String? = when (v) {
    null -> null
    is String -> v
    else -> v.toString()
}

private fun asLong(v: Any?): Long? = when (v) {
    is Long -> v
    is Int -> v.toLong()
    is Double -> v.toLong()
    is String -> v.trim().toDoubleOrNull()?.toLong()
    else -> null
}

private fun asInt(v: Any?): Int? = when (v) {
    is Int -> v
    is Long -> v.toInt()
    is Double -> v.toInt()
    is String -> v.trim().toDoubleOrNull()?.toInt()
    else -> null
}

private fun asDouble(v: Any?): Double? = when (v) {
    is Double -> v
    is Long -> v.toDouble()
    is Int -> v.toDouble()
    is String -> v.trim().toDoubleOrNull()
    else -> null
}

private fun asBoolean(v: Any?): Boolean? = when (v) {
    is Boolean -> v
    is String -> when {
        v.equals("true", ignoreCase = true) -> true
        v.equals("false", ignoreCase = true) -> false
        else -> null
    }
    else -> null
}

/** Écriture d'un nombre comme JSONObject.numberToString d'Android. */
internal fun numberToString(n: Any): String = when (n) {
    is Long, is Int -> n.toString()
    is Double -> {
        checkDouble(n)
        if (n == 0.0 && 1.0 / n < 0) "-0"
        else {
            val l = n.toLong()
            if (n == l.toDouble()) l.toString() else n.toString()
        }
    }
    else -> n.toString()
}

internal fun quote(s: String, out: StringBuilder) {
    out.append('"')
    for (c in s) {
        when (c) {
            '"', '\\', '/' -> out.append('\\').append(c)
            '\t' -> out.append("\\t")
            '\b' -> out.append("\\b")
            '\n' -> out.append("\\n")
            '\r' -> out.append("\\r")
            '\u000C' -> out.append("\\f")
            else -> if (c.code <= 0x1F) {
                out.append("\\u")
                val h = c.code.toString(16)
                repeat(4 - h.length) { out.append('0') }
                out.append(h)
            } else out.append(c)
        }
    }
    out.append('"')
}

internal fun writeValue(v: Any?, out: StringBuilder) {
    when (v) {
        null, JsonNull -> out.append("null")
        is JSONObject -> v.writeTo(out)
        is JSONArray -> v.writeTo(out)
        is String -> quote(v, out)
        is Boolean -> out.append(if (v) "true" else "false")
        is Long, is Int, is Double -> out.append(numberToString(v))
        else -> quote(v.toString(), out)
    }
}

// Pas exporté vers Swift : « NULL » y est un mot réservé (et l'appli iPhone n'en a pas besoin).
@kotlin.native.HiddenFromObjC
class JSONObject() {
    private val map = LinkedHashMap<String, Any>()

    constructor(text: String) : this() {
        val v = JsonReader(text).readTop()
        if (v !is JSONObject) throw JSONException("Value is not a JSONObject")
        map.putAll(v.map)
    }

    fun length(): Int = map.size

    /** Range une valeur ; null retire le nom (comme Android). */
    fun put(name: String, value: Any?): JSONObject {
        if (value == null) map.remove(name) else map[name] = wrap(value)
        return this
    }

    fun remove(name: String): Any? = map.remove(name)

    fun has(name: String): Boolean = map.containsKey(name)

    fun isNull(name: String): Boolean = map[name].let { it == null || it === JsonNull }

    fun opt(name: String): Any? = map[name]?.let { if (it === JsonNull) JSONObject.NULL else it }

    fun get(name: String): Any = opt(name) ?: throw JSONException("No value for $name")

    fun keys(): Iterator<String> = map.keys.toList().iterator()

    fun names(): JSONArray? = if (map.isEmpty()) null else JSONArray(map.keys.toList())

    fun optString(name: String): String = optString(name, "")
    fun optString(name: String, fallback: String): String = asString(map[name]) ?: fallback
    fun getString(name: String): String = asString(get(name)) ?: throw JSONException("Value at $name is not a String")

    fun optLong(name: String): Long = optLong(name, 0L)
    fun optLong(name: String, fallback: Long): Long = asLong(map[name]) ?: fallback
    fun getLong(name: String): Long = asLong(get(name)) ?: throw JSONException("Value at $name is not a long")

    fun optInt(name: String): Int = optInt(name, 0)
    fun optInt(name: String, fallback: Int): Int = asInt(map[name]) ?: fallback
    fun getInt(name: String): Int = asInt(get(name)) ?: throw JSONException("Value at $name is not an int")

    fun optDouble(name: String): Double = optDouble(name, Double.NaN)
    fun optDouble(name: String, fallback: Double): Double = asDouble(map[name]) ?: fallback
    fun getDouble(name: String): Double = asDouble(get(name)) ?: throw JSONException("Value at $name is not a double")

    fun optBoolean(name: String): Boolean = optBoolean(name, false)
    fun optBoolean(name: String, fallback: Boolean): Boolean = asBoolean(map[name]) ?: fallback
    fun getBoolean(name: String): Boolean = asBoolean(get(name)) ?: throw JSONException("Value at $name is not a boolean")

    fun optJSONObject(name: String): JSONObject? = map[name] as? JSONObject
    fun getJSONObject(name: String): JSONObject = get(name) as? JSONObject ?: throw JSONException("Value at $name is not a JSONObject")

    fun optJSONArray(name: String): JSONArray? = map[name] as? JSONArray
    fun getJSONArray(name: String): JSONArray = get(name) as? JSONArray ?: throw JSONException("Value at $name is not a JSONArray")

    internal fun writeTo(out: StringBuilder) {
        out.append('{')
        var first = true
        for ((k, v) in map) {
            if (!first) out.append(',')
            first = false
            quote(k, out)
            out.append(':')
            writeValue(v, out)
        }
        out.append('}')
    }

    override fun toString(): String = StringBuilder().also { writeTo(it) }.toString()

    companion object {
        /** La valeur JSON null. */
        val NULL: Any = JsonNull

        fun quote(s: String): String = StringBuilder().also { quote(s, it) }.toString()
    }
}

// Pas exporté vers Swift : « NULL » y est un mot réservé (et l'appli iPhone n'en a pas besoin).
@kotlin.native.HiddenFromObjC
class JSONArray() {
    private val list = ArrayList<Any>()

    constructor(text: String) : this() {
        val v = JsonReader(text).readTop()
        if (v !is JSONArray) throw JSONException("Value is not a JSONArray")
        list.addAll(v.list)
    }

    constructor(values: Collection<*>) : this() {
        values.forEach { list.add(wrap(it)) }
    }

    fun length(): Int = list.size

    fun put(value: Any?): JSONArray {
        list.add(wrap(value))
        return this
    }

    fun put(index: Int, value: Any?): JSONArray {
        if (index < 0) throw JSONException("Index $index out of range")
        while (list.size <= index) list.add(JsonNull)
        list[index] = wrap(value)
        return this
    }

    fun remove(index: Int): Any? = if (index in list.indices) list.removeAt(index) else null

    fun isNull(index: Int): Boolean = opt(index).let { it == null || it === JSONObject.NULL }

    fun opt(index: Int): Any? = list.getOrNull(index)?.let { if (it === JsonNull) JSONObject.NULL else it }

    fun get(index: Int): Any = opt(index) ?: throw JSONException("Index $index out of range [0..${list.size})")

    fun optString(index: Int): String = optString(index, "")
    fun optString(index: Int, fallback: String): String = asString(list.getOrNull(index)) ?: fallback
    fun getString(index: Int): String = asString(get(index)) ?: throw JSONException("Value at $index is not a String")

    fun optLong(index: Int): Long = optLong(index, 0L)
    fun optLong(index: Int, fallback: Long): Long = asLong(list.getOrNull(index)) ?: fallback
    fun getLong(index: Int): Long = asLong(get(index)) ?: throw JSONException("Value at $index is not a long")

    fun optInt(index: Int): Int = optInt(index, 0)
    fun optInt(index: Int, fallback: Int): Int = asInt(list.getOrNull(index)) ?: fallback
    fun getInt(index: Int): Int = asInt(get(index)) ?: throw JSONException("Value at $index is not an int")

    fun optDouble(index: Int): Double = optDouble(index, Double.NaN)
    fun optDouble(index: Int, fallback: Double): Double = asDouble(list.getOrNull(index)) ?: fallback

    fun optBoolean(index: Int): Boolean = optBoolean(index, false)
    fun optBoolean(index: Int, fallback: Boolean): Boolean = asBoolean(list.getOrNull(index)) ?: fallback
    fun getBoolean(index: Int): Boolean = asBoolean(get(index)) ?: throw JSONException("Value at $index is not a boolean")

    fun optJSONObject(index: Int): JSONObject? = list.getOrNull(index) as? JSONObject
    fun getJSONObject(index: Int): JSONObject = get(index) as? JSONObject ?: throw JSONException("Value at $index is not a JSONObject")

    fun optJSONArray(index: Int): JSONArray? = list.getOrNull(index) as? JSONArray
    fun getJSONArray(index: Int): JSONArray = get(index) as? JSONArray ?: throw JSONException("Value at $index is not a JSONArray")

    internal fun writeTo(out: StringBuilder) {
        out.append('[')
        list.forEachIndexed { i, v ->
            if (i > 0) out.append(',')
            writeValue(v, out)
        }
        out.append(']')
    }

    override fun toString(): String = StringBuilder().also { writeTo(it) }.toString()
}

/** Lecture du texte JSON (accepte aussi ce qu'acceptait Android : virgule finale, commentaires simples). */
private class JsonReader(private val s: String) {
    private var p = 0

    fun readTop(): Any {
        val v = value()
        return v
    }

    private fun fail(msg: String): Nothing = throw JSONException("$msg at character $p")

    private fun skip() {
        while (p < s.length) {
            val c = s[p]
            when {
                c == ' ' || c == '\n' || c == '\r' || c == '\t' -> p++
                c == '/' && p + 1 < s.length && s[p + 1] == '/' -> { while (p < s.length && s[p] != '\n' && s[p] != '\r') p++ }
                c == '/' && p + 1 < s.length && s[p + 1] == '*' -> {
                    val e = s.indexOf("*/", p + 2)
                    if (e < 0) fail("Unterminated comment")
                    p = e + 2
                }
                c == '#' -> { while (p < s.length && s[p] != '\n' && s[p] != '\r') p++ }
                else -> return
            }
        }
    }

    private fun value(): Any {
        skip()
        if (p >= s.length) fail("End of input")
        return when (val c = s[p]) {
            '{' -> obj()
            '[' -> arr()
            '"', '\'' -> { p++; str(c) }
            else -> literal()
        }
    }

    private fun obj(): JSONObject {
        p++ // {
        val o = JSONObject()
        skip()
        if (p < s.length && s[p] == '}') { p++; return o }
        while (true) {
            skip()
            if (p >= s.length) fail("Unterminated object")
            val k = when (val c = s[p]) {
                '"', '\'' -> { p++; str(c) }
                else -> literal().toString()
            }
            skip()
            if (p < s.length && s[p] == ':') p++
            else if (p + 1 < s.length && s[p] == '=' && s[p + 1] == '>') p += 2
            else if (p < s.length && s[p] == '=') p++
            else fail("Expected ':' after $k")
            o.put(k, value().let { if (it === JsonNull) JSONObject.NULL else it })
            skip()
            if (p >= s.length) fail("Unterminated object")
            when (s[p]) {
                '}' -> { p++; return o }
                ',', ';' -> {
                    p++
                    skip()
                    if (p < s.length && s[p] == '}') { p++; return o }
                }
                else -> fail("Unterminated object")
            }
        }
    }

    private fun arr(): JSONArray {
        p++ // [
        val a = JSONArray()
        skip()
        if (p < s.length && s[p] == ']') { p++; return a }
        while (true) {
            skip()
            if (p >= s.length) fail("Unterminated array")
            a.put(value().let { if (it === JsonNull) JSONObject.NULL else it })
            skip()
            if (p >= s.length) fail("Unterminated array")
            when (s[p]) {
                ']' -> { p++; return a }
                ',', ';' -> {
                    p++
                    skip()
                    if (p < s.length && s[p] == ']') { p++; return a }
                }
                else -> fail("Unterminated array")
            }
        }
    }

    private fun str(quoteChar: Char): String {
        val b = StringBuilder()
        while (true) {
            if (p >= s.length) fail("Unterminated string")
            val c = s[p++]
            when (c) {
                quoteChar -> return b.toString()
                '\\' -> {
                    if (p >= s.length) fail("Unterminated escape sequence")
                    when (val e = s[p++]) {
                        'u' -> {
                            if (p + 4 > s.length) fail("Unterminated escape sequence")
                            val h = s.substring(p, p + 4).toIntOrNull(16) ?: fail("Invalid escape sequence")
                            b.append(h.toChar())
                            p += 4
                        }
                        't' -> b.append('\t')
                        'b' -> b.append('\b')
                        'n' -> b.append('\n')
                        'r' -> b.append('\r')
                        'f' -> b.append('\u000C')
                        else -> b.append(e) // \" \\ \/ \' et autres : le caractère lui-même
                    }
                }
                else -> b.append(c)
            }
        }
    }

    private fun literal(): Any {
        val start = p
        while (p < s.length && s[p] !in "{}[]/\\:,=;# \t\n\r\u000C\"'") p++
        val t = s.substring(start, p)
        if (t.isEmpty()) fail("Expected literal value")
        when {
            t.equals("null", ignoreCase = true) -> return JsonNull
            t.equals("true", ignoreCase = true) -> return true
            t.equals("false", ignoreCase = true) -> return false
        }
        if (t.indexOf('.') < 0 && t.indexOf('e') < 0 && t.indexOf('E') < 0) {
            var base = 10
            var num = t
            when {
                num.startsWith("0x") || num.startsWith("0X") -> { num = num.substring(2); base = 16 }
                num.startsWith("0") && num.length > 1 -> { num = num.substring(1); base = 8 }
            }
            num.toLongOrNull(base)?.let { l -> return if (l in Int.MIN_VALUE..Int.MAX_VALUE) l.toInt() else l }
        }
        t.toDoubleOrNull()?.let { if (!it.isNaN() && !it.isInfinite() && t.first().let { c -> c.isDigit() || c == '-' || c == '+' || c == '.' }) return it }
        return t // texte sans guillemets, comme Android
    }
}
