package com.xiaohongshu.ai

import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader

class ClaudeApiService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
        .build()

    fun streamGenerate(
        userInput: String,
        style: String,
        onToken: (String) -> Unit,
        onComplete: () -> Unit,
        onError: (String) -> Unit
    ) {
        val styleHint = if (style == "暂无") "" else "，文案风格为【$style】"
        val prompt = """
你是一位专业的小红书爆款文案创作师。请根据用户提供的内容$styleHint，生成3套不同风格的小红书文案。

严格按照以下JSON格式输出，不要输出任何其他内容：
{
  "titles": ["标题1", "标题2", "标题3"],
  "bodies": ["正文1（含emoji，200字左右）", "正文2（含emoji，200字左右）", "正文3（含emoji，200字左右）"],
  "tags": ["#标签1 #标签2 #标签3 #标签4 #标签5", "#标签1 #标签2 #标签3 #标签4 #标签5", "#标签1 #标签2 #标签3 #标签4 #标签5"]
}

用户内容：$userInput
        """.trimIndent()

        val body = JSONObject().apply {
            put("model", Config.CLAUDE_MODEL)
            put("max_tokens", 2000)
            put("stream", true)
            put("messages", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", prompt)
                })
            })
        }

        val request = Request.Builder()
            .url(Config.CLAUDE_API_URL)
            .addHeader("x-api-key", Config.CLAUDE_API_KEY)
            .addHeader("anthropic-version", "2023-06-01")
            .addHeader("content-type", "application/json")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                onError(e.message ?: "网络错误")
            }

            override fun onResponse(call: Call, response: Response) {
                if (!response.isSuccessful) {
                    onError("API错误: ${response.code}")
                    return
                }
                val reader = BufferedReader(InputStreamReader(response.body!!.byteStream()))
                val accumulated = StringBuilder()
                try {
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        val l = line ?: continue
                        if (l.startsWith("data: ")) {
                            val data = l.removePrefix("data: ").trim()
                            if (data == "[DONE]") break
                            try {
                                val json = JSONObject(data)
                                val delta = json.optJSONObject("delta")
                                val text = delta?.optString("text") ?: ""
                                if (text.isNotEmpty()) {
                                    accumulated.append(text)
                                    onToken(accumulated.toString())
                                }
                            } catch (_: Exception) {}
                        }
                    }
                    onComplete()
                } catch (e: Exception) {
                    onError(e.message ?: "读取错误")
                } finally {
                    reader.close()
                }
            }
        })
    }
}
