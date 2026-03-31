package com.xiaohongshu.ai

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.UUID

class ResultActivity : AppCompatActivity() {

    private lateinit var tvTitle1: TextView
    private lateinit var tvTitle2: TextView
    private lateinit var tvTitle3: TextView
    private lateinit var tvBody1: TextView
    private lateinit var tvBody2: TextView
    private lateinit var tvBody3: TextView
    private lateinit var tvTag1: TextView
    private lateinit var tvTag2: TextView
    private lateinit var tvTag3: TextView

    private lateinit var dot1: View
    private lateinit var dot2: View
    private lateinit var dot3: View
    private lateinit var loadingLayout: View
    private lateinit var resultLayout: View
    private lateinit var btnBack: View

    private val mainHandler = Handler(Looper.getMainLooper())
    private val apiService = ClaudeApiService()
    private var dotAnimatorSet: AnimatorSet? = null
    private val placeholderAnimators = mutableMapOf<TextView, AnimatorSet>()

    private val titles = Array(3) { "" }
    private val bodies = Array(3) { "" }
    private val tags = Array(3) { "" }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_result)

        bindViews()

        val fromHistory = intent.getBooleanExtra("from_history", false)
        val inputText = intent.getStringExtra("input_text") ?: ""
        val style = intent.getStringExtra("style") ?: "暂无"

        btnBack.setOnClickListener {
            finish()
            overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
        }

        if (fromHistory) {
            val histTitles = intent.getStringArrayExtra("titles") ?: emptyArray()
            val histBodies = intent.getStringArrayExtra("bodies") ?: emptyArray()
            val histTags = intent.getStringArrayExtra("tags") ?: emptyArray()
            for (i in 0..2) {
                titles[i] = histTitles.getOrElse(i) { "" }
                bodies[i] = histBodies.getOrElse(i) { "" }
                tags[i] = histTags.getOrElse(i) { "" }
            }
            loadingLayout.visibility = View.GONE
            resultLayout.visibility = View.VISIBLE
            populateDirectly()
        } else {
            loadingLayout.visibility = View.VISIBLE
            resultLayout.visibility = View.VISIBLE
            startDotAnimation()
            startAllPlaceholders()
            fetchContentStreaming(inputText, style)
        }
    }

    private fun bindViews() {
        dot1 = findViewById(R.id.dot1)
        dot2 = findViewById(R.id.dot2)
        dot3 = findViewById(R.id.dot3)
        loadingLayout = findViewById(R.id.loadingLayout)
        resultLayout = findViewById(R.id.resultLayout)
        btnBack = findViewById(R.id.btnBack)

        val cardTitle1 = findViewById<View>(R.id.cardTitle1)
        val cardTitle2 = findViewById<View>(R.id.cardTitle2)
        val cardTitle3 = findViewById<View>(R.id.cardTitle3)
        val cardBody1 = findViewById<View>(R.id.cardBody1)
        val cardBody2 = findViewById<View>(R.id.cardBody2)
        val cardBody3 = findViewById<View>(R.id.cardBody3)
        val cardTag1 = findViewById<View>(R.id.cardTag1)
        val cardTag2 = findViewById<View>(R.id.cardTag2)
        val cardTag3 = findViewById<View>(R.id.cardTag3)

        tvTitle1 = cardTitle1.findViewById(R.id.tvContent)
        tvTitle2 = cardTitle2.findViewById(R.id.tvContent)
        tvTitle3 = cardTitle3.findViewById(R.id.tvContent)
        tvBody1 = cardBody1.findViewById(R.id.tvContent)
        tvBody2 = cardBody2.findViewById(R.id.tvContent)
        tvBody3 = cardBody3.findViewById(R.id.tvContent)
        tvTag1 = cardTag1.findViewById(R.id.tvContent)
        tvTag2 = cardTag2.findViewById(R.id.tvContent)
        tvTag3 = cardTag3.findViewById(R.id.tvContent)

        cardTitle1.findViewById<TextView>(R.id.tvVersion).text = "版本 1"
        cardTitle2.findViewById<TextView>(R.id.tvVersion).text = "版本 2"
        cardTitle3.findViewById<TextView>(R.id.tvVersion).text = "版本 3"
        cardBody1.findViewById<TextView>(R.id.tvVersion).text = "版本 1"
        cardBody2.findViewById<TextView>(R.id.tvVersion).text = "版本 2"
        cardBody3.findViewById<TextView>(R.id.tvVersion).text = "版本 3"
        cardTag1.findViewById<TextView>(R.id.tvVersion).text = "版本 1"
        cardTag2.findViewById<TextView>(R.id.tvVersion).text = "版本 2"
        cardTag3.findViewById<TextView>(R.id.tvVersion).text = "版本 3"

        cardTitle1.findViewById<Button>(R.id.btnCopy).setOnClickListener { copyText(titles[0]) }
        cardTitle2.findViewById<Button>(R.id.btnCopy).setOnClickListener { copyText(titles[1]) }
        cardTitle3.findViewById<Button>(R.id.btnCopy).setOnClickListener { copyText(titles[2]) }
        cardBody1.findViewById<Button>(R.id.btnCopy).setOnClickListener { copyText(bodies[0]) }
        cardBody2.findViewById<Button>(R.id.btnCopy).setOnClickListener { copyText(bodies[1]) }
        cardBody3.findViewById<Button>(R.id.btnCopy).setOnClickListener { copyText(bodies[2]) }
        cardTag1.findViewById<Button>(R.id.btnCopy).setOnClickListener { copyText(tags[0]) }
        cardTag2.findViewById<Button>(R.id.btnCopy).setOnClickListener { copyText(tags[1]) }
        cardTag3.findViewById<Button>(R.id.btnCopy).setOnClickListener { copyText(tags[2]) }
    }

    private fun copyText(text: String) {
        if (text.isNotEmpty()) {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("xiaohongshu", text))
            Toast.makeText(this, "已复制", Toast.LENGTH_SHORT).show()
        }
    }

    private fun allTextViews() = listOf(
        tvTitle1, tvTitle2, tvTitle3,
        tvBody1, tvBody2, tvBody3,
        tvTag1, tvTag2, tvTag3
    )

    private fun startAllPlaceholders() {
        allTextViews().forEach { tv ->
            tv.text = "AI 生成中..."
            tv.setTextColor(0xFFBBBBBB.toInt())
            val anim = ObjectAnimator.ofFloat(tv, "alpha", 1f, 0.3f, 1f).apply {
                duration = 900
                repeatCount = ValueAnimator.INFINITE
            }
            val set = AnimatorSet().apply { play(anim); start() }
            placeholderAnimators[tv] = set
        }
    }

    private fun stopPlaceholder(tv: TextView) {
        placeholderAnimators[tv]?.cancel()
        placeholderAnimators.remove(tv)
        tv.alpha = 1f
        tv.setTextColor(0xFF333333.toInt())
        // 不清空文字，由队列逐字覆盖
        tv.text = ""
    }

    private fun startDotAnimation() {
        val dots = listOf(dot1, dot2, dot3)
        val animators = dots.mapIndexed { index, dot ->
            ObjectAnimator.ofFloat(dot, "translationY", 0f, -12f, 0f).apply {
                duration = 600
                startDelay = (index * 180).toLong()
                repeatCount = ValueAnimator.INFINITE
            }
        }
        dotAnimatorSet = AnimatorSet().apply { playTogether(animators); start() }
    }

    private fun tvForKey(field: String, index: Int): TextView? = when (field) {
        "titles" -> listOf(tvTitle1, tvTitle2, tvTitle3).getOrNull(index)
        "bodies" -> listOf(tvBody1, tvBody2, tvBody3).getOrNull(index)
        "tags"   -> listOf(tvTag1, tvTag2, tvTag3).getOrNull(index)
        else -> null
    }

    private fun arrayForKey(field: String): Array<String>? = when (field) {
        "titles" -> titles
        "bodies" -> bodies
        "tags"   -> tags
        else -> null
    }

    private fun fetchContentStreaming(input: String, style: String) {
        var rawAccumulated = ""
        apiService.streamGenerate(
            userInput = input,
            style = style,
            onToken = { accumulated -> rawAccumulated = accumulated },
            onComplete = {
                mainHandler.post {
                    dotAnimatorSet?.cancel()
                    loadingLayout.visibility = View.GONE
                    parseAndStartTypewriter(rawAccumulated, input, style)
                }
            },
            onError = { error ->
                mainHandler.post {
                    dotAnimatorSet?.cancel()
                    loadingLayout.visibility = View.GONE
                    allTextViews().forEach { stopPlaceholder(it) }
                    Toast.makeText(this, "生成失败: $error", Toast.LENGTH_LONG).show()
                }
            }
        )
    }

    private fun parseAndStartTypewriter(raw: String, inputText: String, style: String) {
        try {
            val jsonStart = raw.indexOf('{')
            val jsonEnd = raw.lastIndexOf('}')
            if (jsonStart == -1 || jsonEnd == -1) throw Exception("无法解析")
            val json = JSONObject(raw.substring(jsonStart, jsonEnd + 1))
            val titlesArr = json.getJSONArray("titles")
            val bodiesArr = json.getJSONArray("bodies")
            val tagsArr   = json.getJSONArray("tags")
            for (i in 0..2) {
                titles[i] = titlesArr.optString(i, "")
                bodies[i] = bodiesArr.optString(i, "")
                tags[i]   = tagsArr.optString(i, "")
            }
            // 停止所有占位动画
            allTextViews().forEach { stopPlaceholder(it) }
            // 按顺序：title0->title1->title2->body0->body1->body2->tag0->tag1->tag2
            val sequence = listOf(
                tvTitle1 to titles[0], tvTitle2 to titles[1], tvTitle3 to titles[2],
                tvBody1  to bodies[0], tvBody2  to bodies[1], tvBody3  to bodies[2],
                tvTag1   to tags[0],   tvTag2   to tags[1],   tvTag3   to tags[2]
            )
            typeSequence(sequence, 0)
            fetchTopicNameAndSave(inputText, style)
        } catch (e: Exception) {
            allTextViews().forEach { stopPlaceholder(it) }
            Toast.makeText(this, "解析失败，请重试", Toast.LENGTH_LONG).show()
        }
    }

    private fun typeSequence(sequence: List<Pair<TextView, String>>, idx: Int) {
        if (idx >= sequence.size) return
        val (tv, text) = sequence[idx]
        typeOneField(tv, text, 0) {
            typeSequence(sequence, idx + 1)
        }
    }

    private fun typeOneField(tv: TextView, text: String, charIdx: Int, onDone: () -> Unit) {
        if (charIdx >= text.length) { onDone(); return }
        tv.append(text[charIdx].toString())
        mainHandler.postDelayed({ typeOneField(tv, text, charIdx + 1, onDone) }, 18L)
    }

    private fun populateDirectly() {
        tvTitle1.text = titles[0]; tvTitle2.text = titles[1]; tvTitle3.text = titles[2]
        tvBody1.text = bodies[0]; tvBody2.text = bodies[1]; tvBody3.text = bodies[2]
        tvTag1.text = tags[0]; tvTag2.text = tags[1]; tvTag3.text = tags[2]
    }

    private fun fetchTopicNameAndSave(inputText: String, style: String) {
        val client = okhttp3.OkHttpClient()
        val body = JSONObject().apply {
            put("model", Config.CLAUDE_MODEL)
            put("max_tokens", 50)
            put("messages", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", "请用5个字以内概括以下内容的话题，只输出话题名，不要任何标点或解释：$inputText")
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
        client.newCall(request).enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: IOException) {
                saveHistory(inputText, style, inputText.take(10))
            }
            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                val topicName = try {
                    val respJson = JSONObject(response.body!!.string())
                    respJson.getJSONArray("content").getJSONObject(0).getString("text").trim()
                } catch (e: Exception) { inputText.take(10) }
                saveHistory(inputText, style, topicName)
            }
        })
    }

    private fun saveHistory(inputText: String, style: String, topicName: String) {
        val record = HistoryRecord(
            id = UUID.randomUUID().toString(),
            topicName = topicName,
            inputText = inputText,
            style = style,
            titles = titles.toList(),
            bodies = bodies.toList(),
            tags = tags.toList(),
            timestamp = System.currentTimeMillis()
        )
        HistoryManager.save(this, record)
    }

    override fun onDestroy() {
        super.onDestroy()
        dotAnimatorSet?.cancel()
        placeholderAnimators.values.forEach { it.cancel() }
        mainHandler.removeCallbacksAndMessages(null)
    }
}
