package com.patchgraph.ai

import com.patchgraph.data.db.ConnectionStatus
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

data class ParsedPortUpdate(
    val portLabel: String? = null,
    val destination: String? = null,
    val cableTag: String? = null,
    val status: String? = null,
    val maintenanceNote: String? = null,
    val usedRegexFallback: Boolean = false
)

/**
 * Parses structured JSON updates produced by the on-device LiteRT-LM model,
 * falling back cleanly to deterministic regex extraction for raw voice transcripts
 * or non-JSON SLM outputs.
 */
object GraphJsonParser {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val PORT_REGEX = Regex("""\b(?:port|p)\s*#?\s*([0-9]+)\b""", RegexOption.IGNORE_CASE)
    private val NUMERIC_PORT_LABEL = Regex("""(?:port|p)?\s*#?\s*([0-9]+)""", RegexOption.IGNORE_CASE)
    private val TAG_REGEX = Regex(
        """\b(?:cable\s*tag|tag|cable)\s*(?:is|:|#)?\s*([A-Za-z0-9][A-Za-z0-9_-]{1,31})\b""",
        RegexOption.IGNORE_CASE
    )
    private val DEST_REGEX = Regex(
        """\b(?:connects?\s+to|goes\s+to|patched\s+to|destination|dest|to)\s+(.+?)(?=\s+\b(?:cable\s*tag|cable|tag|status|note|issue|faulty|fault|active|pending|maintenance|unmapped|loose|broken|working|online|disconnected)\b|$)""",
        RegexOption.IGNORE_CASE
    )
    private val NOTE_REGEX = Regex(
        """\b(?:note|issue|problem|warning|fault\s*note|maintenance)\s*(?:is|:)?\s*(.+)$""",
        RegexOption.IGNORE_CASE
    )

    fun parse(rawOutput: String): ParsedPortUpdate {
        val trimmed = rawOutput.trim()
        if (trimmed.isEmpty()) return ParsedPortUpdate(usedRegexFallback = true)

        parseJsonCandidate(trimmed)?.let { return it }
        return parseWithRegexFallback(trimmed)
    }

    internal fun parseJsonCandidate(rawText: String): ParsedPortUpdate? {
        val stripped = rawText
            .replace(Regex("""^```(?:json)?\s*""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*```$"""), "")
            .trim()

        val start = stripped.indexOf('{')
        val end = stripped.lastIndexOf('}')
        if (start < 0 || end <= start) return null

        val jsonSlice = stripped.substring(start, end + 1)
        val obj = runCatching { json.parseToJsonElement(jsonSlice) as? JsonObject }.getOrNull()
            ?: return null

        val portRaw = obj.firstString("portLabel", "port_label", "port")
        val destRaw = obj.firstString("destination", "dest", "target")
        val tagRaw = obj.firstString("cableTag", "cable_tag", "tag")
        val statusRaw = obj.firstString("status", "state")
        val noteRaw = obj.firstString("maintenanceNote", "maintenance_note", "note", "issue")

        val normalizedPort = portRaw?.let { normalizePortLabel(it) ?: it }
        val normalizedStatus = statusRaw?.let(::normalizeStatus)

        if (normalizedPort == null && destRaw == null && tagRaw == null &&
            normalizedStatus == null && noteRaw == null
        ) {
            return null
        }

        return ParsedPortUpdate(
            portLabel = normalizedPort,
            destination = destRaw?.takeIf { it.isNotBlank() },
            cableTag = tagRaw?.takeIf { it.isNotBlank() },
            status = normalizedStatus,
            maintenanceNote = noteRaw?.takeIf { it.isNotBlank() },
            usedRegexFallback = false
        )
    }

    internal fun parseWithRegexFallback(transcript: String): ParsedPortUpdate {
        val portLabel = PORT_REGEX.find(transcript)?.groupValues?.get(1)?.let { normalizePortLabel(it) ?: it }
        val cableTag = TAG_REGEX.find(transcript)?.groupValues?.getOrNull(1)?.trim()
        val destination = DEST_REGEX.find(transcript)?.groupValues?.getOrNull(1)?.trim()?.trimEnd(',', '.')
        val status = inferStatusFromText(transcript)
        val note = NOTE_REGEX.find(transcript)?.groupValues?.getOrNull(1)?.trim()
            ?: if (transcript.contains("loose", ignoreCase = true) ||
                transcript.contains("broken", ignoreCase = true) ||
                transcript.contains("damaged", ignoreCase = true)
            ) {
                transcript.trim()
            } else {
                null
            }

        return ParsedPortUpdate(
            portLabel = portLabel,
            destination = destination?.takeIf { it.isNotBlank() },
            cableTag = cableTag?.takeIf { it.isNotBlank() },
            status = status,
            maintenanceNote = note?.takeIf { it.isNotBlank() },
            usedRegexFallback = true
        )
    }

    fun normalizePortLabel(raw: String): String? {
        val digits = NUMERIC_PORT_LABEL.matchEntire(raw.trim())?.groupValues?.get(1) ?: return null
        val number = digits.toIntOrNull() ?: return null
        if (number !in 1..96) return null
        return number.toString().padStart(2, '0')
    }

    fun mismatchedPort(openPort: String, transcript: String, parsedPort: String? = null): String? {
        val openLabel = normalizePortLabel(openPort) ?: openPort
        val explicitLabels = PORT_REGEX.findAll(transcript).map { it.groupValues[1] }
        return (explicitLabels + listOfNotNull(parsedPort)).firstOrNull { label ->
            !(normalizePortLabel(label) ?: label).equals(openLabel, ignoreCase = true)
        }
    }

    fun normalizeStatus(raw: String): String? {
        val upper = raw.trim().uppercase()
        return when {
            upper == ConnectionStatus.ACTIVE || upper == "OK" || upper == "UP" || upper == "CONNECTED" ->
                ConnectionStatus.ACTIVE
            upper == ConnectionStatus.MAINTENANCE_PENDING || upper.contains("MAINT") || upper.contains("PENDING") ->
                ConnectionStatus.MAINTENANCE_PENDING
            upper == ConnectionStatus.FAULTY || upper.contains("FAULT") || upper.contains("DOWN") || upper.contains("BROKEN") ->
                ConnectionStatus.FAULTY
            upper == ConnectionStatus.UNMAPPED || upper == "FREE" || upper == "EMPTY" ->
                ConnectionStatus.UNMAPPED
            else -> null
        }
    }

    private fun inferStatusFromText(text: String): String? {
        val lower = text.lowercase()
        return when {
            lower.contains("faulty") || lower.contains("fault") || lower.contains("broken") || lower.contains("dead") ->
                ConnectionStatus.FAULTY
            lower.contains("maintenance") || lower.contains("pending") || lower.contains("loose") ->
                ConnectionStatus.MAINTENANCE_PENDING
            lower.contains("unmapped") || lower.contains("disconnected") || lower.contains("free") ->
                ConnectionStatus.UNMAPPED
            lower.contains("active") || lower.contains("working") || lower.contains("online") ->
                ConnectionStatus.ACTIVE
            else -> null
        }
    }

    private fun JsonObject.firstString(vararg keys: String): String? {
        for (key in keys) {
            val value = this[key]?.jsonPrimitive?.contentOrNull?.trim()
            if (!value.isNullOrEmpty()) return value
        }
        return null
    }
}
