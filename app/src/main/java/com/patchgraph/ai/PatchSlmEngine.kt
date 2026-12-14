package com.patchgraph.ai

import android.content.Context
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class SlmBackendKind {
    NPU,
    GPU,
    CPU,
    UNAVAILABLE
}

data class SlmEngineState(
    val isInitialized: Boolean = false,
    val activeBackend: SlmBackendKind = SlmBackendKind.UNAVAILABLE,
    val modelName: String? = null,
    val statusMessage: String = "No .litertlm model loaded in filesDir/models",
    val lastInferenceMs: Long = 0L
)

/**
 * Offline LiteRT-LM engine wrapper with NPU -> GPU -> CPU fallback,
 * running strictly off Dispatchers.Main.
 */
class PatchSlmEngine(
    private val context: Context,
    private val modelStore: SlmModelStore,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val mutex = Mutex()
    private var engine: Engine? = null

    private val _state = MutableStateFlow(SlmEngineState())
    val state: StateFlow<SlmEngineState> = _state.asStateFlow()

    suspend fun ensureInitialized(): SlmEngineState = withContext(ioDispatcher) {
        mutex.withLock {
            engine?.let { return@withLock _state.value }

            val modelFile = modelStore.findAvailableModel()
            if (modelFile == null) {
                val noModelState = SlmEngineState(
                    isInitialized = false,
                    activeBackend = SlmBackendKind.UNAVAILABLE,
                    modelName = null,
                    statusMessage = "Place a .litertlm model in ${modelStore.getModelsDirectory().absolutePath}"
                )
                _state.value = noModelState
                return@withLock noModelState
            }

            val cacheDirPath = context.cacheDir.absolutePath
            val attempts: List<Pair<SlmBackendKind, Backend>> = listOf(
                SlmBackendKind.NPU to Backend.NPU,
                SlmBackendKind.GPU to Backend.GPU,
                SlmBackendKind.CPU to Backend.CPU
            )

            var lastError: Throwable? = null
            for ((kind, backend) in attempts) {
                val config = EngineConfig(
                    modelPath = modelFile.absolutePath,
                    backend = backend,
                    cacheDir = cacheDirPath
                )
                val candidate = Engine(config)
                val initResult = runCatching { candidate.initialize() }
                if (initResult.isSuccess) {
                    engine = candidate
                    val readyState = SlmEngineState(
                        isInitialized = true,
                        activeBackend = kind,
                        modelName = modelFile.name,
                        statusMessage = "Ready ($kind)"
                    )
                    _state.value = readyState
                    return@withLock readyState
                } else {
                    lastError = initResult.exceptionOrNull()
                    runCatching { candidate.close() }
                }
            }

            val failedState = SlmEngineState(
                isInitialized = false,
                activeBackend = SlmBackendKind.UNAVAILABLE,
                modelName = modelFile.name,
                statusMessage = "Engine init failed: ${lastError?.message ?: "unknown error"}"
            )
            _state.value = failedState
            failedState
        }
    }

    /**
     * Parses a spoken/typed technician note into a structured [ParsedPortUpdate]
     * using LiteRT-LM JSON generation when available, with [GraphJsonParser] regex fallback.
     */
    suspend fun parsePortCommand(
        transcript: String,
        defaultPortLabel: String? = null
    ): ParsedPortUpdate = withContext(ioDispatcher) {
        val currentState = ensureInitialized()
        val activeEngine = mutex.withLock { engine }
        if (!currentState.isInitialized || activeEngine == null) {
            val parsed = GraphJsonParser.parse(transcript)
            return@withContext if (parsed.portLabel == null && defaultPortLabel != null) {
                parsed.copy(portLabel = defaultPortLabel)
            } else {
                parsed
            }
        }

        val prompt = buildString {
            append("Extract JSON with keys portLabel, destination, cableTag, status (ACTIVE|MAINTENANCE_PENDING|FAULTY|UNMAPPED), note. ")
            append("Text: \"$transcript\"")
        }

        val startNs = System.nanoTime()
        val rawResponse = mutex.withLock {
            runCatching {
                activeEngine.createConversation().use { conversation ->
                    conversation.sendMessage(prompt).toString()
                }
            }.getOrNull()
        }
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
        _state.value = _state.value.copy(lastInferenceMs = elapsedMs)

        val parsed = if (rawResponse != null) {
            val fromSlm = GraphJsonParser.parse(rawResponse)
            if (fromSlm.destination == null && fromSlm.cableTag == null &&
                fromSlm.maintenanceNote == null && fromSlm.status == null
            ) {
                GraphJsonParser.parse(transcript)
            } else {
                fromSlm
            }
        } else {
            GraphJsonParser.parse(transcript)
        }

        if (parsed.portLabel == null && defaultPortLabel != null) {
            parsed.copy(portLabel = defaultPortLabel)
        } else {
            parsed
        }
    }

    /**
     * Generates a structured field summary or search-query normalization.
     * Falls back to deterministic local extraction if no `.litertlm` model is loaded.
     */
    suspend fun summarizeQueryOrNote(prompt: String): String = withContext(ioDispatcher) {
        val currentState = ensureInitialized()
        val activeEngine = mutex.withLock { engine }
        if (!currentState.isInitialized || activeEngine == null) {
            return@withContext extractSearchKeywordsFallback(prompt)
        }

        val startNs = System.nanoTime()
        val result = mutex.withLock {
            runCatching {
                activeEngine.createConversation().use { conversation ->
                    conversation.sendMessage(prompt).toString()
                }
            }.getOrElse {
                extractSearchKeywordsFallback(prompt)
            }
        }
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
        _state.value = _state.value.copy(lastInferenceMs = elapsedMs)
        result
    }

    internal fun extractSearchKeywordsFallback(rawText: String): String {
        val stopWords = setOf(
            "find", "show", "where", "which", "port", "is", "the", "a", "an",
            "to", "for", "with", "on", "in", "of", "and", "or", "has", "have"
        )
        return rawText
            .lowercase()
            .split(Regex("[^a-z0-9_-]+"))
            .filter { it.isNotBlank() && it !in stopWords }
            .joinToString(" ")
            .ifBlank { rawText.trim() }
    }

    suspend fun close() = withContext(ioDispatcher) {
        mutex.withLock {
            runCatching { engine?.close() }
            engine = null
            _state.value = SlmEngineState()
        }
    }
}
