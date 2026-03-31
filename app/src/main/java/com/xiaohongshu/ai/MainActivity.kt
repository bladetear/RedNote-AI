package com.xiaohongshu.ai

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup

class MainActivity : AppCompatActivity() {

    private lateinit var etInput: EditText
    private lateinit var chipGroup: ChipGroup
    private lateinit var btnGenerate: Button
    private lateinit var panelCreate: View
    private lateinit var panelHistory: View
    private lateinit var tabCreate: TextView
    private lateinit var tabHistory: TextView
    private lateinit var rvHistory: RecyclerView
    private lateinit var tvHistoryEmpty: TextView

    private lateinit var tvTopTitle: TextView

    private val styles = listOf("日常分享", "种草", "攻略", "探店打卡", "吐槽", "经验分享", "暂无")
    private var selectedStyle = "暂无"
    private lateinit var historyAdapter: HistoryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        etInput = findViewById(R.id.etInput)
        chipGroup = findViewById(R.id.chipGroup)
        btnGenerate = findViewById(R.id.btnGenerate)
        panelCreate = findViewById(R.id.panelCreate)
        panelHistory = findViewById(R.id.panelHistory)
        tabCreate = findViewById(R.id.tabCreate)
        tabHistory = findViewById(R.id.tabHistory)
        rvHistory = findViewById(R.id.rvHistory)
        tvHistoryEmpty = findViewById(R.id.tvHistoryEmpty)
        tvTopTitle = findViewById(R.id.tvTopTitle)

        setupStyleChips()
        setupHistory()
        setupTabs()

        btnGenerate.setOnClickListener {
            val input = etInput.text.toString().trim()
            if (input.isEmpty()) {
                Toast.makeText(this, "请输入内容", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val intent = Intent(this, ResultActivity::class.java).apply {
                putExtra("input_text", input)
                putExtra("style", selectedStyle)
            }
            startActivity(intent)
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
        }
    }

    override fun onResume() {
        super.onResume()
        refreshHistory()
    }

    private fun setupTabs() {
        tabCreate.setOnClickListener { switchTab(true) }
        tabHistory.setOnClickListener { switchTab(false) }
    }

    private fun switchTab(isCreate: Boolean) {
        if (isCreate) {
            panelCreate.visibility = View.VISIBLE
            panelHistory.visibility = View.GONE
            tabCreate.setBackgroundColor(Color.parseColor("#CC0000"))
            tabCreate.setTextColor(Color.WHITE)
            tabHistory.setBackgroundColor(Color.WHITE)
            tabHistory.setTextColor(Color.parseColor("#CC0000"))
            tvTopTitle.text = "创作你的爆款"
        } else {
            panelCreate.visibility = View.GONE
            panelHistory.visibility = View.VISIBLE
            tabCreate.setBackgroundColor(Color.WHITE)
            tabCreate.setTextColor(Color.parseColor("#CC0000"))
            tabHistory.setBackgroundColor(Color.parseColor("#CC0000"))
            tabHistory.setTextColor(Color.WHITE)
            tvTopTitle.text = "历史记录"
            refreshHistory()
        }
    }

    private fun setupStyleChips() {
        styles.forEach { style ->
            val chip = Chip(this).apply {
                text = style
                isCheckable = true
                isChecked = style == "暂无"
                setChipBackgroundColorResource(R.color.chip_background_selector)
                setTextColor(resources.getColorStateList(R.color.chip_text_selector, theme))
            }
            chip.setOnClickListener {
                selectedStyle = style
                for (i in 0 until chipGroup.childCount) {
                    (chipGroup.getChildAt(i) as? Chip)?.isChecked = false
                }
                chip.isChecked = true
            }
            chipGroup.addView(chip)
        }
    }

    private fun setupHistory() {
        historyAdapter = HistoryAdapter(mutableListOf()) { record ->
            val intent = Intent(this, ResultActivity::class.java).apply {
                putExtra("input_text", record.inputText)
                putExtra("style", record.style)
                putExtra("from_history", true)
                putExtra("history_id", record.id)
                putExtra("titles", record.titles.toTypedArray())
                putExtra("bodies", record.bodies.toTypedArray())
                putExtra("tags", record.tags.toTypedArray())
            }
            startActivity(intent)
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
        }

        rvHistory.layoutManager = LinearLayoutManager(this)
        rvHistory.adapter = historyAdapter

        // 点击空白处收起所有展开的历史记录
        rvHistory.setOnTouchListener { _, _ ->
            historyAdapter.closeAll()
            false
        }
    }

    private fun refreshHistory() {
        val records = HistoryManager.getAll(this)
        historyAdapter.updateData(records)
        updateEmptyState()
    }

    private fun updateEmptyState() {
        tvHistoryEmpty.visibility = if (historyAdapter.itemCount == 0) View.VISIBLE else View.GONE
    }
}
