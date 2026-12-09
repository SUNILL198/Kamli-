package com.example.data.offline

import com.example.data.local.OfflineNoteEntity
import com.example.data.local.SonaDao
import com.example.data.model.VernacularLanguage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.pow
import kotlin.math.sqrt

class OfflineAssistantEngine(private val dao: SonaDao) {

    suspend fun respondOffline(
        userText: String,
        language: VernacularLanguage,
        customRules: List<com.example.data.model.CustomCommandRule> = emptyList()
    ): String {
        val trimmed = userText.trim()
        val lower = trimmed.lowercase(Locale.ROOT)
        val isIndic = language == VernacularLanguage.HINDI || language == VernacularLanguage.HINGLISH

        // 0. Check Custom User-Trained Q&A Rules first
        val customMatch = customRules.firstOrNull { rule ->
            val t = rule.trigger.trim().lowercase(Locale.ROOT)
            t.isNotEmpty() && (lower == t || lower.contains(t))
        }
        if (customMatch != null) {
            return customMatch.reply
        }

        // 1. Save offline voice/text notes & reminders
        val notePrefixes = listOf(
            "remember that ", "remember ", "note that ", "save note ", "note: ",
            "yaad rakhna ", "note kar ", "reminder "
        )
        for (prefix in notePrefixes) {
            if (lower.startsWith(prefix) && trimmed.length > prefix.length) {
                val noteBody = trimmed.substring(prefix.length).trim()
                if (noteBody.isNotEmpty()) {
                    dao.insertNote(OfflineNoteEntity(content = noteBody))
                    return if (isIndic) {
                        "Note save kar liya hai offline memory mein: \"$noteBody\"."
                    } else {
                        "Saved to your offline notes: \"$noteBody\"."
                    }
                }
            }
        }

        // 2. Recall saved offline notes
        if (lower.contains("my notes") || lower.contains("show notes") ||
            lower.contains("read notes") || lower.contains("mere notes") ||
            lower.contains("reminders")
        ) {
            val notes = dao.getAllNotes()
            if (notes.isEmpty()) {
                return if (isIndic) {
                    "Abhi koi offline note save nahi hai. Boliye 'Yaad rakhna ...' naya note save karne ke liye."
                } else {
                    "You have no saved offline notes yet. Say 'Remember that ...' to save one."
                }
            }
            val listText = notes.take(5).mapIndexed { index, item ->
                "${index + 1}. ${item.content}"
            }.joinToString("\n")
            return if (isIndic) {
                "Aapke offline notes:\n$listText"
            } else {
                "Here are your saved offline notes:\n$listText"
            }
        }

        // 3. Time & Date queries
        if (lower.contains("time") || lower.contains("samay") || lower.contains("baje") || lower.contains("kya time")) {
            val formatted = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
            return if (isIndic) {
                "Abhi $formatted ho rahe hain King!"
            } else {
                "The current time is $formatted."
            }
        }
        if (lower.contains("date") || lower.contains("today") || lower.contains("aaj") || lower.contains("tarikh")) {
            val formatted = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault()).format(Date())
            return if (isIndic) {
                "Aaj $formatted hai."
            } else {
                "Today is $formatted."
            }
        }

        // 4. Jokes & Shayari
        if (lower.contains("joke") || lower.contains("chutkula") || lower.contains("hasao") || lower.contains("funny")) {
            val jokes = listOf(
                "Teacher: Agar ek haath mein 5 aam aur doosre mein 6 aam hain, toh tumhare paas kya hai? Pappu: Sir, bahut bade haath!",
                "Ek baar Wi-Fi band hua toh ghar ke sab log living room mein milke bole: Are aap log bhi yahin rehte hain kya?",
                "Why did the smartphone need glasses? Because it lost all its contacts!"
            )
            return jokes.random()
        }
        if (lower.contains("shayari") || lower.contains("shayeri") || lower.contains("poetry") || lower.contains("poem")) {
            val shayaris = listOf(
                "Taaj sirf sone ka nahi hota, dil jeetne wale hi asli King aur Queen hote hain!",
                "Chaand bhi sharma jaaye jab King aur Queen saath muskurayein, har raat pastel purple khwaabon se saj jaaye!",
                "Sitare bhi poochte hain raaz hamari dosti ka, maine keh diya — dil se juda hai King Queen ka rishta!"
            )
            return shayaris.random()
        }

        // 5. Quick arithmetic evaluation
        val mathCandidate = extractMathExpression(lower)
        if (mathCandidate != null) {
            val result = evaluateSimpleMath(mathCandidate)
            if (result != null) {
                val formatted = if (result % 1.0 == 0.0) result.toLong().toString()
                else String.format(Locale.US, "%.4f", result).trimEnd('0').trimEnd('.')
                return if (isIndic) {
                    "Offline calculation ka jawab hai: $formatted."
                } else {
                    "Calculated offline: $formatted."
                }
            }
        }

        // 6. Unit conversions
        val kmMatch = Regex("""(\d+(?:\.\d+)?)\s*km\b""").find(lower)
        if (kmMatch != null && (lower.contains("mile") || lower.contains("convert"))) {
            val km = kmMatch.groupValues[1].toDoubleOrNull()
            if (km != null) {
                val miles = String.format(Locale.US, "%.2f", km * 0.621371)
                return "$km km is approximately $miles miles."
            }
        }
        val cMatch = Regex("""(-?\d+(?:\.\d+)?)\s*°?c\b""").find(lower)
        if (cMatch != null && (lower.contains("f") || lower.contains("fahrenheit") || lower.contains("convert"))) {
            val c = cMatch.groupValues[1].toDoubleOrNull()
            if (c != null) {
                val f = String.format(Locale.US, "%.1f", c * 9.0 / 5.0 + 32.0)
                return "$c°C is $f°F."
            }
        }

        // 7. Search local conversation history
        if (lower.startsWith("search ") || lower.contains("what did i ask") || lower.contains("history")) {
            val keyword = lower.removePrefix("search ").trim()
            if (keyword.length >= 3) {
                val hits = dao.searchMessages(keyword)
                if (hits.isNotEmpty()) {
                    return "Found ${hits.size} local message(s) matching \"$keyword\":\n" +
                        hits.take(3).joinToString("\n") { "• ${it.text.take(90)}" }
                }
            }
        }

        // 8. Conversational greetings & capabilities
        if (lower in listOf("hi", "hello", "hey", "hey sona", "sona", "namaste", "hii") ||
            lower.contains("kaise ho") || lower.contains("kaisi ho") || lower.contains("how are you")
        ) {
            return if (isIndic) {
                "Namaste King! Main Sona AI hoon — King Queen Edition. Offline Mode mein bhi time, date, jokes, shayari, math, torch aur WhatsApp sab ready hai!"
            } else {
                "Hey King! I'm Sona AI running in Offline Mode. Ask me for time, date, jokes, shayari, math, or say 'Remember that...' to save local notes."
            }
        }

        return if (isIndic) {
            "Offline Mode active hai. Aap mujhse time, date, joke, shayari, math pooch sakte hain, ya 'Torch on', 'WhatsApp', 'YouTube kholo' bol sakte hain!"
        } else {
            "I'm currently in Offline Mode. Ask me for time, date, jokes, shayari, math, unit conversions, or train custom commands in API Hub."
        }
    }

    private fun extractMathExpression(input: String): String? {
        val cleaned = input
            .replace("what is", "")
            .replace("calculate", "")
            .replace("plus", "+")
            .replace("minus", "-")
            .replace("times", "*")
            .replace("multiplied by", "*")
            .replace("divided by", "/")
            .replace("into", "*")
            .replace("x", "*")
            .trim()
        val match = Regex("""[\d.()\s+\-*/^]+""").findAll(cleaned)
            .map { it.value.trim() }
            .filter { it.any(Char::isDigit) && (it.contains('+') || it.contains('-') || it.contains('*') || it.contains('/') || it.contains('^')) }
            .maxByOrNull { it.length }
        if (match != null) return match

        val sqrtMatch = Regex("""sqrt\s*\(?\s*(\d+(?:\.\d+)?)\s*\)?""").find(input)
        if (sqrtMatch != null) {
            return "sqrt(${sqrtMatch.groupValues[1]})"
        }
        return null
    }

    private fun evaluateSimpleMath(expr: String): Double? {
        if (expr.startsWith("sqrt(") && expr.endsWith(")")) {
            val n = expr.removePrefix("sqrt(").removeSuffix(")").toDoubleOrNull() ?: return null
            return if (n >= 0) sqrt(n) else null
        }
        return runCatching {
            object {
                var pos = -1
                var ch = 0

                fun nextChar() {
                    ch = if (++pos < expr.length) expr[pos].code else -1
                }

                fun eat(charToEat: Int): Boolean {
                    while (ch == ' '.code) nextChar()
                    if (ch == charToEat) {
                        nextChar()
                        return true
                    }
                    return false
                }

                fun parse(): Double {
                    nextChar()
                    val x = parseExpression()
                    if (pos < expr.length) error("Unexpected char")
                    return x
                }

                fun parseExpression(): Double {
                    var x = parseTerm()
                    while (true) {
                        x = when {
                            eat('+'.code) -> x + parseTerm()
                            eat('-'.code) -> x - parseTerm()
                            else -> return x
                        }
                    }
                }

                fun parseTerm(): Double {
                    var x = parseFactor()
                    while (true) {
                        x = when {
                            eat('*'.code) -> x * parseFactor()
                            eat('/'.code) -> x / parseFactor()
                            else -> return x
                        }
                    }
                }

                fun parseFactor(): Double {
                    if (eat('+'.code)) return parseFactor()
                    if (eat('-'.code)) return -parseFactor()
                    var x: Double
                    val startPos = pos
                    if (eat('('.code)) {
                        x = parseExpression()
                        eat(')'.code)
                    } else if (ch in '0'.code..'9'.code || ch == '.'.code) {
                        while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
                        x = expr.substring(startPos, pos).toDouble()
                    } else {
                        error("Unexpected factor")
                    }
                    if (eat('^'.code)) x = x.pow(parseFactor())
                    return x
                }
            }.parse()
        }.getOrNull()
    }
}
