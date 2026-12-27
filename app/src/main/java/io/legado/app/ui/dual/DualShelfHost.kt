package io.legado.app.ui.dual

import android.content.Context
import android.view.KeyEvent
import androidx.lifecycle.LifecycleOwner
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookSourcePart
import io.legado.app.data.entities.SearchBook
import io.legado.app.data.entities.RssSource
import io.legado.app.data.entities.RssArticle
import io.legado.app.help.config.ThemeConfig

/**
 * 双屏页面控制器与宿主 Activity 之间的接口。
 * 下屏书架 Presentation 和上屏二级/三级页面嵌入式控制器共用同一套页面逻辑。
 */
interface DualShelfHost : LifecycleOwner {

    val hostContext: Context

    fun handleUpperSecondaryKey(event: KeyEvent): Boolean = false
    fun isUpperSecondaryActive(): Boolean = false

    fun onShelfApplyTheme(config: ThemeConfig.Config) = Unit
    fun onShelfBack() = Unit
    fun onShelfExitConfirmed() = Unit
    fun onShelfBookActivated(book: Book, inBookshelf: Boolean = true) = Unit
    fun onShelfBookSelected(book: Book) = Unit
    fun onShelfBookUpdated(book: Book) = Unit
    fun onShelfOpenBookEdit(book: Book) = Unit
    fun onShelfPickImportFiles() = Unit
    fun onShelfRecreate() = Unit
    fun onShelfRefreshReaderPreview() = Unit
    fun onShelfRequestGroupPicker(ids: Set<String>) = Unit
    fun onShelfRequestRemoveSelected(ids: Set<String>) = Unit
    fun onShelfShowExploreBookPreview(book: SearchBook?) = Unit
    fun onShelfOpenBookInfo(book: Book) = Unit
    fun onShelfScreenshotRequested() = Unit
    fun onShelfChangeSource(book: Book) = Unit
    fun onShelfOpenRssArticle(source: RssSource, sortName: String, article: RssArticle) = Unit
    fun showUpperChooser(
        title: String,
        summary: String,
        rows: List<DualRowAdapter.DualRowItem>,
        onBack: (() -> Unit)? = null,
        onPick: (String) -> Unit
    ) = Unit
    fun onShelfRequestBookMenu(book: Book) = Unit
    fun onShelfOpenSourceLogin(sourceUrl: String, type: String = "bookSource") = Unit
    fun onShelfShowRssSourceVariable(sourceUrl: String) = Unit
    fun onShelfShowRssReadRecords() = Unit
    fun onShelfOpenSourceSearch(source: BookSourcePart) = Unit
    fun onShelfOpenExternalUrl(url: String) = Unit
    fun onUpperBookMenuMulti() = Unit
    fun onShelfRequestMultiMenu(ids: Set<String>, allSelected: Boolean) = Unit
    fun onUpperMultiSelectAll() = Unit
    fun onShelfShowBookContext() = Unit
    fun onShelfShowBookEdit(name: String, author: String, coverUrl: String? = null) = Unit
    fun onShelfShowDashboardContext() = Unit
    fun onShelfShowModuleContext(module: String) = Unit
    fun onShelfShowReaderPreviewContext() = Unit
    fun onUpperGroupActionFinished() = Unit
    fun onUpperSecondaryClosed() = Unit
    fun openUpperSecondary(pageKey: String) = Unit

}
