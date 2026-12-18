package io.legado.app.ui.dual

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import io.legado.app.databinding.ViewDualReaderCardBookBinding
import io.legado.app.databinding.ViewDualReaderCardMusicBinding

/**
 * 下屏阅读主页的卡片堆：书籍详情卡片 + 音乐动态卡片。
 * 只有存在受支持的媒体会话时才显示音乐页，否则只有书籍卡片。
 */
class DualReaderCardAdapter(
    private val onBookBinding: (ViewDualReaderCardBookBinding) -> Unit,
    private val onMusicBinding: (ViewDualReaderCardMusicBinding) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private var showMusicPage = false

    @get:Suppress("unused")
    val hasMusicPage: Boolean get() = showMusicPage

    @SuppressLint("NotifyDataSetChanged")
    fun setShowMusicPage(show: Boolean) {
        if (show == showMusicPage) return
        showMusicPage = show
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = if (showMusicPage) 2 else 1

    override fun getItemViewType(position: Int): Int = position

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == 0) {
            val binding = ViewDualReaderCardBookBinding.inflate(inflater, parent, false)
            onBookBinding(binding)
            BookHolder(binding)
        } else {
            val binding = ViewDualReaderCardMusicBinding.inflate(inflater, parent, false)
            onMusicBinding(binding)
            MusicHolder(binding)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        // 页面数量固定为 1 或 2，内容由 presentation 直接更新
    }

    class BookHolder(val binding: ViewDualReaderCardBookBinding) :
        RecyclerView.ViewHolder(binding.root)

    class MusicHolder(val binding: ViewDualReaderCardMusicBinding) :
        RecyclerView.ViewHolder(binding.root)
}
