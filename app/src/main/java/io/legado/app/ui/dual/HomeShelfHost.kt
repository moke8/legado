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

class HomeShelfHost(private val activity: DualHomeActivity) : DualShelfHost, LifecycleOwner by activity {

    override val hostContext: Context
        get() = activity

    override fun handleUpperSecondaryKey(event: KeyEvent): Boolean =
        activity.handleUpperSecondaryKey(event)

    override fun isUpperSecondaryActive(): Boolean = activity.isUpperSecondaryActive()

    override fun onShelfApplyTheme(config: ThemeConfig.Config) =
        activity.onShelfApplyTheme(config)

    override fun onShelfBack() = activity.onShelfBack()

    override fun onShelfExitConfirmed() = activity.onShelfExitConfirmed()

    override fun onShelfBookActivated(book: Book, inBookshelf: Boolean) =
        activity.onShelfBookActivated(book, inBookshelf)

    override fun onShelfBookSelected(book: Book) = activity.onShelfBookSelected(book)

    override fun onShelfBookUpdated(book: Book) = activity.onShelfBookUpdated(book)

    override fun onShelfOpenBookEdit(book: Book) = activity.onShelfOpenBookEdit(book)

    override fun onShelfPickImportFiles() = activity.onShelfPickImportFiles()

    override fun onShelfRecreate() = activity.onShelfRecreate()

    override fun onShelfRefreshReaderPreview() = activity.onShelfRefreshReaderPreview()

    override fun onShelfRequestGroupPicker(ids: Set<String>) =
        activity.onShelfRequestGroupPicker(ids)

    override fun onShelfRequestRemoveSelected(ids: Set<String>) =
        activity.onShelfRequestRemoveSelected(ids)

    override fun onShelfShowExploreBookPreview(book: SearchBook?) =
        activity.onShelfShowExploreBookPreview(book)

    override fun onShelfOpenBookInfo(book: Book) = activity.onShelfOpenBookInfo(book)

    override fun onShelfScreenshotRequested() = activity.onShelfScreenshotRequested()

    override fun onShelfChangeSource(book: Book) = activity.onShelfChangeSource(book)

    override fun onShelfOpenRssArticle(source: RssSource, sortName: String, article: RssArticle) =
        activity.onShelfOpenRssArticle(source, sortName, article)

    override fun showUpperChooser(
        title: String,
        summary: String,
        rows: List<DualRowAdapter.DualRowItem>,
        onBack: (() -> Unit)?,
        onPick: (String) -> Unit
    ) = activity.showUpperChooser(title, summary, rows, onBack, onPick)

    override fun onShelfRequestBookMenu(book: Book) = activity.onShelfRequestBookMenu(book)

    override fun onShelfOpenSourceLogin(sourceUrl: String, type: String) =
        activity.onShelfOpenSourceLogin(sourceUrl, type)

    override fun onShelfShowRssSourceVariable(sourceUrl: String) =
        activity.onShelfShowRssSourceVariable(sourceUrl)

    override fun onShelfShowRssReadRecords() =
        activity.onShelfShowRssReadRecords()

    override fun onShelfOpenSourceSearch(source: BookSourcePart) =
        activity.onShelfOpenSourceSearch(source)

    override fun onShelfOpenExternalUrl(url: String) =
        activity.onShelfOpenExternalUrl(url)

    override fun onUpperBookMenuMulti() = activity.onUpperBookMenuMulti()

    override fun onShelfRequestMultiMenu(ids: Set<String>, allSelected: Boolean) =
        activity.onShelfRequestMultiMenu(ids, allSelected)

    override fun onUpperMultiSelectAll() = activity.onUpperMultiSelectAll()

    override fun onShelfShowBookContext() = activity.onShelfShowBookContext()

    override fun onShelfShowBookEdit(name: String, author: String, coverUrl: String?) =
        activity.onShelfShowBookEdit(name, author, coverUrl)

    override fun onShelfShowDashboardContext() = activity.onShelfShowDashboardContext()

    override fun onShelfShowModuleContext(module: String) =
        activity.onShelfShowModuleContext(module)

    override fun onShelfShowReaderPreviewContext() = activity.onShelfShowReaderPreviewContext()

    override fun onUpperGroupActionFinished() = activity.onUpperGroupActionFinished()

    override fun onUpperSecondaryClosed() = activity.onUpperSecondaryClosed()

    override fun openUpperSecondary(pageKey: String) = activity.openUpperSecondary(pageKey)

}
