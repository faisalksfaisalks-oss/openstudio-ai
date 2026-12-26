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
                VideoBackend.LTX_2_5 -> generateLtx25(req, outputDir, onStatus)
                VideoBackend.LTX_2_3 -> generateLtx23(req, outputDir, onStatus)
                VideoBackend.LTX_2_TURBO -> generateLtx2Turbo(req, outputDir, onStatus)
                VideoBackend.WAN_2_2_FAST -> generateWan22Fast(req, outputDir, onStatus)
                VideoBackend.COMFY_UI -> generateComfyUi(req, outputDir, onStatus)
                VideoBackend.CUSTOM_SPACE -> {
                    throw IllegalStateException("Use 'Check API' to inspect the custom Space, or open it in browser. Direct API preset supports LTX-2.5, LTX-2.3, LTX-2 Turbo, Wan 2.2 Fast, and ComfyUI.")
                }
            }
        }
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
        val data = JSONArray().apply {
            put(req.prompt)
            put(startFile ?: JSONObject.NULL)
            put(req.height.coerceIn(512, 1536))
            put(req.width.coerceIn(512, 1536))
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
            backendTitle = req.backend.title,
            localPath = localFile.absolutePath,
            seed = usedSeed,
            width = req.width,
            height = req.height,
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
        val data = JSONArray().apply {
            put(startFile ?: JSONObject.NULL)
            put(req.prompt)
            put(req.durationSec.coerceIn(1f, 5f).toDouble())
            put(req.enhancePrompt)
            put(req.seed.coerceIn(0L, 2147483647L))
            put(req.randomizeSeed)
            put(req.height.coerceIn(512, 1536))
            put(req.width.coerceIn(512, 1536))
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
            backendTitle = req.backend.title,
            localPath = localFile.absolutePath,
            seed = usedSeed,
            width = req.width,
            height = req.height,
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
        val data = JSONArray().apply {
            put(firstFile ?: JSONObject.NULL)
            put(endFile ?: JSONObject.NULL)
            put(req.prompt)
            put(JSONObject.NULL) // input_video
            put(genMode)
            put(req.enhancePrompt)
            put(req.seed.coerceIn(0L, 2147483647L))
            put(req.randomizeSeed)
            put(req.height.coerceIn(256, 1280))
            put(req.width.coerceIn(256, 1280))
            put(req.cameraLora.ifBlank { "No LoRA" })
            put(JSONObject.NULL) // audio_path
        }
        val resultArr = callGradioSpace(base, req.backend.endpoint, data, req.hfToken, onStatus)
        val videoUrl = extractGradioFileUrl(resultArr.opt(0), base)
            ?: throw IllegalStateException("No video returned by LTX-2 Turbo Space.")
        val localFile = downloadVideo(videoUrl, req.hfToken, outputDir, onStatus)
        return VideoGenerationItem(
            id = UUID.randomUUID().toString(),
            prompt = req.prompt,
            enhancedPrompt = "",
            backendTitle = req.backend.title,
            localPath = localFile.absolutePath,
            seed = req.seed,
            width = req.width,
            height = req.height,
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
        onStatus("Encoding image...", "Preparing base64 frame")
        val dataUri = uriToJpegDataUri(imgUri, maxDim = 1024, quality = 85)
        val data = JSONArray().apply {
            put(dataUri)
            put(req.prompt)
            put(req.steps.coerceIn(4, 16))
            put(req.negativePrompt)
            put(req.durationSec.coerceIn(1f, 5f).toDouble())
            put(1.0) // guidance_scale
            put(1.0) // guidance_scale_2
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
            backendTitle = req.backend.title,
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
        if (base.isBlank()) throw IllegalArgumentException("Enter your ComfyUI server URL first.")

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

        // Poll /history/{promptId} up to ~5 minutes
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
                .addFormDataPart(
                    "files",
                    tempFile.name,
                    tempFile.asRequestBody("image/jpeg".toMediaType())
                )
                .build()

            val rb = Request.Builder()
                .url("$spaceUrl/gradio_api/upload")
                .post(body)
            if (hfToken.isNotBlank()) rb.header("Authorization", "Bearer ${hfToken.trim()}")

            val path = client.newCall(rb.build()).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException("Image upload failed (${resp.code}): ${raw.take(200)}")
                val arr = JSONArray(raw)
                arr.optString(0).ifBlank { throw IllegalStateException("Gradio upload returned empty path.") }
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
            if (!resp.isSuccessful) {
                throw IllegalStateException("Space returned HTTP ${resp.code}: ${raw.take(240)}")
            }
            JSONObject(raw).optString("event_id")
                .ifBlank { throw IllegalStateException("Space did not return event_id.") }
        }

        val sseBuilder = Request.Builder()
            .url("$postUrl/$eventId")
            .header("Accept", "text/event-stream")
            .get()
        if (hfToken.isNotBlank()) sseBuilder.header("Authorization", "Bearer ${hfToken.trim()}")

        client.newCall(sseBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("SSE stream failed HTTP ${resp.code}")
            }
            val reader = BufferedReader(InputStreamReader(resp.body!!.byteStream(), Charsets.UTF_8))
            var currentEvent = ""
            while (true) {
                val line = reader.readLine() ?: break
                if (line.startsWith("event:")) {
                    currentEvent = line.removePrefix("event:").trim()
                } else if (line.startsWith("data:")) {
                    val dataText = line.removePrefix("data:").trim()
                    when (currentEvent) {
                        "complete" -> {
                            return JSONArray(dataText)
                        }
                        "error" -> {
                            val clean = dataText.take(360)
                            throw IllegalStateException("ZeroGPU / Space error: $clean")
                        }
                        "generating" -> {
                            onStatus("Generating video on GPU...", dataText.take(120))
                        }
                        "heartbeat" -> {
                            onStatus("Waiting / rendering on GPU...", "Connected (live queue)")
                        }
                        else -> {
                            if (dataText.isNotBlank() && dataText != "null") {
                                onStatus("Status: $currentEvent", dataText.take(120))
                            }
                        }
                    }
                }
            }
        }
        throw IllegalStateException("Stream ended without a completed video.")
    }

    private fun extractGradioFileUrl(obj: Any?, spaceUrl: String): String? {
        if (obj == null || obj == JSONObject.NULL) return null
        if (obj is String && obj.startsWith("http")) return obj
        if (obj is JSONObject) {
            obj.optString("url", "").takeIf { it.startsWith("http") }?.let { return it }
            obj.optJSONObject("video")?.let { vid ->
                extractGradioFileUrl(vid, spaceUrl)?.let { return it }
            }
            val path = obj.optString("path", "")
            if (path.isNotBlank() && path != "null") {
                return "$spaceUrl/gradio_api/file=$path"
            }
        }
        return null
    }

    private fun downloadVideo(
        url: String,
        hfToken: String,
        outputDir: File,
        onStatus: (String, String) -> Unit
    ): File {
        onStatus("Downloading video...", url.take(60))
        if (!outputDir.exists()) outputDir.mkdirs()
        val target = File(outputDir, "openstudio_${System.currentTimeMillis()}.mp4")
        val rb = Request.Builder().url(url).get()
        if (hfToken.isNotBlank() && url.contains("hf.space")) {
            rb.header("Authorization", "Bearer ${hfToken.trim()}")
        }
        client.newCall(rb.build()).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("Video download HTTP ${resp.code}")
            val body = resp.body ?: throw IllegalStateException("Empty video download body")
            FileOutputStream(target).use { out ->
                body.byteStream().copyTo(out)
            }
        }
        if (target.length() < 1000L) {
            target.delete()
            throw IllegalStateException("Downloaded video file was empty or invalid.")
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
                } ?: throw IllegalStateException("Could not open gallery output stream.")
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
