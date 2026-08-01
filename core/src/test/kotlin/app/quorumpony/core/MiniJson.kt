// SPDX-License-Identifier: Apache-2.0
//
//  MiniJson.kt
//  QuorumPonyCore (Kotlin port) — test utility
//
//  A ~100-line JSON parser so the test suite has zero third-party
//  dependencies. Parses objects into Map<String, Any?>, arrays into
//  List<Any?>, numbers into Double or Long, plus String / Boolean / null.
//  Only used to read test_vectors.json; not part of the shipped library.
//

package app.quorumpony.core

object MiniJson {

    fun parse(text: String): Any? {
        val p = Parser(text)
        val v = p.parseValue()
        p.skipWhitespace()
        require(p.pos == text.length) { "trailing content at ${p.pos}" }
        return v
    }

    private class Parser(val s: String) {
        var pos = 0

        fun skipWhitespace() {
            while (pos < s.length && s[pos].isWhitespace()) pos++
        }

        fun parseValue(): Any? {
            skipWhitespace()
            require(pos < s.length) { "unexpected end of input" }
            return when (s[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> { expect("true"); true }
                'f' -> { expect("false"); false }
                'n' -> { expect("null"); null }
                else -> parseNumber()
            }
        }

        fun expect(word: String) {
            require(s.regionMatches(pos, word, 0, word.length)) { "expected $word at $pos" }
            pos += word.length
        }

        fun parseObject(): Map<String, Any?> {
            pos++  // {
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (pos < s.length && s[pos] == '}') { pos++; return map }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                require(s[pos] == ':') { "expected : at $pos" }
                pos++
                map[key] = parseValue()
                skipWhitespace()
                when (s[pos]) {
                    ',' -> pos++
                    '}' -> { pos++; return map }
                    else -> throw IllegalArgumentException("expected , or } at $pos")
                }
            }
        }

        fun parseArray(): List<Any?> {
            pos++  // [
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (pos < s.length && s[pos] == ']') { pos++; return list }
            while (true) {
                list.add(parseValue())
                skipWhitespace()
                when (s[pos]) {
                    ',' -> pos++
                    ']' -> { pos++; return list }
                    else -> throw IllegalArgumentException("expected , or ] at $pos")
                }
            }
        }

        fun parseString(): String {
            require(s[pos] == '"') { "expected string at $pos" }
            pos++
            val sb = StringBuilder()
            while (s[pos] != '"') {
                if (s[pos] == '\\') {
                    pos++
                    when (val c = s[pos]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            sb.append(s.substring(pos + 1, pos + 5).toInt(16).toChar())
                            pos += 4
                        }
                        else -> throw IllegalArgumentException("bad escape \\$c at $pos")
                    }
                } else {
                    sb.append(s[pos])
                }
                pos++
            }
            pos++  // closing "
            return sb.toString()
        }

        fun parseNumber(): Any {
            val start = pos
            if (s[pos] == '-') pos++
            while (pos < s.length && (s[pos].isDigit() || s[pos] in ".eE+-")) pos++
            val text = s.substring(start, pos)
            return if ('.' in text || 'e' in text || 'E' in text) text.toDouble() else text.toLong()
        }
    }
}
