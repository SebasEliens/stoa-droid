package dev.stoa.llm

import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.BenchmarkInfo
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.ExperimentalApi
import com.google.ai.edge.litertlm.SamplerConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

/**
 * Gemma (or any `.litertlm` model) on device via LiteRT-LM. Loading takes seconds: create once, reuse.
 * [sampler] null keeps the model's own default sampling (what the app uses); the eval passes [GREEDY].
 */
class LiteRtLlm(
    modelPath: String,
    backend: Backend = Backend.GPU(),
    cacheDir: String? = null,
    private val sampler: SamplerConfig? = null,
) : Llm {
    private val engine = Engine(EngineConfig(modelPath, backend, cacheDir = cacheDir)).apply { initialize() }

    /** Timings of the last finished [generate] call (TTFT, prefill/decode tokens per second). */
    @Volatile
    var lastBenchmark: BenchmarkInfo? = null
        private set

    @OptIn(ExperimentalApi::class)
    override fun generate(
        system: String,
        prompt: String,
    ): Flow<String> =
        flow {
            val config = ConversationConfig(systemInstruction = Contents.of(system), samplerConfig = sampler)
            engine.createConversation(config).use { conversation ->
                conversation.sendMessageAsync(prompt).collect { emit(it.toString()) }
                lastBenchmark = runCatching { conversation.getBenchmarkInfo() }.getOrNull()
            }
        }.flowOn(Dispatchers.IO)

    override fun close() = engine.close()

    companion object {
        /** Always the most likely next token, fixed seed: the same prompt gives the same answer. */
        val GREEDY = SamplerConfig(topK = 1, topP = 1.0, temperature = 0.0, seed = 0)
    }
}
