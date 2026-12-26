package com.openstudio.ai.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import com.openstudio.ai.model.VideoBackend
import com.openstudio.ai.model.VideoGenerationItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.TimeUnit

data class VideoGenRequest(
    val backend: VideoBackend,
    val prompt: String,
    val negativePrompt: String,
    val startImageUri: Uri?,
    val endImageUri: Uri?,
    val ratioCode: String,
    val width: Int,
    val height: Int,
    val durationSec: Float,
    val steps: Int,
    val seed: Long,
    val randomizeSeed: Boolean,
    val autoLength: Boolean,
    val enhancePrompt: Boolean,
    val decoder: String,
    val cameraLora: String,
    val metaApiKey: String,
    val hfToken: String,
    val comfyUiUrl: String,
    val comfyWorkflowJson: String,
    val customSpaceUrl: String
)

class VideoEngine(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(300, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    suspend fun generateVideo(
        req: VideoGenRequest,
        outputDir: File,
        onStatus: (status: String, detail: String) -> Unit
    ): Result<VideoGenerationItem> = withContext(Dispatchers.IO) {
        runCatching {
            when (req.backend) {
                VideoBackend.MUSE_VIDEO_2 -> generateMetaMuseVideo2(req, outputDir, onStatus)
                VideoBackend.LTX_2_5 -> generateLtx25(req, outputDir, onStatus)
                VideoBackend.LTX_2_3 -> generateLtx23(req, outputDir, onStatus)
                VideoBackend.LTX_2_TURBO -> generateLtx2Turbo(req, outputDir, onStatus)
                VideoBackend.WAN_2_2_FAST -> generateWan22Fast(req, outputDir, onStatus)
                VideoBackend.COMFY_UI -> generateComfyUi(req, outputDir, onStatus)
                VideoBackend.CUSTOM_SPACE -> {
                    throw IllegalStateException("Use 'Check API' to inspect the custom Space, or open it in browser.")
                }
            }
        }
    }

    /**
     * Official Meta Model API integration for Muse Video 2 (muse-video-2.0)
     * Docs: https://dev.meta.ai/docs/muse-video
     */
    private suspend fun generateMetaMuseVideo2(
        req: VideoGenRequest,
        outputDir: File,
        onStatus: (String, String) -> Unit
    ): VideoGenerationItem {
        val apiKey = req.metaApiKey.trim()
        if (apiKey.isEmpty()) {
            throw IllegalStateException(
                "Add your Meta Model API Key in Settings → Meta Muse Video 2 (get a key at dev.meta.ai). Or switch to LTX-2.5 for free ZeroGPU generation."
            )
        }

        val durationInt = req.durationSec.toInt().coerceIn(4, 30)
        val validRatios = setOf("16:9", "9:16", "4:3", "3:4", "1:1", "21:9")
        val ratio = if (req.ratioCode in validRatios) req.ratioCode else "16:9"

        val bodyJson = JSONObject().apply {
            put("model", "muse-video-2.0")
            var finalPrompt = req.prompt
            if (req.startImageUri != null && !finalPrompt.contains("@Image1")) {
                finalPrompt = "Starting from @Image1: $finalPrompt"
            }
            put("prompt", finalPrompt)
            put("duration", durationInt)
            put("ratio", ratio)
            put("resolution", "720p")
            if (req.startImageUri != null) {
                onStatus("Encoding reference frame...", "Preparing @Image1 for Muse Video 2")
                val dataUri = uriToJpegDataUri(req.startImageUri, maxDim = 1280, quality = 88)
                put("reference_images", JSONArray().apply {
                    put(JSONObject().apply { put("image_url", dataUri) })
                })
            }
        }

        val base = "https://api.meta.ai/v1"
        onStatus("Submitting to Meta Muse Video 2...", "Model: muse-video-2.0 · ${durationInt}s · $ratio · 720p")
        val createReq = Request.Builder()
            .url("$base/videos")
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody(jsonMedia))
            .build()

        val videoId = client.newCall(createReq).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val msg = runCatching { JSONObject(raw).optJSONObject("error")?.optString("message") }
                    .getOrNull().orEmpty().ifBlank { raw.take(300) }
                throw IllegalStateException("Meta API HTTP ${resp.code}: $msg")
            }
            JSONObject(raw).optString("id")
                .ifBlank { throw IllegalStateException("Meta API did not return a video job id.") }
        }

        // Poll every 12 seconds up to ~8 minutes
        repeat(40) { idx ->
            onStatus("Rendering on Meta Muse Video 2...", "Job $videoId · polling status (${idx * 12}s)")
            delay(12_000)
            val pollReq = Request.Builder()
                .url("$base/videos/$videoId")
                .header("Authorization", "Bearer $apiKey")
                .get()
                .build()
            val statusPair = client.newCall(pollReq).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Poll HTTP ${resp.code}: ${raw.take(220)}")
                }
                val j = JSONObject(raw)
                val st = j.optString("status", "queued")
                val errMsg = j.optJSONObject("error")?.optString("message", "").orEmpty()
                st to errMsg
            }
            when (statusPair.first) {
                "completed" -> {
                    onStatus("Downloading Muse Video 2 MP4...", "720p · 24fps · H.264 + AAC")
                    val contentReq = Request.Builder()
                        .url("$base/videos/$videoId/content")
                        .header("Authorization", "Bearer $apiKey")
                        .get()
                        .build()
                    if (!outputDir.exists()) outputDir.mkdirs()
                    val outFile = File(outputDir, "muse2_${System.currentTimeMillis()}.mp4")
                    client.newCall(contentReq).execute().use { resp ->
                        if (!resp.isSuccessful) throw IllegalStateException("Download HTTP ${resp.code}")
                        val body = resp.body ?: throw IllegalStateException("Empty video response")
                        FileOutputStream(outFile).use { out -> body.byteStream().copyTo(out) }
                    }
                    return VideoGenerationItem(
                        id = UUID.randomUUID().toString(),
                        prompt = req.prompt,
                        enhancedPrompt = "",
                        backendTitle = "Meta Muse Video 2",
                        localPath = outFile.absolutePath,
                        seed = 0L,
                        width = req.width,
                        height = req.height,
                        durationSec = durationInt.toFloat()
                    )
                }
                "failed" -> {
                    throw IllegalStateException("Muse Video 2 failed: ${statusPair.second.ifBlank { "Content policy or service error" }}")
                }
            }
        }
        throw IllegalStateException("Muse Video 2 render timed out after 8 minutes. Job ID: $videoId")
    }

    private fun generateLtx25(
        req: VideoGenRequest,
        outputDir: File,
        onStatus: (String, String) -> Unit
    ): VideoGenerationItem {
        val base = req.backend.spaceUrl
        val startFile = req.startImageUri?.let {
            onStatus("Uploading image...", "Gradio /gradio_api/upload")
            uploadToGradio(base, it, req.hfToken)
        }
        val clampedH = req.height.coerceIn(512, 1536)
        val clampedW = req.width.coerceIn(512, 1536)
        val data = JSONArray().apply {
            put(req.prompt)
            put(startFile ?: JSONObject.NULL)
            put(clampedH)
            put(clampedW)
            put(req.durationSec.coerceIn(1f, 5f).toDouble())
            put(req.seed.coerceIn(0L, 2147483647L))
            put(if (req.decoder == "diffusion") "diffusion" else "conv")
            put(req.autoLength)
            put(req.randomizeSeed)
            put(req.enhancePrompt)
        }
        val resultArr = callGradioSpace(base, req.backend.endpoint, data, req.hfToken, onStatus)
        val videoUrl = extractGradioFileUrl(resultArr.opt(0), base)
            ?: throw IllegalStateException("No video returned by LTX-2.5 Space.")
        val enhanced = resultArr.optString(1, "").takeIf { it.isNotBlank() && it != "null" }.orEmpty()
        val usedSeed = resultArr.optLong(2, req.seed)
        val localFile = downloadVideo(videoUrl, req.hfToken, outputDir, onStatus)
        return VideoGenerationItem(
            id = UUID.randomUUID().toString(),
            prompt = req.prompt,
            enhancedPrompt = enhanced,
            backendTitle = "LTX-2.5",
            localPath = localFile.absolutePath,
            seed = usedSeed,
            width = clampedW,
            height = clampedH,
            durationSec = req.durationSec
        )
    }

    private fun generateLtx23(
        req: VideoGenRequest,
        outputDir: File,
        onStatus: (String, String) -> Unit
    ): VideoGenerationItem {
        val base = req.backend.spaceUrl
        val startFile = req.startImageUri?.let {
            onStatus("Uploading image...", "Gradio /gradio_api/upload")
            uploadToGradio(base, it, req.hfToken)
        }
        val clampedH = req.height.coerceIn(512, 1536)
        val clampedW = req.width.coerceIn(512, 1536)
        val data = JSONArray().apply {
            put(startFile ?: JSONObject.NULL)
            put(req.prompt)
            put(req.durationSec.coerceIn(1f, 5f).toDouble())
            put(req.enhancePrompt)
            put(req.seed.coerceIn(0L, 2147483647L))
            put(req.randomizeSeed)
            put(clampedH)
            put(clampedW)
        }
        val resultArr = callGradioSpace(base, req.backend.endpoint, data, req.hfToken, onStatus)
        val videoUrl = extractGradioFileUrl(resultArr.opt(0), base)
            ?: throw IllegalStateException("No video returned by LTX-2.3 Space.")
        val usedSeed = resultArr.optLong(1, req.seed)
        val localFile = downloadVideo(videoUrl, req.hfToken, outputDir, onStatus)
        return VideoGenerationItem(
            id = UUID.randomUUID().toString(),
            prompt = req.prompt,
            enhancedPrompt = "",
            backendTitle = "LTX-2.3",
            localPath = localFile.absolutePath,
            seed = usedSeed,
            width = clampedW,
            height = clampedH,
            durationSec = req.durationSec
        )
    }

    private fun generateLtx2Turbo(
        req: VideoGenRequest,
        outputDir: File,
        onStatus: (String, String) -> Unit
    ): VideoGenerationItem {
        val base = req.backend.spaceUrl
        val firstFile = req.startImageUri?.let {
            onStatus("Uploading start frame...", "Gradio /gradio_api/upload")
            uploadToGradio(base, it, req.hfToken)
        }
        val endFile = req.endImageUri?.let {
            onStatus("Uploading end frame...", "Gradio /gradio_api/upload")
            uploadToGradio(base, it, req.hfToken)
        }
        val genMode = if (firstFile != null && endFile != null) "Interpolate" else "Image-to-Video"
        val clampedH = req.height.coerceIn(256, 1280)
        val clampedW = req.width.coerceIn(256, 1280)
        val data = JSONArray().apply {
            put(firstFile ?: JSONObject.NULL)
            put(endFile ?: JSONObject.NULL)
            put(req.prompt)
            put(JSONObject.NULL)
            put(genMode)
            put(req.enhancePrompt)
            put(req.seed.coerceIn(0L, 2147483647L))
            put(req.randomizeSeed)
            put(clampedH)
            put(clampedW)
            put(req.cameraLora.ifBlank { "No LoRA" })
            put(JSONObject.NULL)
        }
        val resultArr = callGradioSpace(base, req.backend.endpoint, data, req.hfToken, onStatus)
        val videoUrl = extractGradioFileUrl(resultArr.opt(0), base)
            ?: throw IllegalStateException("No video returned by LTX-2 Turbo Space.")
        val localFile = downloadVideo(videoUrl, req.hfToken, outputDir, onStatus)
        return VideoGenerationItem(
            id = UUID.randomUUID().toString(),
            prompt = req.prompt,
            enhancedPrompt = "",
            backendTitle = "LTX-2 Turbo",
            localPath = localFile.absolutePath,
            seed = req.seed,
            width = clampedW,
            height = clampedH,
            durationSec = req.durationSec
        )
    }

    private fun generateWan22Fast(
        req: VideoGenRequest,
        outputDir: File,
        onStatus: (String, String) -> Unit
    ): VideoGenerationItem {
        val imgUri = req.startImageUri
            ?: throw IllegalArgumentException("Wan 2.2 Fast requires a Start Image (I2V).")
        onStatus("Encoding start frame...", "Preparing base64 JPEG")
        val dataUri = uriToJpegDataUri(imgUri, maxDim = 1024, quality = 85)
        val data = JSONArray().apply {
            put(dataUri)
            put(req.prompt)
            put(req.steps.coerceIn(4, 16))
            put(req.negativePrompt)
            put(req.durationSec.coerceIn(1f, 5f).toDouble())
            put(1.0)
            put(1.0)
            put(req.seed.coerceIn(0L, 2147483647L))
            put(req.randomizeSeed)
        }
        val base = req.backend.spaceUrl
        val resultArr = callGradioSpace(base, req.backend.endpoint, data, req.hfToken, onStatus)
        val videoUrl = extractGradioFileUrl(resultArr.opt(0), base)
            ?: throw IllegalStateException("No video returned by Wan 2.2 Fast Space.")
        val localFile = downloadVideo(videoUrl, req.hfToken, outputDir, onStatus)
        return VideoGenerationItem(
            id = UUID.randomUUID().toString(),
            prompt = req.prompt,
            enhancedPrompt = "",
            backendTitle = "Wan 2.2 Fast",
            localPath = localFile.absolutePath,
            seed = req.seed,
            width = req.width,
            height = req.height,
            durationSec = req.durationSec
        )
    }

    private suspend fun generateComfyUi(
        req: VideoGenRequest,
        outputDir: File,
        onStatus: (String, String) -> Unit
    ): VideoGenerationItem {
        val base = req.comfyUiUrl.trim().trimEnd('/')
        if (base.isBlank()) throw IllegalArgumentException("Enter your ComfyUI server URL in Settings first.")

        val escapedPrompt = JSONObject.quote(req.prompt).removeSurrounding("\"")
        val escapedNeg = JSONObject.quote(req.negativePrompt).removeSurrounding("\"")
        val workflowText = req.comfyWorkflowJson
            .replace("{{PROMPT}}", escapedPrompt)
            .replace("{{NEGATIVE_PROMPT}}", escapedNeg)
            .replace("{{SEED}}", req.seed.toString())
            .replace("{{WIDTH}}", req.width.toString())
            .replace("{{HEIGHT}}", req.height.toString())

        val workflowObj = JSONObject(workflowText)
        val wrapper = JSONObject().apply {
            put("prompt", workflowObj)
            put("client_id", "openstudio-${UUID.randomUUID().toString().take(8)}")
        }

        onStatus("Submitting to ComfyUI...", base)
        val postReq = Request.Builder()
            .url("$base/prompt")
            .post(wrapper.toString().toRequestBody(jsonMedia))
            .build()
        val promptId = client.newCall(postReq).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IllegalStateException("ComfyUI HTTP ${resp.code}: ${body.take(260)}")
            JSONObject(body).optString("prompt_id")
                .ifBlank { throw IllegalStateException("ComfyUI did not return a prompt_id.") }
        }

        repeat(150) { attempt ->
            delay(2000)
            onStatus("Rendering on ComfyUI...", "Job $promptId · ${attempt * 2}s")
            val histReq = Request.Builder().url("$base/history/$promptId").get().build()
            val foundFile = client.newCall(histReq).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val raw = resp.body?.string().orEmpty()
                val root = runCatching { JSONObject(raw) }.getOrNull() ?: return@use null
                val job = root.optJSONObject(promptId) ?: return@use null
                val outputs = job.optJSONObject("outputs") ?: return@use null
                val keys = outputs.keys()
                while (keys.hasNext()) {
                    val nodeOut = outputs.optJSONObject(keys.next()) ?: continue
                    val list = nodeOut.optJSONArray("gifs")
                        ?: nodeOut.optJSONArray("videos")
                        ?: nodeOut.optJSONArray("images")
                        ?: continue
                    if (list.length() > 0) {
                        val item = list.getJSONObject(0)
                        val fn = item.optString("filename")
                        if (fn.isNotBlank()) {
                            return@use Triple(fn, item.optString("subfolder", ""), item.optString("type", "output"))
                        }
                    }
                }
                null
            }
            if (foundFile != null) {
                val (fn, sub, type) = foundFile
                val viewUrl = "$base/view?filename=${URLEncoder.encode(fn, "UTF-8")}" +
                    "&subfolder=${URLEncoder.encode(sub, "UTF-8")}&type=${URLEncoder.encode(type, "UTF-8")}"
                val localFile = downloadVideo(viewUrl, "", outputDir, onStatus)
                return VideoGenerationItem(
                    id = UUID.randomUUID().toString(),
                    prompt = req.prompt,
                    enhancedPrompt = "",
                    backendTitle = "ComfyUI",
                    localPath = localFile.absolutePath,
                    seed = req.seed,
                    width = req.width,
                    height = req.height,
                    durationSec = req.durationSec
                )
            }
        }
        throw IllegalStateException("ComfyUI job timed out after 5 minutes.")
    }

    suspend fun probeSpaceEndpoints(spaceUrl: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeSpaceUrl(spaceUrl)
            val req = Request.Builder().url("$base/gradio_api/info").get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                val root = JSONObject(resp.body?.string().orEmpty())
                val eps = root.optJSONObject("named_endpoints")?.keys()?.asSequence()?.toList().orEmpty()
                if (eps.isEmpty()) "Reachable, no named endpoints listed."
                else "OK · Endpoints: ${eps.joinToString(", ")}"
            }
        }
    }

    private fun normalizeSpaceUrl(raw: String): String {
        val cleaned = raw.trim().trimEnd('/')
        if (cleaned.startsWith("https://huggingface.co/spaces/")) {
            val slug = cleaned.removePrefix("https://huggingface.co/spaces/").trimEnd('/')
            return "https://${slug.replace("/", "-").replace("_", "-").lowercase()}.hf.space"
        }
        return cleaned
    }

    private fun uploadToGradio(spaceUrl: String, uri: Uri, hfToken: String): JSONObject {
        val tempFile = File.createTempFile("upload_", ".jpg", context.cacheDir)
        try {
            val bytes = uriToJpegBytes(uri, maxDim = 1280, quality = 90)
            FileOutputStream(tempFile).use { it.write(bytes) }
            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("files", tempFile.name, tempFile.asRequestBody("image/jpeg".toMediaType()))
                .build()
            val rb = Request.Builder().url("$spaceUrl/gradio_api/upload").post(body)
            if (hfToken.isNotBlank()) rb.header("Authorization", "Bearer ${hfToken.trim()}")
            val path = client.newCall(rb.build()).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException("Upload failed (${resp.code}): ${raw.take(200)}")
                JSONArray(raw).optString(0).ifBlank { throw IllegalStateException("Empty upload path.") }
            }
            return JSONObject().apply {
                put("path", path)
                put("meta", JSONObject().apply { put("_type", "gradio.FileData") })
            }
        } finally {
            tempFile.delete()
        }
    }

    private fun callGradioSpace(
        spaceUrl: String,
        endpoint: String,
        data: JSONArray,
        hfToken: String,
        onStatus: (String, String) -> Unit
    ): JSONArray {
        val normalizedEp = if (endpoint.startsWith("/")) endpoint else "/$endpoint"
        val postUrl = "$spaceUrl/gradio_api/call$normalizedEp"
        val payload = JSONObject().apply { put("data", data) }
        onStatus("Joining GPU queue...", "$spaceUrl$normalizedEp")
        val postBuilder = Request.Builder()
            .url(postUrl)
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMedia))
        if (hfToken.isNotBlank()) postBuilder.header("Authorization", "Bearer ${hfToken.trim()}")
        val eventId = client.newCall(postBuilder.build()).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IllegalStateException("Space HTTP ${resp.code}: ${raw.take(240)}")
            JSONObject(raw).optString("event_id").ifBlank { throw IllegalStateException("No event_id returned.") }
        }
        val sseBuilder = Request.Builder()
            .url("$postUrl/$eventId")
            .header("Accept", "text/event-stream")
            .get()
        if (hfToken.isNotBlank()) sseBuilder.header("Authorization", "Bearer ${hfToken.trim()}")
        client.newCall(sseBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("SSE HTTP ${resp.code}")
            val reader = BufferedReader(InputStreamReader(resp.body!!.byteStream(), Charsets.UTF_8))
            var currentEvent = ""
            while (true) {
                val line = reader.readLine() ?: break
                if (line.startsWith("event:")) {
                    currentEvent = line.removePrefix("event:").trim()
                } else if (line.startsWith("data:")) {
                    val dataText = line.removePrefix("data:").trim()
                    when (currentEvent) {
                        "complete" -> return JSONArray(dataText)
                        "error" -> throw IllegalStateException("ZeroGPU / Space error: ${dataText.take(360)}")
                        "generating" -> onStatus("Synthesizing frames on GPU...", dataText.take(120))
                        "heartbeat" -> onStatus("In GPU queue · rendering...", "Connected live")
                        else -> if (dataText.isNotBlank() && dataText != "null") {
                            onStatus("Status: $currentEvent", dataText.take(120))
                        }
                    }
                }
            }
        }
        throw IllegalStateException("Stream ended before completion.")
    }

    private fun extractGradioFileUrl(obj: Any?, spaceUrl: String): String? {
        if (obj == null || obj == JSONObject.NULL) return null
        if (obj is String && obj.startsWith("http")) return obj
        if (obj is JSONObject) {
            obj.optString("url", "").takeIf { it.startsWith("http") }?.let { return it }
            obj.optJSONObject("video")?.let { vid -> extractGradioFileUrl(vid, spaceUrl)?.let { return it } }
            val path = obj.optString("path", "")
            if (path.isNotBlank() && path != "null") return "$spaceUrl/gradio_api/file=$path"
        }
        return null
    }

    private fun downloadVideo(url: String, hfToken: String, outputDir: File, onStatus: (String, String) -> Unit): File {
        onStatus("Downloading MP4...", url.take(64))
        if (!outputDir.exists()) outputDir.mkdirs()
        val target = File(outputDir, "openstudio_${System.currentTimeMillis()}.mp4")
        val rb = Request.Builder().url(url).get()
        if (hfToken.isNotBlank() && url.contains("hf.space")) rb.header("Authorization", "Bearer ${hfToken.trim()}")
        client.newCall(rb.build()).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("Download HTTP ${resp.code}")
            val body = resp.body ?: throw IllegalStateException("Empty download body")
            FileOutputStream(target).use { out -> body.byteStream().copyTo(out) }
        }
        if (target.length() < 1000L) {
            target.delete()
            throw IllegalStateException("Downloaded MP4 was empty or invalid.")
        }
        return target
    }

    fun uriToJpegBytes(uri: Uri, maxDim: Int = 1024, quality: Int = 85): ByteArray {
        val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalArgumentException("Could not open selected image.")
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
        var sample = 1
        while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) sample *= 2
        val decoded = BitmapFactory.decodeByteArray(raw, 0, raw.size, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: throw IllegalArgumentException("Could not decode image.")
        val ratio = minOf(1f, maxDim.toFloat() / maxOf(decoded.width, decoded.height))
        val scaled = if (ratio < 1f) {
            Bitmap.createScaledBitmap(decoded, (decoded.width * ratio).toInt().coerceAtLeast(1), (decoded.height * ratio).toInt().coerceAtLeast(1), true)
        } else decoded
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        return out.toByteArray()
    }

    fun uriToJpegDataUri(uri: Uri, maxDim: Int = 1024, quality: Int = 85): String {
        val b64 = Base64.encodeToString(uriToJpegBytes(uri, maxDim, quality), Base64.NO_WRAP)
        return "data:image/jpeg;base64,$b64"
    }

    suspend fun saveVideoToGallery(localPath: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val src = File(localPath)
            if (!src.exists()) throw IllegalArgumentException("Video file missing.")
            val displayName = "OpenStudio_${System.currentTimeMillis()}.mp4"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/OpenStudioAI")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("MediaStore insert failed.")
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(src).use { input -> input.copyTo(out) }
                } ?: throw IllegalStateException("Output stream failed.")
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Movies/OpenStudioAI/$displayName"
            } else {
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "OpenStudioAI")
                if (!dir.exists()) dir.mkdirs()
                val dst = File(dir, displayName)
                src.copyTo(dst, overwrite = true)
                dst.absolutePath
            }
        }
    }
}
