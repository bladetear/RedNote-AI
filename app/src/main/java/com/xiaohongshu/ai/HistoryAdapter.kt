package com.xiaohongshu.ai

import android.animation.ObjectAnimator
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class HistoryAdapter(
    private val items: MutableList<HistoryRecord>,
    private val onClick: (HistoryRecord) -> Unit
) : RecyclerView.Adapter<HistoryAdapter.VH>() {

    // 当前展开的item position，-1表示无
    private var openedPosition = -1

    inner class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvTopic: TextView = view.findViewById(R.id.tvHistoryTopic)
        val tvStyle: TextView = view.findViewById(R.id.tvHistoryStyle)
        val layoutContent: LinearLayout = view.findViewById(R.id.layoutContent)
        val layoutDelete: LinearLayout = view.findViewById(R.id.layoutDelete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_history, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val record = items[position]
        holder.tvTopic.text = record.topicName
        holder.tvStyle.text = if (record.style == "暂无") "通用" else record.style

        // 根据是否展开设置位移和删除按钮透明度（不动画，直接设置）
        val deleteWidth = holder.layoutDelete.context.resources.getDimensionPixelSize(R.dimen.delete_btn_width).toFloat()
        val targetX = if (openedPosition == position) -deleteWidth else 0f
        holder.layoutContent.translationX = targetX
        holder.layoutDelete.alpha = if (openedPosition == position) 1f else 0f

        // 点击内容区：如果未展开则跳转，如果已展开则收起
        holder.layoutContent.setOnClickListener {
            if (openedPosition == position) {
                closeSwipe(holder, position)
            } else {
                onClick(record)
            }
        }

        // 左滑手势
        holder.layoutContent.setOnTouchListener(SwipeListener(
            onSwipeLeft = {
                if (openedPosition != position) {
                    val prev = openedPosition
                    openedPosition = position
                    if (prev != -1) notifyItemChanged(prev)
                    animateContent(holder.layoutContent, -deleteWidth, holder.layoutDelete)
                }
            },
            onSwipeRight = {
                if (openedPosition == position) {
                    closeSwipe(holder, position)
                }
            }
        ))

        // 垃圾桶点击删除
        holder.layoutDelete.setOnClickListener {
            val pos = holder.adapterPosition
            if (pos != RecyclerView.NO_ID.toInt()) {
                openedPosition = -1
                val r = items[pos]
                HistoryManager.delete(holder.layoutDelete.context, r.id)
                items.removeAt(pos)
                notifyItemRemoved(pos)
            }
        }
    }

    private fun closeSwipe(holder: VH, position: Int) {
        openedPosition = -1
        animateContent(holder.layoutContent, 0f, holder.layoutDelete)
    }

    private fun animateContent(view: View, toX: Float, deleteView: View) {
        val sliding = ObjectAnimator.ofFloat(view, "translationX", view.translationX, toX).apply {
            duration = 250
        }
        val targetAlpha = if (toX < 0f) 1f else 0f
        val fading = ObjectAnimator.ofFloat(deleteView, "alpha", deleteView.alpha, targetAlpha).apply {
            duration = 250
        }
        sliding.start()
        fading.start()
    }

    override fun getItemCount() = items.size

    fun closeAll() {
        if (openedPosition != -1) {
            val prev = openedPosition
            openedPosition = -1
            notifyItemChanged(prev)
        }
    }

    fun getItem(pos: Int) = items[pos]

    fun removeAt(pos: Int) {
        items.removeAt(pos)
        notifyItemRemoved(pos)
    }

    fun updateData(newItems: List<HistoryRecord>) {
        openedPosition = -1
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }
}
