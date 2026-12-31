package com.app.fluenscene

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/** [file] is null when no speech was found. [note] explains anything missing from an unfinished file. */
class SubtitleResult(val file: File?, val isComplete: Boolean, val note: String? = null)

/**
 * Makes SRT subtitles for local videos without a text track, using Gemini through
 * Firebase, or Groq's Whisper when the learner has added their own Groq key.
 *
 * The audio track is copied out in short parts without re-encoding, because both
 * services cap the size of an upload. Each finished part is saved, so a run that is
 * interrupted or reaches a daily limit continues where it stopped.
 *
 * Audio codecs that Android cannot put in an .m4a file, such as AC3 or DTS on many
 * phones, cannot be read this way.
 */
object AutoSubtitleGenerator {

    // Under Groq's 25 MB free upload limit.
    private const val GROQ_CHUNK_MS = 6 * 60 * 1000L
    // Shorter, because Gemini's timing drifts on long audio and a request is capped at 20 MB.
    private const val GEMINI_CHUNK_MS = 4 * 60 * 1000L
    private const val GEMINI_MAX_BYTES = 14 * 1024 * 1024L
    private const val TRANSCRIPTION_MODEL = "whisper-large-v3-turbo"

    private fun directory(context: Context) = File(context.filesDir, "auto_subtitles").apply { mkdirs() }

    private fun hash(videoUri: Uri) = MessageDigest.getInstance("SHA-256")
        .digest(videoUri.toString().toByteArray())
        .joinToString("") { "%02x".format(it) }

    /** Where the finished subtitles for this video would live, whether or not they exist yet. */
    fun getCachedSubtitleFile(context: Context, videoUri: Uri): File = File(directory(context), "${hash(videoUri)}.srt")

    private fun partialFiles(context: Context, videoUri: Uri): List<File> {
        val prefix = "${hash(videoUri)}.until"
        return directory(context).listFiles { file -> file.name.startsWith(prefix) }.orEmpty().toList()
    }

    /** Subtitles from a run that has not reached the end of the video yet. */
    fun getPartialSubtitleFile(context: Context, videoUri: Uri): File? =
        partialFiles(context, videoUri).maxByOrNull { it.lastModified() }

    /**
     * Returns the saved subtitles at once if they are finished. If something stops the run
     * after at least one part, the result holds the subtitles so far. Throws [AiException]
     * when it stops before that. [onProgress] is called on a background thread.
     */
    suspend fun generate(
        context: Context,
        videoUri: Uri,
        userId: String,
        videoDurationMs: Long,
        onProgress: (chunkIndex: Int, totalChunks: Int) -> Unit
    ): SubtitleResult = withContext(Dispatchers.IO) {
        val outputFile = getCachedSubtitleFile(context, videoUri)
        if (outputFile.exists() && outputFile.length() > 0) return@withContext SubtitleResult(outputFile, isComplete = true)

        val mode = AiEngine.mode(context, userId)
        if (mode == AiMode.OFF) throw AiException("Turn on free AI in Settings first.")
        val chunkMs = if (mode == AiMode.GROQ) GROQ_CHUNK_MS else GEMINI_CHUNK_MS
        val totalChunks = ((videoDurationMs + chunkMs - 1) / chunkMs).toInt().coerceAtLeast(1)

        val partsDir = File(directory(context), "${hash(videoUri)}_${mode.name.lowercase()}").apply { mkdirs() }
        val tempDir = File(context.cacheDir, "subtitle_chunks").apply { mkdirs() }
        val segments = mutableListOf<TranscriptSegment>()
        var declinedParts = 0

        try {
            for (chunk in 0 until totalChunks) {
                onProgress(chunk + 1, totalChunks)
                val savedPart = File(partsDir, "$chunk.json")
                if (savedPart.exists()) {
                    segments += readPart(savedPart)
                    continue
                }

                val startMs = chunk * chunkMs
                val endMs = (startMs + chunkMs).coerceAtMost(videoDurationMs)
                val chunkFile = File(tempDir, "chunk_$chunk.m4a")
                try {
                    val offsetMs = extractAudioChunk(context, videoUri, startMs, endMs, chunkFile)
                    if (offsetMs == null || chunkFile.length() == 0L) continue
                    val heard = try {
                        if (mode == AiMode.GROQ) transcribeWithGroq(chunkFile, UserPreferences.getApiKey(context, userId))
                        else transcribeWithGemini(context, chunkFile, (endMs - startMs) / 1000)
                    } catch (e: AiBlockedException) {
                        // Asking again would be declined again, so the rest of the film goes on without this part.
                        declinedParts++
                        emptyList()
                    } catch (e: java.io.IOException) {
                        throw AiException("The connection dropped while making subtitles.")
                    }
                    val part = heard.map { it.copy(startSec = it.startSec + offsetMs / 1000.0, endSec = it.endSec + offsetMs / 1000.0) }
                    writePart(savedPart, part)
                    segments += part
                } finally {
                    chunkFile.delete()
                }
            }
        } catch (e: AiException) {
            if (segments.isEmpty()) throw e
            val until = segments.last().endSec
            val partial = File(directory(context), "${hash(videoUri)}.until${until.toInt()}.srt")
            partial.writeText(toSrt(segments))
            partialFiles(context, videoUri).filter { it != partial }.forEach { it.delete() }
            return@withContext SubtitleResult(
                partial, isComplete = false,
                note = "Subtitles are ready up to ${formatSrtTime(until).substringBefore(',')}. ${e.message} Tap Continue later to finish."
            )
        } finally {
            tempDir.deleteRecursively()
        }

        if (segments.isEmpty()) {
            partsDir.deleteRecursively()
            return@withContext SubtitleResult(null, isComplete = true)
        }
        outputFile.writeText(toSrt(segments))
        partsDir.deleteRecursively()
        partialFiles(context, videoUri).forEach { it.delete() }
        SubtitleResult(
            outputFile, isComplete = true,
            note = if (declinedParts > 0) "Subtitles are ready, but the AI declined $declinedParts of $totalChunks parts." else null
        )
    }

    fun toSrt(segments: List<TranscriptSegment>): String = buildString {
        segments.filter { it.text.isNotBlank() }.forEachIndexed { i, segment ->
            append(i + 1).append('\n')
            append(formatSrtTime(segment.startSec)).append(" --> ").append(formatSrtTime(segment.endSec)).append('\n')
            append(segment.text.trim()).append("\n\n")
        }
    }

    private fun writePart(file: File, segments: List<TranscriptSegment>) {
        val json = JSONArray()
        segments.forEach { json.put(JSONObject().put("start", it.startSec).put("end", it.endSec).put("text", it.text)) }
        // Renamed into place, so a closed app never leaves half a part behind.
        val temp = File(file.path + ".tmp")
        temp.writeText(json.toString())
        temp.renameTo(file)
    }

    private fun readPart(file: File): List<TranscriptSegment> {
        val json = JSONArray(file.readText())
        return (0 until json.length()).map { i ->
            json.getJSONObject(i).let { TranscriptSegment(it.getDouble("start"), it.getDouble("end"), it.getString("text")) }
        }
    }

    /**
     * Copies just the audio samples between [startMs] and [endMs] out of
     * [videoUri] into [outputFile] as a small standalone .m4a file. Returns
     * the real timestamp (ms) of the first copied sample, or null on failure.
     */
    private fun extractAudioChunk(
        context: Context,
        videoUri: Uri,
        startMs: Long,
        endMs: Long,
        outputFile: File
    ): Long? {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        var wroteAnySample = false

        try {
            extractor.setDataSource(context, videoUri, null)

            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = format
                    break
                }
            }
            if (audioTrackIndex == -1 || audioFormat == null) return null

            extractor.selectTrack(audioTrackIndex)
            extractor.seekTo(startMs * 1000, MediaExtractor.SEEK_TO_CLOSEST_SYNC)

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val muxerTrackIndex = muxer.addTrack(audioFormat)
            muxer.start()

            val buffer = ByteBuffer.allocate(1024 * 1024)
            val bufferInfo = MediaCodec.BufferInfo()
            var firstSampleTimeUs = -1L

            while (true) {
                val sampleTimeUs = extractor.sampleTime
                if (sampleTimeUs == -1L || sampleTimeUs > endMs * 1000) break

                buffer.clear()
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break

                if (firstSampleTimeUs == -1L) firstSampleTimeUs = sampleTimeUs

                bufferInfo.offset = 0
                bufferInfo.size = sampleSize
                bufferInfo.presentationTimeUs = sampleTimeUs - firstSampleTimeUs
                bufferInfo.flags = MediaCodec.BUFFER_FLAG_KEY_FRAME

                muxer.writeSampleData(muxerTrackIndex, buffer, bufferInfo)
                wroteAnySample = true
                extractor.advance()
            }

            return if (wroteAnySample) firstSampleTimeUs / 1000 else null
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        } finally {
            try { muxer?.stop() } catch (e: Exception) {}
            try { muxer?.release() } catch (e: Exception) {}
            extractor.release()
        }
    }

    private suspend fun transcribeWithGemini(context: Context, audioFile: File, seconds: Long): List<TranscriptSegment> {
        if (AiAllowance.subtitleSecondsLeft(context) == 0) {
            throw AiLimitException("You have used today's ${AiConfig.dailySubtitleMinutes} free minutes.")
        }
        if (audioFile.length() > GEMINI_MAX_BYTES) throw AiException("This video's audio is too large for the free AI.")
        return GeminiClient.transcribe(audioFile.readBytes(), seconds.toDouble())
            .also { AiAllowance.recordSubtitles(context, seconds.toInt()) }
    }

    private suspend fun transcribeWithGroq(audioFile: File, apiKey: String): List<TranscriptSegment> =
        withContext(Dispatchers.IO) {
            val client = OkHttpClient.Builder()
                .connectTimeout(120, TimeUnit.SECONDS)
                .readTimeout(120, TimeUnit.SECONDS)
                .writeTimeout(120, TimeUnit.SECONDS)
                .build()

            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("model", TRANSCRIPTION_MODEL)
                .addFormDataPart("response_format", "verbose_json")
                .addFormDataPart("language", "en")
                .addFormDataPart(
                    "file", audioFile.name,
                    audioFile.asRequestBody("audio/mp4".toMediaTypeOrNull())
                )
                .build()

            val request = Request.Builder()
                .url("https://api.groq.com/openai/v1/audio/transcriptions")
                .addHeader("Authorization", "Bearer $apiKey")
                .post(requestBody)
                .build()

            val response = client.newCall(request).execute()
            val bodyStr = response.body?.string()
            if (!response.isSuccessful || bodyStr == null) throw AiException(groqErrorMessage(response.code))

            val json = JSONObject(bodyStr)
            val segmentsArray = json.optJSONArray("segments") ?: return@withContext emptyList()
            (0 until segmentsArray.length()).mapNotNull { i ->
                val seg = segmentsArray.optJSONObject(i) ?: return@mapNotNull null
                TranscriptSegment(
                    startSec = seg.optDouble("start", 0.0),
                    endSec = seg.optDouble("end", 0.0),
                    text = seg.optString("text", "")
                )
            }
        }

    private fun formatSrtTime(totalSeconds: Double): String {
        val ms = (totalSeconds * 1000).toLong().coerceAtLeast(0)
        val h = ms / 3_600_000
        val m = (ms % 3_600_000) / 60_000
        val s = (ms % 60_000) / 1000
        val millis = ms % 1000
        // ADD java.util.Locale.US so periods and commas are strictly formatted
        return String.format(java.util.Locale.US, "%02d:%02d:%02d,%03d", h, m, s, millis)
    }}