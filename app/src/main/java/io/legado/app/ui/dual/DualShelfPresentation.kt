package io.legado.app.ui.dual

import android.annotation.SuppressLint
import android.app.Presentation
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.Rect
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.text.format.DateUtils
import android.view.Display
import android.view.Gravity
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.webkit.WebView
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat
import androidx.appcompat.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.github.liuyueyi.quick.transfer.constants.TransType
import io.legado.app.R
import io.legado.app.constant.AppLog
import io.legado.app.constant.AppConst.appInfo
import io.legado.app.constant.BookType
import io.legado.app.constant.EventBus
import io.legado.app.constant.PreferKey
import io.legado.app.data.appDb
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookGroup
import io.legado.app.data.entities.BookSource
import io.legado.app.data.entities.BookSourcePart
import io.legado.app.data.entities.Bookmark
import io.legado.app.data.entities.DictRule
import io.legado.app.data.entities.HttpTTS
import io.legado.app.data.entities.ReplaceRule
import io.legado.app.data.entities.RssArticle
import io.legado.app.data.entities.RssReadRecord
import io.legado.app.data.entities.RssSource
import io.legado.app.data.entities.RuleSub
import io.legado.app.data.entities.SearchBook
import io.legado.app.data.entities.rule.ExploreKind
import io.legado.app.data.entities.TxtTocRule
import io.legado.app.databinding.ViewDualDialogCacheBinding
import io.legado.app.databinding.ViewDualDialogInputBinding
import io.legado.app.databinding.ViewDualDialogWebdavBinding
import io.legado.app.databinding.ViewDualDialogSearchBinding
import io.legado.app.databinding.ViewDualPageAppearanceBinding
import io.legado.app.databinding.ViewDualPageBookEditBinding
import io.legado.app.databinding.ViewDualPageEditorBinding
import io.legado.app.databinding.ViewDualPageExploreGridBinding
import io.legado.app.databinding.ViewDualPageBookInfoBinding
import io.legado.app.databinding.ViewDualPageDiscoverBinding
import io.legado.app.databinding.ViewDualPageListBinding
import io.legado.app.databinding.ViewDualPageManageBinding
import io.legado.app.databinding.ViewDualPageAboutBinding
import io.legado.app.databinding.ViewDualPageShelfBinding
import io.legado.app.databinding.ViewDualPageStaticBinding
import io.legado.app.databinding.ViewDualPageTextInputBinding
import io.legado.app.databinding.ViewDualPageTtsBinding
import io.legado.app.databinding.ViewDualPageWebBinding
import io.legado.app.databinding.ViewDualShelfBinding
import io.legado.app.help.AppWebDav
import io.legado.app.help.book.BookHelp
import io.legado.app.help.book.addType
import io.legado.app.help.book.isLocal
import io.legado.app.help.book.isNotShelf
import io.legado.app.help.book.removeType
import io.legado.app.help.book.simulatedTotalChapterNum
import io.legado.app.help.config.AppConfig
import io.legado.app.help.config.LocalConfig
import io.legado.app.help.config.ReadBookConfig
import io.legado.app.help.config.ReadTipConfig
import io.legado.app.help.config.ThemeConfig
import io.legado.app.help.source.SourceHelp
import io.legado.app.help.source.SourceSearchTypes
import io.legado.app.help.update.AppUpdate
import io.legado.app.help.source.clearExploreKindsCache
import io.legado.app.help.source.exploreKinds
import io.legado.app.help.source.removeSortCache
import io.legado.app.help.source.sortUrls
import io.legado.app.utils.ImeInputHelper
import io.legado.app.help.storage.Backup
import io.legado.app.model.ReadBook
import io.legado.app.model.localBook.LocalBook
import io.legado.app.model.remote.RemoteBook
import io.legado.app.model.rss.Rss
import io.legado.app.model.webBook.SearchModel
import io.legado.app.model.webBook.WebBook
import io.legado.app.model.CacheBook
import io.legado.app.model.CheckSource
import io.legado.app.model.Debug
import io.legado.app.model.Download
import io.legado.app.ui.book.search.SearchScope
import io.legado.app.ui.association.OnLineImportActivity
import io.legado.app.ui.browser.BrowserWebView
import io.legado.app.ui.dual.DualRowAdapter.DualRowItem
import com.script.rhino.runScriptWithContext
import io.legado.app.ui.dual.DualRowAdapter.Trail
import io.legado.app.ui.dual.DualHubAdapter.DualHubItem
import io.legado.app.utils.ChineseUtils
import io.legado.app.utils.FileDoc
import io.legado.app.utils.FileUtils
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonArray
import io.legado.app.utils.fromJsonObject
import io.legado.app.utils.getPrefBoolean
import io.legado.app.utils.getPrefString
import io.legado.app.utils.longSnackbar
import io.legado.app.utils.openUrl
import io.legado.app.utils.postEvent
import io.legado.app.utils.putPrefBoolean
import io.legado.app.utils.putPrefString
import io.legado.app.utils.removePref
import io.legado.app.utils.sendToClip
import io.legado.app.utils.toastOnUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/**
 * 双屏下屏：书架 / 管理 / 设置，以及全部模块页面。
 *
 * 所有管理功能都在下屏内完成，不再启动旧版 Activity。上屏只负责展示当前上下文：
 * 书籍详情、管理总览、模块概览或阅读界面实时预览。
 */
data class DualShelfNavigationState(
    val pageName: String,
    val exploreSource: BookSource?,
    val exploreUrl: String?,
    val exploreKindTitle: String,
    val exploreSelectedIndex: Int,
    val discoverSelectedUrl: String?,
    val discoverExpandedUrl: String?,
    val discoverExpandedPart: BookSourcePart?,
    val discoverExpandedSource: BookSource?,
    val discoverExpandedKinds: List<ExploreKind>,
    val discoverFocusIsKinds: Boolean,
    val discoverKindIndex: Int = 0,
    val searchState: DualShelfSearchState? = null,
    val exploreBooks: List<SearchBook> = emptyList(),
    val exploreNextPage: Int? = null,
    val exploreNextLoadRow: Int = 2,
    val exploreFirstVisibleIndex: Int = 0,
    val exploreFirstVisibleOffset: Int = 0,
    val discoverSources: List<BookSourcePart> = emptyList(),
    val discoverFirstVisiblePosition: Int = 0,
    val discoverFirstVisibleOffset: Int = 0,
    val rssPageNames: List<String> = emptyList(),
    val rssSource: RssSource? = null,
    val rssSortName: String = "",
    val rssSortUrl: String = "",
    val rssSortList: List<Pair<String, String>> = emptyList(),
    val rssArticles: List<RssArticle> = emptyList(),
    val rssArticle: RssArticle? = null,
    val rssSortsLoading: Boolean = false
)

data class DualShelfSearchState(
    val keyword: String,
    val sourceScope: BookSourcePart?,
    val typeFilter: String,
    val results: List<SearchBook>,
    val selectedIndex: Int,
    val hasMore: Boolean,
    val dialogFocus: Int
)

/** 跨 Activity 重建保留一次发现页恢复状态。 */
object DualShelfNavigationMemory {
    var pending: DualShelfNavigationState? = null
}


private const val MENU_WEB_COPY_LINK = 1
private const val MENU_WEB_OPEN_BROWSER = 2

private data class WebDavFormInput(
    val url: String,
    val account: String,
    val password: String,
    val dir: String,
    val device: String
)

class DualShelfPresentation(
    private val host: DualShelfHost,
    display: Display,
    private val embeddedUpper: Boolean = false
) : Presentation(
    DualTheme.lightContext(host.hostContext),
    display,
    R.style.DualScreenPresentation
) {

    private enum class Page {
        SHELF, MANAGE, SETTINGS,
        GROUPS, SOURCES, IMPORT, REPLACE, BACKUP, TTS, STORAGE,
        DISCOVER, EXPLORE_BOOKS, RSS, RSS_SORTS, RSS_ARTICLES, RSS_READ,
        RSS_SOURCES, RULE_SUB,
        READ_RECORDS, BOOKMARKS, DICT_RULES, TXT_RULES, THEME, OTHER, MORE,
        REMOTE_BOOKS, FILE_MANAGE,
        APPEARANCE, READER_PREFS, KEYMAP, ABOUT, BOOK_EDIT, EDITOR, CHOOSER, TEXT_INPUT,
        PADDING, TIP, FONT_SELECT, READER_MORE, BOOK_INFO
    }

    private enum class EditorMode {
        BOOK_SOURCE, RSS_SOURCE, REPLACE_RULE, DICT_RULE, TXT_RULE, RULE_SUB, READER_STYLE
    }

    private enum class PadKind { BUTTON, SLIDER, STYLE, SWITCH }

    private data class PadTarget(val view: View, val kind: PadKind)

    private data class PendingImportFile(val uri: Uri, val name: String, val size: Long)

    private val binding = ViewDualShelfBinding.inflate(LayoutInflater.from(context))

    private fun <T : androidx.viewbinding.ViewBinding> T.attachPage(): T {
        if (root.parent == null) {
            binding.pageHost.addView(root)
        }
        root.visibility = View.GONE
        DualTheme.tintControls(root)
        return this
    }

    private val shelfPageBinding by lazy {
        ViewDualPageShelfBinding.inflate(
            LayoutInflater.from(context), binding.pageHost, false
        ).attachPage()
    }
    private val managePageBinding by lazy {
        ViewDualPageManageBinding.inflate(
            LayoutInflater.from(context), binding.pageHost, false
        ).attachPage()
    }
    private val settingsBinding by lazy {
        ViewDualPageManageBinding.inflate(
            LayoutInflater.from(context), binding.pageHost, false
        ).attachPage()
    }
    private val bookInfoBinding by lazy {
        ViewDualPageBookInfoBinding.inflate(
            LayoutInflater.from(context), binding.pageHost, false
        ).attachPage()
    }
    private val explorePageBinding by lazy {
        ViewDualPageExploreGridBinding.inflate(
            LayoutInflater.from(context), binding.pageHost, false
        ).attachPage()
    }
    private val discoverPageBinding by lazy {
        ViewDualPageDiscoverBinding.inflate(
            LayoutInflater.from(context), binding.pageHost, false
        ).attachPage()
    }
    private val searchPageBinding by lazy {
        ViewDualDialogSearchBinding.inflate(
            LayoutInflater.from(context), binding.root, false
        ).also {
            binding.root.addView(it.root)
            it.root.visibility = View.GONE
        }
    }
    private val listPageBinding by lazy {
        ViewDualPageListBinding.inflate(
            LayoutInflater.from(context), binding.pageHost, false
        ).attachPage()
    }
    private val appearanceBinding by lazy {
        ViewDualPageAppearanceBinding.inflate(
            LayoutInflater.from(context), binding.pageHost, false
        ).attachPage()
    }
    private val staticBinding by lazy {
        ViewDualPageStaticBinding.inflate(
            LayoutInflater.from(context), binding.pageHost, false
        ).attachPage()
    }
    private val aboutBinding by lazy {
        ViewDualPageAboutBinding.inflate(
            LayoutInflater.from(context), binding.pageHost, false
        ).attachPage()
    }
    private val bookEditBinding by lazy {
        ViewDualPageBookEditBinding.inflate(
            LayoutInflater.from(context), binding.pageHost, false
        ).attachPage()
    }
    private val ttsBinding by lazy {
        ViewDualPageTtsBinding.inflate(
            LayoutInflater.from(context), binding.pageHost, false
        ).attachPage()
    }
    private val editorBinding by lazy {
        ViewDualPageEditorBinding.inflate(
            LayoutInflater.from(context), binding.pageHost, false
        ).attachPage()
    }
    private val webBinding by lazy {
        ViewDualPageWebBinding.inflate(
            LayoutInflater.from(context), binding.pageHost, false
        ).attachPage()
    }
    private val textInputBinding by lazy {
        ViewDualPageTextInputBinding.inflate(
            LayoutInflater.from(context), binding.pageHost, false
        ).attachPage()
    }
    private val webDavDialogBinding by lazy {
        ViewDualDialogWebdavBinding.inflate(
            LayoutInflater.from(context), binding.root, false
        ).also {
            binding.root.addView(it.root)
            it.root.visibility = View.GONE
            setupWebDavDialog(it)
        }
    }

    private val inputDialogBinding by lazy {
        ViewDualDialogInputBinding.inflate(
            LayoutInflater.from(context), binding.root, false
        ).also {
            binding.root.addView(it.root)
            it.root.visibility = View.GONE
            setupInputDialog(it)
        }
    }

    private val cacheDialogBinding by lazy {
        ViewDualDialogCacheBinding.inflate(
            LayoutInflater.from(context), binding.root, false
        ).also {
            binding.root.addView(it.root)
            it.root.visibility = View.GONE
            setupCacheDialog(it)
        }
    }

    private var manageSetupDone = false
    private var settingsSetupDone = false
    private var listSetupDone = false
    private var exploreSetupDone = false
    private var searchSetupDone = false
    private var discoverSetupDone = false
    private var appearanceSetupDone = false
    private var staticSetupDone = false
    private var aboutSetupDone = false
    private var bookEditSetupDone = false
    private var ttsSetupDone = false
    private var editorSetupDone = false
    private var webSetupDone = false
    private var textInputSetupDone = false
    private var errorView: TextView? = null

    private var page = Page.SHELF
    private val stack = ArrayDeque<Page>()
    private var selectedTab = Page.SHELF

    private var books: List<Book> = emptyList()
    private var groups: List<BookGroup> = emptyList()
    private var selectedUrl: String? = null
    private var activeGroupId: Long? = null
    private var multiMode = false
    private val checked = linkedSetOf<String>()
    private var searchQuery = ""

    private var displayBooks: List<Book> = emptyList()

    private val shelfAdapter = DualShelfAdapter(
        onBookClick = { book -> handleShelfBookClick(book) },
        onBookEdit = { book -> openBookEdit(book) }
    )

    private val exploreAdapter = DualExploreAdapter(
        onClick = { index -> handleExploreGridClick(index) }
    )
    private val searchAdapter = DualExploreAdapter(
        onClick = { index -> handleSearchResultClick(index) }
    )

    private val discoverAdapter = DualDiscoverAdapter(
        onSourceClick = { index -> activateDiscoverSource(index) },
        onKindClick = { index -> activateDiscoverKind(index) }
    )

    private val hubAdapter = DualHubAdapter { item -> openHub(item.id) }

    private val settingsAdapter = DualHubAdapter { item -> openHub(item.id) }

    private val listAdapter = DualRowAdapter(
        onClick = { item -> handleRowClick(item) },
        onSwitch = { item, isChecked -> handleRowSwitch(item, isChecked) },
        onEdit = { item -> handleRowEdit(item) },
        onLongClick = { item -> handleListLongClick(item) }
    )

    private val modalAdapter = DualModalRowAdapter(
        onClick = { item -> handleModalItemClick(item) }
    )

    private val ttsAdapter = DualRowAdapter(
        onClick = { item -> selectTtsEngine(item.id) }
    )

    private val styleAdapter = DualStyleAdapter(
        onClick = { index -> changeStyle(index) }
    )

    private var listAction: (() -> Unit)? = null
    private var listPrimaryAction: (() -> Unit)? = null
    private var listActionTitle: String? = null
    private var listActionIconOnly = false
    private var listPrimaryTitle: String? = null
    private var headerFocus = -1
    private var ttsTestAction: (() -> Unit)? = null

    private var editingBook: Book? = null
    private var bookInfoBook: Book? = null
    private var editName = ""
    private var editAuthor = ""
    private var editIntro = ""
    private var editCoverUrl: String? = null
    private var editGroup = 0L
    private var updatingBookEdit = false

    private var editorMode: EditorMode? = null
    private var editorPayload: Any? = null
    private var editorIsEdit = false
    private var capturingAction: String? = null
    private var appearanceGroupIndex = 0
    private var appearanceItemIndex = 0
    private var bookEditFieldIndex = 0
    private var bookEditGroupIndex = 0
    private var editorFieldIndex = 0
    private var padCursorView: View? = null
    private var padCursorDrawable: GradientDrawable? = null
    private var chooserTitle = ""
    private var chooserSummary = ""
    private var chooserRows: List<DualRowItem> = emptyList()
    private var chooserOnPick: ((String) -> Unit)? = null
    private val binaryPrompt by lazy { DualBinaryPrompt(context, binding.root) }
    private var lastBackEventTime = 0L
    private var hostModalCallback: ((String) -> Unit)? = null
    private var hostModalBackCallback: (() -> Unit)? = null
    private var hostModalHasPage = false
    private var inChooserCallback = false
    private var textInputTitle = ""
    private var textInputHint = ""
    private var textInputValue = ""
    private var textInputOnSave: ((String) -> Unit)? = null
    private var textInputFieldIndex = 0
    private var inputDialogShowing = false
    private var inputDialogFocus = 0
    private var inputDialogMultiline = false
    private var inputDialogOnSave: ((String) -> Unit)? = null
    private var webDavDialogShowing = false
    private var webDavDialogBusy = false
    private var webDavDialogFocus = 0
    private var webDavDialogGeneration = 0
    private var webDavPasswordVisible = false
    private var cacheDialogShowing = false
    private var cacheDialogBook: Book? = null
    private var cacheDialogFocus = 0
    private var cacheDialogAll = false

    private var currentRssSource: RssSource? = null
    private var rssSortList: List<Pair<String, String>> = emptyList()
    private var currentRssSortName: String = ""
    private var currentRssSortUrl: String = ""
    private var rssSortsLoading = false
    private var rssSortResolveToken = 0
    private var currentRssArticle: RssArticle? = null
    private var rssArticles: List<RssArticle> = emptyList()
    private var rssArticlesKey: String? = null
    private var rssSourcesCache: List<RssSource> = emptyList()
    private var rssSourcesCacheLoaded = false
    private var rssSourcesDirty = false
    private var pendingRssSourceAfterEdit: RssSource? = null
    private var rssManageCache: List<RssSource> = emptyList()
    private var rssManageCacheLoaded = false
    private var rssManageDirty = false
    private data class RssListSnapshot(
        val selectedId: String?,
        val firstVisiblePosition: Int,
        val firstVisibleOffset: Int
    )
    private val rssListSnapshots = mutableMapOf<Page, RssListSnapshot>()

    private var importFiles: List<PendingImportFile> = emptyList()
    private val importChecked = linkedSetOf<Uri>()

    private var exploreSource: BookSource? = null
    private var exploreUrl: String? = null
    private var exploreKindTitle: String = ""
    private var exploreBooks: List<SearchBook> = emptyList()
    private var searchKeyword = ""
    private var searchSourceScope: BookSourcePart? = null
    private var searchResults: List<SearchBook> = emptyList()
    private var searchSelectedIndex = 0
    private var searchLoading = false
    private var searchFinished = false
    private var searchHasMore = false
    private var searchPreviewKey: String? = null
    private var searchGeneration = 0
    private var searchModel: SearchModel? = null
    private var searchDialogShowing = false
    private var searchDialogFocus = 0
    private var searchTypeFilter = SourceSearchTypes.ALL
    private var searchTypeFocusIndex = 0
    private var searchTypeChips: List<TextView> = emptyList()
    private var exploreSelectedIndex = 0
    private var exploreRestoreIndex = -1
    private var exploreUseCachedData = false
    private var exploreRestoreBooks: List<SearchBook> = emptyList()
    private var exploreRestoreNextPage: Int? = null
    private var exploreRestoreNextLoadRow = 2
    private var exploreRestoreFirstVisible = 0
    private var exploreRestoreFirstVisibleOffset = 0
    private var exploreNextPage: Int? = null
    private var exploreLoadingMore = false
    private var exploreNextLoadRow = 2
    private var exploreRequest = 0
    private var discoverExpandedUrl: String? = null
    private var discoverExpandedPart: BookSourcePart? = null
    private var discoverExpandedSource: BookSource? = null
    private var discoverExpandedKinds: List<ExploreKind> = emptyList()
    private var discoverLoadingUrl: String? = null
    private var discoverSelectedUrl: String? = null
    private var discoverUseCachedData = false
    private var discoverCachedFirstVisible = 0
    private var discoverCachedFirstVisibleOffset = 0
    private var screenshotResultOverlay: DualScreenshotResultOverlay? = null
    private var updateDialogOverlay: DualUpdateOverlay? = null
    private var coverPickerDialog: DualCoverPickerOverlay? = null
    private var updateCheckRunning = false
    private var allSourceCheckPreparing = false
    private var allSourceCheckInProgress = false
    private var allSourceCheckEstimateMinutes = 1
    private var checkProgressDone = 0
    private var checkProgressTotal = 0
    private var checkProgressFailed = 0
    private var discoverSources: List<BookSourcePart> = emptyList()
    private var sourceTypeFilter = SourceSearchTypes.ALL
    private var sourceTypeFilterFocused = false
    private var sourceTypeChips: List<TextView> = emptyList()
    private var sourceMenuSource: BookSourcePart? = null
    private var sourceMenuTypes: MutableSet<String> = linkedSetOf()
    private var checkSingleSourceUrl: String? = null
    private var discoverLetterTargets: Map<String, Int> = emptyMap()
    private var rssLetterTargets: Map<String, Int> = emptyMap()
    private var discoverSourceIndex = 0
    private var discoverKindIndex = 0
    private var discoverFocusIsKinds = false
    private var discoverResetKindsSelection = false

    private var remoteBooks: List<RemoteBook> = emptyList()
    private var remoteDir: String? = null
    private var fileManageDir: File? = null

    private var updatingAppearance = false
    private var updatingTts = false

    private var groupsLoadedLocally: Boolean = false

    init {
        setCancelable(false)
        setCanceledOnTouchOutside(false)
        setContentView(binding.root)
        binding.root.isFocusable = false
        binding.root.isFocusableInTouchMode = false
        binding.root.defaultFocusHighlightEnabled = false
        setupModalChooser()
        if (!embeddedUpper) {
            setupNav()
            setupShelfPage()
            // 构造阶段只创建书架主页，其他页面按需加载；避免单个页面失败拖垮整个下屏。
            page = Page.SHELF
            stack.addLast(Page.SHELF)
            showOnlyPage(shelfPageBinding.root)
            try {
                renderShelf()
                updateNav()
                updateHints()
            } catch (e: Exception) {
                AppLog.put("初始化双屏书架失败", e)
                showPageError(Page.SHELF, e)
            }
        }
    }

    private val active: Boolean
        get() = embeddedUpper || isShowing

    /**
     * 二级/三级页面显示在上屏 Activity 内时，取出本 Presentation 的根视图作为普通 View 使用。
     * 不会 show() 这个 Presentation，因此不会在默认屏创建 TYPE_PRESENTATION 窗口。
     */
    fun takeEmbeddedRoot(): View {
        val root = binding.root
        (root.parent as? ViewGroup)?.removeView(root)
        binding.navBar.visibility = View.GONE
        binding.tvShelfHints.visibility = View.GONE
        root.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        return root
    }

    fun openEmbeddedRssArticle(source: RssSource, sortName: String, article: RssArticle) {
        if (!embeddedUpper) return
        currentRssSource = source
        currentRssSortName = sortName
        currentRssArticle = article
        stack.clear()
        stack.addLast(Page.RSS_READ)
        renderPage(Page.RSS_READ)
    }

    /**
     * 由下屏触发的上屏全局弹窗。不依赖上屏页面栈，可盖在统计/预览或内容页上。
     */
    fun showHostModalChooser(
        title: String,
        summary: String,
        rows: List<DualRowItem>,
        keepPage: Boolean,
        onBack: (() -> Unit)? = null,
        onPick: (String) -> Unit
    ) {
        if (!embeddedUpper) return
        hostModalCallback = onPick
        hostModalBackCallback = onBack
        hostModalHasPage = keepPage
        chooserTitle = title
        chooserSummary = summary
        chooserRows = rows
        if (!keepPage) {
            // 上一次上屏内容页可能已经隐藏但页面栈仍在，这里彻底清理，避免挡住新弹窗。
            stack.clear()
            binding.pageHost.visibility = View.GONE
            binding.root.setBackgroundColor(Color.TRANSPARENT)
        }
        renderModalChooser()
    }

    /**
     * 下屏一级页面进入二级/三级页面时调用。stack 中只放当前页，返回时直接关闭上屏二级面板。
     */
    fun openEmbeddedPage(pageKey: String): Boolean {
        if (!embeddedUpper) return false
        val target = when (pageKey) {
            "groups" -> Page.GROUPS
            "sources" -> Page.SOURCES
            "import" -> Page.IMPORT
            "replace" -> Page.REPLACE
            "backup" -> Page.BACKUP
            "tts" -> Page.TTS
            "storage" -> Page.STORAGE
            "discover" -> Page.DISCOVER
            "rss" -> Page.RSS
            "rss_source" -> Page.RSS_SOURCES
            "rule_sub" -> Page.RULE_SUB
            "padding" -> Page.PADDING
            "tip" -> Page.TIP
            "font_select" -> Page.FONT_SELECT
            "reader_more" -> Page.READER_MORE
            "bookmarks" -> Page.BOOKMARKS
            "more" -> Page.MORE
            "appearance", "reader_ui" -> Page.APPEARANCE
            "reader_prefs" -> Page.READER_PREFS
            "keymap" -> Page.KEYMAP
            "about" -> Page.ABOUT
            else -> null
        } ?: return false
        stack.clear()
        stack.addLast(target)
        renderPage(target)
        return true
    }

    fun bindUpperHost() {
        // 上屏二级页面显示时，后续周期变化由宿主统一驱动；当前实现无需额外绑定。
    }

    fun openEmbeddedBookEdit(book: Book) {
        if (!embeddedUpper) return
        editingBook = book
        editName = book.name
        editAuthor = book.author
        editIntro = book.intro.orEmpty()
        editCoverUrl = book.customCoverUrl ?: book.coverUrl
        editGroup = book.group
        stack.clear()
        stack.addLast(Page.BOOK_EDIT)
        renderPage(Page.BOOK_EDIT)
    }

    fun openEmbeddedBookInfo(book: Book) {
        if (!embeddedUpper) return
        bookInfoBook = book
        stack.clear()
        stack.addLast(Page.BOOK_INFO)
        renderPage(Page.BOOK_INFO)
    }

    fun openEmbeddedBookMenu(book: Book) {
        if (!embeddedUpper) return
        val rows = mutableListOf(
            DualRowItem(
                id = "edit",
                title = context.getString(R.string.dual_book_detail),
                iconRes = R.drawable.ic_edit,
                color = 0xFF5B5BFF.toInt()
            )
        )
        rows.add(
            DualRowItem(
                id = "change_cover",
                title = context.getString(R.string.dual_cover_picker_title),
                iconRes = R.drawable.ic_image,
                color = 0xFFC04F87.toInt()
            )
        )
        rows.add(
            DualRowItem(
                id = "multi",
                title = context.getString(R.string.multi_select),
                iconRes = R.drawable.ic_check,
                color = 0xFFC77A1A.toInt()
            )
        )
        rows.add(
            DualRowItem(
                id = "remove",
                title = context.getString(R.string.remove_from_bookshelf),
                iconRes = R.drawable.ic_baseline_close,
                color = 0xFFE07B39.toInt()
            )
        )
        requestChooser(
            title = book.name,
            asRoot = true,
            rows = rows,
            onPick = { id ->
                when (id) {
                    "edit" -> openEmbeddedBookEdit(book)
                    "change_cover" -> chooseCoverForBook(book)
                    "multi" -> host.onUpperBookMenuMulti()
                    "remove" -> openEmbeddedRemoveConfirm(setOf(book.bookUrl))
                }
            }
        )
    }

    fun openEmbeddedExitConfirm() {
        if (!embeddedUpper) return
        binaryPrompt.show(
            title = context.getString(R.string.dual_exit_confirm_title),
            summary = "",
            aLabel = context.getString(R.string.exit),
            bLabel = context.getString(R.string.cancel),
            onA = { host.onShelfExitConfirmed() },
            onB = { host.onUpperSecondaryClosed() },
            onCancel = { host.onUpperSecondaryClosed() }
        )
    }

    fun openEmbeddedMultiMenu(ids: Set<String>, allSelected: Boolean) {
        if (!embeddedUpper) return
        requestChooser(
            title = context.getString(R.string.multi_select),
            asRoot = true,
            rows = listOf(
                DualRowItem(
                    id = "select_all",
                    title = context.getString(
                        if (allSelected) R.string.dual_cancel_select_all else R.string.select_all
                    ),
                    iconRes = R.drawable.ic_check,
                    color = 0xFF5B5BFF.toInt()
                ),
                DualRowItem(
                    id = "remove",
                    title = context.getString(R.string.dual_remove_from_shelf),
                    iconRes = R.drawable.ic_baseline_close,
                    color = 0xFFE07B39.toInt()
                )
            ),
            onPick = { id ->
                when (id) {
                    "select_all" -> host.onUpperMultiSelectAll()
                    "remove" -> host.onShelfRequestRemoveSelected(ids)
                }
            }
        )
    }

    fun openEmbeddedGroupPicker(ids: Set<String>) {
        if (!embeddedUpper) return
        val groupList = groups.filter { it.groupId > 0 }.sortedBy { it.order }
        if (groupList.isEmpty()) {
            context.toastOnUi(R.string.dual_no_groups)
            host.onUpperSecondaryClosed()
            return
        }
        requestChooser(
            title = context.getString(R.string.dual_join_group),
            asRoot = true,
            rows = groupList.map { group ->
                DualRowItem(
                    id = group.groupId.toString(),
                    title = group.groupName,
                    iconRes = R.drawable.ic_folder,
                    color = 0xFF5B5BFF.toInt()
                )
            },
            onPick = { id ->
                val group = groupList.firstOrNull { it.groupId.toString() == id } ?: return@requestChooser
                runIo({
                    appDb.runInTransaction {
                        books.filter { it.bookUrl in ids }.forEach { book ->
                            appDb.bookDao.update(book.copy(group = book.group or group.groupId))
                        }
                    }
                }, {
                    context.toastOnUi(R.string.dual_group_assigned)
                    host.onUpperGroupActionFinished()
                })
            }
        )
    }

    fun openEmbeddedChoice(
        title: String,
        summary: String = "",
        labels: List<String>,
        onPick: (Int) -> Unit
    ) {
        if (!embeddedUpper) return
        requestChooser(
            title = title,
            summary = summary,
            asRoot = true,
            rows = labels.mapIndexed { index, label ->
                DualRowItem(
                    id = index.toString(),
                    title = label,
                    iconRes = R.drawable.ic_settings,
                    color = 0xFF5B5BFF.toInt()
                )
            },
            onPick = { id ->
                val index = id.toIntOrNull() ?: return@requestChooser
                onPick(index)
            }
        )
    }

    fun openEmbeddedRemoveConfirm(ids: Set<String>) {
        if (!embeddedUpper) return
        requestChooser(
            title = context.getString(R.string.dual_confirm_remove_selected),
            asRoot = true,
            rows = listOf(
                DualRowItem(
                    id = "yes",
                    title = context.getString(R.string.yes),
                    iconRes = R.drawable.ic_check,
                    color = 0xFFE07B39.toInt()
                ),
                DualRowItem(
                    id = "no",
                    title = context.getString(R.string.no),
                    iconRes = R.drawable.ic_baseline_close,
                    color = 0xFF5C6274.toInt()
                )
            ),
            onPick = { id ->
                if (id != "yes") {
                    host.onUpperSecondaryClosed()
                    return@requestChooser
                }
                runIo({
                    books.filter { it.bookUrl in ids }.forEach { book ->
                        appDb.bookDao.update(book.copy(type = book.type or BookType.notShelf))
                    }
                }, {
                    context.toastOnUi(R.string.dual_removed_from_shelf)
                    host.onUpperGroupActionFinished()
                })
            }
        )
    }

    private fun requestChooser(
        title: String,
        summary: String = "",
        rows: List<DualRowItem>,
        asRoot: Boolean = false,
        onBack: (() -> Unit)? = null,
        onPick: (String) -> Unit
    ) {
        if (!embeddedUpper) {
            host.showUpperChooser(title, summary, rows, onBack) { id ->
                inChooserCallback = true
                try {
                    onPick(id)
                } finally {
                    inChooserCallback = false
                }
            }
            return
        }
        chooserTitle = title
        chooserSummary = summary
        chooserRows = rows
        chooserOnPick = onPick
        if (embeddedUpper && asRoot) {
            // 上屏二级/三级页面从独立的 chooser 根开始，返回即关闭上屏面板。
            stack.clear()
        }
        if (page == Page.CHOOSER && stack.lastOrNull() == Page.CHOOSER) {
            // 在当前弹窗上继续确认时替换内容，避免重复堆叠。
            renderPage(Page.CHOOSER)
        } else {
            navigate(Page.CHOOSER)
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) {
            if (headerFocus >= 0) clearHeaderFocus()
            ImeInputHelper.clearFocusIfTouchOutside(currentInputView(), ev)
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window?.apply {
            addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
            addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            setBackgroundDrawableResource(R.color.background)
            setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT
            )
        }
        hideSystemBars()
    }

    override fun onStart() {
        super.onStart()
        hideSystemBars()
    }

    override fun onStop() {
        stopSearch()
        if (webDavDialogShowing) hideWebDavDialog()
        if (inputDialogShowing) hideInputDialog()
        if (searchDialogShowing) hideSearchDialog()
        if (cacheDialogShowing) hideCacheDialog()
        super.onStop()
    }

    private fun screenshotOverlay(): DualScreenshotResultOverlay {
        return screenshotResultOverlay ?: DualScreenshotResultOverlay(context, binding.root).also {
            screenshotResultOverlay = it
        }
    }

    fun isScreenshotResultShowing(): Boolean = screenshotResultOverlay?.isShowing == true

    fun showScreenshotResult(
        bitmap: Bitmap,
        uri: Uri?,
        savedToGallery: Boolean,
        onShare: () -> Unit,
        onRetake: () -> Unit
    ) {
        screenshotOverlay().show(bitmap, uri, savedToGallery, onShare, onRetake)
    }

    fun hideScreenshotResult() {
        screenshotResultOverlay?.dismiss()
    }

    private fun updateOverlay(): DualUpdateOverlay {
        return updateDialogOverlay ?: DualUpdateOverlay(context, binding.root).also {
            updateDialogOverlay = it
        }
    }

    fun isUpdateDialogShowing(): Boolean = updateDialogOverlay?.isShowing == true

    private fun coverPickerOverlay(): DualCoverPickerOverlay {
        return coverPickerDialog ?: DualCoverPickerOverlay(
            context,
            binding.root,
            host
        ).also {
            coverPickerDialog = it
        }
    }

    fun isCoverPickerShowing(): Boolean = coverPickerDialog?.isShowing == true

    private fun hideSystemBars() {
        val window = window ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowCompat.setDecorFitsSystemWindows(window, false)
            window.attributes = window.attributes.apply { fitInsetsTypes = 0 }
            WindowInsetsControllerCompat(window, window.decorView).apply {
                hide(WindowInsetsCompat.Type.systemBars())
                systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                )
        }
    }

    private fun setupNav() = binding.run {
        btnShelfTab.setOnClickListener { openRoot(Page.SHELF) }
        btnDiscoverTab.setOnClickListener { openRoot(Page.DISCOVER) }
        btnRssTab.setOnClickListener { openRoot(Page.RSS) }
        btnManageTab.setOnClickListener { openRoot(Page.MANAGE) }
        btnSettingsTab.setOnClickListener { openRoot(Page.SETTINGS) }
        btnShelfSearch.setOnClickListener { openSearchPage("") }
        btnShelfMulti.setOnClickListener {
            if (page == Page.SHELF) toggleMulti() else openRoot(Page.SHELF)
        }
        tvShelfHints.visibility = View.GONE
    }

    private fun setupShelfPage() = shelfPageBinding.run {
        rvShelf.itemAnimator = null
        rvShelf.layoutManager = GridLayoutManager(context, gridSpanCount())
        rvShelf.adapter = shelfAdapter
        btnMultiExit.setOnClickListener { toggleMulti(false) }
        btnMultiSelectAll.setOnClickListener { toggleSelectAll() }
        btnMultiAssign.setOnClickListener { assignCheckedToGroup() }
        btnMultiRemove.setOnClickListener { removeCheckedFromShelf() }
        etShelfSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                searchQuery = s?.toString().orEmpty()
            }
        })
        etShelfSearch.setOnEditorActionListener { _, actionId, event ->
            val enter = event?.keyCode == KeyEvent.KEYCODE_ENTER &&
                event.action == KeyEvent.ACTION_DOWN
            if (enter || actionId == EditorInfo.IME_ACTION_SEARCH ||
                actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_GO
            ) {
                submitShelfSearch()
                true
            } else {
                false
            }
        }
        btnSearchSubmit.setOnClickListener { submitShelfSearch() }
        btnSearchClose.setOnClickListener { closeSearch() }
    }

    private fun setupManagePage() = managePageBinding.run {
        rvHub.itemAnimator = null
        rvHub.layoutManager = GridLayoutManager(context, 2).apply {
            spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                override fun getSpanSize(position: Int): Int {
                    return if (hubAdapter.itemAt(position)?.wide == true) 2 else 1
                }
            }
        }
        rvHub.adapter = hubAdapter
        tvManageNote.visibility = View.GONE
    }

    private fun setupSettingsPage() = settingsBinding.run {
        rvHub.itemAnimator = null
        rvHub.layoutManager = GridLayoutManager(context, 2)
        rvHub.adapter = settingsAdapter
        tvManageNote.visibility = View.GONE
    }

    private fun setupListPage() = listPageBinding.run {
        rvRows.itemAnimator = null
        rvRows.layoutManager = LinearLayoutManager(context)
        rvRows.adapter = listAdapter
        sourceTypeChips = addTypeChips(
            llSourceTypeChips,
            SourceSearchTypes.filterOrder
        ) { code -> selectSourceTypeFilter(code) }
        updateSourceTypeChips()
        btnPageBack.setOnClickListener { goBack() }
        btnPageAction.setOnClickListener { listAction?.invoke() }
        btnPagePrimary.setOnClickListener { listPrimaryAction?.invoke() }
        alphaIndex.onLetterSelected = { letter -> jumpToRssLetter(letter) }
        rvRows.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)
                if (page != Page.RSS || alphaIndex.visibility != View.VISIBLE) return
                val position = (rvRows.layoutManager as? LinearLayoutManager)
                    ?.findFirstVisibleItemPosition() ?: return
                if (position < 0) return
                listAdapter.itemAt(position)?.let { item ->
                    alphaIndex.setActiveLetter(DualAlphaIndex.initial(item.title))
                }
            }
        })
    }

    private fun setupAppearancePage() = appearanceBinding.run {
        btnAppearanceBack.setOnClickListener { goBack() }
        btnAppearanceReset.setOnClickListener { resetAppearance() }
        btnWeight.setOnClickListener { pickWeight() }
        btnFont.setOnClickListener { pickFont() }
        btnIndent.setOnClickListener { pickIndent() }
        btnTraditional.setOnClickListener { pickChineseMode() }
        btnMargin.setOnClickListener { navigate(Page.PADDING) }
        btnInfo.setOnClickListener { navigate(Page.TIP) }
        rvStylePresets.layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
        rvStylePresets.adapter = styleAdapter
        swSharedLayout.setOnCheckedChangeListener { _, isChecked ->
            if (updatingAppearance) return@setOnCheckedChangeListener
            ReadBookConfig.shareLayout = isChecked
            postConfigChanged(arrayListOf(1, 2, 5))
        }
        bindAppearanceSlider(sbFontSize, btnFsMinus, btnFsPlus, tvFsValue, 30,
            get = { ReadBookConfig.textSize - 5 },
            set = { ReadBookConfig.textSize = it + 5; formatInt((it + 5).toFloat()) }
        )
        bindAppearanceSlider(sbLetterSpacing, btnLetterMinus, btnLetterPlus, tvLetterValue, 150,
            get = { (ReadBookConfig.letterSpacing * 100).toInt() + 50 },
            set = { ReadBookConfig.letterSpacing = (it - 50) / 100f; formatFloat((it - 50) / 100f) }
        )
        bindAppearanceSlider(sbLineSpacing, btnLineMinus, btnLinePlus, tvLineValue, 40,
            get = { ReadBookConfig.lineSpacingExtra },
            set = { ReadBookConfig.lineSpacingExtra = it; formatFloat((it - 10) / 10f) }
        )
        bindAppearanceSlider(sbParagraphSpacing, btnParaMinus, btnParaPlus, tvParaValue, 30,
            get = { ReadBookConfig.paragraphSpacing },
            set = { ReadBookConfig.paragraphSpacing = it; formatFloat(it / 10f) }
        )
        val anims = listOf(btnAnim0, btnAnim1, btnAnim2, btnAnim3, btnAnim4)
        anims.forEachIndexed { index, view ->
            view.setOnClickListener { setPageAnim(index) }
        }
    }

    private fun bindAppearanceSlider(
        seekBar: SeekBar,
        minus: View,
        plus: View,
        valueView: TextView,
        max: Int,
        get: () -> Int,
        set: (Int) -> String
    ) {
        seekBar.max = max
        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (updatingAppearance) return
                valueView.text = set(progress)
                postConfigChanged(arrayListOf(8, 5))
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })
        minus.setOnClickListener {
            if (updatingAppearance) return@setOnClickListener
            val next = (seekBar.progress - 1).coerceAtLeast(0)
            seekBar.progress = next
        }
        plus.setOnClickListener {
            if (updatingAppearance) return@setOnClickListener
            val next = (seekBar.progress + 1).coerceAtMost(max)
            seekBar.progress = next
        }
    }

    private fun setupBookEditPage() = bookEditBinding.run {
        btnEditBack.setOnClickListener { goBack() }
        btnEditSave.setOnClickListener { saveBookEdit() }
        ivEditCover.setOnClickListener { openCoverPicker() }
        etEditName.addTextChangedListener(simpleWatcher {
            if (updatingBookEdit) return@simpleWatcher
            editName = etEditName.text?.toString().orEmpty()
            host.onShelfShowBookEdit(editName, editAuthor, editCoverUrl)
        })
        etEditAuthor.addTextChangedListener(simpleWatcher {
            if (updatingBookEdit) return@simpleWatcher
            editAuthor = etEditAuthor.text?.toString().orEmpty()
            host.onShelfShowBookEdit(editName, editAuthor, editCoverUrl)
        })
        etEditIntro.addTextChangedListener(simpleWatcher {
            if (updatingBookEdit) return@simpleWatcher
            editIntro = etEditIntro.text?.toString().orEmpty()
        })
    }

    private fun setupTtsPage() = ttsBinding.run {
        btnTtsManageBack.setOnClickListener { goBack() }
        rvTtsVoices.layoutManager = LinearLayoutManager(context)
        rvTtsVoices.adapter = ttsAdapter
        sbTtsManageSpeed.max = 45
        sbTtsManageSpeed.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (updatingTts) return
                AppConfig.ttsSpeechRate = progress
                tvTtsManageSpeed.text = formatSpeed(progress)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })
        ttsTestAction = {
            context.toastOnUi(R.string.dual_saved)
        }
        btnTtsManageTest.setOnClickListener {
            ttsTestAction?.invoke()
        }
    }

    private fun setupEditorPage() = editorBinding.run {
        btnEditorBack.setOnClickListener { goBack() }
        btnEditorSave.setOnClickListener { saveEditor() }
    }

    private fun setupTextInputPage() = textInputBinding.run {
        btnTextBack.setOnClickListener { goBack() }
        btnTextSave.setOnClickListener { saveTextInput() }
    }

    private fun setupWebPage() = webBinding.run {
        btnWebBack.setOnClickListener { goBack() }
        btnWebRefresh.setOnClickListener { refreshDualWebPage() }
        btnWebMore.setOnClickListener { showDualWebMoreMenu(it) }
        wvDualWeb.browserListener = object : BrowserWebView.BrowserListener {
            override fun onBrowserPageFinished(url: String?, webView: WebView) {
            }

            override fun onBrowserTitleChanged(title: String?) {
                if (!title.isNullOrBlank()) {
                    webBinding.tvWebTitle.text = title
                }
            }

            override fun onBrowserProgressChanged(progress: Int) {
                webBinding.pbDualWebProgress.setDurProgress(progress)
                webBinding.pbDualWebProgress.visibility =
                    if (progress == 100) View.GONE else View.VISIBLE
            }

            override fun onBrowserDownload(url: String, fileName: String) {
                webBinding.root.longSnackbar(fileName, context.getString(R.string.action_download)) {
                    Download.start(host.hostContext, url, fileName)
                }
            }

            override fun onBrowserOtherScheme(url: Uri): Boolean {
                return handleDualWebUrl(url)
            }
        }
    }

    private fun refreshDualWebPage() {
        val webView = webBinding.wvDualWeb
        if (webView.url.isNullOrBlank()) {
            renderRssRead()
        } else {
            webView.reload()
        }
    }

    private fun showDualWebMoreMenu(anchor: View) {
        PopupMenu(context, anchor).apply {
            menu.add(0, MENU_WEB_COPY_LINK, 0, R.string.copy_url)
            menu.add(0, MENU_WEB_OPEN_BROWSER, 1, R.string.open_in_browser)
            setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    MENU_WEB_COPY_LINK -> {
                        val url = currentDualWebUrl()
                        if (url.isNullOrBlank()) {
                            context.toastOnUi(R.string.null_url)
                        } else {
                            context.sendToClip(url)
                        }
                    }

                    MENU_WEB_OPEN_BROWSER -> {
                        val url = currentDualWebUrl()
                        if (url.isNullOrBlank()) {
                            context.toastOnUi(R.string.null_url)
                        } else {
                            context.openUrl(url)
                        }
                    }
                }
                true
            }
        }.show()
    }

    private fun currentDualWebUrl(): String? {
        val webUrl = webBinding.wvDualWeb.url?.takeIf { it.isNotBlank() }
        if (!webUrl.isNullOrBlank() &&
            (webUrl.startsWith("http://", ignoreCase = true) ||
                webUrl.startsWith("https://", ignoreCase = true))
        ) {
            return webUrl
        }
        return currentRssArticle?.link?.takeIf { it.isNotBlank() } ?: webUrl
    }

    private fun handleDualWebUrl(url: Uri): Boolean {
        return when (url.scheme?.lowercase()) {
            // 页面内部协议交给 WebView 自己加载
            "http", "https", "jsbridge", "about", "data", "blob" -> false

            // Legado 自己的导入协议
            "legado", "yuedu" -> {
                context.startActivity(
                    Intent(context, OnLineImportActivity::class.java).apply {
                        data = url
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
                true
            }

            // 其他应用的 scheme（如 bilibili://）：优先直接交给系统唤醒对应 App；
            // 没有可处理的应用时不再交给 WebView，否则会出现 ERR_UNKNOWN_URL_SCHEME。
            else -> {
                val opened = runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, url).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    )
                }.isSuccess
                if (!opened) {
                    webBinding.root.longSnackbar(R.string.dual_external_link_unavailable)
                }
                true
            }
        }
    }

    private fun setupStaticPage() = staticBinding.run {
        btnStaticBack.setOnClickListener { goBack() }
    }

    private fun simpleWatcher(after: () -> Unit): TextWatcher =
        object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) = after()
        }

    private fun gridSpanCount(): Int {
        val target = display ?: return 4
        val metrics = DualScreenHelper.displayMetrics(context, target)
        return (metrics.widthPixels / (96f * metrics.density)).toInt().coerceAtLeast(3)
    }

    // ---- 导航 ----

    private fun openRoot(target: Page) {
        if (embeddedUpper) {
            host.onUpperSecondaryClosed()
            return
        }
        rssListSnapshots.clear()
        stack.clear()
        stack.addLast(target)
        selectedTab = target
        renderPage(target)
    }

    private fun navigate(target: Page) {
        if (isRssListPage(page)) captureRssListSnapshot(page)
        if (isRssListPage(target)) rssListSnapshots.remove(target)
        stack.addLast(target)
        renderPage(target)
    }

    private fun goBack() {
        if (inChooserCallback) return
        if (page == Page.RSS_READ && webBinding.wvDualWeb.canGoBack()) {
            webBinding.wvDualWeb.goBack()
            return
        }
        if (stack.size > 1) {
            stack.removeLast()
            val target = stack.last()
            if (target == Page.DISCOVER) {
                discoverUseCachedData = discoverSources.isNotEmpty()
            }
            renderPage(target)
        } else if (embeddedUpper) {
            host.onUpperSecondaryClosed()
        } else {
            when (page) {
                Page.SHELF -> showExitConfirm()
                Page.MANAGE, Page.SETTINGS -> openRoot(Page.SHELF)
                else -> openRoot(Page.SHELF)
            }
        }
    }

    private fun showOnlyPage(view: View) {
        errorView?.visibility = View.GONE
        for (i in 0 until binding.pageHost.childCount) {
            val child = binding.pageHost.getChildAt(i)
            if (child === errorView) continue
            child.visibility = if (child === view) View.VISIBLE else View.GONE
        }
    }

    private fun ensurePageReady(target: Page) {
        when (target) {
            Page.SHELF, Page.CHOOSER -> Unit
            Page.MANAGE -> if (!manageSetupDone) {
                setupManagePage()
                manageSetupDone = true
            }

            Page.SETTINGS -> if (!settingsSetupDone) {
                setupSettingsPage()
                settingsSetupDone = true
            }

            Page.BOOK_INFO -> Unit

            Page.EXPLORE_BOOKS -> if (!exploreSetupDone) {
                setupExploreGrid()
                exploreSetupDone = true
            }

            Page.DISCOVER -> if (!discoverSetupDone) {
                setupDiscoverPage()
                discoverSetupDone = true
            }

            Page.APPEARANCE -> if (!appearanceSetupDone) {
                setupAppearancePage()
                appearanceSetupDone = true
            }

            Page.BOOK_EDIT -> if (!bookEditSetupDone) {
                setupBookEditPage()
                bookEditSetupDone = true
            }

            Page.TTS -> if (!ttsSetupDone) {
                setupTtsPage()
                ttsSetupDone = true
            }

            Page.EDITOR -> if (!editorSetupDone) {
                setupEditorPage()
                editorSetupDone = true
            }

            Page.TEXT_INPUT -> if (!textInputSetupDone) {
                setupTextInputPage()
                textInputSetupDone = true
            }

            Page.RSS_READ -> if (!webSetupDone) {
                setupWebPage()
                webSetupDone = true
            }

            Page.ABOUT -> if (!aboutSetupDone) {
                setupAboutPage()
                aboutSetupDone = true
            }

            else -> if (!listSetupDone) {
                setupListPage()
                listSetupDone = true
            }
        }
    }

    private fun showPageError(target: Page, e: Throwable) {
        AppLog.put("双屏页面加载失败: $target", e)
        val message = "下屏页面加载失败: ${target.name}\n${e.javaClass.simpleName}: ${e.message ?: ""}\n按 B 返回"
        val error = errorView ?: TextView(context).apply {
            setPadding(dp(20), dp(20), dp(20), dp(20))
            textSize = 14f
            setTextColor(ContextCompat.getColor(context, R.color.primaryText))
            setBackgroundColor(ContextCompat.getColor(context, R.color.background))
            layoutParams = android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            binding.pageHost.addView(this)
            errorView = this
        }
        for (i in 0 until binding.pageHost.childCount) {
            val child = binding.pageHost.getChildAt(i)
            child.visibility = if (child === error) View.VISIBLE else View.GONE
        }
        error.text = message
        error.visibility = View.VISIBLE
    }

    private fun renderPage(target: Page) {
        if (target != Page.RSS_ARTICLES && rssSortsLoading) {
            rssSortsLoading = false
            rssSortResolveToken++
        }
        if (headerFocus >= 0) clearHeaderFocus()
        page = target
        if (target != Page.CHOOSER) {
            hideModalChooser()
            binding.pageHost.visibility = View.VISIBLE
            binding.root.setBackgroundResource(R.color.background)
        } else if (binding.pageHost.childCount == 0) {
            // 仅弹出确认框时让上屏保留底层预览画面。
            binding.root.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        }
        if (target != Page.KEYMAP) capturingAction = null
        if (target != Page.APPEARANCE && target != Page.BOOK_EDIT &&
            target != Page.EDITOR && target != Page.TEXT_INPUT
        ) {
            clearPadCursor()
        }
        try {
            ensurePageReady(target)
            renderPageInternal(target)
        } catch (e: Exception) {
            showPageError(target, e)
        }
        updateNav()
        updateHints()
    }

    private fun renderPageInternal(target: Page) {
        when (target) {
            Page.SHELF -> {
                showOnlyPage(shelfPageBinding.root)
                renderShelf()
                host.onShelfShowBookContext()
            }

            Page.MANAGE -> {
                showOnlyPage(managePageBinding.root)
                renderManage()
                host.onShelfShowDashboardContext()
            }

            Page.SETTINGS -> {
                showOnlyPage(settingsBinding.root)
                renderSettings()
                host.onShelfShowReaderPreviewContext()
            }

            Page.GROUPS -> {
                showOnlyPage(listPageBinding.root)
                renderGroups()
                host.onShelfShowModuleContext("groups")
            }

            Page.SOURCES -> {
                showOnlyPage(listPageBinding.root)
                renderSources()
                host.onShelfShowModuleContext("sources")
            }

            Page.IMPORT -> {
                showOnlyPage(listPageBinding.root)
                renderImport()
                host.onShelfShowModuleContext("import")
            }

            Page.REPLACE -> {
                showOnlyPage(listPageBinding.root)
                renderReplace()
                host.onShelfShowModuleContext("replace")
            }

            Page.BACKUP -> {
                showOnlyPage(listPageBinding.root)
                renderBackup()
                host.onShelfShowModuleContext("backup")
            }

            Page.TTS -> {
                showOnlyPage(ttsBinding.root)
                renderTts()
                host.onShelfShowModuleContext("tts")
            }

            Page.STORAGE -> {
                showOnlyPage(listPageBinding.root)
                renderStorage()
                host.onShelfShowModuleContext("storage")
            }

            Page.DISCOVER -> {
                showOnlyPage(discoverPageBinding.root)
                renderDiscover()
                host.onShelfShowModuleContext("discover")
            }

            Page.EXPLORE_BOOKS -> {
                showOnlyPage(explorePageBinding.root)
                renderExploreBooks()
            }

            Page.RSS -> {
                showOnlyPage(listPageBinding.root)
                renderRss()
                host.onShelfShowModuleContext("rss")
            }

            Page.RSS_SORTS -> {
                showOnlyPage(listPageBinding.root)
                renderRssSorts()
                host.onShelfShowModuleContext("rss")
            }

            Page.RSS_ARTICLES -> {
                showOnlyPage(listPageBinding.root)
                renderRssArticles()
                host.onShelfShowModuleContext("rss")
            }

            Page.RSS_READ -> {
                showOnlyPage(webBinding.root)
                renderRssRead()
                host.onShelfShowModuleContext("rss")
            }

            Page.RSS_SOURCES -> {
                showOnlyPage(listPageBinding.root)
                renderRssSources()
                host.onShelfShowModuleContext("rss_source")
            }

            Page.RULE_SUB -> {
                showOnlyPage(listPageBinding.root)
                renderRuleSub()
                host.onShelfShowModuleContext("rule_sub")
            }

            Page.READ_RECORDS -> {
                showOnlyPage(listPageBinding.root)
                renderReadRecords()
                host.onShelfShowModuleContext("more")
            }

            Page.BOOKMARKS -> {
                showOnlyPage(listPageBinding.root)
                renderBookmarks()
                host.onShelfShowModuleContext("more")
            }

            Page.DICT_RULES -> {
                showOnlyPage(listPageBinding.root)
                renderDictRules()
                host.onShelfShowModuleContext("more")
            }

            Page.TXT_RULES -> {
                showOnlyPage(listPageBinding.root)
                renderTxtRules()
                host.onShelfShowModuleContext("more")
            }

            Page.THEME -> {
                showOnlyPage(listPageBinding.root)
                renderThemes()
                host.onShelfShowModuleContext("more")
            }

            Page.OTHER -> {
                showOnlyPage(listPageBinding.root)
                renderOtherSettings()
                host.onShelfShowModuleContext("more")
            }

            Page.MORE -> {
                showOnlyPage(listPageBinding.root)
                renderMore()
                host.onShelfShowModuleContext("more")
            }

            Page.REMOTE_BOOKS -> {
                showOnlyPage(listPageBinding.root)
                renderRemoteBooks()
                host.onShelfShowModuleContext("more")
            }

            Page.FILE_MANAGE -> {
                showOnlyPage(listPageBinding.root)
                renderFileManage()
                host.onShelfShowModuleContext("more")
            }

            Page.APPEARANCE -> {
                showOnlyPage(appearanceBinding.root)
                upAppearanceValues()
                host.onShelfShowReaderPreviewContext()
                resetAppearanceCursor()
            }

            Page.PADDING -> {
                showOnlyPage(listPageBinding.root)
                renderPaddingConfig()
                host.onShelfShowReaderPreviewContext()
            }

            Page.TIP -> {
                showOnlyPage(listPageBinding.root)
                renderTipConfig()
                host.onShelfShowReaderPreviewContext()
            }

            Page.FONT_SELECT -> {
                showOnlyPage(listPageBinding.root)
                renderFontSelect()
                host.onShelfShowReaderPreviewContext()
            }

            Page.READER_PREFS -> {
                showOnlyPage(listPageBinding.root)
                renderReaderPrefs()
                host.onShelfShowReaderPreviewContext()
            }

            Page.READER_MORE -> {
                showOnlyPage(listPageBinding.root)
                renderReaderMore()
                host.onShelfShowReaderPreviewContext()
            }

            Page.KEYMAP -> {
                showOnlyPage(listPageBinding.root)
                renderKeymap()
                host.onShelfShowReaderPreviewContext()
            }

            Page.CHOOSER -> {
                renderModalChooser()
                host.onShelfShowReaderPreviewContext()
            }

            Page.ABOUT -> {
                showOnlyPage(aboutBinding.root)
                renderAboutPage()
                host.onShelfShowReaderPreviewContext()
            }

            Page.BOOK_EDIT -> {
                showOnlyPage(bookEditBinding.root)
                renderBookEdit()
                host.onShelfShowBookEdit(editName, editAuthor, editCoverUrl)
                resetBookEditCursor()
            }

            Page.BOOK_INFO -> {
                showOnlyPage(bookInfoBinding.root)
                renderBookInfo()
            }

            Page.EDITOR -> {
                showOnlyPage(editorBinding.root)
                renderEditor()
                editorFieldIndex = 0
                updateEditorCursor()
                if (editorMode == EditorMode.READER_STYLE) {
                    host.onShelfShowReaderPreviewContext()
                } else {
                    host.onShelfShowModuleContext(editorModuleKey())
                }
            }

            Page.TEXT_INPUT -> {
                showOnlyPage(textInputBinding.root)
                renderTextInput()
                host.onShelfShowReaderPreviewContext()
                textInputFieldIndex = 0
                updateTextInputCursor()
            }
        }
    }

    private fun activeRootTab(): Page {
        val root = stack.firstOrNull() ?: selectedTab
        return when (root) {
            Page.MANAGE -> Page.MANAGE
            Page.SETTINGS -> Page.SETTINGS
            Page.SHELF -> Page.SHELF
            Page.DISCOVER -> Page.DISCOVER
            Page.RSS -> Page.RSS
            else -> selectedTab
        }
    }

    private fun updateNav() = binding.run {
        val active = activeRootTab()
        val primary = ContextCompat.getColor(context, R.color.primaryText)
        val summary = ContextCompat.getColor(context, R.color.tv_text_summary)
        val white = 0xFFFFFFFF.toInt()
        fun styleTab(
            tab: View,
            icon: android.widget.ImageView,
            label: TextView,
            selected: Boolean
        ) {
            tab.setBackgroundResource(
                if (selected) R.drawable.bg_dual_tab_active else android.R.color.transparent
            )
            val color = if (selected) white else summary
            icon.setColorFilter(color)
            label.setTextColor(color)
            label.setTypeface(null, if (selected) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
        }
        styleTab(btnShelfTab, ivShelfTab, tvShelfTab, active == Page.SHELF)
        styleTab(btnDiscoverTab, ivDiscoverTab, tvDiscoverTab, active == Page.DISCOVER)
        styleTab(btnRssTab, ivRssTab, tvRssTab, active == Page.RSS)
        styleTab(btnManageTab, ivManageTab, tvManageTab, active == Page.MANAGE)
        styleTab(btnSettingsTab, ivSettingsTab, tvSettingsTab, active == Page.SETTINGS)
        tvShelfCount.text = context.getString(R.string.dual_shelf_count, books.size)
        val shelfToolsVisible = page == Page.SHELF && !multiMode
        btnShelfSearch.visibility = if (shelfToolsVisible) View.VISIBLE else View.GONE
        btnShelfMulti.visibility = if (shelfToolsVisible) View.VISIBLE else View.GONE
    }

    private fun updateHints() {
        binding.tvShelfHints.visibility = View.GONE
    }

    // ---- 书架 ----

    private fun handleShelfBookClick(book: Book) {
        if (multiMode) {
            if (!checked.add(book.bookUrl)) checked.remove(book.bookUrl)
            shelfAdapter.setMulti(true, checked)
            updateMultiUi()
            return
        }
        if (book.bookUrl == selectedUrl) {
            host.onShelfBookActivated(book)
        } else {
            selectedUrl = book.bookUrl
            shelfAdapter.setSelected(book.bookUrl)
            host.onShelfBookSelected(book)
        }
    }

    private fun toggleSearch() {
        if (shelfPageBinding.searchRow.visibility == View.VISIBLE) {
            if (searchQuery.isNotBlank()) {
                submitShelfSearch()
            } else {
                closeSearch()
            }
            return
        }
        shelfPageBinding.searchRow.visibility = View.VISIBLE
        shelfPageBinding.etShelfSearch.requestFocus()
        showSoftInput(shelfPageBinding.etShelfSearch)
    }

    private fun submitShelfSearch() {
        val query = searchQuery.trim()
        if (query.isEmpty()) {
            shelfPageBinding.etShelfSearch.requestFocus()
            return
        }
        hideSoftInputFrom(shelfPageBinding.etShelfSearch)
        closeSearch()
        openSearchPage(query)
    }

    private fun closeSearch() {
        shelfPageBinding.searchRow.visibility = View.GONE
        searchQuery = ""
        shelfPageBinding.etShelfSearch.setText("")
    }

    private fun toggleMulti(force: Boolean? = null) {
        val next = force ?: !multiMode
        if (next == multiMode) return
        if (page == Page.SHELF && headerFocus >= 0) clearHeaderFocus()
        multiMode = next
        checked.clear()
        if (!multiMode) closeSearch()
        shelfAdapter.setMulti(multiMode, checked)
        updateMultiUi()
        refreshShelfBooks()
        updateNav()
        updateHints()
    }

    private fun updateMultiUi() = shelfPageBinding.run {
        multiBar.visibility = if (multiMode) View.VISIBLE else View.GONE
        hsGroupChips.visibility = if (multiMode) View.GONE else View.VISIBLE
        tvMultiCount.text = context.getString(R.string.dual_multi_count, checked.size)
        btnMultiSelectAll.text = context.getString(
            if (displayBooks.isNotEmpty() && displayBooks.all { checked.contains(it.bookUrl) }) {
                R.string.dual_cancel_select_all
            } else {
                R.string.select_all
            }
        )
    }

    fun toggleSelectAllExternal() {
        toggleSelectAll()
    }

    private fun toggleSelectAll() {
        if (displayBooks.isEmpty()) return
        if (displayBooks.all { checked.contains(it.bookUrl) }) {
            checked.clear()
        } else {
            checked.addAll(displayBooks.map { it.bookUrl })
        }
        shelfAdapter.setMulti(true, checked)
        updateMultiUi()
    }

    private fun assignCheckedToGroup() {
        if (checked.isEmpty()) {
            context.toastOnUi(R.string.dual_select_first)
            return
        }
        val groupList = groups.filter { it.groupId > 0 }.sortedBy { it.order }
        if (groupList.isEmpty()) {
            context.toastOnUi(R.string.dual_no_groups)
            return
        }
        requestChooser(
            title = context.getString(R.string.dual_join_group),
            rows = groupList.map { group ->
                DualRowItem(
                    id = group.groupId.toString(),
                    title = group.groupName,
                    iconRes = R.drawable.ic_folder,
                    color = 0xFF5B5BFF.toInt()
                )
            }
        ) { id ->
            val group = groupList.firstOrNull { it.groupId.toString() == id } ?: return@requestChooser
            val ids = checked.toSet()
            runIo({
                appDb.runInTransaction {
                    books.filter { it.bookUrl in ids }.forEach { book ->
                        appDb.bookDao.update(book.copy(group = book.group or group.groupId))
                    }
                }
            }, {
                context.toastOnUi(R.string.dual_group_assigned)
                toggleMulti(false)
            })
        }
    }

    private fun removeCheckedFromShelf() {
        if (checked.isEmpty()) {
            context.toastOnUi(R.string.dual_select_first)
            return
        }
        requestChooser(
            title = context.getString(R.string.dual_confirm_remove_selected),
            rows = listOf(
                DualRowItem(
                    id = "yes",
                    title = context.getString(R.string.yes),
                    iconRes = R.drawable.ic_check,
                    color = 0xFFE07B39.toInt()
                ),
                DualRowItem(
                    id = "no",
                    title = context.getString(R.string.no),
                    iconRes = R.drawable.ic_baseline_close,
                    color = 0xFF5C6274.toInt()
                )
            )
        ) { id ->
            if (id != "yes") return@requestChooser
            val ids = checked.toSet()
            runIo({
                books.filter { it.bookUrl in ids }.forEach { book ->
                    appDb.bookDao.update(book.copy(type = book.type or BookType.notShelf))
                }
            }, {
                context.toastOnUi(R.string.dual_removed_from_shelf)
                toggleMulti(false)
            })
        }
    }

    fun refreshTopContext() {
        if (embeddedUpper) return
        when (activeRootTab()) {
            Page.MANAGE -> host.onShelfShowDashboardContext()
            Page.SETTINGS -> host.onShelfShowReaderPreviewContext()
            Page.DISCOVER -> host.onShelfShowModuleContext("discover")
            Page.RSS -> host.onShelfShowModuleContext("rss")
            else -> host.onShelfShowBookContext()
        }
    }

    fun enterMultiMode() {
        if (!multiMode) toggleMulti(true)
    }

    fun exitMultiMode() {
        if (multiMode) toggleMulti(false)
    }

    fun select(url: String) {
        selectedUrl = url
        if (page != Page.SHELF || headerFocus < 0) shelfAdapter.setSelected(url)
    }

    fun submitBooks(books: List<Book>, selectedUrl: String?, groups: List<BookGroup>) {
        this.books = books
        this.groups = groups
        this.selectedUrl = selectedUrl?.takeIf { url -> books.any { it.bookUrl == url } }
        if (activeGroupId != null && groups.none { it.groupId == activeGroupId }) {
            activeGroupId = null
        }
        if (embeddedUpper) return
        if (page == Page.SHELF) {
            refreshShelfBooks()
        } else if (page == Page.MANAGE) {
            renderManage()
        }
    }

    private fun filteredBooks(): List<Book> {
        var list = books
        activeGroupId?.let { groupId ->
            list = list.filter { (it.group and groupId) > 0 }
        }
        return list
    }

    private fun refreshShelfBooks() {
        displayBooks = filteredBooks()
        if (displayBooks.isNotEmpty() && displayBooks.none { it.bookUrl == selectedUrl }) {
            val book = displayBooks.first()
            selectedUrl = book.bookUrl
            host.onShelfBookSelected(book)
        }
        val focusedUrl = if (page == Page.SHELF && headerFocus >= 0) null else selectedUrl
        shelfAdapter.submit(displayBooks, focusedUrl, multiMode, checked)
        shelfPageBinding.tvShelfEmpty.visibility =
            if (displayBooks.isEmpty()) View.VISIBLE else View.GONE
        shelfPageBinding.rvShelf.visibility =
            if (displayBooks.isEmpty()) View.INVISIBLE else View.VISIBLE
        renderGroupChips()
        updateMultiUi()
    }

    private fun renderShelf() {
        refreshShelfBooks()
    }

    private fun renderGroupChips() = shelfPageBinding.run {
        val restoreFocus = page == Page.SHELF && !multiMode && headerFocus >= 0
        val focusedGroup = if (restoreFocus) llGroupChips.getChildAt(headerFocus)?.tag else null
        llGroupChips.removeAllViews()
        fun addChip(label: String, groupId: Long?, selected: Boolean, onClick: () -> Unit) {
            val chip = TextView(context)
            chip.tag = groupId
            chip.text = label
            chip.textSize = 11f
            chip.includeFontPadding = false
            chip.setPadding(dp(12), dp(6), dp(12), dp(6))
            chip.setBackgroundResource(
                if (selected) R.drawable.bg_dual_chip_active else R.drawable.bg_dual_chip
            )
            chip.setTextColor(
                ContextCompat.getColor(context, if (selected) android.R.color.white else R.color.primaryText)
            )
            val params = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(6) }
            chip.layoutParams = params
            chip.setOnClickListener { onClick() }
            llGroupChips.addView(chip)
        }
        addChip(context.getString(R.string.dual_explore_group_all), null, activeGroupId == null) {
            activeGroupId = null
            refreshShelfBooks()
        }
        groups.filter { it.groupId > 0 }
            .sortedBy { it.order }
            .forEach { group ->
                val count = books.count { (it.group and group.groupId) > 0 }
                addChip("${group.groupName} $count", group.groupId, activeGroupId == group.groupId) {
                    activeGroupId = group.groupId
                    refreshShelfBooks()
                }
            }
        if (restoreFocus) {
            val index = visibleHeaderActions().indexOfFirst { it.tag == focusedGroup }
            setHeaderFocus(index.coerceAtLeast(0))
        }
    }

    private fun dp(value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()

    private fun showExitConfirm() {
        binaryPrompt.show(
            title = context.getString(R.string.dual_exit_confirm_title),
            summary = "",
            aLabel = context.getString(R.string.exit),
            bLabel = context.getString(R.string.cancel),
            onA = { host.onShelfExitConfirmed() },
            onB = {},
            onCancel = {}
        )
    }

    private fun openShelfBookMenu(book: Book) {
        val rows = mutableListOf(
            DualRowItem(
                id = "detail",
                title = context.getString(R.string.dual_book_detail),
                iconRes = R.drawable.ic_book_has,
                color = 0xFF3F7EE8.toInt(),
                payload = book
            )
        )
        if (!book.isLocal) {
            rows.add(
                DualRowItem(
                    id = "change_source",
                    title = context.getString(R.string.change_origin),
                    iconRes = R.drawable.ic_swap_horiz,
                    color = 0xFF7C5CFF.toInt(),
                    payload = book
                )
            )
            rows.add(
                DualRowItem(
                    id = "cache",
                    title = context.getString(R.string.offline_cache),
                    iconRes = R.drawable.ic_download,
                    color = 0xFF3F7EE8.toInt(),
                    payload = book
                )
            )
        }
        rows.add(
            DualRowItem(
                id = "edit",
                title = context.getString(R.string.edit),
                iconRes = R.drawable.ic_edit,
                color = 0xFF5B5BFF.toInt(),
                payload = book
            )
        )
        rows.add(
            DualRowItem(
                id = "change_cover",
                title = context.getString(R.string.dual_cover_picker_title),
                iconRes = R.drawable.ic_image,
                color = 0xFFC04F87.toInt(),
                payload = book
            )
        )
        rows.add(
            DualRowItem(
                id = "multi",
                title = context.getString(R.string.multi_select),
                iconRes = R.drawable.ic_check,
                color = 0xFF0E8F9E.toInt(),
                payload = book
            )
        )
        rows.add(
            DualRowItem(
                id = "remove",
                title = context.getString(R.string.remove_from_bookshelf),
                iconRes = R.drawable.ic_baseline_close,
                color = 0xFFE07B39.toInt(),
                payload = book
            )
        )
        requestChooser(title = book.name, rows = rows) { id ->
            when (id) {
                "detail" -> host.onShelfOpenBookInfo(book)
                "change_source" -> host.onShelfChangeSource(book)
                "cache" -> showCacheDialog(book)
                "edit" -> openBookEdit(book)
                "change_cover" -> chooseCoverForBook(book)
                "multi" -> toggleMulti(true)
                "remove" -> host.onShelfRequestRemoveSelected(setOf(book.bookUrl))
            }
        }
    }

    private fun chooseCoverForBook(book: Book) {
        showCoverPicker(book) { coverUrl ->
            applyBookCover(book, coverUrl)
        }
    }

    private fun applyBookCover(book: Book, coverUrl: String) {
        val updated = book.copy(
            customCoverUrl = coverUrl.takeIf {
                it.isNotBlank() && it != book.coverUrl
            }
        )
        runIo({
            appDb.bookDao.update(updated)
        }, {
            books = books.map { if (it.bookUrl == updated.bookUrl) updated else it }
            editingBook = editingBook?.let {
                if (it.bookUrl == updated.bookUrl) updated else it
            }
            context.toastOnUi(R.string.dual_cover_changed)
            host.onShelfBookUpdated(updated)
            if (embeddedUpper) host.onUpperSecondaryClosed()
        })
    }

    private fun openShelfMultiMenu(allSelected: Boolean) {
        requestChooser(
            title = context.getString(R.string.multi_select),
            rows = listOf(
                DualRowItem(
                    id = "select_all",
                    title = context.getString(
                        if (allSelected) R.string.dual_cancel_select_all else R.string.select_all
                    ),
                    iconRes = R.drawable.ic_check,
                    color = 0xFF5B5BFF.toInt()
                ),
                DualRowItem(
                    id = "remove",
                    title = context.getString(R.string.dual_remove_from_shelf),
                    iconRes = R.drawable.ic_baseline_close,
                    color = 0xFFE07B39.toInt()
                )
            )
        ) { id ->
            when (id) {
                "select_all" -> toggleSelectAll()
                "remove" -> removeCheckedFromShelf()
            }
        }
    }

    private fun openBookEdit(book: Book) {
        editingBook = book
        editName = book.name
        editAuthor = book.author
        editIntro = book.intro.orEmpty()
        editCoverUrl = book.customCoverUrl ?: book.coverUrl
        editGroup = book.group
        navigate(Page.BOOK_EDIT)
    }

    private fun openCoverPicker() {
        val book = editingBook ?: return
        showCoverPicker(book, editCoverUrl) { coverUrl ->
            editCoverUrl = coverUrl
            renderBookEdit()
            host.onShelfShowBookEdit(editName, editAuthor, editCoverUrl)
        }
    }

    private fun showCoverPicker(
        book: Book,
        currentCoverUrl: String? = book.getDisplayCover(),
        onApply: (String) -> Unit
    ) {
        if (isCoverPickerShowing()) return
        hideSoftInput()
        coverPickerOverlay().show(book, currentCoverUrl, onApply)
    }

    private fun renderBookInfo() = bookInfoBinding.run {
        val book = bookInfoBook ?: return
        tvBookInfoTitle.text = book.name
        tvBookInfoAuthor.text = book.author
        tvBookInfoAuthor.visibility = if (book.author.isBlank()) View.GONE else View.VISIBLE
        tvBookInfoSource.text = bookSourceLabel(book)
        tvBookInfoSource.visibility = View.VISIBLE
        tvBookInfoStatus.text = context.getString(R.string.dual_book_info_status)
        tvBookInfoIntro.text = book.intro?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.dual_book_intro_empty)
        ivBookInfoCover.load(book.getDisplayCover(), book.name, book.author, false, book.origin)
    }

    private fun bookSourceLabel(book: Book): String {
        val source = if (book.isLocal) {
            context.getString(R.string.local)
        } else {
            book.originName?.takeIf { it.isNotBlank() }
                ?: book.origin?.takeIf { it.isNotBlank() }
                ?: context.getString(R.string.dual_book_source_empty)
        }
        return context.getString(R.string.origin_format, source)
    }

    private fun renderBookEdit() = bookEditBinding.run {
        val book = editingBook ?: return
        updatingBookEdit = true
        etEditName.setText(editName)
        etEditAuthor.setText(editAuthor)
        etEditIntro.setText(editIntro)
        ivEditCover.load(
            editCoverUrl ?: book.getDisplayCover(),
            editName.ifBlank { book.name },
            editAuthor.ifBlank { book.author },
            false,
            book.origin
        )
        updatingBookEdit = false
        renderEditGroupChips()
    }

    private fun renderEditGroupChips() {
        bookEditBinding.run {
        llEditGroups.removeAllViews()
        val userGroups = groups.filter { it.groupId > 0 }.sortedBy { it.order }
        fun addChip(name: String, selected: Boolean, onClick: () -> Unit) {
            val chip = TextView(context)
            chip.text = name
            chip.textSize = 12f
            chip.includeFontPadding = false
            chip.setPadding(dp(12), dp(6), dp(12), dp(6))
            chip.setBackgroundResource(
                if (selected) R.drawable.bg_dual_chip_active else R.drawable.bg_dual_chip
            )
            chip.setTextColor(
                ContextCompat.getColor(context, if (selected) android.R.color.white else R.color.primaryText)
            )
            chip.layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = dp(6) }
            chip.setOnClickListener { onClick() }
            llEditGroups.addView(chip)
        }
        addChip(context.getString(R.string.all), editGroup == 0L) {
            editGroup = 0L
            renderEditGroupChips()
        }
        userGroups.forEach { group ->
            val selected = (editGroup and group.groupId) > 0
            addChip(group.groupName, selected) {
                editGroup = if (selected) editGroup and group.groupId.inv() else editGroup or group.groupId
                renderEditGroupChips()
            }
        }
        }
    }

    private fun saveBookEdit() {
        val book = editingBook ?: return
        val updated = book.copy(
            name = editName.trim().ifBlank { book.name },
            author = editAuthor.trim(),
            intro = editIntro.trim(),
            group = editGroup,
            customCoverUrl = editCoverUrl?.takeIf {
                it.isNotBlank() && it != book.coverUrl
            }
        )
        runIo({
            appDb.bookDao.update(updated)
        }, {
            books = books.map { if (it.bookUrl == updated.bookUrl) updated else it }
            context.toastOnUi(R.string.dual_book_edit_saved)
            host.onShelfBookUpdated(updated)
            goBack()
        })
    }


    // ---- 通用异步工具 ----

    private fun runIo(
        action: suspend () -> Unit,
        onSuccess: () -> Unit = {},
        onError: ((Throwable) -> Unit)? = null
    ) {
        host.lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) { action() }
            } catch (e: Exception) {
                AppLog.put("双屏操作失败", e)
                if (active) {
                    (onError ?: {
                        context.toastOnUi(
                            context.getString(
                                R.string.dual_fetch_failed,
                                it.localizedMessage ?: ""
                            )
                        )
                    })(e)
                }
                return@launch
            }
            if (active) onSuccess()
        }
    }

    private fun <T> loadIo(
        load: suspend () -> T,
        onDone: (T) -> Unit,
        onError: (Throwable) -> Unit = {}
    ) {
        host.lifecycleScope.launch {
            val result = try {
                withContext(Dispatchers.IO) { load() }
            } catch (e: Exception) {
                AppLog.put("双屏数据加载失败", e)
                if (active) onError(e)
                return@launch
            }
            if (active) onDone(result)
        }
    }

    private fun configureListPage(
        title: String,
        showHeader: Boolean = true,
        showBack: Boolean = true,
        actionText: String? = null,
        action: (() -> Unit)? = null,
        actionIconOnly: Boolean = false,
        actionContentDescription: String? = null,
        summary: String? = null,
        primaryText: String? = null,
        primaryAction: (() -> Unit)? = null,
        headerSubtitle: String? = null,
        headerCount: String? = null,
        primaryIconRes: Int? = null,
        primaryIconOnly: Boolean = false,
        primaryContentDescription: String? = null
    ) = listPageBinding.run {
        pageHeader.visibility = if (showHeader) View.VISIBLE else View.GONE
        btnPageBack.visibility = if (showBack) View.VISIBLE else View.GONE
        if (headerFocus >= 0) clearHeaderFocus()
        if (page != Page.SOURCES) {
            llSourceTypeRow.visibility = View.GONE
            sourceTypeFilterFocused = false
        }
        btnPageAction.setBackgroundResource(R.drawable.bg_dual_action_chip)
        btnPagePrimary.setBackgroundResource(R.drawable.bg_dual_primary_button)
        llPageProgress.visibility = View.GONE
        alphaIndex.visibility = View.GONE
        alphaIndex.setActiveLetter(null)
        tvPageTitle.text = title
        val titleParams = tvPageTitle.layoutParams as LinearLayout.LayoutParams
        val subtitleParams = tvPageSubtitle.layoutParams as LinearLayout.LayoutParams
        if (!headerSubtitle.isNullOrBlank()) {
            titleParams.width = ViewGroup.LayoutParams.WRAP_CONTENT
            titleParams.weight = 0f
            subtitleParams.width = 0
            subtitleParams.weight = 1f
            tvPageSubtitle.visibility = View.VISIBLE
            tvPageSubtitle.text = headerSubtitle
        } else {
            titleParams.width = 0
            titleParams.weight = 1f
            subtitleParams.width = 0
            subtitleParams.weight = 0f
            tvPageSubtitle.visibility = View.GONE
            tvPageSubtitle.text = ""
        }
        tvPageTitle.layoutParams = titleParams
        tvPageSubtitle.layoutParams = subtitleParams
        if (!headerCount.isNullOrBlank()) {
            tvPageCount.visibility = View.VISIBLE
            tvPageCount.text = headerCount
        } else {
            tvPageCount.visibility = View.GONE
            tvPageCount.text = ""
        }
        if (actionText != null) {
            btnPageAction.visibility = View.VISIBLE
            btnPageAction.gravity = Gravity.CENTER
            if (actionIconOnly) {
                btnPageAction.text = ""
                btnPageAction.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    R.drawable.ic_more_vert, 0, 0, 0
                )
                btnPageAction.compoundDrawableTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(context, R.color.primaryText)
                )
                btnPageAction.setPadding(dp(8), dp(8), dp(8), dp(8))
                btnPageAction.setBackgroundResource(R.drawable.bg_dual_more_button)
                val lp = btnPageAction.layoutParams
                lp.width = dp(36)
                lp.height = dp(36)
                btnPageAction.layoutParams = lp
                btnPageAction.contentDescription =
                    actionContentDescription ?: context.getString(R.string.dual_action_more)
            } else {
                btnPageAction.text = actionText
                btnPageAction.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, 0, 0)
                btnPageAction.compoundDrawableTintList = null
                btnPageAction.setPadding(dp(12), dp(6), dp(12), dp(6))
                btnPageAction.setBackgroundResource(R.drawable.bg_dual_action_chip)
                val lp = btnPageAction.layoutParams
                lp.width = ViewGroup.LayoutParams.WRAP_CONTENT
                lp.height = ViewGroup.LayoutParams.WRAP_CONTENT
                btnPageAction.layoutParams = lp
                btnPageAction.contentDescription = actionText
            }
            listAction = action
            listActionTitle = actionText
            listActionIconOnly = actionIconOnly
        } else {
            btnPageAction.visibility = View.GONE
            listAction = null
            listActionTitle = null
            listActionIconOnly = false
        }
        if (summary.isNullOrBlank()) {
            tvPageSummary.visibility = View.GONE
        } else {
            tvPageSummary.visibility = View.VISIBLE
            tvPageSummary.text = summary
        }
        btnPagePrimary.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, 0, 0)
        btnPagePrimary.compoundDrawableTintList = null
        btnPagePrimary.compoundDrawablePadding = 0
        btnPagePrimary.setPadding(dp(14), dp(7), dp(14), dp(7))
        btnPagePrimary.minimumWidth = 0
        btnPagePrimary.contentDescription = null
        if (primaryText != null) {
            btnPagePrimary.visibility = View.VISIBLE
            btnPagePrimary.text = if (primaryIconOnly) "" else primaryText
            listPrimaryAction = primaryAction
            listPrimaryTitle = primaryText
            if (primaryIconOnly) {
                btnPagePrimary.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    primaryIconRes ?: 0, 0, 0, 0
                )
                btnPagePrimary.compoundDrawableTintList = ColorStateList.valueOf(Color.WHITE)
                btnPagePrimary.setPadding(dp(7), dp(7), dp(7), dp(7))
                btnPagePrimary.contentDescription = primaryContentDescription ?: primaryText
            } else if (primaryIconRes != null) {
                btnPagePrimary.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    primaryIconRes, 0, 0, 0
                )
                btnPagePrimary.compoundDrawableTintList = ColorStateList.valueOf(Color.WHITE)
                btnPagePrimary.compoundDrawablePadding = dp(4)
                btnPagePrimary.contentDescription = primaryContentDescription
            } else {
                btnPagePrimary.contentDescription = primaryContentDescription
            }
        } else {
            btnPagePrimary.visibility = View.GONE
            listPrimaryAction = null
            listPrimaryTitle = null
        }
    }

    private fun setListRows(
        rows: List<DualRowItem>,
        emptyText: String = "",
        preserveSelection: Boolean = false
    ) = listPageBinding.run {
        val selectedId = listAdapter.itemAt(listAdapter.selectedPositionIndex())?.id
        listAdapter.submit(rows, resetSelection = !preserveSelection)
        if (preserveSelection) {
            val index = rows.indexOfFirst { it.id == selectedId }
            if (index >= 0) listAdapter.setSelected(index)
        }
        tvPageEmpty.text = emptyText
        tvPageEmpty.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
        rvRows.visibility = if (rows.isEmpty()) View.INVISIBLE else View.VISIBLE
    }

    private fun handleListActivate() {
        val item = listAdapter.itemAt(listAdapter.selectedPositionIndex()) ?: return
        if (page == Page.RULE_SUB) {
            handleRowClick(item)
        } else if (item.trail == Trail.SWITCH) {
            handleRowSwitch(item, !item.checked)
        } else {
            handleRowClick(item)
        }
    }

    // ---- 管理总览 ----

    private fun renderManage() {
        host.lifecycleScope.launch {
            val items = withContext(Dispatchers.IO) { buildHubItems() }
            if (!active || page != Page.MANAGE) return@launch
            hubAdapter.submit(items)
        }
    }

    private suspend fun buildHubItems(): List<DualHubItem> {
        val sourceParts = appDb.bookSourceDao.allPart
        val sources = appDb.bookSourceDao.all
        val rules = appDb.replaceRuleDao.all
        val rssSources = appDb.rssSourceDao.all
        val ruleSubs = appDb.ruleSubDao.all
        val userGroups = groups.filter { it.groupId > 0 }
        val bookmarkCount = appDb.bookmarkDao.all.size
        val enabledSources = sources.count { it.enabled }
        val enabledRules = rules.count { it.isEnabled }
        val enabledRss = rssSources.count { it.enabled }
        val exploreSources = sourceParts.count { it.enabledExplore }
        return listOf(
            DualHubItem(
                "groups",
                context.getString(R.string.dual_hub_groups_title),
                context.getString(
                    R.string.dual_groups_count_format,
                    userGroups.size,
                    books.size
                ),
                R.drawable.ic_groups,
                0xFF5B5BFF.toInt()
            ),
            DualHubItem(
                "sources",
                context.getString(R.string.dual_hub_sources_title),
                context.getString(
                    R.string.dual_source_count_format,
                    enabledSources,
                    sources.size
                ),
                R.drawable.ic_cfg_source,
                0xFF0E8F9E.toInt()
            ),
            DualHubItem(
                "import",
                context.getString(R.string.dual_hub_import_title),
                context.getString(R.string.dual_import_count_format, importFiles.size),
                R.drawable.ic_download,
                0xFFC77A1A.toInt()
            ),
            DualHubItem(
                "replace",
                context.getString(R.string.dual_hub_replace_title),
                context.getString(
                    R.string.dual_replace_count_format,
                    enabledRules,
                    rules.size
                ),
                R.drawable.ic_cfg_replace,
                0xFF1F9478.toInt()
            ),
            DualHubItem(
                "rule_sub",
                context.getString(R.string.dual_hub_rule_sub_title),
                context.getString(R.string.dual_rule_sub_count_format, ruleSubs.size),
                R.drawable.ic_web_outline,
                0xFF7C5CFF.toInt()
            ),
            DualHubItem(
                "bookmarks",
                context.getString(R.string.dual_hub_bookmarks_title),
                context.getString(R.string.dual_bookmark_count_format, bookmarkCount),
                R.drawable.ic_bookmark,
                0xFFC77A1A.toInt()
            )
        )
    }

    private fun localBooksSize(): Long {
        var total = 0L
        books.filter { book ->
            book.isLocal && book.bookUrl.startsWith("file://")
        }.forEach { book ->
            runCatching {
                val file = File(Uri.parse(book.bookUrl).path ?: return@runCatching)
                if (file.exists()) total += file.length()
            }
        }
        return total
    }

    private fun dirSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        return runCatching {
            dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }.getOrDefault(0L)
    }

    private fun openHub(id: String) {
        when (id) {
            "groups" -> navigate(Page.GROUPS)
            "sources" -> navigate(Page.SOURCES)
            "import" -> navigate(Page.IMPORT)
            "replace" -> navigate(Page.REPLACE)
            "backup" -> navigate(Page.BACKUP)
            "tts" -> navigate(Page.TTS)
            "storage" -> navigate(Page.STORAGE)
            "discover" -> navigate(Page.DISCOVER)
            "rss" -> navigate(Page.RSS)
            "rss_source" -> navigate(Page.RSS_SOURCES)
            "rule_sub" -> navigate(Page.RULE_SUB)
            "bookmarks" -> navigate(Page.BOOKMARKS)
            "more" -> navigate(Page.MORE)
            "appearance", "reader_ui" -> navigate(Page.APPEARANCE)
            "reader_prefs" -> navigate(Page.READER_PREFS)
            "keymap" -> navigate(Page.KEYMAP)
            "padding" -> navigate(Page.PADDING)
            "tip" -> navigate(Page.TIP)
            "font_select" -> navigate(Page.FONT_SELECT)
            "reader_more" -> navigate(Page.READER_MORE)
            "about" -> navigate(Page.ABOUT)
        }
    }

    // ---- 分组管理 ----

    private fun renderGroups() {
        configureListPage(
            title = context.getString(R.string.dual_groups_title),
            actionText = context.getString(R.string.dual_new_group),
            action = { showNewGroupDialog() }
        )
        setListRows(emptyList(), context.getString(R.string.dual_loading))
        loadIo({
            appDb.bookGroupDao.flowAll().first()
        }, { list ->
            groups = list
            val rows = list.filter { it.groupId > 0 }
                .sortedBy { it.order }
                .map { group ->
                    val count = books.count { (it.group and group.groupId) > 0 }
                    DualRowItem(
                        id = group.groupId.toString(),
                        title = group.groupName,
                        subtitle = context.getString(R.string.dual_group_manage_sub, count),
                        iconRes = R.drawable.ic_folder,
                        color = 0xFF5B5BFF.toInt(),
                        payload = group
                    )
                }
            setListRows(rows, context.getString(R.string.dual_no_groups))
            listPageBinding.tvPageSummary.text = context.getString(
                R.string.dual_groups_count_format, list.count { it.groupId > 0 }, books.size
            )
            listPageBinding.tvPageSummary.visibility = View.VISIBLE
        }, {
            setListRows(emptyList(), context.getString(R.string.dual_no_groups))
        })
    }

    private fun showNewGroupDialog() {
        requestTextInput(
            title = context.getString(R.string.dual_new_group),
            hint = context.getString(R.string.dual_group_name),
            value = ""
        ) { raw ->
            val name = raw.trim()
            if (name.isEmpty()) {
                context.toastOnUi(R.string.dual_group_name)
                return@requestTextInput
            }
            runIo({
                if (appDb.bookGroupDao.getByName(name) != null) {
                    error(context.getString(R.string.dual_group_exists))
                }
                val groupId = appDb.bookGroupDao.getUnusedId()
                val group = BookGroup(
                    groupId = groupId,
                    groupName = name,
                    order = appDb.bookGroupDao.maxOrder + 1
                )
                appDb.bookGroupDao.insert(group)
            }, {
                context.toastOnUi(R.string.dual_group_created)
                hideInputDialog()
                renderGroups()
                host.onShelfShowModuleContext("groups")
            })
        }
    }

    // ---- 书源管理 ----

    private fun handleListLongClick(item: DualRowItem): Boolean {
        if (page != Page.SOURCES) return false
        val part = item.payload as? BookSourcePart ?: return false
        openSourceMenu(part)
        return true
    }

    private fun openSourceMenu(part: BookSourcePart) {
        sourceMenuSource = part
        sourceMenuTypes = SourceSearchTypes.supports(part).toMutableSet()
        requestChooser(
            title = context.getString(R.string.dual_action_more),
            summary = part.bookSourceName,
            rows = listOf(
                DualRowItem(
                    id = "check",
                    title = "检验此源",
                    iconRes = R.drawable.ic_check_source
                ),
                DualRowItem(
                    id = "edit",
                    title = "编辑书源",
                    iconRes = R.drawable.ic_edit
                ),
                DualRowItem(
                    id = "types",
                    title = "手动分配类型",
                    iconRes = R.drawable.ic_bookmark
                ),
                DualRowItem(
                    id = "delete",
                    title = "删除书源",
                    iconRes = R.drawable.ic_outline_delete,
                    color = 0xFFD25342.toInt()
                )
            )
        ) { id ->
            when (id) {
                "check" -> checkSingleBookSource(part)
                "edit" -> editBookSourcePart(part)
                "types" -> openSourceTypeChooser()
                "delete" -> confirmDeleteSource(part, fromSourceManagement = true)
            }
        }
    }

    private fun openSourceTypeChooser() {
        val source = sourceMenuSource ?: return
        val rows = SourceSearchTypes.codes.map { code ->
            val checked = code in sourceMenuTypes
            DualRowItem(
                id = code,
                title = SourceSearchTypes.label(code),
                iconRes = if (checked) R.drawable.ic_dual_checkbox_on
                else R.drawable.ic_dual_checkbox_off,
                trail = Trail.NONE,
                tintIcon = false
            )
        } + DualRowItem(
            id = "reset",
            title = "恢复自动识别",
            iconRes = R.drawable.ic_refresh_black_24dp,
            color = 0xFF7D8498.toInt(),
            trail = Trail.NONE
        )
        requestChooser(
            title = "手动分配类型",
            summary = source.bookSourceName,
            rows = rows,
            onBack = { openSourceMenu(sourceMenuSource ?: source) }
        ) { id ->
            if (id == "reset") {
                sourceMenuTypes = SourceSearchTypes.autoTypes(source).toMutableSet()
                persistSourceMenuTypes(clearManual = true)
                context.toastOnUi("已恢复自动识别")
                openSourceTypeChooser()
                return@requestChooser
            }
            if (id in sourceMenuTypes) {
                if (sourceMenuTypes.size <= 1) {
                    context.toastOnUi("至少保留一种类型")
                    openSourceTypeChooser()
                    return@requestChooser
                }
                sourceMenuTypes.remove(id)
            } else {
                sourceMenuTypes.add(id)
            }
            persistSourceMenuTypes()
            openSourceTypeChooser()
        }
    }

    private fun persistSourceMenuTypes(clearManual: Boolean = false) {
        val source = sourceMenuSource ?: return
        val value = if (clearManual) null else SourceSearchTypes.manualValue(sourceMenuTypes)
        sourceMenuSource = source.copy(searchTypes = value)
        runIo({
            val full = appDb.bookSourceDao.getBookSource(source.bookSourceUrl) ?: return@runIo
            full.searchTypes = value
            appDb.bookSourceDao.update(full)
        }, {
            if (page == Page.SOURCES) renderSources(preservePosition = true)
        })
    }

    private fun renderSources(preservePosition: Boolean = false) {
        val preserve = preservePosition && listAdapter.itemCount() > 0
        val layoutManager = listPageBinding.rvRows.layoutManager as? LinearLayoutManager
        val selectedId = if (preserve) {
            listAdapter.itemAt(listAdapter.selectedPositionIndex())?.id
        } else {
            null
        }
        val firstVisiblePosition = if (preserve) {
            layoutManager?.findFirstVisibleItemPosition() ?: -1
        } else {
            -1
        }
        val firstVisibleId = if (firstVisiblePosition >= 0) {
            listAdapter.itemAt(firstVisiblePosition)?.id
        } else {
            null
        }
        val firstVisibleOffset = if (firstVisiblePosition >= 0) {
            layoutManager?.findViewByPosition(firstVisiblePosition)?.top ?: 0
        } else {
            0
        }
        configureListPage(
            title = context.getString(R.string.dual_hub_sources_title),
            actionText = context.getString(R.string.dual_action_import),
            action = { openEditor(EditorMode.BOOK_SOURCE, null, false) },
            primaryText = context.getString(R.string.dual_check_sources_action),
            primaryAction = { checkAllBookSources() },
            primaryIconRes = R.drawable.ic_dual_check_source,
            primaryIconOnly = true
        )
        listPageBinding.llSourceTypeRow.visibility = View.VISIBLE
        updateSourceTypeChips()
        if (allSourceCheckInProgress) {
            showCheckProgress(checkProgressDone, checkProgressTotal, checkProgressFailed)
        }
        if (!preserve) {
            setListRows(emptyList(), context.getString(R.string.dual_loading))
        }
        loadIo({
            appDb.bookSourceDao.allPart
        }, { parts ->
            val visibleParts = SourceSearchTypes.filter(parts, sourceTypeFilter)
            val rows = visibleParts.map { part ->
                DualRowItem(
                    id = part.bookSourceUrl,
                    title = part.bookSourceName,
                    subtitle = part.bookSourceUrl,
                    iconRes = R.drawable.ic_cfg_source,
                    color = 0xFF0E8F9E.toInt(),
                    trail = Trail.SWITCH,
                    checked = part.enabled,
                    editable = true,
                    payload = part,
                    pinned = part.customOrder < 0,
                    typeLabels = SourceSearchTypes.summary(part),
                    invalid = SourceSearchTypes.isInvalid(part)
                )
            }
            setListRows(
                rows,
                context.getString(R.string.dual_no_sources),
                preserveSelection = preserve
            )
            if (preserve) {
                val firstIndex = rows.indexOfFirst { it.id == firstVisibleId }
                if (firstIndex >= 0) {
                    layoutManager?.scrollToPositionWithOffset(firstIndex, firstVisibleOffset)
                }
                val selectedIndex = rows.indexOfFirst { it.id == selectedId }
                if (selectedIndex >= 0) listAdapter.setSelected(selectedIndex)
            }
            val filteredSummary = if (sourceTypeFilter == SourceSearchTypes.ALL) {
                ""
            } else {
                " · 当前 ${visibleParts.count { it.enabled }} 个"
            }
            listPageBinding.tvPageSummary.text = context.getString(
                R.string.dual_source_count_format,
                parts.count { it.enabled },
                parts.size
            ) + filteredSummary
            listPageBinding.tvPageSummary.visibility = View.VISIBLE
            updateSourceTypeChips()
        }, {
            setListRows(emptyList(), context.getString(R.string.dual_no_sources))
        })
    }

    private fun updateSourceTypeChips() {
        val b = listPageBinding
        b.llSourceTypeRow.visibility =
            if (page == Page.SOURCES) View.VISIBLE else View.GONE
        sourceTypeChips.forEachIndexed { index, chip ->
            val code = SourceSearchTypes.filterOrder.getOrNull(index) ?: return@forEachIndexed
            chip.isSelected = code == sourceTypeFilter
            chip.isActivated = sourceTypeFilterFocused && code == sourceTypeFilter
        }
    }

    private fun selectSourceTypeFilter(code: String) {
        if (page != Page.SOURCES || code == sourceTypeFilter) return
        sourceTypeFilter = code
        updateSourceTypeChips()
        renderSources()
    }

    private fun toggleBookSource(item: DualRowItem, enabled: Boolean) {
        val part = item.payload as? BookSourcePart ?: return
        runIo({
            val full = appDb.bookSourceDao.getBookSource(part.bookSourceUrl) ?: return@runIo
            full.enabled = enabled
            appDb.bookSourceDao.update(full)
        }, {
            renderSources(preservePosition = true)
            host.onShelfShowModuleContext("sources")
        })
    }

    private fun editBookSource(item: DualRowItem) {
        (item.payload as? BookSourcePart)?.let(::editBookSourcePart)
    }

    private fun checkSingleBookSource(part: BookSourcePart) {
        if (allSourceCheckInProgress || allSourceCheckPreparing) {
            context.toastOnUi(R.string.dual_check_sources_running)
            return
        }
        if (Debug.isChecking) {
            context.toastOnUi(R.string.dual_check_sources_already_running)
            return
        }
        checkSingleSourceUrl = part.bookSourceUrl
        allSourceCheckInProgress = true
        allSourceCheckEstimateMinutes = 1
        checkProgressDone = 0
        checkProgressTotal = 1
        checkProgressFailed = 0
        showCheckProgress(0, 1, 0)
        try {
            CheckSource.start(context, listOf(part))
        } catch (e: Exception) {
            allSourceCheckInProgress = false
            checkSingleSourceUrl = null
            hideCheckProgress()
            AppLog.put("检验单个书源失败", e)
            context.toastOnUi(
                context.getString(R.string.dual_fetch_failed, e.localizedMessage ?: "")
            )
        }
    }

    private fun checkAllBookSources() {
        if (allSourceCheckInProgress || allSourceCheckPreparing) {
            context.toastOnUi(R.string.dual_check_sources_running)
            return
        }
        if (Debug.isChecking) {
            context.toastOnUi(R.string.dual_check_sources_already_running)
            return
        }
        allSourceCheckPreparing = true
        loadIo({
            appDb.bookSourceDao.allPart
        }, { parts ->
            if (!active) {
                allSourceCheckPreparing = false
                return@loadIo
            }
            if (parts.isEmpty()) {
                allSourceCheckPreparing = false
                context.toastOnUi(R.string.dual_no_sources)
                return@loadIo
            }
            val minutes = estimateCheckMinutes(parts.size)
            binaryPrompt.show(
                title = context.getString(R.string.dual_check_sources_confirm_title),
                summary = context.getString(
                    R.string.dual_check_sources_confirm_summary,
                    parts.size,
                    minutes
                ),
                aLabel = context.getString(R.string.cancel),
                bLabel = context.getString(R.string.dual_check_sources_continue),
                onA = { allSourceCheckPreparing = false },
                onB = { startCheckAllBookSources(parts, minutes) },
                onCancel = { allSourceCheckPreparing = false },
                focusOnB = true
            )
        }, {
            allSourceCheckPreparing = false
            context.toastOnUi(
                context.getString(R.string.dual_fetch_failed, it.localizedMessage ?: "")
            )
        })
    }

    private fun estimateCheckMinutes(count: Int): Int =
        ((count + 44) / 45).coerceAtLeast(1)

    private fun startCheckAllBookSources(
        parts: List<BookSourcePart>,
        minutes: Int
    ) {
        allSourceCheckPreparing = false
        allSourceCheckInProgress = true
        checkSingleSourceUrl = null
        allSourceCheckEstimateMinutes = minutes
        checkProgressDone = 0
        checkProgressTotal = parts.size
        checkProgressFailed = 0
        showCheckProgress(0, parts.size, 0)
        try {
            CheckSource.start(context, parts)
        } catch (e: Exception) {
            allSourceCheckInProgress = false
            hideCheckProgress()
            AppLog.put("检验全部书源失败", e)
            context.toastOnUi(
                context.getString(R.string.dual_fetch_failed, e.localizedMessage ?: "")
            )
        }
    }

    /** 由宿主在 CheckSourceService 结束后调用；只有本轮检验全部书源才处理结果。 */
    fun onCheckSourceFinished() {
        if (!allSourceCheckInProgress) return
        val singleUrl = checkSingleSourceUrl
        checkSingleSourceUrl = null
        allSourceCheckInProgress = false
        hideCheckProgress()
        if (singleUrl != null) {
            if (page == Page.SOURCES) renderSources(preservePosition = true)
            loadIo({
                appDb.bookSourceDao.getBookSource(singleUrl)
            }, { source ->
                if (source == null) {
                    context.toastOnUi(R.string.dual_check_sources_pass)
                } else if (source.getInvalidGroupNames().isNotBlank() ||
                    source.bookSourceComment?.startsWith("// Error: ") == true
                ) {
                    showInvalidSourceChooser(listOf(source))
                } else {
                    context.toastOnUi(R.string.dual_check_sources_pass)
                }
            }, {
                context.toastOnUi(
                    context.getString(R.string.dual_fetch_failed, it.localizedMessage ?: "")
                )
            })
            return
        }
        if (page == Page.SOURCES) renderSources(preservePosition = true)
        loadIo({
            appDb.bookSourceDao.all.filter { source ->
                source.getInvalidGroupNames().isNotBlank() ||
                    source.bookSourceComment?.startsWith("// Error: ") == true
            }
        }, { invalidSources ->
            if (invalidSources.isEmpty()) {
                context.toastOnUi(R.string.dual_check_sources_pass)
            } else {
                showInvalidSourceChooser(invalidSources)
            }
        }, {
            context.toastOnUi(
                context.getString(R.string.dual_fetch_failed, it.localizedMessage ?: "")
            )
        })
    }

    fun onCheckSourceProgress(done: Int, total: Int, failed: Int) {
        if (!allSourceCheckInProgress) return
        if (total > 0) checkProgressTotal = total
        checkProgressDone = done.coerceIn(0, checkProgressTotal.coerceAtLeast(0))
        checkProgressFailed = failed.coerceAtLeast(0)
        if (page == Page.SOURCES) {
            showCheckProgress(checkProgressDone, checkProgressTotal, checkProgressFailed)
        }
    }

    private fun showCheckProgress(done: Int, total: Int, failed: Int) {
        val binding = listPageBinding
        val ratio = if (total > 0) done.toFloat() / total else 0f
        binding.llPageProgress.visibility = View.VISIBLE
        val percent = (ratio * 100).toInt().coerceIn(0, 100)
        binding.tvPageProgressCount.text = context.getString(
            R.string.dual_check_sources_progress_count,
            done,
            total,
            percent
        )
        binding.pbPageProgress.max = 100
        binding.pbPageProgress.progress = percent
        binding.tvPageProgressFailed.text = context.getString(
            R.string.dual_check_sources_failed_count,
            failed
        )
        binding.tvPageProgressRemain.text = if (done >= total && total > 0) {
            context.getString(R.string.dual_check_sources_finishing)
        } else {
            val minutes = kotlin.math.ceil(
                (allSourceCheckEstimateMinutes * (1f - ratio)).toDouble()
            ).toInt().coerceAtLeast(1)
            context.getString(R.string.dual_check_sources_remaining, minutes)
        }
    }

    private fun hideCheckProgress() {
        listPageBinding.llPageProgress.visibility = View.GONE
    }

    private fun showInvalidSourceChooser(invalidSources: List<BookSource>) {
        requestChooser(
            title = context.getString(R.string.dual_check_sources_failed_title),
            summary = context.getString(
                R.string.dual_check_sources_failed_summary,
                invalidSources.size
            ),
            rows = listOf(
                DualRowItem(
                    id = "noop",
                    title = context.getString(R.string.dual_check_sources_noop),
                    iconRes = R.drawable.ic_baseline_close,
                    color = 0xFF5C6274.toInt()
                ),
                DualRowItem(
                    id = "disable",
                    title = context.getString(R.string.dual_check_sources_disable),
                    iconRes = R.drawable.ic_visibility_off,
                    color = 0xFFC77A1A.toInt()
                ),
                DualRowItem(
                    id = "delete",
                    title = context.getString(R.string.dual_check_sources_delete),
                    iconRes = R.drawable.ic_outline_delete,
                    color = 0xFFE07B39.toInt()
                )
            )
        ) { id ->
            when (id) {
                "disable" -> disableInvalidBookSources(invalidSources)
                "delete" -> deleteInvalidBookSources(invalidSources)
            }
        }
    }

    private fun disableInvalidBookSources(invalidSources: List<BookSource>) {
        loadIo({
            appDb.runInTransaction {
                invalidSources.forEach { source ->
                    appDb.bookSourceDao.update(source.copy(enabled = false))
                }
            }
        }, {
            context.toastOnUi(
                context.getString(
                    R.string.dual_check_sources_disabled,
                    invalidSources.size
                )
            )
            renderSources(preservePosition = true)
        }, {
            context.toastOnUi(
                context.getString(R.string.dual_fetch_failed, it.localizedMessage ?: "")
            )
        })
    }

    private fun deleteInvalidBookSources(invalidSources: List<BookSource>) {
        loadIo({
            SourceHelp.deleteBookSources(invalidSources)
        }, {
            context.toastOnUi(
                context.getString(
                    R.string.dual_check_sources_deleted,
                    invalidSources.size
                )
            )
            renderSources(preservePosition = true)
        }, {
            context.toastOnUi(
                context.getString(R.string.dual_fetch_failed, it.localizedMessage ?: "")
            )
        })
    }

    private fun editBookSourcePart(part: BookSourcePart) {
        loadIo({
            appDb.bookSourceDao.getBookSource(part.bookSourceUrl)
        }, { full ->
            if (full != null) {
                openEditor(EditorMode.BOOK_SOURCE, full, true)
            }
        })
    }

    // ---- 本地导入 ----

    private fun renderImport() {
        configureListPage(
            title = context.getString(R.string.dual_hub_import_title),
            actionText = context.getString(R.string.dual_import_scan),
            action = { host.onShelfPickImportFiles() },
            summary = if (importFiles.isEmpty()) {
                context.getString(R.string.dual_import_empty_hint)
            } else {
                context.getString(R.string.dual_files_picked, importFiles.size)
            },
            primaryText = context.getString(
                R.string.dual_import_selected_count,
                importChecked.size
            ),
            primaryAction = { importSelectedFiles() }
        )
        val rows = importFiles.map { file ->
            DualRowItem(
                id = file.uri.toString(),
                title = file.name,
                subtitle = formatBytes(file.size),
                iconRes = R.drawable.ic_book_has,
                color = 0xFFC77A1A.toInt(),
                trail = Trail.SWITCH,
                checked = file.uri in importChecked,
                payload = file
            )
        }
        setListRows(rows, context.getString(R.string.dual_import_empty_hint))
    }

    fun onImportFilesPicked(uris: List<Uri>) {
        if (uris.isEmpty()) return
        loadIo({
            uris.map { uri ->
                val doc = runCatching { FileDoc.fromUri(uri, false) }.getOrNull()
                PendingImportFile(uri, doc?.name ?: uri.lastPathSegment ?: "file", doc?.size ?: 0L)
            }
        }, { files ->
            importFiles = files
            importChecked.clear()
            importChecked.addAll(files.map { it.uri })
            if (page != Page.IMPORT) {
                navigate(Page.IMPORT)
            } else {
                renderImport()
            }
        })
    }

    private fun toggleImportFile(item: DualRowItem, checked: Boolean) {
        val file = item.payload as? PendingImportFile ?: return
        if (checked) importChecked.add(file.uri) else importChecked.remove(file.uri)
        renderImport()
    }

    private fun importSelectedFiles() {
        if (importChecked.isEmpty()) {
            context.toastOnUi(R.string.dual_import_books_empty)
            return
        }
        val uris = importChecked.toList()
        runIo({
            LocalBook.importFiles(uris)
        }, {
            context.toastOnUi(R.string.dual_import_done)
            importFiles = emptyList()
            importChecked.clear()
            host.onShelfShowModuleContext("import")
            openRoot(Page.SHELF)
        }, {
            context.toastOnUi(context.getString(
                R.string.dual_import_failed,
                it.localizedMessage ?: ""
            ))
        })
    }

    // ---- 替换净化 ----

    private fun renderReplace() {
        configureListPage(
            title = context.getString(R.string.dual_hub_replace_title),
            actionText = context.getString(R.string.dual_new_rule),
            action = { openEditor(EditorMode.REPLACE_RULE, null, false) }
        )
        setListRows(emptyList(), context.getString(R.string.dual_loading))
        loadIo({
            appDb.replaceRuleDao.all
        }, { rules ->
            val rows = rules.map { rule ->
                DualRowItem(
                    id = rule.id.toString(),
                    title = rule.name.ifBlank { context.getString(R.string.dual_new_rule) },
                    subtitle = rule.pattern,
                    iconRes = R.drawable.ic_cfg_replace,
                    color = 0xFF1F9478.toInt(),
                    trail = Trail.SWITCH,
                    checked = rule.isEnabled,
                    editable = true,
                    payload = rule
                )
            }
            setListRows(rows, context.getString(R.string.dual_no_rules))
            listPageBinding.tvPageSummary.text = context.getString(
                R.string.dual_replace_count_format,
                rules.count { it.isEnabled },
                rules.size
            )
            listPageBinding.tvPageSummary.visibility = View.VISIBLE
        }, {
            setListRows(emptyList(), context.getString(R.string.dual_no_rules))
        })
    }

    private fun toggleReplaceRule(item: DualRowItem, enabled: Boolean) {
        val rule = item.payload as? ReplaceRule ?: return
        runIo({
            val updated = rule.copy(isEnabled = enabled)
            appDb.replaceRuleDao.update(updated)
        }, {
            renderReplace()
            host.onShelfShowModuleContext("replace")
        })
    }

    // ---- 备份恢复 ----

    private fun renderBackup() {
        configureListPage(
            title = context.getString(R.string.dual_hub_backup_title),
            actionText = context.getString(R.string.dual_restore_backup),
            action = { restoreFromBackup() },
            primaryText = context.getString(R.string.dual_backup_now),
            primaryAction = { backupNow() }
        )
        loadIo({
            val configured = !context.getPrefString(PreferKey.webDavAccount).isNullOrBlank() &&
                !context.getPrefString(PreferKey.webDavPassword).isNullOrBlank()
            Triple(
                AppWebDav.isOk,
                configured,
                LocalConfig.lastBackup
            ) to runCatching { AppWebDav.getBackupNames().size }.getOrDefault(0)
        }, { (status, backups) ->
            val (webDavOk, configured, lastBackup) = status
            val rows = mutableListOf(
                DualRowItem(
                    id = "webdav",
                    title = context.getString(R.string.dual_backup_webdav),
                    subtitle = context.getString(
                        when {
                            webDavOk -> R.string.dual_backup_webdav_ok
                            configured -> R.string.dual_webdav_status_configured
                            else -> R.string.dual_backup_webdav_none
                        }
                    ),
                    iconRes = R.drawable.ic_cfg_backup,
                    color = 0xFF3F7EE8.toInt(),
                    trail = Trail.NONE
                ),
                DualRowItem(
                    id = "last",
                    title = context.getString(R.string.dual_backup_last),
                    subtitle = if (lastBackup > 0) {
                        formatRelativeTime(lastBackup)
                    } else {
                        context.getString(R.string.dual_backup_never)
                    },
                    iconRes = R.drawable.ic_history,
                    color = 0xFF3F7EE8.toInt(),
                    trail = Trail.NONE
                )
            )
            if (webDavOk) {
                rows.add(
                    DualRowItem(
                        id = "backup_count",
                        title = context.getString(R.string.dual_restore_backup),
                        subtitle = context.getString(R.string.dual_backup_count_format, backups),
                        iconRes = R.drawable.ic_download,
                        color = 0xFF3F7EE8.toInt(),
                        trail = Trail.NONE
                    )
                )
            }
            setListRows(rows, context.getString(R.string.dual_backup_webdav_none))
        })
    }

    private fun backupNow() {
        context.toastOnUi(R.string.dual_backup_started)
        runIo({
            Backup.backupLocked(context, null)
        }, {
            context.toastOnUi(R.string.dual_backup_done)
            renderBackup()
            host.onShelfShowModuleContext("backup")
        }, {
            context.toastOnUi(context.getString(
                R.string.dual_backup_failed,
                it.localizedMessage ?: ""
            ))
        })
    }

    private fun restoreFromBackup() {
        loadIo({
            AppWebDav.getBackupNames()
        }, { names ->
            if (names.isEmpty()) {
                context.toastOnUi(R.string.dual_restore_empty)
                return@loadIo
            }
            requestChooser(
                title = context.getString(R.string.dual_restore_backup),
                rows = names.map { name ->
                    DualRowItem(
                        id = name,
                        title = name,
                        iconRes = R.drawable.ic_cfg_backup,
                        color = 0xFF3F7EE8.toInt()
                    )
                }
            ) { name ->
                requestChooser(
                    title = context.getString(R.string.dual_restore_backup),
                    summary = context.getString(R.string.dual_restore_confirm, name),
                    rows = listOf(
                        DualRowItem(
                            id = "yes",
                            title = context.getString(R.string.yes),
                            iconRes = R.drawable.ic_check,
                            color = 0xFF3F7EE8.toInt()
                        ),
                        DualRowItem(
                            id = "no",
                            title = context.getString(R.string.no),
                            iconRes = R.drawable.ic_baseline_close,
                            color = 0xFF5C6274.toInt()
                        )
                    )
                ) { choice ->
                    if (choice != "yes") {
                        goBack()
                        return@requestChooser
                    }
                    runIo({
                        AppWebDav.restoreWebDav(name)
                    }, {
                        context.toastOnUi(R.string.dual_restore_done)
                        host.onShelfRecreate()
                    }, {
                        context.toastOnUi(context.getString(
                            R.string.dual_restore_failed,
                            it.localizedMessage ?: ""
                        ))
                    })
                }
            }
        }, {
            context.toastOnUi(context.getString(
                R.string.dual_restore_failed,
                it.localizedMessage ?: ""
            ))
        })
    }

    // ---- 朗读与 TTS ----

    private fun renderTts() {
        updatingTts = true
        ttsBinding.sbTtsManageSpeed.progress = AppConfig.ttsSpeechRate.coerceIn(0, 45)
        ttsBinding.tvTtsManageSpeed.text = formatSpeed(AppConfig.ttsSpeechRate)
        updatingTts = false
        loadIo({
            appDb.httpTTSDao.all
        }, { voices ->
            val currentEngine = AppConfig.ttsEngine
            val rows = mutableListOf(
                DualRowItem(
                    id = "system",
                    title = context.getString(R.string.dual_tts_system_default),
                    subtitle = if (currentEngine.isNullOrBlank()) {
                        context.getString(R.string.dual_tts_current)
                    } else {
                        context.getString(R.string.dual_tts_engine)
                    },
                    iconRes = R.drawable.ic_read_aloud,
                    color = 0xFFC04F9F.toInt(),
                    trail = Trail.NONE
                )
            )
            voices.forEach { voice ->
                rows.add(
                    DualRowItem(
                        id = voice.id.toString(),
                        title = voice.name.ifBlank { voice.id.toString() },
                        subtitle = if (currentEngine == voice.id.toString()) {
                            context.getString(R.string.dual_tts_current)
                        } else {
                            voice.url
                        },
                        iconRes = R.drawable.ic_read_aloud,
                        color = 0xFFC04F9F.toInt(),
                        trail = Trail.NONE
                    )
                )
            }
            ttsAdapter.submit(rows)
        }, {
            ttsAdapter.submit(
                listOf(
                    DualRowItem(
                        id = "system",
                        title = context.getString(R.string.dual_tts_system_default),
                        subtitle = context.getString(R.string.dual_tts_no_voices),
                        iconRes = R.drawable.ic_read_aloud,
                        color = 0xFFC04F9F.toInt(),
                        trail = Trail.NONE
                    )
                )
            )
        })
    }

    private fun selectTtsEngine(id: String) {
        AppConfig.ttsEngine = if (id == "system") null else id
        context.toastOnUi(R.string.dual_saved)
        renderTts()
        host.onShelfShowModuleContext("tts")
    }

    private fun currentTtsVoice(): String {
        val engine = AppConfig.ttsEngine
        if (engine.isNullOrBlank()) return context.getString(R.string.dual_tts_system_default)
        val id = engine.toLongOrNull()
        if (id != null) {
            val name = appDb.httpTTSDao.getName(id)
            if (!name.isNullOrBlank()) return name
        }
        return context.getString(R.string.dual_tts_system_default)
    }

    // ---- 存储与缓存 ----

    private fun renderStorage() {
        configureListPage(
            title = context.getString(R.string.dual_hub_storage_title),
            primaryText = context.getString(R.string.dual_storage_clear),
            primaryAction = { confirmClearCache() }
        )
        loadIo({
            val cache = dirSize(context.cacheDir)
            val db = runCatching {
                File(appDb.openHelper.writableDatabase.path ?: "").length()
            }.getOrDefault(0L)
            val bookBytes = localBooksSize()
            Triple(cache, db, bookBytes)
        }, { (cache, db, bookBytes) ->
            val rows = listOf(
                DualRowItem(
                    id = "cache",
                    title = context.getString(R.string.dual_storage_cache),
                    subtitle = formatBytes(cache),
                    iconRes = R.drawable.ic_storage_black_24dp,
                    color = 0xFFE07B39.toInt(),
                    trail = Trail.NONE
                ),
                DualRowItem(
                    id = "books",
                    title = context.getString(R.string.dual_storage_books),
                    subtitle = formatBytes(bookBytes),
                    iconRes = R.drawable.ic_book_has,
                    color = 0xFF5B5BFF.toInt(),
                    trail = Trail.NONE
                ),
                DualRowItem(
                    id = "database",
                    title = context.getString(R.string.dual_storage_database),
                    subtitle = formatBytes(db),
                    iconRes = R.drawable.ic_cfg_other,
                    color = 0xFF1F9478.toInt(),
                    trail = Trail.NONE
                )
            )
            setListRows(rows, context.getString(R.string.dual_loading))
            listPageBinding.tvPageSummary.text = context.getString(
                R.string.dual_storage_sub_format,
                formatBytes(cache),
                formatBytes(cache + db + bookBytes)
            )
            listPageBinding.tvPageSummary.visibility = View.VISIBLE
        })
    }

    private fun confirmClearCache() {
        requestChooser(
            title = context.getString(R.string.dual_clear_cache_confirm),
            summary = context.getString(R.string.dual_clear_cache_confirm_msg),
            rows = listOf(
                DualRowItem(
                    id = "yes",
                    title = context.getString(R.string.yes),
                    iconRes = R.drawable.ic_check,
                    color = 0xFFE07B39.toInt()
                ),
                DualRowItem(
                    id = "no",
                    title = context.getString(R.string.no),
                    iconRes = R.drawable.ic_baseline_close,
                    color = 0xFF5C6274.toInt()
                )
            )
        ) { choice ->
            if (choice != "yes") {
                goBack()
                return@requestChooser
            }
            runIo({
                BookHelp.clearCache()
                FileUtils.delete(context.cacheDir.absolutePath)
            }, {
                context.toastOnUi(R.string.dual_cache_cleared)
                goBack()
                renderStorage()
                host.onShelfShowModuleContext("storage")
            })
        }
    }

    // ---- 发现 ----

    private fun renderDiscover() {
        if (discoverUseCachedData && discoverSources.isNotEmpty()) {
            discoverUseCachedData = false
            syncDiscoverSources()
            restoreDiscoverScrollState()
            return
        }
        discoverUseCachedData = false
        loadIo({
            appDb.bookSourceDao.flowExplore().first()
        }, { parts ->
            val orderedParts = DualAlphaIndex.sortForIndex(
                items = parts,
                isPinned = { it.customOrder < 0 },
                orderOf = { it.customOrder },
                nameOf = { it.bookSourceName }
            )
            discoverSources = orderedParts
            if (orderedParts.isEmpty()) {
                discoverSourceIndex = 0
                discoverSelectedUrl = null
            } else {
                val selectedIndex = orderedParts.indexOfFirst {
                    it.bookSourceUrl == discoverSelectedUrl
                }.let { if (it >= 0) it else 0 }
                discoverSourceIndex = selectedIndex
                discoverSelectedUrl = orderedParts[selectedIndex].bookSourceUrl
            }
            if (discoverExpandedUrl != null &&
                orderedParts.none { it.bookSourceUrl == discoverExpandedUrl }
            ) {
                discoverExpandedUrl = null
                discoverExpandedPart = null
                discoverExpandedSource = null
                discoverExpandedKinds = emptyList()
                discoverFocusIsKinds = false
            }
            syncDiscoverSources()
        }, {
            discoverSources = emptyList()
            discoverSourceIndex = 0
            discoverKindIndex = 0
            discoverFocusIsKinds = false
            syncDiscoverSources()
        })
    }

    private fun syncDiscoverSources() {
        val page = discoverPageBinding
        if (discoverResetKindsSelection) {
            discoverKindIndex = 0
            discoverResetKindsSelection = false
        }
        if (discoverSources.isEmpty()) {
            discoverSourceIndex = 0
            discoverKindIndex = 0
            discoverFocusIsKinds = false
        } else {
            discoverSourceIndex = discoverSourceIndex.coerceIn(0, discoverSources.lastIndex)
            if (discoverFocusIsKinds) {
                if (discoverExpandedUrl == null || discoverExpandedKinds.isEmpty()) {
                    discoverFocusIsKinds = false
                    discoverKindIndex = 0
                } else {
                    discoverKindIndex = discoverKindIndex.coerceIn(
                        0, discoverExpandedKinds.lastIndex
                    )
                }
            }
        }

        val expandedUrl = discoverExpandedUrl
        val loadingUrl = discoverLoadingUrl
        val rows = mutableListOf<DualDiscoverAdapter.Row>()
        discoverSources.forEachIndexed { index, part ->
            val expanded = part.bookSourceUrl == expandedUrl
            val loading = part.bookSourceUrl == loadingUrl
            val subtitle = part.bookSourceGroup?.takeIf { it.isNotBlank() }.orEmpty()
            rows.add(
                DualDiscoverAdapter.Row.Source(
                    sourceIndex = index,
                    title = part.bookSourceName,
                    subtitle = subtitle,
                    expanded = expanded,
                    loading = loading,
                    pinned = part.customOrder < 0,
                    letter = DualAlphaIndex.initial(part.bookSourceName),
                    invalid = SourceSearchTypes.isInvalid(part)
                )
            )
            when {
                loading -> rows.add(
                    DualDiscoverAdapter.Row.Kinds(
                        listOf(context.getString(R.string.dual_loading)),
                        selectable = false
                    )
                )

                expanded && discoverExpandedKinds.isNotEmpty() -> rows.add(
                    DualDiscoverAdapter.Row.Kinds(discoverExpandedKinds.map { it.title })
                )

                expanded -> rows.add(
                    DualDiscoverAdapter.Row.Kinds(
                        listOf(context.getString(R.string.dual_explore_no_books)),
                        selectable = false
                    )
                )
            }
        }
        val selectedSource = if (discoverFocusIsKinds || headerFocus >= 0) -1 else discoverSourceIndex
        val selectedKind = if (discoverFocusIsKinds) discoverKindIndex else -1
        discoverAdapter.submit(rows, selectedSource, selectedKind)
        discoverLetterTargets = buildMap {
            discoverSources.forEachIndexed { index, part ->
                val letter = DualAlphaIndex.initial(part.bookSourceName)
                if (letter !in this) put(letter, index)
            }
        }
        val showIndex = discoverSources.size > 20
        page.alphaIndex.visibility = if (showIndex) View.VISIBLE else View.GONE
        if (showIndex) {
            val firstLetter = discoverSources.firstOrNull()
                ?.let { DualAlphaIndex.initial(it.bookSourceName) } ?: "A"
            page.alphaIndex.setActiveLetter(firstLetter)
        } else {
            page.alphaIndex.setActiveLetter(null)
        }
        page.tvDiscoverCount.text = context.getString(
            R.string.dual_discover_count_format, discoverSources.size
        )
        page.tvDiscoverCount.visibility =
            if (discoverSources.isEmpty()) View.GONE else View.VISIBLE
        page.tvDiscoverSourcesEmpty.text = context.getString(R.string.dual_no_discover_sources)
        page.tvDiscoverSourcesEmpty.visibility =
            if (discoverSources.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun activateDiscoverSource(index: Int) {
        val part = discoverSources.getOrNull(index) ?: return
        discoverFocusIsKinds = false
        discoverSourceIndex = index
        discoverSelectedUrl = part.bookSourceUrl
        toggleDiscoverSource(part)
    }

    private fun activateDiscoverKind(index: Int) {
        val source = discoverExpandedSource ?: return
        val kind = discoverExpandedKinds.getOrNull(index) ?: return
        openExploreKind(source, kind)
    }

    private fun focusDiscoverSource(index: Int, reveal: Boolean = true) {
        if (discoverSources.isEmpty()) return
        val next = index.coerceIn(0, discoverSources.lastIndex)
        discoverFocusIsKinds = false
        discoverSourceIndex = next
        discoverSelectedUrl = discoverSources[next].bookSourceUrl
        discoverAdapter.setSelection(next, -1)
        discoverPageBinding.alphaIndex.setActiveLetter(
            DualAlphaIndex.initial(discoverSources[next].bookSourceName)
        )
        if (reveal) {
            val position = discoverAdapter.sourceRowPosition(next)
            if (position >= 0) {
                discoverPageBinding.rvDiscoverSources.scrollToPosition(position)
            }
        }
    }

    private fun focusDiscoverSources() {
        if (discoverSources.isEmpty()) return
        val index = discoverSources.indexOfFirst {
            it.bookSourceUrl == discoverSelectedUrl
        }.let { if (it >= 0) it else discoverSourceIndex }
        focusDiscoverSource(index)
    }

    private fun selectDiscoverKind(index: Int) {
        val count = discoverExpandedKinds.size
        if (count == 0) return
        val next = index.coerceIn(0, count - 1)
        discoverFocusIsKinds = true
        discoverKindIndex = next
        discoverExpandedUrl?.let { url ->
            discoverSelectedUrl = url
            val sourceIndex = discoverSources.indexOfFirst { it.bookSourceUrl == url }
            if (sourceIndex >= 0) discoverSourceIndex = sourceIndex
        }
        discoverAdapter.setSelection(-1, next)
        revealDiscoverKind(next)
    }

    private fun revealDiscoverKind(index: Int) {
        val rv = discoverPageBinding.rvDiscoverSources
        rv.post {
            val kindsPosition = discoverAdapter.kindsRowPosition()
            if (kindsPosition < 0) return@post
            if (rv.findViewHolderForAdapterPosition(kindsPosition) == null) {
                rv.scrollToPosition(kindsPosition)
                rv.post { revealDiscoverKind(index) }
                return@post
            }
            val tag = discoverAdapter.tagViewAt(index) ?: return@post
            val rect = Rect()
            tag.getDrawingRect(rect)
            rv.offsetDescendantRectToMyCoords(tag, rect)
            val margin = (12f * resources.displayMetrics.density).toInt()
            when {
                rect.top < margin -> rv.smoothScrollBy(0, rect.top - margin)
                rect.bottom > rv.height - margin ->
                    rv.smoothScrollBy(0, rect.bottom - rv.height + margin)
            }
        }
    }

    private fun focusExpandedDiscoverSource() {
        val index = discoverSources.indexOfFirst {
            it.bookSourceUrl == discoverExpandedUrl
        }
        if (index >= 0) focusDiscoverSource(index)
    }

    private fun moveDiscoverSourceFocus(code: Int) {
        if (discoverSources.isEmpty()) return
        val expandedIndex = discoverSources.indexOfFirst {
            it.bookSourceUrl == discoverExpandedUrl
        }
        val hasExpandedKinds = expandedIndex >= 0 && discoverExpandedKinds.isNotEmpty()
        when (code) {
            KeyEvent.KEYCODE_DPAD_UP -> {
                if (hasExpandedKinds && discoverSourceIndex == expandedIndex + 1) {
                    selectDiscoverKind(discoverExpandedKinds.lastIndex)
                } else {
                    focusDiscoverSource(discoverSourceIndex - 1)
                }
            }

            KeyEvent.KEYCODE_DPAD_DOWN -> {
                if (hasExpandedKinds && discoverSourceIndex == expandedIndex) {
                    selectDiscoverKind(0)
                } else {
                    focusDiscoverSource(discoverSourceIndex + 1)
                }
            }

            KeyEvent.KEYCODE_DPAD_LEFT ->
                focusDiscoverSource(discoverSourceIndex - 1)

            KeyEvent.KEYCODE_DPAD_RIGHT ->
                focusDiscoverSource(discoverSourceIndex + 1)
        }
    }

    /**
     * 分类标签是流式换行布局，按标签实际位置做二维方向移动：
     * 上下按行移动，左右在同一行移动；边界再回到书源/下一个书源。
     */
    private fun moveDiscoverKindFocus(code: Int) {
        val count = discoverExpandedKinds.size
        if (count == 0) {
            focusDiscoverSources()
            return
        }
        val currentView = discoverAdapter.tagViewAt(discoverKindIndex)
        if (currentView == null) {
            when (code) {
                KeyEvent.KEYCODE_DPAD_UP -> {
                    if (discoverKindIndex == 0) {
                        focusExpandedDiscoverSource()
                    } else {
                        selectDiscoverKind(discoverKindIndex - 1)
                    }
                }

                KeyEvent.KEYCODE_DPAD_DOWN -> {
                    if (discoverKindIndex + 1 < count) {
                        selectDiscoverKind(discoverKindIndex + 1)
                    } else {
                        focusDiscoverSourceAfterExpanded()
                    }
                }

                KeyEvent.KEYCODE_DPAD_LEFT -> {
                    if (discoverKindIndex > 0) selectDiscoverKind(discoverKindIndex - 1)
                }

                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    if (discoverKindIndex + 1 < count) {
                        selectDiscoverKind(discoverKindIndex + 1)
                    }
                }
            }
            return
        }

        val centerX = currentView.left + currentView.width / 2f
        val centerY = currentView.top + currentView.height / 2f
        val rowTolerance = (currentView.height / 2f).coerceAtLeast(1f)
        val candidates = (0 until count).mapNotNull { index ->
            if (index == discoverKindIndex) return@mapNotNull null
            val view = discoverAdapter.tagViewAt(index) ?: return@mapNotNull null
            Triple(
                index,
                view.left + view.width / 2f,
                view.top + view.height / 2f
            )
        }

        val target = when (code) {
            KeyEvent.KEYCODE_DPAD_LEFT -> candidates
                .filter {
                    it.second < centerX - 1f &&
                        kotlin.math.abs(it.third - centerY) <= rowTolerance
                }
                .minWithOrNull(
                    compareBy<Triple<Int, Float, Float>>(
                        { kotlin.math.abs(it.second - centerX) },
                        { kotlin.math.abs(it.third - centerY) }
                    )
                )?.first

            KeyEvent.KEYCODE_DPAD_RIGHT -> candidates
                .filter {
                    it.second > centerX + 1f &&
                        kotlin.math.abs(it.third - centerY) <= rowTolerance
                }
                .minWithOrNull(
                    compareBy<Triple<Int, Float, Float>>(
                        { kotlin.math.abs(it.second - centerX) },
                        { kotlin.math.abs(it.third - centerY) }
                    )
                )?.first

            KeyEvent.KEYCODE_DPAD_UP -> {
                val above = candidates.filter { it.third < centerY - 1f }
                if (above.isEmpty()) {
                    null
                } else {
                    val nearestRowY = above.maxOf { it.third }
                    above
                        .filter { kotlin.math.abs(it.third - nearestRowY) <= rowTolerance }
                        .minByOrNull { kotlin.math.abs(it.second - centerX) }
                        ?.first
                }
            }

            KeyEvent.KEYCODE_DPAD_DOWN -> {
                val below = candidates.filter { it.third > centerY + 1f }
                if (below.isEmpty()) {
                    null
                } else {
                    val nearestRowY = below.minOf { it.third }
                    below
                        .filter { kotlin.math.abs(it.third - nearestRowY) <= rowTolerance }
                        .minByOrNull { kotlin.math.abs(it.second - centerX) }
                        ?.first
                }
            }

            else -> null
        }

        if (target != null) {
            selectDiscoverKind(target)
            return
        }
        when (code) {
            KeyEvent.KEYCODE_DPAD_UP -> focusExpandedDiscoverSource()
            KeyEvent.KEYCODE_DPAD_DOWN -> focusDiscoverSourceAfterExpanded()
        }
    }

    private fun focusDiscoverSourceAfterExpanded() {
        val expandedIndex = discoverSources.indexOfFirst {
            it.bookSourceUrl == discoverExpandedUrl
        }
        if (expandedIndex >= 0 && expandedIndex + 1 < discoverSources.size) {
            focusDiscoverSource(expandedIndex + 1)
        }
    }

    private fun openDiscoverMenuForCurrent() {
        val part = if (discoverFocusIsKinds) {
            discoverExpandedPart
        } else {
            discoverSources.getOrNull(discoverSourceIndex)
        }
        part?.let(::openDiscoverSourceMenu)
    }

    private fun handleDiscoverKey(code: Int, event: KeyEvent): Boolean {
        if (headerFocus >= 0) return handleHeaderFocusKey(code, event)
        if (code == KeyEvent.KEYCODE_DPAD_UP &&
            (discoverSources.isEmpty() || (!discoverFocusIsKinds && discoverSourceIndex <= 0))
        ) {
            setHeaderFocus(0)
            return true
        }
        if (discoverSources.isEmpty()) return true
        when (code) {
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                if (discoverFocusIsKinds) {
                    moveDiscoverKindFocus(code)
                } else {
                    moveDiscoverSourceFocus(code)
                }
                return true
            }
        }
        if (DualKeyBindings.matches(context, DualKeyBindings.CONFIRM, code)) {
            if (event.repeatCount == 0) {
                if (discoverFocusIsKinds) {
                    activateDiscoverKind(discoverKindIndex)
                } else {
                    activateDiscoverSource(discoverSourceIndex)
                }
            }
            return true
        }
        if (DualKeyBindings.matches(context, DualKeyBindings.DETAIL, code)) {
            if (event.repeatCount == 0) openDiscoverMenuForCurrent()
            return true
        }
        return false
    }

    private fun toggleDiscoverSource(part: BookSourcePart) {
        discoverSelectedUrl = part.bookSourceUrl
        if (discoverLoadingUrl == part.bookSourceUrl) return
        if (discoverExpandedUrl == part.bookSourceUrl) {
            discoverExpandedUrl = null
            discoverExpandedPart = null
            discoverExpandedSource = null
            discoverExpandedKinds = emptyList()
            discoverLoadingUrl = null
            discoverFocusIsKinds = false
            discoverResetKindsSelection = true
            syncDiscoverSources()
            return
        }
        loadDiscoverSourceKinds(part)
    }

    private fun loadDiscoverSourceKinds(part: BookSourcePart) {
        discoverExpandedUrl = null
        discoverExpandedPart = null
        discoverExpandedSource = null
        discoverExpandedKinds = emptyList()
        discoverLoadingUrl = part.bookSourceUrl
        discoverFocusIsKinds = false
        discoverResetKindsSelection = true
        syncDiscoverSources()
        loadIo({
            appDb.bookSourceDao.getBookSource(part.bookSourceUrl)
        }, { full ->
            if (full == null || full.exploreUrl.isNullOrBlank()) {
                discoverLoadingUrl = null
                syncDiscoverSources()
                context.toastOnUi(R.string.dual_explore_no_books)
                return@loadIo
            }
            loadIo({
                full.exploreKinds()
            }, { kinds ->
                discoverLoadingUrl = null
                val usable = usableExploreKinds(kinds)
                val expanded = usable.ifEmpty { listOfNotNull(fallbackExploreKind(full)) }
                if (expanded.isEmpty()) {
                    syncDiscoverSources()
                    context.toastOnUi(R.string.dual_explore_no_books)
                    return@loadIo
                }
                discoverExpandedUrl = part.bookSourceUrl
                discoverExpandedPart = part
                discoverExpandedSource = full
                discoverExpandedKinds = expanded
                discoverResetKindsSelection = true
                syncDiscoverSources()
            }, {
                discoverLoadingUrl = null
                syncDiscoverSources()
                context.toastOnUi(
                    context.getString(R.string.dual_fetch_failed, it.localizedMessage ?: "")
                )
            })
        }, {
            discoverLoadingUrl = null
            syncDiscoverSources()
            context.toastOnUi(
                context.getString(R.string.dual_fetch_failed, it.localizedMessage ?: "")
            )
        })
    }

    private fun usableExploreKinds(kinds: List<ExploreKind>): List<ExploreKind> {
        return kinds.mapNotNull { kind ->
            if (kind.title.startsWith("ERROR:")) return@mapNotNull null
            val url = kind.url?.takeIf { it.isNotBlank() }
                ?: kind.title.takeIf {
                    it.startsWith("http://", true) ||
                        it.startsWith("https://", true) ||
                        it.startsWith("/")
                }
            if (url.isNullOrBlank()) null else kind.copy(url = url)
        }
    }

    private fun fallbackExploreKind(full: BookSource): ExploreKind? {
        val raw = full.exploreUrl?.trim().orEmpty()
        if (raw.isBlank()) return null
        if (raw.startsWith("[") || raw.startsWith("{") ||
            raw.startsWith("<js", true) || raw.startsWith("@js:", true) ||
            raw.startsWith("<", true)
        ) {
            return null
        }
        return ExploreKind(full.bookSourceName, raw)
    }

    private fun openExploreKind(source: BookSource, kind: ExploreKind) {
        val url = kind.url ?: return
        captureDiscoverScrollState()
        exploreSource = source
        exploreUrl = url
        exploreKindTitle = kind.title
        exploreRestoreIndex = -1
        exploreUseCachedData = false
        navigate(Page.EXPLORE_BOOKS)
    }

    private fun setupExploreGrid() = explorePageBinding.run {
        rvExploreGrid.itemAnimator = null
        rvExploreGrid.layoutManager = GridLayoutManager(context, gridSpanCount())
        rvExploreGrid.adapter = exploreAdapter
        btnExploreBack.setOnClickListener { goBack() }
    }

    private fun createTypeChip(code: String): TextView =
        TextView(context).apply {
            text = SourceSearchTypes.label(code)
            textSize = 11f
            gravity = android.view.Gravity.CENTER
            includeFontPadding = false
            setTextColor(ContextCompat.getColorStateList(context, R.color.dual_type_chip_text))
            setBackgroundResource(R.drawable.bg_dual_type_chip)
            setPadding(dp(10), 0, dp(10), 0)
            minHeight = dp(28)
            isClickable = true
            isFocusable = false
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(28)
            ).apply { marginEnd = dp(6) }
        }

    private fun addTypeChips(
        container: LinearLayout,
        order: List<String>,
        onClick: (String) -> Unit
    ): List<TextView> {
        container.removeAllViews()
        return order.map { code ->
            createTypeChip(code).also { chip ->
                chip.setOnClickListener { onClick(code) }
                container.addView(chip)
            }
        }
    }

    private fun setupSearchPage() = searchPageBinding.run {
        rvSearchGrid.itemAnimator = null
        rvSearchGrid.layoutManager = GridLayoutManager(context, gridSpanCount())
        rvSearchGrid.adapter = searchAdapter
        searchTypeChips = addTypeChips(
            llSearchTypeChips,
            SourceSearchTypes.searchOrder
        ) { code -> selectSearchType(code) }
        updateSearchTypeChips()
        updateSearchTypeHint()
        btnSearchResultsBack.setOnClickListener { hideSearchDialog() }
        btnSearchResultsGo.setOnClickListener { submitResultsSearch() }
        etSearchResults.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                searchDialogFocus = 0
                updateSearchDialogFocus()
            }
        }
        btnSearchClear.setOnClickListener {
            etSearchResults.setText("")
            etSearchResults.requestFocus()
            searchDialogFocus = 0
            updateSearchDialogFocus()
            showSoftInput(etSearchResults)
        }
        etSearchResults.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                btnSearchClear.visibility =
                    if (s.isNullOrEmpty()) View.GONE else View.VISIBLE
            }
        })
        etSearchResults.setOnEditorActionListener { _, actionId, event ->
            val enter = event?.keyCode == KeyEvent.KEYCODE_ENTER &&
                event.action == KeyEvent.ACTION_DOWN
            if (enter || actionId == EditorInfo.IME_ACTION_SEARCH ||
                actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_GO
            ) {
                submitResultsSearch()
                true
            } else {
                false
            }
        }
    }

    private fun captureDiscoverScrollState() {
        if (!discoverSetupDone) return
        val layoutManager = discoverPageBinding.rvDiscoverSources.layoutManager
            as? LinearLayoutManager ?: return
        val position = layoutManager.findFirstVisibleItemPosition()
        if (position < 0) return
        discoverCachedFirstVisible = position
        discoverCachedFirstVisibleOffset =
            layoutManager.findViewByPosition(position)?.top ?: 0
    }

    private fun restoreDiscoverScrollState() {
        val rv = discoverPageBinding.rvDiscoverSources
        val position = discoverCachedFirstVisible
        val offset = discoverCachedFirstVisibleOffset
        rv.post {
            (rv.layoutManager as? LinearLayoutManager)
                ?.scrollToPositionWithOffset(position, offset)
        }
    }

    private fun setupDiscoverPage() = discoverPageBinding.run {
        rvDiscoverSources.itemAnimator = null
        rvDiscoverSources.layoutManager = LinearLayoutManager(context)
        rvDiscoverSources.adapter = discoverAdapter
        tvDiscoverTitle.text = context.getString(R.string.dual_hub_discover_title)
        tvDiscoverSubtitle.text = context.getString(R.string.dual_discover_subtitle)
        btnDiscoverManage.setOnClickListener {
            navigate(Page.SOURCES)
        }
        alphaIndex.onLetterSelected = { letter -> jumpToDiscoverLetter(letter) }
        rvDiscoverSources.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)
                if (alphaIndex.visibility != View.VISIBLE) return
                val position = (rvDiscoverSources.layoutManager as? LinearLayoutManager)
                    ?.findFirstVisibleItemPosition() ?: return
                if (position < 0) return
                discoverAdapter.sourceLetterAt(position)?.let {
                    alphaIndex.setActiveLetter(it)
                }
            }
        })
    }

    private fun jumpToDiscoverLetter(rawLetter: String) {
        val letter = DualAlphaIndex.resolve(rawLetter, discoverLetterTargets.keys) ?: return
        val sourceIndex = discoverLetterTargets[letter] ?: return
        discoverPageBinding.alphaIndex.setActiveLetter(letter)
        focusDiscoverSource(sourceIndex)
    }

    private fun renderExploreBooks() {
        val source = exploreSource
        val url = exploreUrl
        if (source == null || url.isNullOrBlank()) {
            exploreUseCachedData = false
            exploreRequest++
            exploreNextPage = null
            exploreLoadingMore = false
            explorePageBinding.tvExploreTitle.text = context.getString(R.string.dual_hub_discover_title)
            explorePageBinding.tvExploreSummary.text = ""
            exploreAdapter.submit(emptyList())
            explorePageBinding.tvExploreEmpty.text = context.getString(R.string.dual_explore_no_books)
            explorePageBinding.tvExploreEmpty.visibility = View.VISIBLE
            explorePageBinding.rvExploreGrid.visibility = View.INVISIBLE
            return
        }
        if (exploreUseCachedData && exploreRestoreBooks.isNotEmpty()) {
            exploreUseCachedData = false
            exploreRequest++
            exploreNextPage = exploreRestoreNextPage
            exploreNextLoadRow = exploreRestoreNextLoadRow
            exploreLoadingMore = false
            val cachedBooks = exploreRestoreBooks
            val cachedSelected = exploreRestoreIndex
                .takeIf { it in cachedBooks.indices } ?: 0
            val cachedFirstVisible = exploreRestoreFirstVisible
                .coerceIn(0, cachedBooks.lastIndex)
            val cachedFirstOffset = exploreRestoreFirstVisibleOffset
            exploreRestoreIndex = -1
            exploreBooks = cachedBooks
            exploreSelectedIndex = cachedSelected
            exploreAdapter.submit(cachedBooks, cachedSelected)
            explorePageBinding.tvExploreTitle.text =
                exploreKindTitle.ifBlank { source.bookSourceName }
            explorePageBinding.tvExploreSummary.text = source.bookSourceName
            explorePageBinding.tvExploreEmpty.text = context.getString(R.string.dual_explore_no_books)
            explorePageBinding.tvExploreEmpty.visibility = View.GONE
            explorePageBinding.rvExploreGrid.visibility = View.VISIBLE
            val rv = explorePageBinding.rvExploreGrid
            rv.post {
                (rv.layoutManager as? LinearLayoutManager)
                    ?.scrollToPositionWithOffset(cachedFirstVisible, cachedFirstOffset)
            }
            updateExplorePreview()
            return
        }
        exploreUseCachedData = false
        exploreRequest++
        val request = exploreRequest
        exploreNextPage = null
        exploreLoadingMore = false
        exploreNextLoadRow = 2
        exploreBooks = emptyList()
        exploreSelectedIndex = 0
        explorePageBinding.tvExploreTitle.text =
            exploreKindTitle.ifBlank { source.bookSourceName }
        explorePageBinding.tvExploreSummary.text = source.bookSourceName
        exploreAdapter.submit(emptyList())
        explorePageBinding.tvExploreEmpty.text = context.getString(R.string.dual_network_loading)
        explorePageBinding.tvExploreEmpty.visibility = View.VISIBLE
        explorePageBinding.rvExploreGrid.visibility = View.INVISIBLE
        loadIo({
            // 预加载两屏四行；如果书源每页 10 条，则取到 30 条，向上凑整。
            val target = maxOf(gridSpanCount() * 4, 24)
            fetchExploreBookPages(source, url, 1, target)
        }, { (list, nextPage) ->
            if (page != Page.EXPLORE_BOOKS || request != exploreRequest) return@loadIo
            exploreNextPage = nextPage
            val restoreIndex = exploreRestoreIndex
            exploreRestoreIndex = -1
            val selectedIndex = if (restoreIndex in list.indices) restoreIndex else 0
            exploreBooks = list
            exploreSelectedIndex = selectedIndex
            exploreAdapter.submit(list, selectedIndex)
            explorePageBinding.tvExploreEmpty.text = context.getString(R.string.dual_explore_no_books)
            explorePageBinding.tvExploreEmpty.visibility =
                if (list.isEmpty()) View.VISIBLE else View.GONE
            explorePageBinding.rvExploreGrid.visibility =
                if (list.isEmpty()) View.INVISIBLE else View.VISIBLE
            if (selectedIndex != 0) {
                selectExploreBook(selectedIndex)
            } else {
                updateExplorePreview()
            }
        }, {
            if (page != Page.EXPLORE_BOOKS || request != exploreRequest) return@loadIo
            exploreLoadingMore = false
            exploreNextPage = null
            exploreBooks = emptyList()
            exploreAdapter.submit(emptyList())
            explorePageBinding.tvExploreEmpty.text =
                context.getString(R.string.dual_fetch_failed, it.localizedMessage ?: "")
            explorePageBinding.tvExploreEmpty.visibility = View.VISIBLE
            explorePageBinding.rvExploreGrid.visibility = View.INVISIBLE
        })
    }

    /**
     * 按目标条数抓取书源分页，不足一页也保留整页结果，避免 10 条/页的书源卡在 10 条。
     * 返回 (新增书籍, 下一页页码)；下一页为 null 表示已经没有更多页。
     */
    private suspend fun fetchExploreBookPages(
        source: BookSource,
        url: String,
        startPage: Int,
        targetCount: Int
    ): Pair<ArrayList<SearchBook>, Int?> {
        val result = ArrayList<SearchBook>()
        var page = startPage
        var nextPage: Int? = startPage
        var fetchedPages = 0
        while (result.size < targetCount && fetchedPages < 12) {
            val pageResults = WebBook.exploreBookAwait(source, url, page)
            if (pageResults.isEmpty()) {
                nextPage = null
                break
            }
            val fresh = pageResults.filter { candidate ->
                result.none { existing ->
                    existing.bookUrl == candidate.bookUrl ||
                        (existing.name == candidate.name && existing.author == candidate.author)
                }
            }
            if (fresh.isEmpty()) {
                nextPage = null
                break
            }
            result.addAll(fresh)
            page++
            fetchedPages++
            nextPage = page
        }
        return result to nextPage
    }

    private fun maybeLoadMoreExploreBooks() {
        if (page != Page.EXPLORE_BOOKS || exploreLoadingMore) return
        val nextPage = exploreNextPage ?: return
        val source = exploreSource ?: return
        val url = exploreUrl ?: return
        if (exploreBooks.isEmpty()) return
        val span = gridSpanCount()
        val row = exploreSelectedIndex.coerceAtLeast(0) / span
        if (row < exploreNextLoadRow) return
        val request = exploreRequest
        val baseBooks = exploreBooks
        val target = maxOf(span * 2, 12)
        exploreLoadingMore = true
        loadIo({
            fetchExploreBookPages(source, url, nextPage, target)
        }, { (added, newNext) ->
            if (page != Page.EXPLORE_BOOKS || request != exploreRequest) return@loadIo
            exploreLoadingMore = false
            exploreNextPage = newNext
            exploreNextLoadRow += 2
            if (added.isNotEmpty()) {
                exploreBooks = baseBooks + added
                exploreSelectedIndex = exploreSelectedIndex.coerceIn(0, exploreBooks.lastIndex)
                // 使用追加插入，不重建整个列表；同时使用加载完成时的当前选中项，
                // 避免加载期间用户已经移动焦点却被旧选中项覆盖。
                exploreAdapter.append(added)
                exploreAdapter.setSelected(exploreSelectedIndex)
                updateExplorePreview()
                maybeLoadMoreExploreBooks()
            }
        }, {
            if (page != Page.EXPLORE_BOOKS || request != exploreRequest) return@loadIo
            exploreLoadingMore = false
        })
    }

    private fun updateExplorePreview() {
        if (page != Page.EXPLORE_BOOKS) return
        val book = exploreBooks.getOrNull(exploreAdapter.selectedIndex())
        host.onShelfShowExploreBookPreview(book)
    }

    fun currentPageName(): String = page.name

    /**
     * 下屏离开发现/书源发现页时保存导航状态。
     * 宿主 Activity 暂停后下屏 Presentation 可能被系统回收，恢复时不能只依赖实例是否还在。
     */
    fun captureNavigationState(): DualShelfNavigationState? {
        val searchState = if (searchDialogShowing) {
            DualShelfSearchState(
                keyword = searchKeyword,
                sourceScope = searchSourceScope,
                typeFilter = searchTypeFilter,
                results = searchResults.toList(),
                selectedIndex = searchSelectedIndex,
                hasMore = searchHasMore,
                dialogFocus = searchDialogFocus
            )
        } else {
            null
        }
        val isRssPage = page == Page.RSS || page == Page.RSS_SORTS ||
            page == Page.RSS_ARTICLES || page == Page.RSS_READ
        if (page != Page.DISCOVER && page != Page.EXPLORE_BOOKS &&
            searchState == null && !isRssPage
        ) {
            return null
        }
        if (page == Page.DISCOVER) {
            captureDiscoverScrollState()
        }
        val exploreLayoutManager = if (exploreSetupDone) {
            explorePageBinding.rvExploreGrid.layoutManager as? LinearLayoutManager
        } else {
            null
        }
        val exploreFirstVisible = exploreLayoutManager
            ?.findFirstVisibleItemPosition()
            ?.takeIf { it >= 0 } ?: 0
        val exploreFirstVisibleOffset = exploreLayoutManager
            ?.findViewByPosition(exploreFirstVisible)?.top ?: 0
        return DualShelfNavigationState(
            pageName = page.name,
            exploreSource = exploreSource,
            exploreUrl = exploreUrl,
            exploreKindTitle = exploreKindTitle,
            exploreSelectedIndex = exploreAdapter.selectedIndex()
                .takeIf { it >= 0 } ?: exploreSelectedIndex,
            discoverSelectedUrl = discoverSelectedUrl,
            discoverExpandedUrl = discoverExpandedUrl,
            discoverExpandedPart = discoverExpandedPart,
            discoverExpandedSource = discoverExpandedSource,
            discoverExpandedKinds = discoverExpandedKinds,
            discoverFocusIsKinds = discoverFocusIsKinds,
            discoverKindIndex = discoverKindIndex,
            searchState = searchState,
            exploreBooks = exploreBooks.toList(),
            exploreNextPage = exploreNextPage,
            exploreNextLoadRow = exploreNextLoadRow,
            exploreFirstVisibleIndex = exploreFirstVisible,
            exploreFirstVisibleOffset = exploreFirstVisibleOffset,
            discoverSources = discoverSources.toList(),
            discoverFirstVisiblePosition = discoverCachedFirstVisible,
            discoverFirstVisibleOffset = discoverCachedFirstVisibleOffset,
            rssPageNames = if (isRssPage) stack.map { it.name } else emptyList(),
            rssSource = if (isRssPage) currentRssSource else null,
            rssSortName = if (isRssPage) currentRssSortName else "",
            rssSortUrl = if (isRssPage) currentRssSortUrl else "",
            rssSortList = if (isRssPage) rssSortList.toList() else emptyList(),
            rssArticles = if (isRssPage) rssArticles.toList() else emptyList(),
            rssArticle = if (isRssPage) currentRssArticle else null,
            rssSortsLoading = if (isRssPage) rssSortsLoading else false
        )
    }

    fun restoreNavigationState(state: DualShelfNavigationState) {
        when (state.pageName) {
            Page.EXPLORE_BOOKS.name -> {
                val source = state.exploreSource
                val url = state.exploreUrl?.takeIf { it.isNotBlank() }
                if (page.name != state.pageName && source != null && url != null) {
                    exploreSource = source
                    exploreUrl = url
                    exploreKindTitle = state.exploreKindTitle
                    exploreRestoreIndex = state.exploreSelectedIndex
                    exploreRestoreBooks = state.exploreBooks
                    exploreRestoreNextPage = state.exploreNextPage
                    exploreRestoreNextLoadRow = state.exploreNextLoadRow
                    exploreRestoreFirstVisible = state.exploreFirstVisibleIndex
                    exploreRestoreFirstVisibleOffset = state.exploreFirstVisibleOffset
                    exploreUseCachedData = state.exploreBooks.isNotEmpty()
                    discoverUseCachedData = state.discoverSources.isNotEmpty()
                    discoverCachedFirstVisible = state.discoverFirstVisiblePosition
                    discoverCachedFirstVisibleOffset = state.discoverFirstVisibleOffset
                    discoverSelectedUrl = state.discoverSelectedUrl
                    discoverExpandedUrl = state.discoverExpandedUrl
                    discoverExpandedPart = state.discoverExpandedPart
                    discoverExpandedSource = state.discoverExpandedSource
                    discoverExpandedKinds = state.discoverExpandedKinds
                    discoverFocusIsKinds = state.discoverFocusIsKinds
                    discoverKindIndex = state.discoverKindIndex
                    discoverSources = state.discoverSources
                    discoverLoadingUrl = null
                    discoverResetKindsSelection = false
                    stack.clear()
                    stack.addLast(Page.DISCOVER)
                    stack.addLast(Page.EXPLORE_BOOKS)
                    selectedTab = Page.DISCOVER
                    renderPage(Page.EXPLORE_BOOKS)
                }
            }
            Page.DISCOVER.name -> {
                if (page.name != state.pageName) {
                    discoverSelectedUrl = state.discoverSelectedUrl
                    discoverExpandedUrl = state.discoverExpandedUrl
                    discoverExpandedPart = state.discoverExpandedPart
                    discoverExpandedSource = state.discoverExpandedSource
                    discoverExpandedKinds = state.discoverExpandedKinds
                    discoverFocusIsKinds = state.discoverFocusIsKinds
                    discoverKindIndex = state.discoverKindIndex
                    discoverLoadingUrl = null
                    discoverResetKindsSelection = false
                    discoverSources = state.discoverSources
                    discoverUseCachedData = state.discoverSources.isNotEmpty()
                    discoverCachedFirstVisible = state.discoverFirstVisiblePosition
                    discoverCachedFirstVisibleOffset = state.discoverFirstVisibleOffset
                    stack.clear()
                    stack.addLast(Page.DISCOVER)
                    selectedTab = Page.DISCOVER
                    renderPage(Page.DISCOVER)
                }
            }
        }
        if (state.rssPageNames.isNotEmpty() && page.name != state.pageName) {
            restoreRssNavigationState(state)
        }
        state.searchState?.let(::restoreSearchState)
    }

    private fun restoreRssNavigationState(state: DualShelfNavigationState) {
        currentRssSource = state.rssSource
        currentRssSortName = state.rssSortName
        currentRssSortUrl = state.rssSortUrl
        rssSortList = state.rssSortList
        rssArticles = state.rssArticles
        currentRssArticle = state.rssArticle
        rssSortsLoading = state.rssSortsLoading
        rssArticlesKey = if (state.rssSource != null && state.rssArticles.isNotEmpty()) {
            "${state.rssSource.sourceUrl}|${state.rssSortName}|${state.rssSortUrl}"
        } else {
            null
        }
        val pages = state.rssPageNames.mapNotNull { name ->
            runCatching { Page.valueOf(name) }.getOrNull()
        }.filter {
            it == Page.RSS || it == Page.RSS_SORTS ||
                it == Page.RSS_ARTICLES || it == Page.RSS_READ
        }
        if (pages.isEmpty()) return
        stack.clear()
        pages.forEach { stack.addLast(it) }
        selectedTab = Page.RSS
        renderPage(pages.last())
    }

    private fun restoreSearchState(state: DualShelfSearchState) {
        stopSearch()
        searchKeyword = state.keyword
        searchSourceScope = state.sourceScope
        searchTypeFilter = state.typeFilter
        searchResults = state.results
        searchSelectedIndex = state.selectedIndex
            .coerceIn(0, maxOf(state.results.lastIndex, 0))
        searchHasMore = state.hasMore
        searchLoading = false
        searchFinished = true
        searchPreviewKey = null
        if (!searchSetupDone) {
            setupSearchPage()
            searchSetupDone = true
        }
        searchDialogShowing = true
        searchDialogFocus = state.dialogFocus
        if (searchSourceScope != null && searchDialogFocus == 1) {
            searchDialogFocus = 0
        }
        if (searchDialogFocus >= 2 && searchResults.isEmpty()) {
            searchDialogFocus = 0
        }
        searchPageBinding.root.visibility = View.VISIBLE
        searchPageBinding.root.bringToFront()
        searchPageBinding.etSearchResults.clearFocus()
        setModalBackdropBlur(true)
        renderSearchResults()
        updateSearchTypeChips()
        updateSearchTypeHint()
        searchPageBinding.rvSearchGrid.scrollToPosition(searchSelectedIndex)
    }

    private fun selectExploreBook(index: Int) {
        if (exploreBooks.isEmpty()) return
        val next = index.coerceIn(0, exploreBooks.lastIndex)
        exploreAdapter.setSelected(next)
        exploreSelectedIndex = next
        explorePageBinding.rvExploreGrid.scrollToPosition(next)
        updateExplorePreview()
        maybeLoadMoreExploreBooks()
    }

    private fun handleExploreGridClick(index: Int) {
        selectExploreBook(index)
        exploreBooks.getOrNull(index)?.let(::openExploreBook)
    }

    private fun openExploreBook(book: SearchBook) {
        val existing = findExploreShelfBook(book)
        if (existing != null) {
            host.onShelfBookActivated(existing)
            return
        }
        loadIo({
            book.toBook().apply {
                // 发现页直接阅读时先作为临时书保存，不自动加入书架；退出阅读时再询问。
                addType(BookType.notShelf)
                if (order == 0) order = appDb.bookDao.minOrder - 1
                save()
            }
        }, { saved ->
            host.onShelfBookActivated(saved, inBookshelf = false)
        })
    }

    private fun addExploreBookToShelf(book: SearchBook) {
        val existing = findExploreShelfBook(book)
        if (existing != null) {
            context.toastOnUi(R.string.dual_added_to_shelf)
            return
        }
        loadIo({
            book.toBook().apply {
                removeType(BookType.notShelf)
                if (order == 0) order = appDb.bookDao.minOrder - 1
                save()
            }
        }, { saved ->
            context.toastOnUi(R.string.dual_added_to_shelf)
            host.onShelfBookUpdated(saved)
            host.onShelfShowExploreBookPreview(book)
        })
    }

    private fun findExploreShelfBook(book: SearchBook): Book? {
        return books.firstOrNull {
            it.bookUrl == book.bookUrl ||
                (it.name == book.name && it.author == book.author)
        }
    }

    private fun handleExploreGridKey(code: Int, event: KeyEvent): Boolean {
        if (exploreBooks.isEmpty()) return true
        val count = exploreAdapter.itemCount()
        val current = exploreAdapter.selectedIndex()
        val span = (explorePageBinding.rvExploreGrid.layoutManager as? GridLayoutManager)?.spanCount ?: 5
        val row = current / span
        val col = current % span
        val next = when (code) {
            KeyEvent.KEYCODE_DPAD_LEFT -> if (col > 0) current - 1 else current
            KeyEvent.KEYCODE_DPAD_RIGHT -> if (col < span - 1 && current + 1 < count) current + 1 else current
            KeyEvent.KEYCODE_DPAD_UP -> if (row > 0) current - span else current
            KeyEvent.KEYCODE_DPAD_DOWN -> if (current + span < count) current + span else current
            else -> current
        }
        if (code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT ||
            code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_DOWN
        ) {
            selectExploreBook(next)
            return true
        }
        if (DualKeyBindings.matches(context, DualKeyBindings.CONFIRM, code)) {
            if (event.repeatCount == 0) {
                exploreBooks.getOrNull(current)?.let(::openExploreBook)
            }
            return true
        }
        if (DualKeyBindings.matches(context, DualKeyBindings.DETAIL, code)) {
            if (event.repeatCount == 0) {
                exploreBooks.getOrNull(current)?.let(::addExploreBookToShelf)
            }
            return true
        }
        return false
    }

    private fun isSearchBookOnShelf(book: SearchBook): Boolean {
        return books.any {
            it.bookUrl == book.bookUrl ||
                (it.name == book.name && it.author == book.author)
        }
    }

    private fun openOrAddSearchBook(book: SearchBook) {
        val existing = books.firstOrNull {
            it.bookUrl == book.bookUrl ||
                (it.name == book.name && it.author == book.author)
        }
        if (existing != null) {
            host.onShelfBookActivated(existing)
            return
        }
        loadIo({
            book.toBook().apply {
                removeType(BookType.notShelf)
                if (order == 0) order = appDb.bookDao.minOrder - 1
                save()
            }
        }, { saved ->
            context.toastOnUi(R.string.dual_added_to_shelf)
            host.onShelfBookUpdated(saved)
            renderExploreBooks()
        })
    }

    // ---- 搜索 ----

    private fun updateSearchTypeChips() {
        val b = searchPageBinding
        b.llSearchTypeRow.visibility =
            if (searchSourceScope == null) View.VISIBLE else View.GONE
        val focusIndex = searchTypeFocusIndex
            .coerceIn(0, SourceSearchTypes.searchOrder.lastIndex)
        searchTypeChips.forEachIndexed { index, chip ->
            val code = SourceSearchTypes.searchOrder.getOrNull(index) ?: return@forEachIndexed
            chip.isSelected = code == searchTypeFilter
            chip.isActivated = searchDialogShowing &&
                searchDialogFocus == 1 && index == focusIndex
        }
    }

    private fun updateSearchTypeHint() {
        val b = searchPageBinding
        b.llSearchTypeRow.visibility =
            if (searchSourceScope == null) View.VISIBLE else View.GONE
        b.tvSearchResultsHint.text = when {
            searchSourceScope != null ->
                "当前只在「${searchSourceScope?.bookSourceName.orEmpty()}」内搜索"
            searchTypeFilter == SourceSearchTypes.ALL ->
                "搜索全部已启用书源；混合源按支持的类型参与"
            else ->
                "只搜索支持${SourceSearchTypes.label(searchTypeFilter)}的书源；混合源也会参与"
        }
    }

    private fun selectSearchType(code: String) {
        if (searchSourceScope != null || code == searchTypeFilter) return
        searchTypeFilter = code
        searchTypeFocusIndex = SourceSearchTypes.searchOrder
            .indexOf(code).coerceAtLeast(0)
        updateSearchTypeChips()
        updateSearchTypeHint()
        val query = searchPageBinding.etSearchResults.text?.toString()?.trim().orEmpty()
        if (query.isNotEmpty()) {
            hideSoftInputFrom(searchPageBinding.etSearchResults)
            startSearch(query, null)
        }
    }

    private fun moveSearchTypeFocus(delta: Int) {
        val count = SourceSearchTypes.searchOrder.size
        val current = searchTypeFocusIndex.coerceIn(0, count - 1)
        searchTypeFocusIndex = (current + delta + count) % count
        updateSearchTypeChips()
    }

    private fun openSearchPage(
        query: String,
        source: BookSourcePart? = null
    ) {
        if (shelfPageBinding.searchRow.visibility == View.VISIBLE) {
            hideSoftInputFrom(shelfPageBinding.etShelfSearch)
            closeSearch()
        }
        stopSearch()
        searchKeyword = query.trim()
        searchSourceScope = source
        if (source != null) {
            searchTypeFilter = SourceSearchTypes.ALL
        }
        searchTypeFocusIndex = SourceSearchTypes.searchOrder
            .indexOf(searchTypeFilter).coerceAtLeast(0)
        searchResults = emptyList()
        searchSelectedIndex = 0
        searchPreviewKey = null
        searchLoading = false
        searchFinished = false
        searchHasMore = false
        if (!searchSetupDone) {
            setupSearchPage()
            searchSetupDone = true
        }
        searchDialogShowing = true
        searchDialogFocus = 0
        searchPageBinding.root.visibility = View.VISIBLE
        searchPageBinding.root.bringToFront()
        searchPageBinding.etSearchResults.clearFocus()
        setModalBackdropBlur(true)
        renderSearchResults()
        updateSearchTypeChips()
        updateSearchTypeHint()
        updateSearchDialogFocus()
        if (searchKeyword.isNotEmpty()) {
            startSearch(searchKeyword, source)
        }
    }

    private fun startSearch(query: String, source: BookSourcePart?) {
        stopSearch()
        val generation = searchGeneration
        searchKeyword = query.trim()
        searchSourceScope = source
        searchLoading = true
        searchFinished = false
        searchHasMore = false
        searchResults = emptyList()
        searchSelectedIndex = 0
        searchPreviewKey = null
        renderSearchResults()
        val scope = if (source == null) SearchScope("") else SearchScope(source)
        val model = SearchModel(host.lifecycleScope, object : SearchModel.CallBack {
            override fun getSearchScope(): SearchScope = scope

            override fun getSearchTypeFilter(): String? =
                if (searchSourceScope == null) searchTypeFilter else null

            override fun onSearchStart() {
                postSearch(generation) {
                    searchLoading = true
                    updateSearchStatus()
                    updateSearchEmpty()
                }
            }

            override fun onSearchSuccess(searchBooks: List<SearchBook>) {
                val snapshot = searchBooks.toList()
                postSearch(generation) {
                    searchLoading = true
                    searchFinished = false
                    val previousKey = searchResults.getOrNull(searchSelectedIndex)
                        ?.let(::searchBookKey)
                    searchResults = snapshot
                    val restored = if (previousKey == null) {
                        -1
                    } else {
                        snapshot.indexOfFirst { searchBookKey(it) == previousKey }
                    }
                    searchSelectedIndex = when {
                        restored >= 0 -> restored
                        snapshot.isEmpty() -> 0
                        else -> searchSelectedIndex.coerceIn(0, snapshot.lastIndex)
                    }
                    searchAdapter.submit(searchResults, searchSelectedIndex)
                    updateSearchStatus()
                    updateSearchEmpty()
                    updateSearchPreview()
                }
            }

            override fun onSearchFinish(isEmpty: Boolean, hasMore: Boolean) {
                postSearch(generation) {
                    searchLoading = false
                    searchFinished = true
                    searchHasMore = hasMore
                    updateSearchStatus()
                    updateSearchEmpty()
                }
            }

            override fun onSearchCancel(exception: Throwable?) {
                postSearch(generation) {
                    searchLoading = false
                    searchFinished = true
                    if (exception != null) {
                        context.toastOnUi(
                            exception.localizedMessage
                                ?: context.getString(R.string.dual_search_no_results)
                        )
                    }
                    updateSearchStatus()
                    updateSearchEmpty()
                }
            }
        })
        searchModel = model
        model.search(System.currentTimeMillis(), searchKeyword)
    }

    private fun postSearch(generation: Int, block: () -> Unit) {
        binding.root.post {
            if (generation != searchGeneration || !searchDialogShowing) {
                return@post
            }
            block()
        }
    }

    private fun stopSearch() {
        searchGeneration++
        searchModel?.close()
        searchModel = null
        searchLoading = false
        searchFinished = false
    }

    private fun searchBookKey(book: SearchBook): String {
        return "${book.name}\u0000${book.author}"
    }

    private fun submitResultsSearch() {
        val query = searchPageBinding.etSearchResults.text?.toString()?.trim().orEmpty()
        if (query.isEmpty()) {
            searchDialogFocus = 0
            searchPageBinding.etSearchResults.requestFocus()
            updateSearchDialogFocus()
            return
        }
        hideSoftInputFrom(searchPageBinding.etSearchResults)
        startSearch(query, searchSourceScope)
    }

    private fun renderSearchResults() {
        searchPageBinding.tvSearchResultsTitle.text = context.getString(R.string.search)
        searchPageBinding.tvSearchResultsScope.text = searchSourceScope?.bookSourceName
            ?.takeIf { it.isNotBlank() }
            ?.let { context.getString(R.string.dual_search_scope_source, it) }
            ?: context.getString(R.string.dual_search_scope_all)
        if (searchPageBinding.etSearchResults.text.toString() != searchKeyword) {
            searchPageBinding.etSearchResults.setText(searchKeyword)
            searchPageBinding.etSearchResults.setSelection(searchKeyword.length)
        }
        searchPageBinding.btnSearchClear.visibility =
            if (searchKeyword.isEmpty()) View.GONE else View.VISIBLE
        searchAdapter.submit(searchResults, searchSelectedIndex)
        updateSearchStatus()
        updateSearchEmpty()
        updateSearchPreview()
        updateSearchDialogFocus()
    }

    private fun updateSearchStatus() {
        val status = when {
            searchKeyword.isBlank() -> ""
            searchLoading -> context.getString(
                R.string.dual_search_status_searching,
                searchResults.size
            )
            searchFinished -> context.getString(
                R.string.dual_search_status_finished,
                searchResults.size
            )
            else -> context.getString(
                R.string.dual_search_status_searching,
                searchResults.size
            )
        }
        searchPageBinding.tvSearchResultsStatus.text = status
        searchPageBinding.tvSearchResultsStatus.visibility =
            if (status.isEmpty()) View.GONE else View.VISIBLE
        searchPageBinding.tvSearchResultsStatus.setTextColor(
            if (searchLoading) Color.rgb(61, 98, 184) else Color.rgb(24, 122, 99)
        )
    }

    private fun updateSearchEmpty() {
        val hint = when {
            searchKeyword.isBlank() -> context.getString(R.string.dual_search_input_hint)
            searchLoading && searchResults.isEmpty() -> context.getString(R.string.dual_search_loading)
            searchFinished && searchResults.isEmpty() -> context.getString(R.string.dual_search_no_results)
            else -> null
        }
        searchPageBinding.tvSearchResultsEmpty.text = hint.orEmpty()
        searchPageBinding.tvSearchResultsEmpty.visibility =
            if (hint != null) View.VISIBLE else View.GONE
        searchPageBinding.rvSearchGrid.visibility =
            if (hint != null) View.INVISIBLE else View.VISIBLE
    }

    private fun updateSearchPreview(force: Boolean = false) {
        val book = searchResults.getOrNull(searchSelectedIndex) ?: return
        val key = searchBookKey(book)
        if (force || key != searchPreviewKey) {
            searchPreviewKey = key
            host.onShelfShowExploreBookPreview(book)
        }
    }

    private fun selectSearchResult(index: Int) {
        if (searchResults.isEmpty()) return
        val next = index.coerceIn(0, searchResults.lastIndex)
        if (next != searchSelectedIndex) {
            searchSelectedIndex = next
            searchAdapter.setSelected(next)
            searchPageBinding.rvSearchGrid.scrollToPosition(next)
        }
        updateSearchPreview(force = true)
    }

    private fun handleSearchResultClick(index: Int) {
        selectSearchResult(index)
        searchResults.getOrNull(index)?.let(::openExploreBook)
    }

    private fun hideSearchDialog() {
        if (!searchDialogShowing) return
        searchDialogShowing = false
        val b = searchPageBinding
        b.root.visibility = View.GONE
        hideSoftInputFrom(b.etSearchResults)
        b.etSearchResults.clearFocus()
        stopSearch()
        clearPadCursor()
        setModalBackdropBlur(false)
        searchDialogFocus = 0
        refreshTopContext()
    }

    private fun updateSearchDialogFocus() {
        if (!searchDialogShowing) return
        val b = searchPageBinding
        when (searchDialogFocus) {
            0 -> {
                clearPadCursor()
                styleDialogActionButton(b.btnSearchResultsGo, false, true)
            }

            1 -> {
                clearPadCursor()
                styleDialogActionButton(b.btnSearchResultsGo, false, true)
            }

            2 -> {
                setPadCursor(b.btnSearchResultsGo)
                styleDialogActionButton(b.btnSearchResultsGo, true, true)
            }

            else -> {
                clearPadCursor()
                styleDialogActionButton(b.btnSearchResultsGo, false, true)
                searchAdapter.setSelected(searchSelectedIndex)
            }
        }
        updateSearchTypeChips()
    }

    private fun moveSearchDialogFocus(code: Int) {
        val hasTypeRow = searchSourceScope == null
        when (searchDialogFocus) {
            0 -> {
                searchDialogFocus = when {
                    code == KeyEvent.KEYCODE_DPAD_DOWN -> when {
                        hasTypeRow -> 1
                        searchResults.isNotEmpty() -> 3
                        else -> 2
                    }
                    code == KeyEvent.KEYCODE_DPAD_UP -> 0
                    else -> 2
                }
                if (searchDialogFocus == 1) {
                    searchTypeFocusIndex = SourceSearchTypes.searchOrder
                        .indexOf(searchTypeFilter).coerceAtLeast(0)
                }
                updateSearchDialogFocus()
            }

            1 -> {
                when (code) {
                    KeyEvent.KEYCODE_DPAD_UP -> searchDialogFocus = 0
                    KeyEvent.KEYCODE_DPAD_DOWN -> searchDialogFocus = 2
                    KeyEvent.KEYCODE_DPAD_LEFT -> moveSearchTypeFocus(-1)
                    KeyEvent.KEYCODE_DPAD_RIGHT -> moveSearchTypeFocus(1)
                }
                updateSearchDialogFocus()
            }

            2 -> {
                searchDialogFocus = when (code) {
                    KeyEvent.KEYCODE_DPAD_UP -> if (hasTypeRow) 1 else 0
                    KeyEvent.KEYCODE_DPAD_DOWN ->
                        if (searchResults.isNotEmpty()) 3 else 0
                    else -> 0
                }
                updateSearchDialogFocus()
            }

            else -> {
                if (searchResults.isEmpty()) {
                    searchDialogFocus = 2
                    updateSearchDialogFocus()
                    return
                }
                val count = searchResults.size
                val current = searchSelectedIndex.coerceIn(0, count - 1)
                val span = (searchPageBinding.rvSearchGrid.layoutManager as? GridLayoutManager)
                    ?.spanCount ?: gridSpanCount()
                val row = current / span
                val col = current % span
                when (code) {
                    KeyEvent.KEYCODE_DPAD_UP -> {
                        if (row == 0) {
                            searchDialogFocus = 2
                            updateSearchDialogFocus()
                        } else {
                            selectSearchResult(current - span)
                        }
                    }

                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        if (current + span < count) selectSearchResult(current + span)
                    }

                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        if (col > 0) selectSearchResult(current - 1)
                    }

                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        if (col < span - 1 && current + 1 < count) {
                            selectSearchResult(current + 1)
                        }
                    }
                }
            }
        }
    }

    private fun activateSearchDialogTarget() {
        val b = searchPageBinding
        when (searchDialogFocus) {
            0 -> showSoftInput(b.etSearchResults)
            1 -> {
                val code = SourceSearchTypes.searchOrder
                    .getOrNull(searchTypeFocusIndex) ?: SourceSearchTypes.ALL
                selectSearchType(code)
            }
            2 -> b.btnSearchResultsGo.performClick()
            else -> searchResults.getOrNull(searchSelectedIndex)?.let(::openExploreBook)
        }
    }

    private fun handleSearchDialogKey(event: KeyEvent): Boolean {
        if (event.action != KeyEvent.ACTION_DOWN) return true
        val code = event.keyCode
        if (DualKeyBindings.matches(context, DualKeyBindings.BACK, code)) {
            if (event.repeatCount == 0) hideSearchDialog()
            return true
        }
        if (code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_DOWN ||
            code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT
        ) {
            moveSearchDialogFocus(code)
            return true
        }
        if (DualKeyBindings.matches(context, DualKeyBindings.CONFIRM, code) ||
            code == KeyEvent.KEYCODE_ENTER ||
            code == KeyEvent.KEYCODE_DPAD_CENTER ||
            code == KeyEvent.KEYCODE_NUMPAD_ENTER
        ) {
            if (event.repeatCount == 0) activateSearchDialogTarget()
            return true
        }
        if (DualKeyBindings.matches(context, DualKeyBindings.DETAIL, code)) {
            if (event.repeatCount == 0 && searchDialogFocus == 3) {
                searchResults.getOrNull(searchSelectedIndex)?.let(::addExploreBookToShelf)
            }
            return true
        }
        return false
    }

    private fun handleSearchResultsKey(code: Int, event: KeyEvent): Boolean {
        if (searchResults.isEmpty()) return true
        val count = searchAdapter.itemCount()
        val current = searchAdapter.selectedIndex()
        val span = (searchPageBinding.rvSearchGrid.layoutManager as? GridLayoutManager)
            ?.spanCount ?: gridSpanCount()
        val row = current / span
        val col = current % span
        val next = when (code) {
            KeyEvent.KEYCODE_DPAD_LEFT -> if (col > 0) current - 1 else current
            KeyEvent.KEYCODE_DPAD_RIGHT ->
                if (col < span - 1 && current + 1 < count) current + 1 else current
            KeyEvent.KEYCODE_DPAD_UP -> if (row > 0) current - span else current
            KeyEvent.KEYCODE_DPAD_DOWN ->
                if (current + span < count) current + span else current
            else -> current
        }
        if (code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT ||
            code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_DOWN
        ) {
            selectSearchResult(next)
            return true
        }
        if (DualKeyBindings.matches(context, DualKeyBindings.CONFIRM, code)) {
            if (event.repeatCount == 0) {
                searchResults.getOrNull(current)?.let(::openExploreBook)
            }
            return true
        }
        if (DualKeyBindings.matches(context, DualKeyBindings.DETAIL, code)) {
            if (event.repeatCount == 0) {
                searchResults.getOrNull(current)?.let(::addExploreBookToShelf)
            }
            return true
        }
        return false
    }

    // ---- 订阅 ----

    private fun isRssListPage(page: Page): Boolean {
        return page == Page.RSS || page == Page.RSS_SORTS ||
            page == Page.RSS_ARTICLES || page == Page.RSS_SOURCES
    }

    private fun captureRssListSnapshot(pageKey: Page) {
        if (page != pageKey) return
        val layoutManager = listPageBinding.rvRows.layoutManager
            as? LinearLayoutManager ?: return
        val position = layoutManager.findFirstVisibleItemPosition()
        if (position < 0) return
        rssListSnapshots[pageKey] = RssListSnapshot(
            selectedId = listAdapter.itemAt(listAdapter.selectedPositionIndex())?.id,
            firstVisiblePosition = position,
            firstVisibleOffset = layoutManager.findViewByPosition(position)?.top ?: 0
        )
    }

    private fun restoreRssListSnapshot(pageKey: Page) {
        val snapshot = rssListSnapshots[pageKey] ?: return
        val count = listAdapter.itemCount()
        if (count == 0) return
        val selectedId = snapshot.selectedId
        if (selectedId != null) {
            val selected = (0 until count).firstOrNull {
                listAdapter.itemAt(it)?.id == selectedId
            }
            if (selected != null) listAdapter.setSelected(selected)
        }
        val position = snapshot.firstVisiblePosition.coerceIn(0, count - 1)
        val rv = listPageBinding.rvRows
        rv.post {
            if (page != pageKey) return@post
            (rv.layoutManager as? LinearLayoutManager)
                ?.scrollToPositionWithOffset(position, snapshot.firstVisibleOffset)
        }
    }

    private fun showRssSources(orderedSources: List<RssSource>) {
        configureRssSourceRows(orderedSources)
    }

    private fun configureRssSourceRows(orderedSources: List<RssSource>) {
        val rows = orderedSources.map { source ->
            DualRowItem(
                id = source.sourceUrl,
                title = source.sourceName,
                subtitle = source.sourceUrl,
                iconRes = R.drawable.ic_bottom_rss_feed,
                color = 0xFFE07B39.toInt(),
                payload = source,
                pinned = source.customOrder < 0
            )
        }
        setListRows(rows, context.getString(R.string.dual_no_rss_sources))
        restoreRssListSnapshot(Page.RSS)
        rssLetterTargets = buildMap {
            orderedSources.forEachIndexed { index, source ->
                val letter = DualAlphaIndex.initial(source.sourceName)
                if (letter !in this) put(letter, index)
            }
        }
        val showIndex = orderedSources.size > 20
        if (page == Page.RSS) {
            listPageBinding.alphaIndex.visibility =
                if (showIndex) View.VISIBLE else View.GONE
            if (showIndex) {
                val firstLetter = orderedSources.firstOrNull()
                    ?.let { DualAlphaIndex.initial(it.sourceName) } ?: "A"
                listPageBinding.alphaIndex.setActiveLetter(firstLetter)
            } else {
                listPageBinding.alphaIndex.setActiveLetter(null)
            }
            listPageBinding.tvPageCount.text = context.getString(
                R.string.dual_rss_count_format, orderedSources.size
            )
            listPageBinding.tvPageCount.visibility = View.VISIBLE
        }
    }

    private fun renderRss() {
        configureListPage(
            title = context.getString(R.string.dual_hub_rss_title),
            showBack = false,
            headerSubtitle = context.getString(R.string.dual_rss_subtitle),
            primaryText = context.getString(R.string.dual_news_source_action),
            primaryAction = { navigate(Page.RSS_SOURCES) },
            primaryIconRes = R.drawable.ic_dual_sliders
        )
        listPageBinding.btnPagePrimary.minimumWidth = dp(112)
        if (rssSourcesCacheLoaded && !rssSourcesDirty) {
            showRssSources(rssSourcesCache)
            return
        }
        setListRows(emptyList(), context.getString(R.string.dual_loading))
        loadIo({
            appDb.rssSourceDao.all.filter { it.enabled }
        }, { sources ->
            val orderedSources = DualAlphaIndex.sortForIndex(
                items = sources,
                isPinned = { it.customOrder < 0 },
                orderOf = { it.customOrder },
                nameOf = { it.sourceName }
            )
            rssSourcesCache = orderedSources
            rssSourcesCacheLoaded = true
            rssSourcesDirty = false
            showRssSources(orderedSources)
        }, {
            rssSourcesCacheLoaded = false
            setListRows(emptyList(), context.getString(R.string.dual_no_rss_sources))
            rssLetterTargets = emptyMap()
            if (page == Page.RSS) {
                listPageBinding.alphaIndex.visibility = View.GONE
                listPageBinding.alphaIndex.setActiveLetter(null)
                listPageBinding.tvPageCount.text =
                    context.getString(R.string.dual_rss_count_format, 0)
                listPageBinding.tvPageCount.visibility = View.VISIBLE
            }
        })
    }

    private fun jumpToRssLetter(rawLetter: String) {
        val letter = DualAlphaIndex.resolve(rawLetter, rssLetterTargets.keys) ?: return
        val position = rssLetterTargets[letter] ?: return
        listPageBinding.alphaIndex.setActiveLetter(letter)
        listAdapter.setSelected(position)
        listPageBinding.rvRows.scrollToPosition(position)
    }

    private fun openRssSource(source: RssSource) {
        currentRssSource = source
        if (source.singleUrl) {
            rssSortsLoading = false
            openRssSingleUrl(source)
            return
        }
        val token = ++rssSortResolveToken
        rssSortsLoading = true
        rssSortList = emptyList()
        currentRssSortName = ""
        currentRssSortUrl = source.sourceUrl
        rssArticles = emptyList()
        rssArticlesKey = null
        if (page == Page.RSS_ARTICLES || page == Page.RSS_SORTS) {
            replaceCurrentPage(Page.RSS_ARTICLES)
        } else {
            navigate(Page.RSS_ARTICLES)
        }
        host.lifecycleScope.launch {
            val sorts = try {
                withContext(Dispatchers.IO) { source.sortUrls() }
            } catch (e: Exception) {
                emptyList()
            }
            if (!active ||
                token != rssSortResolveToken ||
                page != Page.RSS_ARTICLES ||
                currentRssSource?.sourceUrl != source.sourceUrl
            ) return@launch
            rssSortsLoading = false
            val list = sorts.ifEmpty { listOf("" to source.sourceUrl) }
            if (list.size <= 1) {
                currentRssSortName = list.first().first
                currentRssSortUrl = list.first().second
                rssArticlesKey = null
                renderRssArticles()
            } else {
                rssSortList = list
                replaceCurrentPage(Page.RSS_SORTS)
            }
        }
    }

    private fun replaceCurrentPage(target: Page) {
        if (isRssListPage(target)) rssListSnapshots.remove(target)
        if (stack.isNotEmpty()) stack.removeLast()
        stack.addLast(target)
        renderPage(target)
    }

    private fun openRssSingleUrl(source: RssSource) {
        loadIo({
            var resolved = source.sortUrl.orEmpty()
            if (resolved.isNotBlank()) {
                if (resolved.startsWith("<js>", false) || resolved.startsWith("@js:", false)) {
                    val jsStr = if (resolved.startsWith("@")) {
                        resolved.substring(4)
                    } else {
                        resolved.substring(4, resolved.lastIndexOf("<"))
                    }
                    val result = runScriptWithContext {
                        source.evalJS(jsStr)?.toString()
                    }
                    if (!result.isNullOrBlank()) resolved = result
                }
                if (resolved.contains("::")) resolved = resolved.substringAfter("::")
            } else {
                resolved = source.sourceUrl
            }
            resolved
        }, { url ->
            if (url.startsWith("http", true)) {
                val article = RssArticle(
                    origin = source.sourceUrl,
                    sort = "",
                    title = source.sourceName,
                    link = url
                )
                markRssArticleRead(article)
                host.onShelfOpenRssArticle(source, "", article)
            } else {
                host.onShelfOpenExternalUrl(url)
            }
        }, {
            context.toastOnUi(context.getString(R.string.dual_fetch_failed, it.localizedMessage ?: ""))
        })
    }

    private fun renderRssSorts() {
        val source = currentRssSource
        configureListPage(
            title = source?.sourceName ?: context.getString(R.string.dual_hub_rss_title),
            actionText = source?.let { context.getString(R.string.dual_action_more) },
            actionIconOnly = source != null,
            action = { source?.let(::openRssSourceMenu) }
        )
        val rows = rssSortList.map { (name, url) ->
            DualRowItem(
                id = url,
                title = name.ifBlank { context.getString(R.string.dual_rss_sort_default) },
                subtitle = url,
                iconRes = R.drawable.ic_bottom_rss_feed,
                color = 0xFFE07B39.toInt(),
                payload = Pair(name, url)
            )
        }
        setListRows(rows, context.getString(R.string.dual_no_articles))
        restoreRssListSnapshot(Page.RSS_SORTS)
    }

    private fun renderRssArticles() {
        val source = currentRssSource
        if (source == null) {
            configureListPage(title = context.getString(R.string.dual_hub_rss_title))
            setListRows(emptyList(), context.getString(R.string.dual_no_articles))
            return
        }
        configureListPage(
            title = source.sourceName,
            summary = context.getString(R.string.dual_rss_articles_desc, source.sourceName),
            actionText = context.getString(R.string.dual_action_more),
            actionIconOnly = true,
            action = { openRssSourceMenu(source) }
        )
        if (rssSortsLoading) {
            setListRows(emptyList(), context.getString(R.string.dual_loading_articles))
            return
        }
        val key = "${source.sourceUrl}|$currentRssSortName|$currentRssSortUrl"
        if (rssArticlesKey == key && rssArticles.isNotEmpty()) {
            setArticleRows(rssArticles)
            return
        }
        setListRows(emptyList(), context.getString(R.string.dual_loading_articles))
        loadIo({
            Rss.getArticlesAwait(currentRssSortName, currentRssSortUrl, source, 1)
        }, { (articles, _) ->
            var order = System.currentTimeMillis()
            articles.forEach { it.order = order-- }
            rssArticles = articles
            rssArticlesKey = key
            setArticleRows(articles)
        }, {
            rssArticles = emptyList()
            rssArticlesKey = null
            setListRows(
                emptyList(),
                context.getString(R.string.dual_fetch_failed, it.localizedMessage ?: "")
            )
        })
    }

    private fun openRssSourceMenu(source: RssSource) {
        val rows = mutableListOf<DualRowItem>()
        if (!source.loginUrl.isNullOrBlank()) {
            rows.add(
                DualRowItem(
                    id = "login",
                    title = context.getString(R.string.login),
                    iconRes = R.drawable.ic_lock_closed,
                    color = 0xFF5C6274.toInt()
                )
            )
        }
        rows.add(
            DualRowItem(
                id = "refresh_sort",
                title = context.getString(R.string.refresh_sort),
                iconRes = R.drawable.ic_refresh_black_24dp,
                color = 0xFF5C6274.toInt()
            )
        )
        rows.add(
            DualRowItem(
                id = "set_variable",
                title = context.getString(R.string.set_source_variable),
                iconRes = R.drawable.ic_cfg_other,
                color = 0xFF5C6274.toInt()
            )
        )
        rows.add(
            DualRowItem(
                id = "edit_source",
                title = context.getString(R.string.edit_source),
                iconRes = R.drawable.ic_edit,
                color = 0xFF5C6274.toInt()
            )
        )
        rows.add(
            DualRowItem(
                id = "switch_layout",
                title = context.getString(R.string.switchLayout),
                iconRes = R.drawable.ic_view_quilt,
                color = 0xFF5C6274.toInt()
            )
        )
        rows.add(
            DualRowItem(
                id = "read_record",
                title = context.getString(R.string.read_record),
                iconRes = R.drawable.ic_history,
                color = 0xFF5C6274.toInt()
            )
        )
        rows.add(
            DualRowItem(
                id = "clear",
                title = context.getString(R.string.clear),
                iconRes = R.drawable.ic_outline_delete,
                color = 0xFFC64545.toInt()
            )
        )
        requestChooser(
            title = context.getString(R.string.dual_action_more),
            summary = source.sourceName,
            rows = rows
        ) { id ->
            when (id) {
                "login" -> host.onShelfOpenSourceLogin(source.sourceUrl, "rssSource")
                "refresh_sort" -> refreshRssSorts(source)
                "set_variable" -> host.onShelfShowRssSourceVariable(source.sourceUrl)
                "edit_source" -> openEditor(EditorMode.RSS_SOURCE, source, true)
                "switch_layout" -> switchRssArticleLayout(source)
                "read_record" -> host.onShelfShowRssReadRecords()
                "clear" -> confirmClearRssArticles(source)
            }
        }
    }

    fun refreshCurrentRssSource() {
        val url = currentRssSource?.sourceUrl ?: return
        if (page != Page.RSS_ARTICLES && page != Page.RSS_SORTS) return
        loadIo({
            appDb.rssSourceDao.getByKey(url)
        }, { source ->
            if (source != null) {
                currentRssSource = source
                rssArticles = emptyList()
                rssArticlesKey = null
                if (page == Page.RSS_ARTICLES) {
                    renderRssArticles()
                }
            }
        })
    }

    private fun refreshRssSorts(source: RssSource) {
        runIo({
            source.removeSortCache()
        }, {
            rssSortList = emptyList()
            rssArticles = emptyList()
            rssArticlesKey = null
            openRssSource(source)
        })
    }

    private fun switchRssArticleLayout(source: RssSource) {
        val next = if (source.articleStyle < 2) source.articleStyle + 1 else 0
        val updated = source.copy(articleStyle = next)
        runIo({
            appDb.rssSourceDao.update(updated)
        }, {
            currentRssSource = updated
            rssSourcesDirty = true
            rssManageDirty = true
            val label = context.getString(
                when (next) {
                    1 -> R.string.dual_rss_layout_card
                    2 -> R.string.dual_rss_layout_grid
                    else -> R.string.dual_rss_layout_list
                }
            )
            context.toastOnUi(
                context.getString(R.string.dual_rss_layout_switched, label)
            )
        })
    }

    private fun confirmClearRssArticles(source: RssSource) {
        binaryPrompt.show(
            title = context.getString(R.string.clear),
            summary = context.getString(
                R.string.dual_rss_clear_confirm,
                source.sourceName
            ),
            aLabel = context.getString(R.string.yes),
            bLabel = context.getString(R.string.no),
            onA = { clearRssArticles(source) },
            onB = {},
            onCancel = {}
        )
    }

    private fun clearRssArticles(source: RssSource) {
        runIo({
            appDb.rssArticleDao.delete(source.sourceUrl)
        }, {
            rssArticles = emptyList()
            rssArticlesKey = null
            context.toastOnUi(R.string.dual_rss_articles_cleared)
            if (page == Page.RSS_ARTICLES &&
                currentRssSource?.sourceUrl == source.sourceUrl
            ) {
                renderRssArticles()
            }
        })
    }

    private fun markRssArticleRead(article: RssArticle) {
        runIo({
            appDb.rssReadRecordDao.insertRecord(
                RssReadRecord(
                    record = article.link,
                    title = article.title,
                    readTime = System.currentTimeMillis()
                )
            )
        })
    }

    private fun setArticleRows(articles: List<RssArticle>) {
        val rows = articles.map { article ->
            DualRowItem(
                id = article.link,
                title = article.title,
                subtitle = article.pubDate ?: article.description.orEmpty(),
                iconRes = R.drawable.ic_bottom_rss_feed,
                color = 0xFFE07B39.toInt(),
                payload = article
            )
        }
        setListRows(rows, context.getString(R.string.dual_no_articles))
        restoreRssListSnapshot(Page.RSS_ARTICLES)
    }

    private fun renderRssRead() {
        val article = currentRssArticle
        webBinding.tvWebTitle.text = article?.title ?: context.getString(R.string.dual_hub_rss_title)
        if (article == null) return
        val link = article.link
        val content = article.content
        val headerMap = currentRssSource?.getHeaderMap(true).orEmpty()
        webBinding.wvDualWeb.configureBrowser(
            headerMap = headerMap,
            cookieUrl = if (link.startsWith("http", ignoreCase = true)) {
                link
            } else {
                article.origin
            }
        )
        if (link.startsWith("http", ignoreCase = true)) {
            webBinding.wvDualWeb.clearHistory()
            if (headerMap.isEmpty()) {
                webBinding.wvDualWeb.loadUrl(link)
            } else {
                webBinding.wvDualWeb.loadUrl(link, headerMap)
            }
        } else if (!content.isNullOrBlank()) {
            webBinding.wvDualWeb.loadDataWithBaseURL(
                article.origin,
                content,
                "text/html",
                "utf-8",
                null
            )
        } else {
            webBinding.wvDualWeb.loadDataWithBaseURL(
                article.origin,
                article.description.orEmpty(),
                "text/html",
                "utf-8",
                null
            )
        }
    }

    private fun renderRssSources() {
        configureListPage(
            title = context.getString(R.string.dual_hub_rss_source_title),
            actionText = context.getString(R.string.dual_action_import),
            action = { openEditor(EditorMode.RSS_SOURCE, null, false) }
        )
        if (rssManageCacheLoaded && !rssManageDirty) {
            showRssManageRows(rssManageCache)
            return
        }
        setListRows(emptyList(), context.getString(R.string.dual_loading))
        loadIo({
            appDb.rssSourceDao.all
        }, { sources ->
            rssManageCache = sources
            rssManageCacheLoaded = true
            rssManageDirty = false
            showRssManageRows(sources)
        }, {
            rssManageCacheLoaded = false
            setListRows(emptyList(), context.getString(R.string.dual_no_rss_sources))
        })
    }

    private fun showRssManageRows(sources: List<RssSource>) {
        val rows = sources.map { source ->
            DualRowItem(
                id = source.sourceUrl,
                title = source.sourceName,
                subtitle = source.sourceUrl,
                iconRes = R.drawable.ic_cfg_web,
                color = 0xFF0E8F9E.toInt(),
                trail = Trail.SWITCH,
                checked = source.enabled,
                editable = true,
                payload = source,
                pinned = source.customOrder < 0
            )
        }
        setListRows(rows, context.getString(R.string.dual_no_rss_sources))
        restoreRssListSnapshot(Page.RSS_SOURCES)
        listPageBinding.tvPageSummary.text = context.getString(
            R.string.dual_rss_source_count_format, sources.size
        )
        listPageBinding.tvPageSummary.visibility = View.VISIBLE
    }

    private fun toggleRssSource(item: DualRowItem, enabled: Boolean) {
        val source = item.payload as? RssSource ?: return
        captureRssListSnapshot(Page.RSS_SOURCES)
        runIo({
            appDb.rssSourceDao.update(source.copy(enabled = enabled))
        }, {
            rssSourcesDirty = true
            rssManageDirty = true
            renderRssSources()
            host.onShelfShowModuleContext("rss_source")
        })
    }

    private fun editRssSource(item: DualRowItem) {
        val source = item.payload as? RssSource ?: return
        openEditor(EditorMode.RSS_SOURCE, source, true)
    }

    private fun renderRuleSub() {
        configureListPage(
            title = context.getString(R.string.dual_hub_rule_sub_title),
            actionText = context.getString(R.string.dual_action_new),
            action = { openEditor(EditorMode.RULE_SUB, null, false) }
        )
        setListRows(emptyList(), context.getString(R.string.dual_loading))
        loadIo({
            appDb.ruleSubDao.all
        }, { subs ->
            val rows = subs.map { sub ->
                DualRowItem(
                    id = sub.id.toString(),
                    title = sub.name.ifBlank { context.getString(R.string.dual_hub_rule_sub_title) },
                    subtitle = sub.url,
                    iconRes = R.drawable.ic_web_outline,
                    color = 0xFF7C5CFF.toInt(),
                    trail = Trail.SWITCH,
                    checked = sub.autoUpdate,
                    editable = true,
                    payload = sub
                )
            }
            setListRows(rows, context.getString(R.string.dual_no_rules))
        }, {
            setListRows(emptyList(), context.getString(R.string.dual_no_rules))
        })
    }

    private fun toggleRuleSub(item: DualRowItem, checked: Boolean) {
        val sub = item.payload as? RuleSub ?: return
        runIo({
            appDb.ruleSubDao.update(sub.copy(autoUpdate = checked))
        }, {
            renderRuleSub()
        })
    }

    private fun applyRuleSub(item: DualRowItem) {
        val sub = item.payload as? RuleSub ?: return
        runIo({
            val request = okhttp3.Request.Builder().url(sub.url).build()
            val response = io.legado.app.help.http.okHttpClient.newCall(request).execute()
            val text = response.use { it.body?.string().orEmpty() }.trim()
            if (text.isEmpty()) error(context.getString(R.string.dual_editor_empty))
            when (sub.type) {
                0 -> {
                    val list = if (text.startsWith("[")) {
                        GSON.fromJsonArray<BookSource>(text).getOrThrow()
                    } else {
                        listOf(GSON.fromJsonObject<BookSource>(text).getOrThrow())
                    }
                    SourceHelp.insertBookSource(*list.toTypedArray())
                }
                1 -> {
                    val list = if (text.startsWith("[")) {
                        GSON.fromJsonArray<RssSource>(text).getOrThrow()
                    } else {
                        listOf(GSON.fromJsonObject<RssSource>(text).getOrThrow())
                    }
                    SourceHelp.insertRssSource(*list.toTypedArray())
                }
                else -> {
                    val rule = if (text.startsWith("[")) {
                        GSON.fromJsonArray<ReplaceRule>(text).getOrThrow().firstOrNull()
                    } else {
                        GSON.fromJsonObject<ReplaceRule>(text).getOrThrow()
                    } ?: error(context.getString(R.string.dual_editor_invalid))
                    appDb.replaceRuleDao.insert(rule)
                }
            }
        }, {
            context.toastOnUi(R.string.dual_saved)
            host.onShelfShowModuleContext("rule_sub")
        }, {
            context.toastOnUi(R.string.dual_editor_invalid)
        })
    }

    // ---- 远程书籍 / 文件管理 ----

    private fun renderRemoteBooks() {
        val webDav = AppWebDav.defaultBookWebDav
        configureListPage(
            title = context.getString(R.string.dual_more_rows_remote),
            actionText = context.getString(R.string.dual_retry),
            action = { renderRemoteBooks() }
        )
        if (webDav == null) {
            setListRows(emptyList(), context.getString(R.string.dual_backup_has_no_webdav))
            return
        }
        setListRows(emptyList(), context.getString(R.string.dual_loading))
        val root = webDav.rootBookUrl
        val dir = remoteDir ?: root
        loadIo({
            webDav.getRemoteBookList(dir)
        }, { list ->
            remoteBooks = list
            val rows = mutableListOf<DualRowItem>()
            if (dir != root) {
                rows.add(
                    DualRowItem(
                        id = "__up__",
                        title = "..",
                        subtitle = context.getString(R.string.dual_up_dir),
                        iconRes = R.drawable.ic_folder,
                        color = 0xFF5C6274.toInt()
                    )
                )
            }
            rows.addAll(list.map { remote ->
                DualRowItem(
                    id = remote.path,
                    title = remote.filename,
                    subtitle = if (remote.isDir) {
                        context.getString(R.string.dual_file_dir)
                    } else {
                        formatBytes(remote.size)
                    },
                    iconRes = if (remote.isDir) R.drawable.ic_folder else R.drawable.ic_book_has,
                    color = if (remote.isDir) 0xFF5C6274.toInt() else 0xFF3F7EE8.toInt(),
                    payload = remote
                )
            })
            setListRows(rows, context.getString(R.string.dual_remote_empty))
        }, {
            setListRows(emptyList(), context.getString(R.string.dual_fetch_failed, it.localizedMessage ?: ""))
        })
    }

    private fun downloadRemoteBook(remote: RemoteBook) {
        val webDav = AppWebDav.defaultBookWebDav ?: return
        context.toastOnUi(R.string.dual_remote_downloading)
        runIo({
            val uri = webDav.downloadRemoteBook(remote)
            LocalBook.importFiles(uri)
        }, {
            context.toastOnUi(R.string.dual_remote_downloaded)
            host.onShelfShowModuleContext("more")
        }, {
            context.toastOnUi(context.getString(
                R.string.dual_remote_failed,
                it.localizedMessage ?: ""
            ))
        })
    }

    private fun renderFileManage() {
        val root = context.getExternalFilesDir(null)?.parentFile
        if (fileManageDir == null) fileManageDir = root
        val dir = fileManageDir ?: root
        configureListPage(
            title = context.getString(R.string.dual_more_rows_file),
            actionText = if (dir != null && dir != root) {
                context.getString(R.string.dual_up_dir)
            } else {
                null
            },
            action = {
                fileManageDir = dir?.parentFile
                renderFileManage()
            }
        )
        setListRows(emptyList(), context.getString(R.string.dual_loading))
        loadIo({
            dir?.listFiles()?.sortedWith(compareBy({ it.isFile }, { it.name }))
                ?: emptyList<File>()
        }, { files ->
            val rows = files.map { file ->
                DualRowItem(
                    id = file.absolutePath,
                    title = file.name,
                    subtitle = if (file.isDirectory) {
                        context.getString(R.string.dual_file_dir)
                    } else {
                        formatBytes(file.length())
                    },
                    iconRes = if (file.isDirectory) R.drawable.ic_folder else R.drawable.ic_storage_black_24dp,
                    color = if (file.isDirectory) 0xFF5C6274.toInt() else 0xFF3F7EE8.toInt(),
                    payload = file
                )
            }
            setListRows(rows, context.getString(R.string.dual_remote_empty))
        }, {
            setListRows(emptyList(), context.getString(R.string.dual_fetch_failed, it.localizedMessage ?: ""))
        })
    }

    private fun deleteManagedFile(file: File?) {
        if (file == null) return
        requestChooser(
            title = context.getString(R.string.dual_confirm_delete),
            summary = context.getString(R.string.dual_confirm_delete_msg, file.name),
            rows = listOf(
                DualRowItem(
                    id = "yes",
                    title = context.getString(R.string.yes),
                    iconRes = R.drawable.ic_check,
                    color = 0xFFE07B39.toInt()
                ),
                DualRowItem(
                    id = "no",
                    title = context.getString(R.string.no),
                    iconRes = R.drawable.ic_baseline_close,
                    color = 0xFF5C6274.toInt()
                )
            )
        ) { choice ->
            if (choice != "yes") {
                goBack()
                return@requestChooser
            }
            runIo({
                if (file.isDirectory) file.deleteRecursively() else file.delete()
            }, {
                context.toastOnUi(R.string.dual_deleted)
                goBack()
                renderFileManage()
            })
        }
    }

    // ---- 更多管理 ----

    private fun renderMore() {
        configureListPage(title = context.getString(R.string.dual_more_settings_title))
        val rows = listOf(
            DualRowItem("read_records", context.getString(R.string.dual_more_rows_read_records), "", R.drawable.ic_history, 0xFF5B5BFF.toInt()),
            DualRowItem("dict_rules", context.getString(R.string.dual_more_rows_dict_rules), "", R.drawable.ic_cfg_other, 0xFF0E8F9E.toInt()),
            DualRowItem("txt_rules", context.getString(R.string.dual_more_rows_txt_rules), "", R.drawable.ic_toc, 0xFF1F9478.toInt()),
            DualRowItem("theme", context.getString(R.string.dual_more_rows_theme), "", R.drawable.ic_cfg_theme, 0xFF7C5CFF.toInt()),
            DualRowItem("other", context.getString(R.string.dual_more_rows_other), "", R.drawable.ic_cfg_other, 0xFF5C6274.toInt()),
            DualRowItem("remote", context.getString(R.string.dual_more_rows_remote), "", R.drawable.ic_download, 0xFF3F7EE8.toInt()),
            DualRowItem("file", context.getString(R.string.dual_more_rows_file), "", R.drawable.ic_storage_black_24dp, 0xFF5C6274.toInt())
        )
        setListRows(rows, context.getString(R.string.dual_module_preview_empty))
    }

    private fun renderReadRecords() {
        configureListPage(title = context.getString(R.string.dual_more_rows_read_records))
        setListRows(emptyList(), context.getString(R.string.dual_loading))
        loadIo({
            val records = appDb.readRecordDao.allShow
            val booksByName = appDb.bookDao.all.groupBy { it.name }
            records.map { record ->
                val candidates = booksByName[record.bookName].orEmpty()
                // 阅读记录可能来自未加入书架的书（包括漫画），不能只查当前书架。
                val book = candidates.firstOrNull { !it.isNotShelf }
                    ?: candidates.maxByOrNull { it.durChapterTime }
                record to book
            }
        }, { entries ->
            val rows = entries.map { (record, book) ->
                DualRowItem(
                    id = record.bookName,
                    title = record.bookName,
                    subtitle = context.getString(
                        R.string.dual_read_record_sub,
                        formatDuration(record.readTime)
                    ),
                    iconRes = R.drawable.ic_history,
                    color = 0xFF5B5BFF.toInt(),
                    trail = Trail.NONE,
                    payload = book
                )
            }
            setListRows(rows, context.getString(R.string.dual_no_records))
        }, {
            setListRows(emptyList(), context.getString(R.string.dual_no_records))
        })
    }

    private fun renderBookmarks() {
        configureListPage(title = context.getString(R.string.dual_more_rows_bookmarks))
        setListRows(emptyList(), context.getString(R.string.dual_loading))
        loadIo({
            val marks = appDb.bookmarkDao.all
            val booksByName = appDb.bookDao.all.groupBy { it.name }
            marks.map { mark ->
                val candidates = booksByName[mark.bookName].orEmpty()
                val book = candidates.firstOrNull {
                    it.author == mark.bookAuthor && !it.isNotShelf
                } ?: candidates.firstOrNull { it.author == mark.bookAuthor }
                    ?: candidates.firstOrNull { !it.isNotShelf }
                    ?: candidates.firstOrNull()
                mark to book
            }
        }, { entries ->
            val rows = entries.map { (mark, book) ->
                DualRowItem(
                    id = mark.time.toString(),
                    title = mark.bookName,
                    subtitle = context.getString(
                        R.string.dual_bookmark_sub,
                        mark.chapterName,
                        mark.content.take(40)
                    ),
                    iconRes = R.drawable.ic_bookmark,
                    color = 0xFFC77A1A.toInt(),
                    trail = Trail.NONE,
                    payload = book
                )
            }
            setListRows(rows, context.getString(R.string.dual_no_bookmarks))
        }, {
            setListRows(emptyList(), context.getString(R.string.dual_no_bookmarks))
        })
    }

    private fun renderDictRules() {
        configureListPage(
            title = context.getString(R.string.dual_more_rows_dict_rules),
            actionText = context.getString(R.string.dual_action_new),
            action = { openEditor(EditorMode.DICT_RULE, null, false) }
        )
        setListRows(emptyList(), context.getString(R.string.dual_loading))
        loadIo({
            appDb.dictRuleDao.all
        }, { rules ->
            val rows = rules.map { rule ->
                DualRowItem(
                    id = rule.name,
                    title = rule.name,
                    subtitle = rule.urlRule,
                    iconRes = R.drawable.ic_cfg_other,
                    color = 0xFF0E8F9E.toInt(),
                    trail = Trail.SWITCH,
                    checked = rule.enabled,
                    editable = true,
                    payload = rule
                )
            }
            setListRows(rows, context.getString(R.string.dual_no_dict_rules))
        }, {
            setListRows(emptyList(), context.getString(R.string.dual_no_dict_rules))
        })
    }

    private fun toggleDictRule(item: DualRowItem, enabled: Boolean) {
        val rule = item.payload as? DictRule ?: return
        runIo({
            appDb.dictRuleDao.update(rule.copy(enabled = enabled))
        }, {
            renderDictRules()
        })
    }

    private fun renderTxtRules() {
        configureListPage(
            title = context.getString(R.string.dual_more_rows_txt_rules),
            actionText = context.getString(R.string.dual_action_new),
            action = { openEditor(EditorMode.TXT_RULE, null, false) }
        )
        setListRows(emptyList(), context.getString(R.string.dual_loading))
        loadIo({
            appDb.txtTocRuleDao.all
        }, { rules ->
            val rows = rules.map { rule ->
                DualRowItem(
                    id = rule.id.toString(),
                    title = rule.name,
                    subtitle = rule.rule,
                    iconRes = R.drawable.ic_toc,
                    color = 0xFF1F9478.toInt(),
                    trail = Trail.SWITCH,
                    checked = rule.enable,
                    editable = true,
                    payload = rule
                )
            }
            setListRows(rows, context.getString(R.string.dual_no_txt_rules))
        }, {
            setListRows(emptyList(), context.getString(R.string.dual_no_txt_rules))
        })
    }

    private fun toggleTxtRule(item: DualRowItem, enabled: Boolean) {
        val rule = item.payload as? TxtTocRule ?: return
        runIo({
            appDb.txtTocRuleDao.update(rule.copy(enable = enabled))
        }, {
            renderTxtRules()
        })
    }

    private fun renderThemes() {
        configureListPage(title = context.getString(R.string.dual_more_rows_theme))
        val configs = ThemeConfig.configList
        val rows = configs.mapIndexed { index, config ->
            DualRowItem(
                id = index.toString(),
                title = config.themeName.ifBlank { context.getString(R.string.dual_more_rows_theme) },
                subtitle = if (config.isNightTheme) {
                    context.getString(R.string.dual_theme_night)
                } else {
                    context.getString(R.string.dual_theme_day)
                },
                iconRes = R.drawable.ic_cfg_theme,
                color = 0xFF7C5CFF.toInt(),
                trail = Trail.NONE,
                payload = config
            )
        }
        setListRows(rows, context.getString(R.string.dual_module_preview_empty))
    }

    private fun renderOtherSettings() {
        configureListPage(title = context.getString(R.string.dual_more_rows_other))
        val rows = listOf(
            prefsSwitch("showDiscovery", R.string.dual_other_show_discovery, true),
            prefsSwitch("showRss", R.string.dual_other_show_rss, true),
            prefsSwitch(PreferKey.autoRefresh, R.string.dual_other_auto_refresh, false),
            prefsSwitch(PreferKey.syncBookProgress, R.string.dual_other_sync, true),
            prefsSwitch(PreferKey.syncBookProgressPlus, R.string.dual_other_sync_plus, false),
            prefsSwitch(PreferKey.onlyLatestBackup, R.string.dual_other_only_latest, true),
            prefsSwitch(PreferKey.showMangaUi, R.string.dual_other_manga, true),
            prefsSwitch(PreferKey.enableReadRecord, R.string.dual_other_read_record, true)
        )
        setListRows(rows, context.getString(R.string.dual_module_preview_empty))
    }

    private fun prefsSwitch(key: String, titleRes: Int, default: Boolean): DualRowItem {
        return DualRowItem(
            id = key,
            title = context.getString(titleRes),
            subtitle = "",
            iconRes = R.drawable.ic_settings,
            color = 0xFF5C6274.toInt(),
            trail = Trail.SWITCH,
            checked = context.getPrefBoolean(key, default)
        )
    }

    private fun togglePref(item: DualRowItem, checked: Boolean) {
        context.putPrefBoolean(item.id, checked)
        renderOtherSettings()
    }

    // ---- 阅读偏好 ----

    private fun readerMoreRow(key: String, titleRes: Int, default: Boolean): DualRowItem {
        return DualRowItem(
            id = key,
            title = context.getString(titleRes),
            iconRes = R.drawable.ic_settings,
            color = 0xFF5C6274.toInt(),
            trail = Trail.SWITCH,
            checked = context.getPrefBoolean(key, default)
        )
    }

    private fun renderReaderMore() {
        configureListPage(title = context.getString(R.string.dual_more_settings_title))
        val rows = listOf(
            readerMoreRow("hideStatusBar", R.string.pt_hide_status_bar, false),
            readerMoreRow("hideNavigationBar", R.string.pt_hide_navigation_bar, false),
            readerMoreRow("readBodyToLh", R.string.read_body_to_lh, true),
            readerMoreRow("paddingDisplayCutouts", R.string.padding_display_cutouts, false),
            readerMoreRow("useZhLayout", R.string.use_zh_layout, false),
            readerMoreRow("textFullJustify", R.string.text_full_justify, true),
            readerMoreRow("textBottomJustify", R.string.text_bottom_justify, true),
            readerMoreRow("mouseWheelPage", R.string.mouse_wheel_page, true),
            readerMoreRow("volumeKeyPage", R.string.volume_key_page, true),
            readerMoreRow("volumeKeyPageOnPlay", R.string.volume_key_page_on_play, false),
            readerMoreRow("keyPageOnLongPress", R.string.key_page_on_long_press, false),
            readerMoreRow("autoChangeSource", R.string.auto_change_source, true),
            readerMoreRow("selectText", R.string.selectText, true),
            readerMoreRow("showBrightnessView", R.string.show_brightness_view, true),
            readerMoreRow("noAnimScrollPage", R.string.no_anim_scroll_page, false),
            readerMoreRow("previewImageByClick", R.string.preview_image_by_click, false),
            readerMoreRow("optimizeRender", R.string.enable_optimize_render, false),
            readerMoreRow("expandTextMenu", R.string.expand_text_menu, false),
            readerMoreRow("showReadTitleAddition", R.string.show_read_title_addition, true),
            readerMoreRow("readBarStyleFollowPage", R.string.read_bar_style_follow_page, false)
        )
        setListRows(rows, context.getString(R.string.dual_module_preview_empty))
    }

    private fun updateReaderMorePref(key: String, checked: Boolean) {
        context.putPrefBoolean(key, checked)
        when (key) {
            "hideStatusBar" -> {
                ReadBookConfig.hideStatusBar = checked
                postEvent(EventBus.UP_CONFIG, arrayListOf(0, 2))
            }

            "hideNavigationBar" -> {
                ReadBookConfig.hideNavigationBar = checked
                postEvent(EventBus.UP_CONFIG, arrayListOf(0, 2))
            }

            "textFullJustify", "textBottomJustify", "useZhLayout" ->
                postEvent(EventBus.UP_CONFIG, arrayListOf(5))

            "showBrightnessView" -> postEvent(key, "")
            "showReadTitleAddition", "readBarStyleFollowPage" ->
                postEvent(EventBus.UPDATE_READ_ACTION_BAR, true)

            "noAnimScrollPage" -> ReadBook.callBack?.upPageAnim()
            "optimizeRender" -> {
                ReadBook.callBack?.upPageAnim(true)
                ReadBook.loadContent(false)
            }
        }
        renderReaderMore()
    }

    private fun renderReaderPrefs() {
        configureListPage(title = context.getString(R.string.dual_reader_prefs_title))
        val autoRead = context.getPrefBoolean("dual_auto_read", false)
        val volume = context.getPrefBoolean(PreferKey.volumeKeyPage, true)
        val keep = context.getPrefString(PreferKey.keepLight) == "-1"
        val rows = listOf(
            DualRowItem(
                "auto_read",
                context.getString(R.string.dual_reader_pref_auto),
                context.getString(R.string.dual_reader_pref_auto_sub),
                R.drawable.ic_play_24dp,
                0xFF5B5BFF.toInt(),
                Trail.SWITCH,
                autoRead
            ),
            DualRowItem(
                "volume_page",
                context.getString(R.string.dual_reader_pref_volume),
                context.getString(R.string.dual_reader_pref_volume_sub),
                R.drawable.ic_settings,
                0xFF0E8F9E.toInt(),
                Trail.SWITCH,
                volume
            ),
            DualRowItem(
                "keep_light",
                context.getString(R.string.dual_reader_pref_keep),
                context.getString(R.string.dual_reader_pref_keep_sub),
                R.drawable.ic_read_aloud,
                0xFFC04F9F.toInt(),
                Trail.SWITCH,
                keep
            )
        )
        setListRows(rows, context.getString(R.string.dual_module_preview_empty))
        listPageBinding.tvPageSummary.text = context.getString(R.string.dual_reader_pref_note)
        listPageBinding.tvPageSummary.visibility = View.VISIBLE
    }

    private fun toggleReaderPref(item: DualRowItem, checked: Boolean) {
        when (item.id) {
            "auto_read" -> context.putPrefBoolean("dual_auto_read", checked)
            "volume_page" -> context.putPrefBoolean(PreferKey.volumeKeyPage, checked)
            "keep_light" -> context.putPrefString(PreferKey.keepLight, if (checked) "-1" else "0")
        }
        renderReaderPrefs()
    }

    // ---- 设置根页 ----

    private fun renderSettings() {
        val rows = listOf(
            DualHubItem(
                "reader_ui",
                context.getString(R.string.dual_reader_ui_title),
                context.getString(R.string.dual_reader_ui_sub),
                R.drawable.ic_interface_setting,
                0xFF5B5BFF.toInt()
            ),
            DualHubItem(
                "reader_prefs",
                context.getString(R.string.dual_reader_prefs_title),
                context.getString(R.string.dual_reader_prefs_sub),
                R.drawable.ic_settings,
                0xFF0E8F9E.toInt()
            ),
            DualHubItem(
                "keymap",
                context.getString(R.string.dual_keymap_title),
                context.getString(R.string.dual_keymap_sub),
                R.drawable.ic_bookmark,
                0xFFC77A1A.toInt()
            ),
            DualHubItem(
                "tts",
                context.getString(R.string.dual_hub_tts_title),
                context.getString(R.string.dual_tts_manage_sub),
                R.drawable.ic_read_aloud,
                0xFFC04F9F.toInt()
            ),
            DualHubItem(
                "storage",
                context.getString(R.string.dual_hub_storage_title),
                context.getString(R.string.dual_storage_manage_sub),
                R.drawable.ic_storage_black_24dp,
                0xFF5C6274.toInt()
            ),
            DualHubItem(
                "backup",
                context.getString(R.string.dual_hub_backup_title),
                context.getString(R.string.dual_backup_manage_sub),
                R.drawable.ic_cfg_backup,
                0xFF3F7EE8.toInt()
            ),
            DualHubItem(
                "more",
                context.getString(R.string.dual_more_settings_title),
                context.getString(R.string.dual_more_settings_sub),
                R.drawable.ic_more,
                0xFF5C6274.toInt()
            ),
            DualHubItem(
                "about",
                context.getString(R.string.dual_about_title),
                context.getString(R.string.dual_about_sub),
                R.drawable.ic_cfg_about,
                0xFF5C6274.toInt()
            )
        )
        settingsAdapter.submit(rows)
    }

    // ---- 列表点击分发 ----

    private fun handleRowClick(item: DualRowItem) {
        if (page == Page.CHOOSER) {
            chooserOnPick?.invoke(item.id)
            return
        }
        if (page == Page.PADDING) {
            handlePaddingRowClick(item)
            return
        }
        if (page == Page.TIP) {
            handleTipRowClick(item)
            return
        }
        if (page == Page.FONT_SELECT) {
            selectFontItem(item)
            return
        }
        when (page) {
            Page.SETTINGS -> when (item.id) {
                "reader_ui" -> navigate(Page.APPEARANCE)
                "reader_prefs" -> navigate(Page.READER_PREFS)
                "keymap" -> navigate(Page.KEYMAP)
                "tts" -> navigate(Page.TTS)
                "storage" -> navigate(Page.STORAGE)
                "backup" -> navigate(Page.BACKUP)
                "more" -> navigate(Page.MORE)
                "about" -> navigate(Page.ABOUT)
            }

            Page.GROUPS -> {
                val group = item.payload as? BookGroup ?: return
                activeGroupId = group.groupId
                openRoot(Page.SHELF)
            }

            Page.SOURCES -> toggleBookSource(item, !item.checked)
            Page.REPLACE -> toggleReplaceRule(item, !item.checked)
            Page.RSS_SOURCES -> toggleRssSource(item, !item.checked)
            Page.RULE_SUB -> applyRuleSub(item)
            Page.DICT_RULES -> toggleDictRule(item, !item.checked)
            Page.TXT_RULES -> toggleTxtRule(item, !item.checked)

            Page.IMPORT -> toggleImportFile(item, !item.checked)
            Page.BACKUP -> when (item.id) {
                "webdav" -> showWebDavDialog()
                "backup_count" -> restoreFromBackup()
                else -> Unit
            }
            Page.DISCOVER -> when (val payload = item.payload) {
                is BookSourcePart -> toggleDiscoverSource(payload)
                is ExploreKind -> discoverExpandedSource?.let { openExploreKind(it, payload) }
            }
            Page.EXPLORE_BOOKS -> (item.payload as? SearchBook)?.let(::openOrAddSearchBook)
            Page.RSS -> (item.payload as? RssSource)?.let(::openRssSource)

            Page.RSS_SORTS -> {
                val pair = item.payload as? Pair<*, *> ?: return
                currentRssSortName = pair.first as? String ?: ""
                currentRssSortUrl = pair.second as? String ?: ""
                navigate(Page.RSS_ARTICLES)
            }

            Page.RSS_ARTICLES -> {
                val article = item.payload as? RssArticle ?: return
                markRssArticleRead(article)
                if (!embeddedUpper) {
                    currentRssSource?.let { source ->
                        host.onShelfOpenRssArticle(source, currentRssSortName, article)
                    }
                } else {
                    currentRssArticle = article
                    navigate(Page.RSS_READ)
                }
            }

            Page.READ_RECORDS, Page.BOOKMARKS -> {
                val book = item.payload as? Book
                if (book != null) {
                    host.onShelfBookActivated(book, inBookshelf = !book.isNotShelf)
                } else {
                    // 非书架书退出后可能已从数据库删除，但阅读记录/书签仍保留。
                    // 原版行为是在书籍不存在时进入搜索；双屏页也应保持同样行为。
                    openRecordSearch(item.title)
                }
            }

            Page.THEME -> {
                val config = item.payload as? ThemeConfig.Config ?: return
                host.onShelfApplyTheme(config)
            }

            Page.REMOTE_BOOKS -> {
                if (item.id == "__up__") {
                    remoteDir = remoteDir?.substringBeforeLast('/', "")
                        ?.takeIf { it.startsWith(AppWebDav.defaultBookWebDav?.rootBookUrl.orEmpty()) }
                    renderRemoteBooks()
                } else {
                    val remote = item.payload as? RemoteBook ?: return
                    if (remote.isDir) {
                        remoteDir = remote.path
                        renderRemoteBooks()
                    } else {
                        downloadRemoteBook(remote)
                    }
                }
            }

            Page.FILE_MANAGE -> {
                val file = item.payload as? File ?: return
                if (file.isDirectory) {
                    fileManageDir = file
                    renderFileManage()
                }
            }

            Page.KEYMAP -> {
                capturingAction = item.id
                renderKeymap()
            }

            Page.OTHER -> togglePref(item, !item.checked)
            Page.READER_PREFS -> toggleReaderPref(item, !item.checked)
            Page.MORE -> when (item.id) {
                "read_records" -> navigate(Page.READ_RECORDS)
                "dict_rules" -> navigate(Page.DICT_RULES)
                "txt_rules" -> navigate(Page.TXT_RULES)
                "theme" -> navigate(Page.THEME)
                "other" -> navigate(Page.OTHER)
                "remote" -> navigate(Page.REMOTE_BOOKS)
                "file" -> navigate(Page.FILE_MANAGE)
            }

            else -> Unit
        }
    }

    private fun openRecordSearch(bookName: String) {
        if (bookName.isBlank()) return
        host.lifecycleScope.launch {
            val book = withContext(Dispatchers.IO) {
                appDb.bookDao.findByName(bookName).firstOrNull()
            }
            if (book != null) {
                host.onShelfBookActivated(book, inBookshelf = !book.isNotShelf)
            } else {
                openSearchPage(bookName)
            }
        }
    }

    private fun handleRowSwitch(item: DualRowItem, checked: Boolean) {
        if (page == Page.READER_MORE) {
            updateReaderMorePref(item.id, checked)
            return
        }
        if (page == Page.PADDING) {
            when (item.id) {
                "header_line" -> {
                    ReadBookConfig.showHeaderLine = checked
                    notifyConfig(arrayListOf(2))
                    renderPaddingConfig()
                }

                "footer_line" -> {
                    ReadBookConfig.showFooterLine = checked
                    notifyConfig(arrayListOf(2))
                    renderPaddingConfig()
                }
            }
            return
        }
        when (page) {
            Page.SOURCES -> toggleBookSource(item, checked)
            Page.REPLACE -> toggleReplaceRule(item, checked)
            Page.RSS_SOURCES -> toggleRssSource(item, checked)
            Page.RULE_SUB -> toggleRuleSub(item, checked)
            Page.DICT_RULES -> toggleDictRule(item, checked)
            Page.TXT_RULES -> toggleTxtRule(item, checked)
            Page.IMPORT -> toggleImportFile(item, checked)
            Page.OTHER -> togglePref(item, checked)
            Page.READER_PREFS -> toggleReaderPref(item, checked)
            else -> Unit
        }
    }

    private fun handleRowEdit(item: DualRowItem) {
        when (page) {
            Page.SOURCES -> editBookSource(item)
            Page.REPLACE -> (item.payload as? ReplaceRule)?.let {
                openEditor(EditorMode.REPLACE_RULE, it, true)
            }
            Page.RSS_SOURCES -> editRssSource(item)
            Page.RULE_SUB -> (item.payload as? RuleSub)?.let {
                openEditor(EditorMode.RULE_SUB, it, true)
            }
            Page.DICT_RULES -> (item.payload as? DictRule)?.let {
                openEditor(EditorMode.DICT_RULE, it, true)
            }
            Page.TXT_RULES -> (item.payload as? TxtTocRule)?.let {
                openEditor(EditorMode.TXT_RULE, it, true)
            }
            Page.FILE_MANAGE -> deleteManagedFile(item.payload as? File)
            else -> Unit
        }
    }

    // ---- 阅读界面配置 ----

    private fun changeStyle(index: Int) {
        if (ReadBookConfig.styleSelect == index) return
        ReadBookConfig.styleSelect = index
        postConfigChanged(arrayListOf(1, 2, 5))
    }

    private fun setPageAnim(index: Int) {
        ReadBook.book?.setPageAnim(-1)
        ReadBookConfig.pageAnim = index
        postConfigChanged(arrayListOf(8, 5))
    }

    private fun pickWeight() {
        val labels = listOf(
            context.getString(R.string.dual_weight_light),
            context.getString(R.string.dual_weight_normal),
            context.getString(R.string.dual_weight_bold)
        )
        val current = when (ReadBookConfig.textBold) {
            2 -> 0
            1 -> 2
            else -> 1
        }
        requestChooser(
            title = context.getString(R.string.dual_cfg_weight),
            rows = labels.mapIndexed { index, label ->
                DualRowItem(
                    id = index.toString(),
                    title = label,
                    subtitle = if (index == current) context.getString(R.string.dual_tts_current) else "",
                    iconRes = R.drawable.ic_settings,
                    color = 0xFF5B5BFF.toInt()
                )
            }
        ) { id ->
            val which = id.toIntOrNull() ?: return@requestChooser
            ReadBookConfig.textBold = when (which) {
                0 -> 2
                2 -> 1
                else -> 0
            }
            postConfigChanged(arrayListOf(8, 9, 6))
            goBack()
        }
    }

    private fun pickFont() {
        navigate(Page.FONT_SELECT)
    }

    private fun pickIndent() {
        val items = context.resources.getStringArray(R.array.indent).toList()
        requestChooser(
            title = context.getString(R.string.text_indent),
            rows = items.mapIndexed { index, label ->
                DualRowItem(
                    id = index.toString(),
                    title = label,
                    iconRes = R.drawable.ic_settings,
                    color = 0xFFC77A1A.toInt()
                )
            }
        ) { id ->
            val index = id.toIntOrNull() ?: return@requestChooser
            ReadBookConfig.paragraphIndent = "　".repeat(index)
            postConfigChanged(arrayListOf(8, 5))
            goBack()
        }
    }

    private fun pickChineseMode() {
        val labels = context.resources.getStringArray(R.array.chinese_mode).toList()
        requestChooser(
            title = context.getString(R.string.chinese_converter),
            rows = labels.mapIndexed { index, label ->
                DualRowItem(
                    id = index.toString(),
                    title = label,
                    iconRes = R.drawable.ic_settings,
                    color = 0xFF7C5CFF.toInt()
                )
            }
        ) { id ->
            val index = id.toIntOrNull() ?: return@requestChooser
            AppConfig.chineseConverterType = index
            ChineseUtils.unLoad(*TransType.entries.toTypedArray())
            postConfigChanged(arrayListOf(5))
            goBack()
        }
    }

    private fun openAppearanceActionMenu() {
        val style = ReadBookConfig.configList.getOrNull(ReadBookConfig.styleSelect)
        requestChooser(
            title = context.getString(R.string.dual_reader_style_title),
            rows = listOf(
                DualRowItem(
                    id = "edit",
                    title = context.getString(R.string.edit),
                    iconRes = R.drawable.ic_edit,
                    color = 0xFF5B5BFF.toInt()
                ),
                DualRowItem(
                    id = "reset",
                    title = context.getString(R.string.reset),
                    iconRes = R.drawable.ic_settings,
                    color = 0xFFE07B39.toInt()
                )
            ),
            onPick = { id ->
                goBack()
                when (id) {
                    "edit" -> openEditor(EditorMode.READER_STYLE, style, true)
                    "reset" -> resetAppearance()
                }
            }
        )
    }

    private fun resetAppearance() {
        val old = ReadBookConfig.configList.getOrNull(ReadBookConfig.styleSelect)
        val index = ReadBookConfig.styleSelect
        if (index in ReadBookConfig.configList.indices) {
            ReadBookConfig.configList[index] = ReadBookConfig.Config(name = old?.name.orEmpty())
        }
        ReadBookConfig.save()
        context.toastOnUi(R.string.dual_saved)
        postConfigChanged(arrayListOf(1, 2, 5, 8))
    }

    private fun clearPadCursor() {
        val oldView = padCursorView
        val oldDrawable = padCursorDrawable
        if (oldView != null && oldDrawable != null) {
            oldView.overlay.remove(oldDrawable)
        }
        padCursorView = null
        padCursorDrawable = null
    }

    private fun setPadCursor(view: View?) {
        clearPadCursor()
        if (view == null) return
        val drawable = GradientDrawable().apply {
            setColor(Color.TRANSPARENT)
            setStroke(dp(2), DualTheme.ACCENT)
            cornerRadius = dp(8).toFloat()
        }
        padCursorView = view
        padCursorDrawable = drawable
        view.requestRectangleOnScreen(
            Rect(0, 0, view.width.coerceAtLeast(1), view.height.coerceAtLeast(1)),
            true
        )
        drawPadCursor()
    }

    private fun drawPadCursor() {
        val view = padCursorView ?: return
        val drawable = padCursorDrawable ?: return
        view.overlay.remove(drawable)
        if (view.width > 0 && view.height > 0) {
            drawable.setBounds(0, 0, view.width, view.height)
            view.overlay.add(drawable)
        } else {
            view.post {
                if (padCursorView === view) drawPadCursor()
            }
        }
    }

    private fun appearanceGroups(): List<List<PadTarget>> = appearanceBinding.run {
        listOf(
            listOf(btnWeight, btnFont, btnIndent, btnTraditional, btnMargin, btnInfo)
                .map { PadTarget(it, PadKind.BUTTON) },
            listOf(
                PadTarget(sbFontSize, PadKind.SLIDER),
                PadTarget(sbLetterSpacing, PadKind.SLIDER),
                PadTarget(sbLineSpacing, PadKind.SLIDER),
                PadTarget(sbParagraphSpacing, PadKind.SLIDER)
            ),
            listOf(btnAnim0, btnAnim1, btnAnim2, btnAnim3, btnAnim4)
                .map { PadTarget(it, PadKind.BUTTON) },
            listOf(
                PadTarget(rvStylePresets, PadKind.STYLE),
                PadTarget(swSharedLayout, PadKind.SWITCH),
                PadTarget(btnAppearanceReset, PadKind.BUTTON)
            )
        )
    }

    private fun resetAppearanceCursor() {
        appearanceGroupIndex = 0
        appearanceItemIndex = 0
        updateAppearanceCursor()
    }

    private fun updateAppearanceCursor() {
        val groups = appearanceGroups()
        appearanceGroupIndex = appearanceGroupIndex.coerceIn(0, groups.lastIndex)
        val group = groups[appearanceGroupIndex]
        appearanceItemIndex = appearanceItemIndex.coerceIn(0, group.lastIndex)
        setPadCursor(group[appearanceItemIndex].view)
    }

    private fun handleAppearanceKey(code: Int): Boolean {
        val groups = appearanceGroups()
        when (code) {
            KeyEvent.KEYCODE_DPAD_UP -> {
                appearanceGroupIndex = (appearanceGroupIndex - 1 + groups.size) % groups.size
                appearanceItemIndex = appearanceItemIndex.coerceAtMost(groups[appearanceGroupIndex].lastIndex)
                updateAppearanceCursor()
                return true
            }

            KeyEvent.KEYCODE_DPAD_DOWN -> {
                appearanceGroupIndex = (appearanceGroupIndex + 1) % groups.size
                appearanceItemIndex = appearanceItemIndex.coerceAtMost(groups[appearanceGroupIndex].lastIndex)
                updateAppearanceCursor()
                return true
            }

            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                val delta = if (code == KeyEvent.KEYCODE_DPAD_LEFT) -1 else 1
                val target = groups[appearanceGroupIndex][appearanceItemIndex]
                when (target.kind) {
                    PadKind.SLIDER -> {
                        val seekBar = target.view as? SeekBar ?: return true
                        seekBar.progress = (seekBar.progress + delta).coerceIn(0, seekBar.max)
                    }

                    PadKind.STYLE -> {
                        val count = ReadBookConfig.configList.size
                        if (count > 0) {
                            val next = (ReadBookConfig.styleSelect + delta + count) % count
                            changeStyle(next)
                            updateAppearanceCursor()
                        }
                    }

                    else -> {
                        appearanceItemIndex = (appearanceItemIndex + delta)
                            .coerceIn(0, groups[appearanceGroupIndex].lastIndex)
                        updateAppearanceCursor()
                    }
                }
                return true
            }
        }
        if (DualKeyBindings.matches(context, DualKeyBindings.DETAIL, code)) {
            openAppearanceActionMenu()
            return true
        }
        if (DualKeyBindings.matches(context, DualKeyBindings.CONFIRM, code)) {
            val target = groups[appearanceGroupIndex][appearanceItemIndex]
            when (target.kind) {
                PadKind.BUTTON -> target.view.performClick()
                PadKind.SLIDER -> {
                    val seekBar = target.view as? SeekBar
                    if (seekBar != null) {
                        seekBar.progress = (seekBar.progress + 1).coerceAtMost(seekBar.max)
                    }
                }

                PadKind.STYLE -> openEditor(
                    EditorMode.READER_STYLE,
                    ReadBookConfig.configList.getOrNull(ReadBookConfig.styleSelect),
                    true
                )

                PadKind.SWITCH -> {
                    val switch = target.view as? SwitchCompat
                    if (switch != null) switch.isChecked = !switch.isChecked
                }
            }
            return true
        }
        return false
    }

    private fun currentInputView(): View? {
        return binding.root.findFocus() ?: window?.currentFocus
    }

    private fun isImeVisible(): Boolean = ImeInputHelper.isImeVisible(binding.root)

    private fun hideSoftInput() {
        ImeInputHelper.hideSoftInput(currentInputView() ?: binding.root)
    }

    private fun hideSoftInputFrom(view: View?) {
        ImeInputHelper.hideSoftInput(view ?: currentInputView() ?: binding.root)
    }

    private fun showSoftInput(view: View) {
        ImeInputHelper.showSoftInput(view)
    }

    private fun bookEditGroupChip(): View {
        val ll = bookEditBinding.llEditGroups
        if (ll.childCount == 0) return ll
        bookEditGroupIndex = bookEditGroupIndex.coerceIn(0, ll.childCount - 1)
        return ll.getChildAt(bookEditGroupIndex)
    }

    private fun bookEditTargets(): List<View> = bookEditBinding.run {
        listOf(
            ivEditCover,
            etEditName,
            etEditAuthor,
            bookEditGroupChip(),
            etEditIntro,
            btnEditSave
        )
    }

    private fun resetBookEditCursor() {
        bookEditFieldIndex = 1
        bookEditGroupIndex = 0
        updateBookEditCursor()
    }

    private fun updateBookEditCursor() {
        val targets = bookEditTargets()
        bookEditFieldIndex = bookEditFieldIndex.coerceIn(0, targets.lastIndex)
        setPadCursor(targets[bookEditFieldIndex])
    }

    private fun handleBookEditKey(code: Int): Boolean {
        if (DualKeyBindings.matches(context, DualKeyBindings.BACK, code)) {
            hideSoftInput()
            clearPadCursor()
            goBack()
            return true
        }
        if (DualKeyBindings.matches(context, DualKeyBindings.CONFIRM, code)) {
            val target = bookEditTargets()[bookEditFieldIndex]
            when (bookEditFieldIndex) {
                0 -> openCoverPicker()
                1, 2, 4 -> showSoftInput(target)
                3 -> {
                    val groupsList = groups.filter { it.groupId > 0 }.sortedBy { it.order }
                    val index = bookEditGroupIndex
                    if (index == 0) {
                        editGroup = 0L
                    } else {
                        val group = groupsList.getOrNull(index - 1)
                        if (group != null) {
                            val selected = (editGroup and group.groupId) > 0
                            editGroup = if (selected) {
                                editGroup and group.groupId.inv()
                            } else {
                                editGroup or group.groupId
                            }
                        }
                    }
                    renderEditGroupChips()
                    updateBookEditCursor()
                }

                5 -> saveBookEdit()
            }
            return true
        }
        when (code) {
            KeyEvent.KEYCODE_DPAD_UP -> {
                hideSoftInput()
                bookEditFieldIndex = (bookEditFieldIndex - 1 + bookEditTargets().size) %
                    bookEditTargets().size
                updateBookEditCursor()
                return true
            }

            KeyEvent.KEYCODE_DPAD_DOWN -> {
                hideSoftInput()
                bookEditFieldIndex = (bookEditFieldIndex + 1) % bookEditTargets().size
                updateBookEditCursor()
                return true
            }

            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                if (bookEditFieldIndex == 3) {
                    val ll = bookEditBinding.llEditGroups
                    if (ll.childCount > 0) {
                        val delta = if (code == KeyEvent.KEYCODE_DPAD_LEFT) -1 else 1
                        bookEditGroupIndex = (bookEditGroupIndex + delta)
                            .coerceIn(0, ll.childCount - 1)
                        updateBookEditCursor()
                    }
                    return true
                }
                return false
            }
        }
        return false
    }

    private fun editorTargets(): List<View> = editorBinding.run {
        listOf(etEditor, btnEditorSave, btnEditorBack)
    }

    private fun updateEditorCursor() {
        val targets = editorTargets()
        editorFieldIndex = editorFieldIndex.coerceIn(0, targets.lastIndex)
        setPadCursor(targets[editorFieldIndex])
    }

    private fun handleEditorKey(code: Int): Boolean {
        if (DualKeyBindings.matches(context, DualKeyBindings.BACK, code)) {
            hideSoftInput()
            clearPadCursor()
            goBack()
            return true
        }
        if (DualKeyBindings.matches(context, DualKeyBindings.CONFIRM, code) &&
            editorFieldIndex == 1
        ) {
            hideSoftInput()
            saveEditor()
            return true
        }
        if (DualKeyBindings.matches(context, DualKeyBindings.CONFIRM, code)) {
            when (editorFieldIndex) {
                0 -> showSoftInput(editorBinding.etEditor)
                2 -> {
                    hideSoftInput()
                    clearPadCursor()
                    goBack()
                }
            }
            return true
        }
        when (code) {
            KeyEvent.KEYCODE_DPAD_UP -> {
                hideSoftInput()
                editorFieldIndex = (editorFieldIndex - 1 + editorTargets().size) %
                    editorTargets().size
                updateEditorCursor()
                return true
            }

            KeyEvent.KEYCODE_DPAD_DOWN -> {
                hideSoftInput()
                editorFieldIndex = (editorFieldIndex + 1) % editorTargets().size
                updateEditorCursor()
                return true
            }
        }
        return false
    }

    // ---- 弹窗：缓存 ----

    private fun setupCacheDialog(b: ViewDualDialogCacheBinding) = b.run {
        btnCacheClose.setOnClickListener { hideCacheDialog() }
        btnCacheCancel.setOnClickListener { hideCacheDialog() }
        btnCacheAll.setOnClickListener {
            cacheDialogFocus = 0
            setCacheDialogMode(true)
        }
        btnCacheRange.setOnClickListener {
            cacheDialogFocus = 1
            setCacheDialogMode(false)
        }
        btnCacheConfirm.setOnClickListener { confirmCacheDialog() }
    }

    private fun cacheDialogTargets(): List<View> = cacheDialogBinding.run {
        val targets = mutableListOf<View>()
        targets.add(btnCacheAll)
        targets.add(btnCacheRange)
        if (!cacheDialogAll) {
            targets.add(etCacheStart)
            targets.add(etCacheEnd)
        }
        targets.add(btnCacheCancel)
        targets.add(btnCacheConfirm)
        targets
    }

    private fun showCacheDialog(book: Book) {
        if (book.isLocal) {
            context.toastOnUi(R.string.dual_cache_local_unsupported)
            return
        }
        val b = cacheDialogBinding
        val total = book.totalChapterNum.coerceAtLeast(0)
        val defaultStart = (book.durChapterIndex + 1).coerceAtLeast(1).let {
            if (total > 0) it.coerceAtMost(total) else it
        }
        cacheDialogBook = book
        cacheDialogAll = total <= 0
        b.tvCacheDialogSubtitle.text = if (total > 0) {
            context.getString(R.string.dual_cache_subtitle, book.name, total)
        } else {
            context.getString(R.string.dual_cache_subtitle_unknown, book.name)
        }
        b.etCacheStart.setText(defaultStart.toString())
        b.etCacheEnd.setText(if (total > 0) total.toString() else "")
        b.tvCacheStatus.text = ""
        b.tvCacheStatus.visibility = View.GONE
        b.llCacheRange.visibility = if (cacheDialogAll) View.GONE else View.VISIBLE
        updateCacheOptionStyles()
        val metrics = context.resources.displayMetrics
        b.cacheDialogCard.layoutParams = b.cacheDialogCard.layoutParams.apply {
            width = minOf((metrics.widthPixels * 0.62f).toInt(), dp(500))
        }
        cacheDialogShowing = true
        cacheDialogFocus = if (cacheDialogAll) 0 else 1
        b.root.visibility = View.VISIBLE
        b.root.bringToFront()
        setModalBackdropBlur(true)
        updateCacheDialogFocus()
    }

    private fun hideCacheDialog() {
        if (!cacheDialogShowing) return
        val b = cacheDialogBinding
        cacheDialogShowing = false
        cacheDialogBook = null
        cacheDialogFocus = 0
        b.root.visibility = View.GONE
        hideSoftInputFrom(b.etCacheEnd)
        clearPadCursor()
        setModalBackdropBlur(false)
    }

    private fun setCacheDialogMode(all: Boolean) {
        cacheDialogAll = all
        val b = cacheDialogBinding
        b.llCacheRange.visibility = if (all) View.GONE else View.VISIBLE
        b.tvCacheStatus.visibility = View.GONE
        updateCacheOptionStyles()
        updateCacheDialogFocus()
    }

    private fun updateCacheOptionStyles() = cacheDialogBinding.run {
        val activeBackground = R.drawable.bg_dual_chip_active
        val normalBackground = R.drawable.bg_dual_chip
        btnCacheAll.setBackgroundResource(
            if (cacheDialogAll) activeBackground else normalBackground
        )
        btnCacheRange.setBackgroundResource(
            if (cacheDialogAll) normalBackground else activeBackground
        )
        btnCacheAll.setTextColor(
            if (cacheDialogAll) Color.WHITE
            else ContextCompat.getColor(context, R.color.primaryText)
        )
        btnCacheRange.setTextColor(
            if (cacheDialogAll) ContextCompat.getColor(context, R.color.primaryText)
            else Color.WHITE
        )
    }

    private fun updateCacheDialogFocus() {
        if (!cacheDialogShowing) return
        val targets = cacheDialogTargets()
        cacheDialogFocus = cacheDialogFocus.coerceIn(0, targets.lastIndex)
        val focused = targets[cacheDialogFocus]
        setPadCursor(focused)
        cacheDialogBinding.run {
            styleDialogActionButton(btnCacheCancel, focused === btnCacheCancel, false)
            styleDialogActionButton(btnCacheConfirm, focused === btnCacheConfirm, true)
        }
    }

    private fun moveCacheDialogFocus(delta: Int) {
        val targets = cacheDialogTargets()
        if (targets.isEmpty()) return
        cacheDialogFocus = (cacheDialogFocus + delta + targets.size) % targets.size
        updateCacheDialogFocus()
    }

    private fun activateCacheDialogTarget() {
        val target = cacheDialogTargets().getOrNull(cacheDialogFocus) ?: return
        if (target is EditText) {
            showSoftInput(target)
        } else {
            target.performClick()
        }
    }

    private fun handleCacheDialogKey(event: KeyEvent): Boolean {
        if (event.action != KeyEvent.ACTION_DOWN) return true
        val code = event.keyCode
        if (DualKeyBindings.matches(context, DualKeyBindings.BACK, code)) {
            if (event.repeatCount == 0) hideCacheDialog()
            return true
        }
        when (code) {
            KeyEvent.KEYCODE_DPAD_UP -> {
                moveCacheDialogFocus(-1)
                return true
            }

            KeyEvent.KEYCODE_DPAD_DOWN -> {
                moveCacheDialogFocus(1)
                return true
            }

            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                val current = cacheDialogTargets().getOrNull(cacheDialogFocus)
                if (current is EditText) return false
                moveCacheDialogFocus(if (code == KeyEvent.KEYCODE_DPAD_LEFT) -1 else 1)
                return true
            }
        }
        if (DualKeyBindings.matches(context, DualKeyBindings.CONFIRM, code) ||
            code == KeyEvent.KEYCODE_ENTER ||
            code == KeyEvent.KEYCODE_DPAD_CENTER ||
            code == KeyEvent.KEYCODE_NUMPAD_ENTER
        ) {
            if (event.repeatCount == 0) activateCacheDialogTarget()
            return true
        }
        return false
    }

    private fun confirmCacheDialog() {
        val book = cacheDialogBook ?: return
        val total = book.totalChapterNum.coerceAtLeast(0)
        val b = cacheDialogBinding
        val startIndex: Int
        val endIndex: Int
        if (cacheDialogAll) {
            startIndex = 0
            endIndex = if (total > 0) total - 1 else -1
        } else {
            if (total <= 0) {
                showCacheDialogError(context.getString(R.string.dual_cache_no_chapters))
                return
            }
            val defaultStart = (book.durChapterIndex + 1).coerceAtLeast(1).coerceAtMost(total)
            val start = b.etCacheStart.text?.toString()?.trim()?.toIntOrNull() ?: defaultStart
            val end = b.etCacheEnd.text?.toString()?.trim()?.toIntOrNull() ?: total
            if (start !in 1..total || end !in 1..total || start > end) {
                showCacheDialogError(context.getString(R.string.dual_cache_invalid_range, total))
                return
            }
            startIndex = start - 1
            endIndex = end - 1
        }
        CacheBook.start(host.hostContext, book, startIndex, endIndex)
        hideCacheDialog()
        context.toastOnUi(R.string.dual_cache_started)
    }

    private fun showCacheDialogError(message: String) {
        cacheDialogBinding.tvCacheStatus.text = message
        cacheDialogBinding.tvCacheStatus.visibility = View.VISIBLE
    }

    // ---- 弹窗：通用简单输入 ----

    private fun setupInputDialog(b: ViewDualDialogInputBinding) = b.run {
        btnInputDialogClose.setOnClickListener { hideInputDialog() }
        btnInputDialogCancel.setOnClickListener { hideInputDialog() }
        btnInputDialogSave.setOnClickListener { saveInputDialog() }
        etInputDialog.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                inputDialogFocus = 0
                updateInputDialogFocus()
            }
        }
    }

    private fun inputDialogTargets(): List<View> = inputDialogBinding.run {
        listOf(etInputDialog, btnInputDialogCancel, btnInputDialogSave)
    }

    private fun showInputDialog(
        title: String,
        hint: String,
        label: String,
        helper: String,
        value: String,
        multiline: Boolean,
        onSave: (String) -> Unit
    ) = inputDialogBinding.run {
        inputDialogOnSave = onSave
        inputDialogMultiline = multiline
        tvInputDialogTitle.text = title
        tvInputDialogSubtitle.text = hint
        tvInputDialogSubtitle.visibility = if (hint.isBlank()) View.GONE else View.VISIBLE
        tvInputDialogLabel.text = label
        tvInputDialogLabel.visibility = if (label.isBlank()) View.GONE else View.VISIBLE
        tvInputDialogHelper.text = helper
        tvInputDialogHelper.visibility = if (helper.isBlank()) View.GONE else View.VISIBLE
        etInputDialog.hint = if (label.isBlank()) null else label
        etInputDialog.setText(value)
        etInputDialog.setSelection(etInputDialog.text?.length ?: 0)
        if (multiline) {
            etInputDialog.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            etInputDialog.gravity = Gravity.TOP or Gravity.START
            etInputDialog.setHorizontallyScrolling(false)
            etInputDialog.setSingleLine(false)
            etInputDialog.minLines = 5
            etInputDialog.maxLines = 9
            etInputDialog.layoutParams = etInputDialog.layoutParams.apply {
                height = dp(170)
            }
        } else {
            etInputDialog.inputType = InputType.TYPE_CLASS_TEXT
            etInputDialog.gravity = Gravity.CENTER_VERTICAL or Gravity.START
            etInputDialog.setSingleLine(true)
            etInputDialog.layoutParams = etInputDialog.layoutParams.apply {
                height = ViewGroup.LayoutParams.WRAP_CONTENT
            }
        }
        val metrics = context.resources.displayMetrics
        inputDialogCard.layoutParams = inputDialogCard.layoutParams.apply {
            width = minOf(
                (metrics.widthPixels * if (multiline) 0.72f else 0.58f).toInt(),
                dp(if (multiline) 560 else 440)
            )
        }
        inputDialogShowing = true
        inputDialogFocus = 0
        root.visibility = View.VISIBLE
        root.bringToFront()
        setModalBackdropBlur(true)
        updateInputDialogFocus()
    }

    private fun hideInputDialog() {
        if (!inputDialogShowing) return
        val b = inputDialogBinding
        inputDialogShowing = false
        inputDialogOnSave = null
        b.root.visibility = View.GONE
        hideSoftInputFrom(b.etInputDialog)
        clearPadCursor()
        setModalBackdropBlur(false)
    }

    private fun saveInputDialog() {
        val value = inputDialogBinding.etInputDialog.text?.toString().orEmpty()
        inputDialogOnSave?.invoke(value)
    }

    private fun updateInputDialogFocus() {
        val targets = inputDialogTargets()
        inputDialogFocus = inputDialogFocus.coerceIn(0, targets.lastIndex)
        val focused = targets[inputDialogFocus]
        setPadCursor(focused)
        inputDialogBinding.run {
            styleDialogActionButton(btnInputDialogCancel, focused === btnInputDialogCancel, false)
            styleDialogActionButton(btnInputDialogSave, focused === btnInputDialogSave, true)
        }
    }

    private fun moveInputDialogFocus(delta: Int) {
        val targets = inputDialogTargets()
        if (targets.isEmpty()) return
        inputDialogFocus = (inputDialogFocus + delta + targets.size) % targets.size
        updateInputDialogFocus()
    }

    private fun activateInputDialogTarget() {
        val target = inputDialogTargets().getOrNull(inputDialogFocus) ?: return
        if (target is EditText) {
            showSoftInput(target)
        } else {
            target.performClick()
        }
    }

    private fun handleInputDialogKey(event: KeyEvent): Boolean {
        if (event.action != KeyEvent.ACTION_DOWN) return true
        val code = event.keyCode
        if (DualKeyBindings.matches(context, DualKeyBindings.BACK, code)) {
            if (event.repeatCount == 0) hideInputDialog()
            return true
        }
        when (code) {
            KeyEvent.KEYCODE_DPAD_UP -> {
                moveInputDialogFocus(-1)
                return true
            }

            KeyEvent.KEYCODE_DPAD_DOWN -> {
                moveInputDialogFocus(1)
                return true
            }

            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                val current = inputDialogTargets().getOrNull(inputDialogFocus)
                if (current is EditText) return false
                moveInputDialogFocus(if (code == KeyEvent.KEYCODE_DPAD_LEFT) -1 else 1)
                return true
            }
        }
        if (DualKeyBindings.matches(context, DualKeyBindings.CONFIRM, code) ||
            code == KeyEvent.KEYCODE_ENTER ||
            code == KeyEvent.KEYCODE_DPAD_CENTER ||
            code == KeyEvent.KEYCODE_NUMPAD_ENTER
        ) {
            if (event.repeatCount == 0) activateInputDialogTarget()
            return true
        }
        return false
    }

    // ---- 弹窗：WebDAV 配置 ----

    private fun setupWebDavDialog(b: ViewDualDialogWebdavBinding) = b.run {
        btnWebDavClose.setOnClickListener { hideWebDavDialog() }
        btnWebDavCancel.setOnClickListener { hideWebDavDialog() }
        btnWebDavPasswordToggle.setOnClickListener { toggleWebDavPasswordVisibility() }
        btnWebDavClear.setOnClickListener { confirmClearWebDav() }
        btnWebDavTest.setOnClickListener { testWebDavConfig() }
        btnWebDavSave.setOnClickListener { saveWebDavConfig() }
    }

    private fun webDavDialogTargets(): List<View> = webDavDialogBinding.run {
        val targets = mutableListOf<View>()
        targets.add(etWebDavUrl)
        targets.add(etWebDavAccount)
        targets.add(etWebDavPassword)
        targets.add(btnWebDavPasswordToggle)
        targets.add(etWebDavDir)
        targets.add(etWebDavDevice)
        if (btnWebDavClear.visibility == View.VISIBLE) targets.add(btnWebDavClear)
        targets.add(btnWebDavCancel)
        targets.add(btnWebDavTest)
        targets.add(btnWebDavSave)
        targets
    }

    private fun showWebDavDialog() = webDavDialogBinding.run {
        val url = context.getPrefString(PreferKey.webDavUrl).orEmpty().trim()
            .ifEmpty { AppWebDav.defaultWebDavUrl }
        val account = context.getPrefString(PreferKey.webDavAccount).orEmpty()
        val password = context.getPrefString(PreferKey.webDavPassword).orEmpty()
        val dir = AppConfig.webDavDir.orEmpty().ifBlank { "legado" }
        val device = AppConfig.webDavDeviceName.orEmpty().ifBlank { Build.MODEL }
        etWebDavUrl.setText(url)
        etWebDavAccount.setText(account)
        etWebDavPassword.setText(password)
        etWebDavDir.setText(dir)
        etWebDavDevice.setText(device)
        webDavPasswordVisible = false
        etWebDavPassword.inputType =
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        btnWebDavPasswordToggle.text = context.getString(R.string.dual_webdav_password_show)
        val configured = account.isNotBlank() || password.isNotBlank()
        btnWebDavClear.visibility = if (configured) View.VISIBLE else View.GONE
        val metrics = context.resources.displayMetrics
        webDavDialogCard.layoutParams = webDavDialogCard.layoutParams.apply {
            width = minOf((metrics.widthPixels * 0.78f).toInt(), dp(560))
        }
        when {
            AppWebDav.isOk -> setWebDavStatus(
                context.getString(R.string.dual_webdav_status_connected),
                Color.rgb(31, 148, 120)
            )

            configured -> setWebDavStatus(
                context.getString(R.string.dual_webdav_status_configured),
                Color.rgb(91, 91, 220)
            )

            else -> setWebDavStatus(
                context.getString(R.string.dual_webdav_status_unconfigured),
                ContextCompat.getColor(context, R.color.tv_text_summary)
            )
        }
        webDavDialogShowing = true
        webDavDialogGeneration++
        setWebDavBusy(false)
        webDavDialogFocus = 0
        root.visibility = View.VISIBLE
        root.bringToFront()
        setModalBackdropBlur(true)
        updateWebDavDialogFocus()
    }

    private fun hideWebDavDialog() {
        if (!webDavDialogShowing) return
        val b = webDavDialogBinding
        webDavDialogShowing = false
        webDavDialogGeneration++
        webDavDialogBusy = false
        b.root.visibility = View.GONE
        hideSoftInputFrom(b.etWebDavPassword)
        clearPadCursor()
        setModalBackdropBlur(false)
    }

    private fun updateWebDavDialogFocus() {
        val targets = webDavDialogTargets()
        webDavDialogFocus = webDavDialogFocus.coerceIn(0, targets.lastIndex)
        val focused = targets[webDavDialogFocus]
        setPadCursor(focused)
        webDavDialogBinding.run {
            styleDialogActionButton(btnWebDavClear, focused === btnWebDavClear, false, clear = true)
            styleDialogActionButton(btnWebDavCancel, focused === btnWebDavCancel, false)
            styleDialogActionButton(btnWebDavTest, focused === btnWebDavTest, false)
            styleDialogActionButton(btnWebDavSave, focused === btnWebDavSave, true)
        }
    }

    private fun moveWebDavDialogFocus(delta: Int) {
        val targets = webDavDialogTargets()
        if (targets.isEmpty()) return
        webDavDialogFocus = (webDavDialogFocus + delta + targets.size) % targets.size
        updateWebDavDialogFocus()
    }

    private fun activateWebDavDialogTarget() {
        val target = webDavDialogTargets().getOrNull(webDavDialogFocus) ?: return
        if (target is EditText) {
            showSoftInput(target)
            return
        }
        if (webDavDialogBusy && target !== webDavDialogBinding.btnWebDavCancel) return
        target.performClick()
    }

    private fun handleWebDavDialogKey(event: KeyEvent): Boolean {
        if (event.action != KeyEvent.ACTION_DOWN) return true
        val code = event.keyCode
        if (DualKeyBindings.matches(context, DualKeyBindings.BACK, code)) {
            if (event.repeatCount == 0) hideWebDavDialog()
            return true
        }
        when (code) {
            KeyEvent.KEYCODE_DPAD_UP -> {
                moveWebDavDialogFocus(-1)
                return true
            }

            KeyEvent.KEYCODE_DPAD_DOWN -> {
                moveWebDavDialogFocus(1)
                return true
            }

            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                val current = webDavDialogTargets().getOrNull(webDavDialogFocus)
                if (current is EditText) return false
                moveWebDavDialogFocus(if (code == KeyEvent.KEYCODE_DPAD_LEFT) -1 else 1)
                return true
            }
        }
        if (DualKeyBindings.matches(context, DualKeyBindings.CONFIRM, code) ||
            code == KeyEvent.KEYCODE_ENTER ||
            code == KeyEvent.KEYCODE_DPAD_CENTER ||
            code == KeyEvent.KEYCODE_NUMPAD_ENTER
        ) {
            if (event.repeatCount == 0) activateWebDavDialogTarget()
            return true
        }
        return false
    }

    private fun styleDialogActionButton(
        button: TextView,
        focused: Boolean,
        primary: Boolean,
        clear: Boolean = false
    ) {
        when {
            clear -> {
                button.setBackgroundResource(
                    if (focused) R.drawable.bg_dual_action_chip else 0
                )
                button.setTextColor(Color.parseColor("#FFC64545"))
            }

            primary -> {
                button.setBackgroundResource(R.drawable.bg_dual_primary_button)
                button.setTextColor(Color.WHITE)
            }

            focused -> {
                button.setBackgroundResource(R.drawable.bg_dual_action_chip)
                button.setTextColor(Color.parseColor("#FF2F2FB5"))
            }

            else -> {
                button.setBackgroundResource(R.drawable.bg_dual_button)
                button.setTextColor(ContextCompat.getColor(context, R.color.primaryText))
            }
        }
        button.isSelected = focused
    }

    private fun toggleWebDavPasswordVisibility() {
        val b = webDavDialogBinding
        webDavPasswordVisible = !webDavPasswordVisible
        b.etWebDavPassword.inputType = if (webDavPasswordVisible) {
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
        } else {
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        b.etWebDavPassword.setSelection(b.etWebDavPassword.text?.length ?: 0)
        b.btnWebDavPasswordToggle.text = context.getString(
            if (webDavPasswordVisible) R.string.dual_webdav_password_hide
            else R.string.dual_webdav_password_show
        )
    }

    private fun readWebDavInput(): WebDavFormInput? {
        val b = webDavDialogBinding
        val url = b.etWebDavUrl.text?.toString()?.trim().orEmpty()
        val account = b.etWebDavAccount.text?.toString()?.trim().orEmpty()
        val password = b.etWebDavPassword.text?.toString().orEmpty()
        val dir = b.etWebDavDir.text?.toString()?.trim()?.trim('/')?.ifBlank { "legado" } ?: "legado"
        val device = b.etWebDavDevice.text?.toString()?.trim()?.ifBlank { Build.MODEL } ?: Build.MODEL
        val error = when {
            url.isEmpty() || account.isEmpty() || password.isEmpty() ->
                R.string.dual_webdav_required

            !url.startsWith("http://", true) && !url.startsWith("https://", true) ->
                R.string.dual_webdav_invalid_url

            else -> null
        }
        if (error != null) {
            val message = context.getString(error)
            setWebDavStatus(message, Color.parseColor("#FFC64545"))
            context.toastOnUi(message)
            return null
        }
        return WebDavFormInput(url, account, password, dir, device)
    }

    private fun setWebDavStatus(text: String, color: Int) {
        webDavDialogBinding.tvWebDavStatus.text = text
        webDavDialogBinding.tvWebDavStatus.setTextColor(color)
    }

    private fun setWebDavBusy(busy: Boolean) {
        webDavDialogBusy = busy
        webDavDialogBinding.run {
            btnWebDavTest.alpha = if (busy) 0.55f else 1f
            btnWebDavSave.alpha = if (busy) 0.55f else 1f
            btnWebDavClear.alpha = if (busy) 0.55f else 1f
            btnWebDavPasswordToggle.alpha = if (busy) 0.55f else 1f
        }
    }

    private fun testWebDavConfig() {
        if (webDavDialogBusy) return
        val input = readWebDavInput() ?: return
        val generation = ++webDavDialogGeneration
        setWebDavBusy(true)
        setWebDavStatus(
            context.getString(R.string.dual_webdav_status_testing),
            Color.rgb(91, 91, 220)
        )
        host.lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                AppWebDav.testConfig(input.url, input.account, input.password, input.dir)
            }
            if (!webDavDialogShowing || generation != webDavDialogGeneration) return@launch
            setWebDavBusy(false)
            if (result.isSuccess) {
                setWebDavStatus(
                    context.getString(R.string.dual_webdav_status_test_ok),
                    Color.rgb(31, 148, 120)
                )
            } else {
                setWebDavStatus(
                    context.getString(
                        R.string.dual_webdav_status_failed,
                        result.exceptionOrNull()?.localizedMessage.orEmpty()
                    ),
                    Color.rgb(198, 69, 69)
                )
            }
        }
    }

    private fun saveWebDavConfig() {
        if (webDavDialogBusy) return
        val input = readWebDavInput() ?: return
        val generation = ++webDavDialogGeneration
        val oldUrl = context.getPrefString(PreferKey.webDavUrl)
        val oldAccount = context.getPrefString(PreferKey.webDavAccount)
        val oldPassword = context.getPrefString(PreferKey.webDavPassword)
        val oldDir = context.getPrefString(PreferKey.webDavDir)
        val oldDevice = context.getPrefString(PreferKey.webDavDeviceName)
        setWebDavBusy(true)
        setWebDavStatus(
            context.getString(R.string.dual_webdav_status_saving),
            Color.rgb(91, 91, 220)
        )
        host.lifecycleScope.launch {
            val test = withContext(Dispatchers.IO) {
                AppWebDav.testConfig(input.url, input.account, input.password, input.dir)
            }
            if (!webDavDialogShowing || generation != webDavDialogGeneration) return@launch
            if (test.isFailure) {
                setWebDavBusy(false)
                setWebDavStatus(
                    context.getString(
                        R.string.dual_webdav_status_failed,
                        test.exceptionOrNull()?.localizedMessage.orEmpty()
                    ),
                    Color.rgb(198, 69, 69)
                )
                return@launch
            }
            val applied = withContext(Dispatchers.IO) {
                context.putPrefString(PreferKey.webDavUrl, input.url)
                context.putPrefString(PreferKey.webDavAccount, input.account)
                context.putPrefString(PreferKey.webDavPassword, input.password)
                context.putPrefString(PreferKey.webDavDir, input.dir)
                context.putPrefString(PreferKey.webDavDeviceName, input.device)
                AppWebDav.upConfig()
                AppWebDav.isOk
            }
            if (!webDavDialogShowing || generation != webDavDialogGeneration) return@launch
            if (applied) {
                setWebDavBusy(false)
                hideWebDavDialog()
                context.toastOnUi(R.string.dual_webdav_saved)
                renderBackup()
                host.onShelfShowModuleContext("backup")
            } else {
                withContext(Dispatchers.IO) {
                    context.putPrefString(PreferKey.webDavUrl, oldUrl)
                    context.putPrefString(PreferKey.webDavAccount, oldAccount)
                    context.putPrefString(PreferKey.webDavPassword, oldPassword)
                    context.putPrefString(PreferKey.webDavDir, oldDir)
                    context.putPrefString(PreferKey.webDavDeviceName, oldDevice)
                    AppWebDav.upConfig()
                }
                if (!webDavDialogShowing || generation != webDavDialogGeneration) return@launch
                setWebDavBusy(false)
                setWebDavStatus(
                    context.getString(
                        R.string.dual_webdav_status_failed,
                        context.getString(R.string.dual_webdav_status_configured)
                    ),
                    Color.rgb(198, 69, 69)
                )
            }
        }
    }

    private fun confirmClearWebDav() {
        if (webDavDialogBusy) return
        binaryPrompt.show(
            title = context.getString(R.string.dual_webdav_clear),
            summary = context.getString(R.string.dual_webdav_clear_confirm),
            aLabel = context.getString(R.string.yes),
            bLabel = context.getString(R.string.no),
            onA = { clearWebDavConfigNow() },
            onB = {},
            onCancel = {}
        )
    }

    private fun clearWebDavConfigNow() {
        if (!webDavDialogShowing) return
        hideWebDavDialog()
        host.lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                context.removePref(PreferKey.webDavUrl)
                context.removePref(PreferKey.webDavAccount)
                context.removePref(PreferKey.webDavPassword)
                context.removePref(PreferKey.webDavDir)
                context.removePref(PreferKey.webDavDeviceName)
                AppWebDav.upConfig()
            }
            context.toastOnUi(R.string.dual_webdav_cleared)
            renderBackup()
            host.onShelfShowModuleContext("backup")
        }
    }

    private fun requestTextInput(
        title: String,
        hint: String,
        value: String,
        onSave: (String) -> Unit
    ) {
        showInputDialog(
            title = title,
            hint = hint,
            label = context.getString(R.string.dual_group_name),
            helper = context.getString(R.string.dual_input_group_helper),
            value = value,
            multiline = false,
            onSave = onSave
        )
    }

    private fun renderTextInput() = textInputBinding.run {
        tvTextTitle.text = textInputTitle
        tvTextHint.text = textInputHint
        tvTextHint.visibility = if (textInputHint.isBlank()) View.GONE else View.VISIBLE
        etTextInput.setText(textInputValue)
        etTextInput.setSelection(etTextInput.text?.length ?: 0)
    }

    private fun textInputTargets(): List<View> = textInputBinding.run {
        listOf(etTextInput, btnTextSave, btnTextBack)
    }

    private fun updateTextInputCursor() {
        val targets = textInputTargets()
        textInputFieldIndex = textInputFieldIndex.coerceIn(0, targets.lastIndex)
        setPadCursor(targets[textInputFieldIndex])
    }

    private fun saveTextInput() {
        hideSoftInput()
        val value = textInputBinding.etTextInput.text?.toString().orEmpty()
        textInputOnSave?.invoke(value)
    }

    private fun handleTextInputKey(code: Int): Boolean {
        if (DualKeyBindings.matches(context, DualKeyBindings.CONFIRM, code)) {
            when (textInputFieldIndex) {
                0 -> showSoftInput(textInputBinding.etTextInput)
                1 -> saveTextInput()
                2 -> {
                    hideSoftInput()
                    clearPadCursor()
                    goBack()
                }
            }
            return true
        }
        when (code) {
            KeyEvent.KEYCODE_DPAD_UP -> {
                hideSoftInput()
                val size = textInputTargets().size
                textInputFieldIndex = (textInputFieldIndex - 1 + size) % size
                updateTextInputCursor()
                return true
            }

            KeyEvent.KEYCODE_DPAD_DOWN -> {
                hideSoftInput()
                textInputFieldIndex = (textInputFieldIndex + 1) % textInputTargets().size
                updateTextInputCursor()
                return true
            }
        }
        return false
    }

    private fun notifyConfig(events: ArrayList<Int>) {
        ReadBookConfig.save()
        postEvent(EventBus.UP_CONFIG, events)
        host.onShelfRefreshReaderPreview()
    }

    private fun chooseNumber(
        title: String,
        max: Int,
        current: Int,
        onSet: (Int) -> Unit
    ) {
        val values = (0..max).toList()
        requestChooser(
            title = title,
            rows = values.map { value ->
                DualRowItem(
                    id = value.toString(),
                    title = value.toString(),
                    subtitle = if (value == current) context.getString(R.string.dual_tts_current) else "",
                    iconRes = R.drawable.ic_settings,
                    color = 0xFF0E8F9E.toInt()
                )
            }
        ) { id ->
            val value = id.toIntOrNull() ?: return@requestChooser
            onSet(value)
            goBack()
        }
    }

    private fun chooseOptions(
        title: String,
        labels: List<String>,
        currentIndex: Int,
        onChoose: (Int) -> Unit
    ) {
        requestChooser(
            title = title,
            rows = labels.mapIndexed { index, label ->
                DualRowItem(
                    id = index.toString(),
                    title = label,
                    subtitle = if (index == currentIndex) context.getString(R.string.dual_tts_current) else "",
                    iconRes = R.drawable.ic_settings,
                    color = 0xFF5B5BFF.toInt()
                )
            }
        ) { id ->
            val index = id.toIntOrNull() ?: return@requestChooser
            onChoose(index)
            goBack()
        }
    }

    private fun chooseModes(
        title: String,
        modes: LinkedHashMap<Int, String>,
        currentKey: Int?,
        onChoose: (Int) -> Unit
    ) {
        val entries = modes.entries.toList()
        val currentIndex = entries.indexOfFirst { it.key == currentKey }
        requestChooser(
            title = title,
            rows = entries.mapIndexed { index, entry ->
                DualRowItem(
                    id = index.toString(),
                    title = entry.value,
                    subtitle = if (index == currentIndex) context.getString(R.string.dual_tts_current) else "",
                    iconRes = R.drawable.ic_settings,
                    color = 0xFF3F7EE8.toInt()
                )
            }
        ) { id ->
            val index = id.toIntOrNull() ?: return@requestChooser
            entries.getOrNull(index)?.let { onChoose(it.key) }
            goBack()
        }
    }

    private fun paddingRow(
        id: String,
        sectionRes: Int,
        dirRes: Int,
        value: Int
    ): DualRowItem {
        return DualRowItem(
            id = id,
            title = context.getString(sectionRes) + " · " + context.getString(dirRes),
            subtitle = value.toString(),
            iconRes = R.drawable.ic_interface_setting,
            color = 0xFF5B5BFF.toInt(),
            trail = Trail.NONE
        )
    }

    private fun renderPaddingConfig() {
        configureListPage(title = context.getString(R.string.dual_cfg_margin))
        val rows = listOf(
            paddingRow("body_top", R.string.main_body, R.string.padding_top, ReadBookConfig.paddingTop),
            paddingRow("body_bottom", R.string.main_body, R.string.padding_bottom, ReadBookConfig.paddingBottom),
            paddingRow("body_left", R.string.main_body, R.string.padding_left, ReadBookConfig.paddingLeft),
            paddingRow("body_right", R.string.main_body, R.string.padding_right, ReadBookConfig.paddingRight),
            paddingRow("header_top", R.string.header, R.string.padding_top, ReadBookConfig.headerPaddingTop),
            paddingRow("header_bottom", R.string.header, R.string.padding_bottom, ReadBookConfig.headerPaddingBottom),
            paddingRow("header_left", R.string.header, R.string.padding_left, ReadBookConfig.headerPaddingLeft),
            paddingRow("header_right", R.string.header, R.string.padding_right, ReadBookConfig.headerPaddingRight),
            paddingRow("footer_top", R.string.footer, R.string.padding_top, ReadBookConfig.footerPaddingTop),
            paddingRow("footer_bottom", R.string.footer, R.string.padding_bottom, ReadBookConfig.footerPaddingBottom),
            paddingRow("footer_left", R.string.footer, R.string.padding_left, ReadBookConfig.footerPaddingLeft),
            paddingRow("footer_right", R.string.footer, R.string.padding_right, ReadBookConfig.footerPaddingRight),
            DualRowItem(
                id = "header_line",
                title = context.getString(R.string.header) + " · " + context.getString(R.string.showLine),
                subtitle = context.getString(if (ReadBookConfig.showHeaderLine) R.string.show else R.string.hide),
                iconRes = R.drawable.ic_interface_setting,
                color = 0xFF1F9478.toInt(),
                trail = Trail.SWITCH,
                checked = ReadBookConfig.showHeaderLine
            ),
            DualRowItem(
                id = "footer_line",
                title = context.getString(R.string.footer) + " · " + context.getString(R.string.showLine),
                subtitle = context.getString(if (ReadBookConfig.showFooterLine) R.string.show else R.string.hide),
                iconRes = R.drawable.ic_interface_setting,
                color = 0xFF1F9478.toInt(),
                trail = Trail.SWITCH,
                checked = ReadBookConfig.showFooterLine
            )
        )
        setListRows(rows, "")
    }

    private fun handlePaddingRowClick(item: DualRowItem) {
        when (item.id) {
            "body_top" -> chooseNumber(
                context.getString(R.string.main_body) + " · " + context.getString(R.string.padding_top),
                200, ReadBookConfig.paddingTop
            ) { ReadBookConfig.paddingTop = it; notifyConfig(arrayListOf(10, 5)) }

            "body_bottom" -> chooseNumber(
                context.getString(R.string.main_body) + " · " + context.getString(R.string.padding_bottom),
                100, ReadBookConfig.paddingBottom
            ) { ReadBookConfig.paddingBottom = it; notifyConfig(arrayListOf(10, 5)) }

            "body_left" -> chooseNumber(
                context.getString(R.string.main_body) + " · " + context.getString(R.string.padding_left),
                100, ReadBookConfig.paddingLeft
            ) { ReadBookConfig.paddingLeft = it; notifyConfig(arrayListOf(10, 5)) }

            "body_right" -> chooseNumber(
                context.getString(R.string.main_body) + " · " + context.getString(R.string.padding_right),
                100, ReadBookConfig.paddingRight
            ) { ReadBookConfig.paddingRight = it; notifyConfig(arrayListOf(10, 5)) }

            "header_top" -> chooseNumber(
                context.getString(R.string.header) + " · " + context.getString(R.string.padding_top),
                100, ReadBookConfig.headerPaddingTop
            ) { ReadBookConfig.headerPaddingTop = it; notifyConfig(arrayListOf(2)) }

            "header_bottom" -> chooseNumber(
                context.getString(R.string.header) + " · " + context.getString(R.string.padding_bottom),
                100, ReadBookConfig.headerPaddingBottom
            ) { ReadBookConfig.headerPaddingBottom = it; notifyConfig(arrayListOf(2)) }

            "header_left" -> chooseNumber(
                context.getString(R.string.header) + " · " + context.getString(R.string.padding_left),
                100, ReadBookConfig.headerPaddingLeft
            ) { ReadBookConfig.headerPaddingLeft = it; notifyConfig(arrayListOf(2)) }

            "header_right" -> chooseNumber(
                context.getString(R.string.header) + " · " + context.getString(R.string.padding_right),
                100, ReadBookConfig.headerPaddingRight
            ) { ReadBookConfig.headerPaddingRight = it; notifyConfig(arrayListOf(2)) }

            "footer_top" -> chooseNumber(
                context.getString(R.string.footer) + " · " + context.getString(R.string.padding_top),
                100, ReadBookConfig.footerPaddingTop
            ) { ReadBookConfig.footerPaddingTop = it; notifyConfig(arrayListOf(2)) }

            "footer_bottom" -> chooseNumber(
                context.getString(R.string.footer) + " · " + context.getString(R.string.padding_bottom),
                100, ReadBookConfig.footerPaddingBottom
            ) { ReadBookConfig.footerPaddingBottom = it; notifyConfig(arrayListOf(2)) }

            "footer_left" -> chooseNumber(
                context.getString(R.string.footer) + " · " + context.getString(R.string.padding_left),
                100, ReadBookConfig.footerPaddingLeft
            ) { ReadBookConfig.footerPaddingLeft = it; notifyConfig(arrayListOf(2)) }

            "footer_right" -> chooseNumber(
                context.getString(R.string.footer) + " · " + context.getString(R.string.padding_right),
                100, ReadBookConfig.footerPaddingRight
            ) { ReadBookConfig.footerPaddingRight = it; notifyConfig(arrayListOf(2)) }
        }
    }

    private fun titleModeLabels(): List<String> = listOf(
        context.getString(R.string.title_left),
        context.getString(R.string.title_center),
        context.getString(R.string.title_hide)
    )

    private fun tipLabel(value: Int): String {
        val names = ReadTipConfig.tipNames
        val index = ReadTipConfig.tipValues.indexOf(value)
        return if (index in names.indices) names[index] else names[ReadTipConfig.none]
    }

    private fun hexColor(color: Int): String {
        return String.format(Locale.US, "#%06X", 0xFFFFFF and color)
    }

    private fun tipColorLabel(): String {
        val color = ReadTipConfig.tipColor
        return if (color == 0) {
            ReadTipConfig.tipColorNames.firstOrNull().orEmpty()
        } else {
            hexColor(color)
        }
    }

    private fun tipDividerColorLabel(): String {
        val color = ReadTipConfig.tipDividerColor
        return when (color) {
            -1, 0 -> ReadTipConfig.tipDividerColorNames.getOrElse(color + 1) { "" }
            else -> hexColor(color)
        }
    }

    private fun renderTipConfig() {
        configureListPage(title = context.getString(R.string.dual_cfg_info))
        val headerModes = ReadTipConfig.getHeaderModes(context)
        val footerModes = ReadTipConfig.getFooterModes(context)
        val titleLabels = titleModeLabels()
        val rows = listOf(
            DualRowItem(
                "title_mode",
                context.getString(R.string.body_title),
                titleLabels.getOrElse(ReadBookConfig.titleMode) { titleLabels.first() },
                R.drawable.ic_interface_setting,
                0xFF5B5BFF.toInt()
            ),
            DualRowItem(
                "title_size",
                context.getString(R.string.title_font_size),
                ReadBookConfig.titleSize.toString(),
                R.drawable.ic_interface_setting,
                0xFF5B5BFF.toInt()
            ),
            DualRowItem(
                "title_top",
                context.getString(R.string.title_margin_top),
                ReadBookConfig.titleTopSpacing.toString(),
                R.drawable.ic_interface_setting,
                0xFF5B5BFF.toInt()
            ),
            DualRowItem(
                "title_bottom",
                context.getString(R.string.title_margin_bottom),
                ReadBookConfig.titleBottomSpacing.toString(),
                R.drawable.ic_interface_setting,
                0xFF5B5BFF.toInt()
            ),
            DualRowItem(
                "header_mode",
                context.getString(R.string.header) + " · " + context.getString(R.string.show_hide),
                headerModes[ReadTipConfig.headerMode].orEmpty(),
                R.drawable.ic_interface_setting,
                0xFF1F9478.toInt()
            ),
            DualRowItem(
                "footer_mode",
                context.getString(R.string.footer) + " · " + context.getString(R.string.show_hide),
                footerModes[ReadTipConfig.footerMode].orEmpty(),
                R.drawable.ic_interface_setting,
                0xFF1F9478.toInt()
            ),
            DualRowItem(
                "header_left",
                context.getString(R.string.header) + " · " + context.getString(R.string.left),
                tipLabel(ReadTipConfig.tipHeaderLeft),
                R.drawable.ic_interface_setting,
                0xFF1F9478.toInt()
            ),
            DualRowItem(
                "header_middle",
                context.getString(R.string.header) + " · " + context.getString(R.string.middle),
                tipLabel(ReadTipConfig.tipHeaderMiddle),
                R.drawable.ic_interface_setting,
                0xFF1F9478.toInt()
            ),
            DualRowItem(
                "header_right",
                context.getString(R.string.header) + " · " + context.getString(R.string.right),
                tipLabel(ReadTipConfig.tipHeaderRight),
                R.drawable.ic_interface_setting,
                0xFF1F9478.toInt()
            ),
            DualRowItem(
                "footer_left",
                context.getString(R.string.footer) + " · " + context.getString(R.string.left),
                tipLabel(ReadTipConfig.tipFooterLeft),
                R.drawable.ic_interface_setting,
                0xFF1F9478.toInt()
            ),
            DualRowItem(
                "footer_middle",
                context.getString(R.string.footer) + " · " + context.getString(R.string.middle),
                tipLabel(ReadTipConfig.tipFooterMiddle),
                R.drawable.ic_interface_setting,
                0xFF1F9478.toInt()
            ),
            DualRowItem(
                "footer_right",
                context.getString(R.string.footer) + " · " + context.getString(R.string.right),
                tipLabel(ReadTipConfig.tipFooterRight),
                R.drawable.ic_interface_setting,
                0xFF1F9478.toInt()
            ),
            DualRowItem(
                "tip_color",
                context.getString(R.string.text_color),
                tipColorLabel(),
                R.drawable.ic_interface_setting,
                0xFFC77A1A.toInt()
            ),
            DualRowItem(
                "tip_divider_color",
                context.getString(R.string.tip_divider_color),
                tipDividerColorLabel(),
                R.drawable.ic_interface_setting,
                0xFFC77A1A.toInt()
            )
        )
        setListRows(rows, "")
    }

    private fun clearTipValue(value: Int) {
        if (value == ReadTipConfig.none) return
        if (ReadTipConfig.tipHeaderLeft == value) ReadTipConfig.tipHeaderLeft = ReadTipConfig.none
        if (ReadTipConfig.tipHeaderMiddle == value) ReadTipConfig.tipHeaderMiddle = ReadTipConfig.none
        if (ReadTipConfig.tipHeaderRight == value) ReadTipConfig.tipHeaderRight = ReadTipConfig.none
        if (ReadTipConfig.tipFooterLeft == value) ReadTipConfig.tipFooterLeft = ReadTipConfig.none
        if (ReadTipConfig.tipFooterMiddle == value) ReadTipConfig.tipFooterMiddle = ReadTipConfig.none
        if (ReadTipConfig.tipFooterRight == value) ReadTipConfig.tipFooterRight = ReadTipConfig.none
    }

    private fun chooseTipSlot(title: String, currentValue: Int, set: (Int) -> Unit) {
        val names = ReadTipConfig.tipNames
        val values = ReadTipConfig.tipValues
        val currentIndex = values.indexOf(currentValue)
        requestChooser(
            title = title,
            rows = names.mapIndexed { index, name ->
                DualRowItem(
                    id = index.toString(),
                    title = name,
                    subtitle = if (index == currentIndex) context.getString(R.string.dual_tts_current) else "",
                    iconRes = R.drawable.ic_settings,
                    color = 0xFF1F9478.toInt()
                )
            }
        ) { id ->
            val index = id.toIntOrNull() ?: return@requestChooser
            val value = values.getOrNull(index) ?: return@requestChooser
            clearTipValue(value)
            set(value)
            notifyConfig(arrayListOf(2, 6))
            goBack()
        }
    }

    private fun handleTipRowClick(item: DualRowItem) {
        when (item.id) {
            "title_mode" -> chooseOptions(
                context.getString(R.string.body_title),
                titleModeLabels(),
                ReadBookConfig.titleMode
            ) { index ->
                ReadBookConfig.titleMode = index
                notifyConfig(arrayListOf(5))
            }

            "title_size" -> chooseNumber(
                context.getString(R.string.title_font_size),
                10, ReadBookConfig.titleSize
            ) { ReadBookConfig.titleSize = it; notifyConfig(arrayListOf(8, 5)) }

            "title_top" -> chooseNumber(
                context.getString(R.string.title_margin_top),
                100, ReadBookConfig.titleTopSpacing
            ) { ReadBookConfig.titleTopSpacing = it; notifyConfig(arrayListOf(8, 5)) }

            "title_bottom" -> chooseNumber(
                context.getString(R.string.title_margin_bottom),
                100, ReadBookConfig.titleBottomSpacing
            ) { ReadBookConfig.titleBottomSpacing = it; notifyConfig(arrayListOf(8, 5)) }

            "header_mode" -> chooseModes(
                context.getString(R.string.header),
                ReadTipConfig.getHeaderModes(context),
                ReadTipConfig.headerMode
            ) { ReadTipConfig.headerMode = it; notifyConfig(arrayListOf(2)) }

            "footer_mode" -> chooseModes(
                context.getString(R.string.footer),
                ReadTipConfig.getFooterModes(context),
                ReadTipConfig.footerMode
            ) { ReadTipConfig.footerMode = it; notifyConfig(arrayListOf(2)) }

            "header_left" -> chooseTipSlot(
                context.getString(R.string.header) + " · " + context.getString(R.string.left),
                ReadTipConfig.tipHeaderLeft
            ) { ReadTipConfig.tipHeaderLeft = it }

            "header_middle" -> chooseTipSlot(
                context.getString(R.string.header) + " · " + context.getString(R.string.middle),
                ReadTipConfig.tipHeaderMiddle
            ) { ReadTipConfig.tipHeaderMiddle = it }

            "header_right" -> chooseTipSlot(
                context.getString(R.string.header) + " · " + context.getString(R.string.right),
                ReadTipConfig.tipHeaderRight
            ) { ReadTipConfig.tipHeaderRight = it }

            "footer_left" -> chooseTipSlot(
                context.getString(R.string.footer) + " · " + context.getString(R.string.left),
                ReadTipConfig.tipFooterLeft
            ) { ReadTipConfig.tipFooterLeft = it }

            "footer_middle" -> chooseTipSlot(
                context.getString(R.string.footer) + " · " + context.getString(R.string.middle),
                ReadTipConfig.tipFooterMiddle
            ) { ReadTipConfig.tipFooterMiddle = it }

            "footer_right" -> chooseTipSlot(
                context.getString(R.string.footer) + " · " + context.getString(R.string.right),
                ReadTipConfig.tipFooterRight
            ) { ReadTipConfig.tipFooterRight = it }

            "tip_color" -> {
                val labels = mutableListOf(ReadTipConfig.tipColorNames.firstOrNull().orEmpty())
                val values = mutableListOf(0)
                listOf(
                    0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFF808080.toInt(),
                    0xFFD32F2F.toInt(), 0xFF1976D2.toInt(), 0xFF388E3C.toInt()
                ).forEach { color ->
                    labels.add(hexColor(color))
                    values.add(color)
                }
                val currentIndex = values.indexOf(ReadTipConfig.tipColor).coerceAtLeast(0)
                chooseOptions(
                    context.getString(R.string.text_color),
                    labels,
                    currentIndex
                ) { index ->
                    values.getOrNull(index)?.let { ReadTipConfig.tipColor = it }
                    notifyConfig(arrayListOf(2))
                }
            }

            "tip_divider_color" -> {
                val labels = mutableListOf(
                    ReadTipConfig.tipDividerColorNames.getOrElse(0) { "" },
                    ReadTipConfig.tipDividerColorNames.getOrElse(1) { "" }
                )
                val values = mutableListOf(-1, 0)
                listOf(
                    0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFF808080.toInt(),
                    0xFFD32F2F.toInt(), 0xFF1976D2.toInt()
                ).forEach { color ->
                    labels.add(hexColor(color))
                    values.add(color)
                }
                val currentIndex = values.indexOf(ReadTipConfig.tipDividerColor).coerceAtLeast(0)
                chooseOptions(
                    context.getString(R.string.tip_divider_color),
                    labels,
                    currentIndex
                ) { index ->
                    values.getOrNull(index)?.let { ReadTipConfig.tipDividerColor = it }
                    notifyConfig(arrayListOf(2))
                }
            }
        }
    }

    private fun renderFontSelect() {
        configureListPage(title = context.getString(R.string.select_font))
        val systemFonts = context.resources.getStringArray(R.array.system_typefaces)
        val localDir = File(context.getExternalFilesDir(null), "font")
        val localFonts = localDir.listFiles { file ->
            file.isFile && file.name.matches(Regex("(?i).*\\.[ot]tf"))
        }?.sortedBy { it.name }.orEmpty()
        val currentPath = ReadBookConfig.textFont
        val rows = mutableListOf<DualRowItem>()
        systemFonts.forEachIndexed { index, name ->
            rows.add(
                DualRowItem(
                    id = "system:$index",
                    title = name,
                    subtitle = if (currentPath.isBlank() && AppConfig.systemTypefaces == index) {
                        context.getString(R.string.dual_tts_current)
                    } else {
                        ""
                    },
                    iconRes = R.drawable.ic_settings,
                    color = 0xFF0E8F9E.toInt()
                )
            )
        }
        localFonts.forEach { file ->
            rows.add(
                DualRowItem(
                    id = "local:${file.absolutePath}",
                    title = file.name,
                    subtitle = if (currentPath == file.absolutePath) {
                        context.getString(R.string.dual_tts_current)
                    } else {
                        file.absolutePath
                    },
                    iconRes = R.drawable.ic_settings,
                    color = 0xFFC77A1A.toInt()
                )
            )
        }
        setListRows(rows, context.getString(R.string.dual_font))
    }

    private fun selectFontItem(item: DualRowItem) {
        val id = item.id
        when {
            id.startsWith("system:") -> {
                val index = id.removePrefix("system:").toIntOrNull() ?: return
                AppConfig.systemTypefaces = index
                ReadBookConfig.textFont = ""
                postConfigChanged(arrayListOf(2, 5))
                goBack()
            }

            id.startsWith("local:") -> {
                ReadBookConfig.textFont = id.removePrefix("local:")
                postConfigChanged(arrayListOf(2, 5))
                goBack()
            }
        }
    }

    private fun postConfigChanged(events: ArrayList<Int>) {
        ReadBookConfig.save()
        postEvent(EventBus.UP_CONFIG, events)
        upAppearanceValues()
        host.onShelfRefreshReaderPreview()
    }

    fun upAppearanceState() {
        if (page == Page.APPEARANCE) upAppearanceValues()
    }

    private fun upAppearanceValues() = appearanceBinding.run {
        updatingAppearance = true
        val fontIndex = AppConfig.systemTypefaces
        val systemFonts = context.resources.getStringArray(R.array.system_typefaces)
        val weight = when (ReadBookConfig.textBold) {
            2 -> context.getString(R.string.dual_weight_light)
            1 -> context.getString(R.string.dual_weight_bold)
            else -> context.getString(R.string.dual_weight_normal)
        }
        val fontName = if (ReadBookConfig.textFont.isBlank()) {
            systemFonts.getOrElse(fontIndex) { systemFonts.firstOrNull().orEmpty() }
        } else {
            ReadBookConfig.textFont.substringAfterLast('/')
        }
        val indentCount = ReadBookConfig.paragraphIndent.length
        val cnMode = when (AppConfig.chineseConverterType) {
            1 -> context.getString(R.string.dual_cn_traditional_to_simplified)
            2 -> context.getString(R.string.dual_cn_simplified_to_traditional)
            else -> context.getString(R.string.dual_cn_off)
        }
        val infoConfig = ReadBookConfig.config
        val infoCount = listOf(
            infoConfig.tipHeaderLeft,
            infoConfig.tipHeaderMiddle,
            infoConfig.tipHeaderRight,
            infoConfig.tipFooterLeft,
            infoConfig.tipFooterMiddle,
            infoConfig.tipFooterRight
        ).count { it != 0 }
        btnWeight.text = "${context.getString(R.string.dual_cfg_weight)}\n$weight"
        btnFont.text = "${context.getString(R.string.dual_font)}\n$fontName"
        btnIndent.text = "${context.getString(R.string.text_indent)}\n$indentCount"
        btnTraditional.text = "${context.getString(R.string.dual_cfg_chinese)}\n$cnMode"
        btnMargin.text = "${context.getString(R.string.dual_cfg_margin)}\n${ReadBookConfig.paddingLeft}/${ReadBookConfig.paddingTop}"
        btnInfo.text = "${context.getString(R.string.dual_cfg_info)}\n$infoCount/6"
        sbFontSize.progress = (ReadBookConfig.textSize - 5).coerceIn(0, sbFontSize.max)
        tvFsValue.text = formatInt((sbFontSize.progress + 5).toFloat())
        sbLetterSpacing.progress =
            ((ReadBookConfig.letterSpacing * 100).toInt() + 50).coerceIn(0, sbLetterSpacing.max)
        tvLetterValue.text = formatFloat((sbLetterSpacing.progress - 50) / 100f)
        sbLineSpacing.progress = ReadBookConfig.lineSpacingExtra.coerceIn(0, sbLineSpacing.max)
        tvLineValue.text = formatFloat((sbLineSpacing.progress - 10) / 10f)
        sbParagraphSpacing.progress = ReadBookConfig.paragraphSpacing.coerceIn(0, sbParagraphSpacing.max)
        tvParaValue.text = formatFloat(sbParagraphSpacing.progress / 10f)
        swSharedLayout.isChecked = ReadBookConfig.shareLayout
        val anims = listOf(btnAnim0, btnAnim1, btnAnim2, btnAnim3, btnAnim4)
        val animRes = listOf(
            R.string.page_anim_cover,
            R.string.page_anim_slide,
            R.string.page_anim_simulation,
            R.string.page_anim_scroll,
            R.string.page_anim_none
        )
        anims.forEachIndexed { index, view ->
            view.text = context.getString(animRes[index])
            val selected = ReadBookConfig.pageAnim == index
            view.setBackgroundResource(
                if (selected) R.drawable.bg_dual_chip_active else R.drawable.bg_dual_chip
            )
            view.setTextColor(
                ContextCompat.getColor(
                    context,
                    if (selected) android.R.color.white else R.color.primaryText
                )
            )
        }
        styleAdapter.submit(ReadBookConfig.configList, ReadBookConfig.styleSelect)
        updatingAppearance = false
    }

    // ---- 书籍详情 / 编辑器 ----

    private fun setupEditorCallbacks() = Unit

    private fun openEditor(mode: EditorMode, payload: Any?, edit: Boolean) {
        editorMode = mode
        editorPayload = payload
        editorIsEdit = edit
        if (!edit && (mode == EditorMode.BOOK_SOURCE || mode == EditorMode.RSS_SOURCE)) {
            val title = context.getString(
                if (mode == EditorMode.BOOK_SOURCE) R.string.dual_book_source_import
                else R.string.dual_import_rss_source
            )
            val hint = context.getString(
                if (mode == EditorMode.BOOK_SOURCE) R.string.dual_book_source_import_hint
                else R.string.dual_rss_source_import_hint
            )
            val label = context.getString(
                if (mode == EditorMode.BOOK_SOURCE) R.string.dual_input_source_content
                else R.string.dual_subscription_source_content
            )
            showInputDialog(
                title = title,
                hint = hint,
                label = label,
                helper = context.getString(R.string.dual_source_import_helper),
                value = "",
                multiline = true
            ) { raw ->
                saveEditorContent(raw) {
                    hideInputDialog()
                    when (mode) {
                        EditorMode.BOOK_SOURCE -> {
                            renderSources(preservePosition = true)
                            host.onShelfShowModuleContext("sources")
                        }

                        EditorMode.RSS_SOURCE -> {
                            renderRssSources()
                            host.onShelfShowModuleContext("rss_source")
                        }

                        else -> Unit
                    }
                }
            }
            return
        }
        navigate(Page.EDITOR)
    }

    private fun editorModuleKey(): String {
        return when (editorMode) {
            EditorMode.BOOK_SOURCE -> "sources"
            EditorMode.RSS_SOURCE -> "rss_source"
            EditorMode.RULE_SUB -> "rule_sub"
            EditorMode.REPLACE_RULE -> "replace"
            EditorMode.READER_STYLE -> "more"
            EditorMode.DICT_RULE, EditorMode.TXT_RULE -> "more"
            null -> "more"
        }
    }

    private fun renderEditor() = editorBinding.run {
        val mode = editorMode ?: return
        tvEditorTitle.text = when (mode) {
            EditorMode.BOOK_SOURCE -> context.getString(
                if (editorIsEdit) R.string.book_source_manage else R.string.dual_book_source_import
            )
            EditorMode.RSS_SOURCE -> context.getString(
                if (editorIsEdit) R.string.rss_source else R.string.dual_import_rss_source
            )
            EditorMode.REPLACE_RULE -> context.getString(
                if (editorIsEdit) R.string.dual_hub_replace_title else R.string.dual_new_rule
            )
            EditorMode.DICT_RULE -> context.getString(
                if (editorIsEdit) R.string.dual_more_rows_dict_rules else R.string.dual_new_dict_rule
            )
            EditorMode.TXT_RULE -> context.getString(
                if (editorIsEdit) R.string.dual_more_rows_txt_rules else R.string.dual_new_txt_rule
            )
            EditorMode.RULE_SUB -> context.getString(
                if (editorIsEdit) R.string.dual_hub_rule_sub_title else R.string.dual_new_rule_sub
            )
            EditorMode.READER_STYLE -> context.getString(R.string.dual_reader_style_title)
        }
        tvEditorHint.text = when (mode) {
            EditorMode.BOOK_SOURCE -> context.getString(R.string.dual_book_source_import_hint)
            EditorMode.RSS_SOURCE -> context.getString(R.string.dual_rss_source_import_hint)
            EditorMode.REPLACE_RULE -> context.getString(R.string.dual_replace_rule_edit_hint)
            EditorMode.DICT_RULE -> context.getString(R.string.dual_dict_rule_edit_hint)
            EditorMode.TXT_RULE -> context.getString(R.string.dual_txt_rule_edit_hint)
            EditorMode.RULE_SUB -> context.getString(R.string.dual_rule_sub_edit_hint)
            EditorMode.READER_STYLE -> context.getString(R.string.dual_reader_style_hint)
        }
        etEditor.setText(
            when {
                editorIsEdit && editorPayload != null -> GSON.toJson(editorPayload)
                mode == EditorMode.REPLACE_RULE -> GSON.toJson(ReplaceRule())
                mode == EditorMode.DICT_RULE -> GSON.toJson(DictRule())
                mode == EditorMode.TXT_RULE -> GSON.toJson(TxtTocRule())
                mode == EditorMode.RULE_SUB -> GSON.toJson(RuleSub())
                mode == EditorMode.READER_STYLE -> GSON.toJson(ReadBookConfig.Config())
                else -> ""
            }
        )
    }

    private fun saveEditor() {
        saveEditorContent(editorBinding.etEditor.text?.toString()?.trim().orEmpty())
    }

    private fun saveEditorContent(raw: String, onSuccess: (() -> Unit)? = null) {
        val mode = editorMode ?: return
        if (raw.isEmpty()) {
            context.toastOnUi(R.string.dual_editor_empty)
            return
        }
        val payload = editorPayload
        val edit = editorIsEdit
        runIo({
            var content = raw
            if ((mode == EditorMode.BOOK_SOURCE || mode == EditorMode.RSS_SOURCE) &&
                content.startsWith("http", ignoreCase = true)
            ) {
                val request = okhttp3.Request.Builder().url(content).build()
                val response = io.legado.app.help.http.okHttpClient.newCall(request).execute()
                content = response.use { it.body?.string().orEmpty() }
            }
            when (mode) {
                EditorMode.BOOK_SOURCE -> {
                    val sources = if (content.trimStart().startsWith("[")) {
                        GSON.fromJsonArray<BookSource>(content).getOrThrow()
                    } else {
                        listOf(GSON.fromJsonObject<BookSource>(content).getOrThrow())
                    }
                    if (sources.isEmpty()) error(context.getString(R.string.dual_editor_invalid))
                    if (edit && payload is BookSource) {
                        val oldUrl = payload.bookSourceUrl
                        val newUrl = sources.first().bookSourceUrl
                        if (oldUrl != newUrl) appDb.bookSourceDao.delete(oldUrl)
                    }
                    SourceHelp.insertBookSource(*sources.toTypedArray())
                }

                EditorMode.RSS_SOURCE -> {
                    val sources = if (content.trimStart().startsWith("[")) {
                        GSON.fromJsonArray<RssSource>(content).getOrThrow()
                    } else {
                        listOf(GSON.fromJsonObject<RssSource>(content).getOrThrow())
                    }
                    if (sources.isEmpty()) error(context.getString(R.string.dual_editor_invalid))
                    if (edit && payload is RssSource) {
                        val oldUrl = payload.sourceUrl
                        val newUrl = sources.first().sourceUrl
                        if (oldUrl != newUrl) appDb.rssSourceDao.delete(oldUrl)
                    }
                    SourceHelp.insertRssSource(*sources.toTypedArray())
                    if (edit && payload is RssSource &&
                        currentRssSource?.sourceUrl == payload.sourceUrl
                    ) {
                        pendingRssSourceAfterEdit = sources.first()
                    }
                    rssSourcesDirty = true
                    rssManageDirty = true
                }

                EditorMode.REPLACE_RULE -> {
                    val rule = if (content.trimStart().startsWith("[")) {
                        GSON.fromJsonArray<ReplaceRule>(content).getOrThrow().firstOrNull()
                    } else {
                        GSON.fromJsonObject<ReplaceRule>(content).getOrThrow()
                    } ?: error(context.getString(R.string.dual_editor_invalid))
                    appDb.replaceRuleDao.insert(rule)
                }

                EditorMode.DICT_RULE -> {
                    val rule = if (content.trimStart().startsWith("[")) {
                        GSON.fromJsonArray<DictRule>(content).getOrThrow().firstOrNull()
                    } else {
                        GSON.fromJsonObject<DictRule>(content).getOrThrow()
                    } ?: error(context.getString(R.string.dual_editor_invalid))
                    appDb.dictRuleDao.insert(rule)
                }

                EditorMode.TXT_RULE -> {
                    val rule = if (content.trimStart().startsWith("[")) {
                        GSON.fromJsonArray<TxtTocRule>(content).getOrThrow().firstOrNull()
                    } else {
                        GSON.fromJsonObject<TxtTocRule>(content).getOrThrow()
                    } ?: error(context.getString(R.string.dual_editor_invalid))
                    appDb.txtTocRuleDao.insert(rule)
                }

                EditorMode.RULE_SUB -> {
                    val rule = if (content.trimStart().startsWith("[")) {
                        GSON.fromJsonArray<RuleSub>(content).getOrThrow().firstOrNull()
                    } else {
                        GSON.fromJsonObject<RuleSub>(content).getOrThrow()
                    } ?: error(context.getString(R.string.dual_editor_invalid))
                    appDb.ruleSubDao.insert(rule)
                }

                EditorMode.READER_STYLE -> {
                    val config = if (content.trimStart().startsWith("[")) {
                        GSON.fromJsonArray<ReadBookConfig.Config>(content).getOrThrow().firstOrNull()
                    } else {
                        GSON.fromJsonObject<ReadBookConfig.Config>(content).getOrThrow()
                    } ?: error(context.getString(R.string.dual_editor_invalid))
                    val index = ReadBookConfig.styleSelect
                    if (index in ReadBookConfig.configList.indices) {
                        ReadBookConfig.configList[index] = config
                    } else {
                        ReadBookConfig.configList.add(config)
                    }
                    ReadBookConfig.save()
                    postEvent(EventBus.UP_CONFIG, arrayListOf(1, 2, 5, 8))
                }
            }
        }, {
            context.toastOnUi(R.string.dual_saved)
            editorPayload = null
            editorIsEdit = false
            pendingRssSourceAfterEdit?.let { source ->
                currentRssSource = source
                rssArticles = emptyList()
                rssArticlesKey = null
                pendingRssSourceAfterEdit = null
            }
            if (onSuccess != null) onSuccess() else goBack()
        }, {
            context.toastOnUi(R.string.dual_editor_invalid)
        })
    }

    private fun setupModalChooser() = binding.run {
        rvModalRows.itemAnimator = null
        rvModalRows.layoutManager = LinearLayoutManager(context)
        rvModalRows.adapter = modalAdapter
    }

    private fun renderModalChooser() = binding.run {
        modalAdapter.submit(chooserRows)
        tvModalTitle.text = chooserTitle
        tvModalSummary.text = chooserSummary
        tvModalSummary.visibility = if (chooserSummary.isBlank()) View.GONE else View.VISIBLE
        val screenWidth = context.resources.displayMetrics.widthPixels
        modalCard.layoutParams = modalCard.layoutParams.apply {
            width = minOf((screenWidth * 0.52f).toInt(), dp(390))
        }
        val params = rvModalRows.layoutParams
        params.height = if (chooserRows.size > 7) dp(7 * 48) else ViewGroup.LayoutParams.WRAP_CONTENT
        rvModalRows.layoutParams = params
        modalOverlay.visibility = View.VISIBLE
        rvModalRows.scrollToPosition(0)
        setModalBackdropBlur(true)
    }

    private fun hideModalChooser() {
        binding.modalOverlay.visibility = View.GONE
        setModalBackdropBlur(false)
    }

    private fun setModalBackdropBlur(enabled: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        if (enabled && binding.pageHost.childCount > 0) {
            val radius = dp(18).toFloat()
            binding.mainContent.setRenderEffect(
                RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP)
            )
        } else {
            binding.mainContent.setRenderEffect(null)
        }
    }

    private fun handleModalItemClick(item: DualRowItem) {
        val hostCb = hostModalCallback
        if (hostCb != null) {
            closeHostModal()
            hostCb(item.id)
            return
        }
        chooserOnPick?.invoke(item.id)
    }

    private fun handleHostModalKey(code: Int, event: KeyEvent): Boolean {
        when {
            code == KeyEvent.KEYCODE_DPAD_UP -> {
                modalAdapter.setSelected((modalAdapter.selectedPositionIndex() - 1).coerceAtLeast(0))
                binding.rvModalRows.scrollToPosition(modalAdapter.selectedPositionIndex())
                return true
            }

            code == KeyEvent.KEYCODE_DPAD_DOWN -> {
                modalAdapter.setSelected(
                    (modalAdapter.selectedPositionIndex() + 1)
                        .coerceAtMost(modalAdapter.itemCount() - 1)
                )
                binding.rvModalRows.scrollToPosition(modalAdapter.selectedPositionIndex())
                return true
            }

            DualKeyBindings.matches(context, DualKeyBindings.BACK, code) -> {
                val back = hostModalBackCallback
                closeHostModal()
                back?.invoke()
                return true
            }

            DualKeyBindings.matches(context, DualKeyBindings.CONFIRM, code) -> {
                if (event.repeatCount == 0) {
                    val id = modalAdapter.itemAt(modalAdapter.selectedPositionIndex())?.id
                    val cb = hostModalCallback
                    closeHostModal()
                    if (id != null) cb?.invoke(id)
                }
                return true
            }

            else -> return false
        }
    }

    private fun closeHostModal() {
        val keepPage = hostModalHasPage
        hostModalCallback = null
        hostModalBackCallback = null
        hostModalHasPage = false
        hideModalChooser()
        if (!keepPage) {
            host.onUpperSecondaryClosed()
        }
    }

    private fun handleModalKey(code: Int, event: KeyEvent): Boolean {
        if (modalAdapter.itemCount() == 0) {
            return true
        }
        when {
            code == KeyEvent.KEYCODE_DPAD_UP -> {
                modalAdapter.setSelected((modalAdapter.selectedPositionIndex() - 1).coerceAtLeast(0))
                binding.rvModalRows.scrollToPosition(modalAdapter.selectedPositionIndex())
                return true
            }

            code == KeyEvent.KEYCODE_DPAD_DOWN -> {
                modalAdapter.setSelected(
                    (modalAdapter.selectedPositionIndex() + 1)
                        .coerceAtMost(modalAdapter.itemCount() - 1)
                )
                binding.rvModalRows.scrollToPosition(modalAdapter.selectedPositionIndex())
                return true
            }

            DualKeyBindings.matches(context, DualKeyBindings.CONFIRM, code) -> {
                if (event.repeatCount == 0) modalAdapter.activateSelected()
                return true
            }

            else -> return false
        }
    }

    private fun renderKeymap() {
        configureListPage(
            title = context.getString(R.string.dual_keymap_title),
            summary = context.getString(R.string.dual_keymap_note)
        )
        val rows = DualKeyBindings.actions.map { def ->
            val capturing = capturingAction == def.id
            DualRowItem(
                id = def.id,
                title = context.getString(def.titleRes),
                subtitle = if (capturing) {
                    context.getString(R.string.dual_key_capturing)
                } else {
                    DualKeyBindings.label(DualKeyBindings.getKey(context, def.id))
                },
                iconRes = R.drawable.ic_settings,
                color = if (capturing) 0xFF5B5BFF.toInt() else 0xFF0E8F9E.toInt(),
                trail = Trail.CHEVRON
            )
        }
        setListRows(rows, "")
    }

    // ---- 关于 ----

    private fun setupAboutPage() = aboutBinding.run {
        btnAboutBack.setOnClickListener { goBack() }
        cardAboutGithub.setOnClickListener { openAboutGithub() }
        cardAboutQq.setOnClickListener { copyAboutQqNumber() }
        cardAboutUpdate.setOnClickListener { checkAboutUpdate() }
    }

    private fun renderAboutPage() = aboutBinding.run {
        tvAboutVersion.text =
            context.getString(R.string.dual_about_version, appInfo.versionName)
        renderAboutUpdateState()
    }

    private fun renderAboutUpdateState() {
        aboutBinding.tvAboutUpdateState.text =
            context.getString(R.string.dual_about_update_state, appInfo.versionName)
    }

    private fun checkAboutUpdate() {
        if (updateCheckRunning || isUpdateDialogShowing()) return
        updateCheckRunning = true
        aboutBinding.tvAboutUpdateState.setText(R.string.dual_update_checking)
        AppUpdate.update.check(host.lifecycleScope)
            .onSuccess { info ->
                updateOverlay().show(info) {
                    renderAboutUpdateState()
                }
            }
            .onError { error ->
                renderAboutUpdateState()
                val message = error.localizedMessage ?: ""
                if (message.contains("已是最新版本")) {
                    updateOverlay().showLatest(appInfo.versionName) {
                        renderAboutUpdateState()
                    }
                } else {
                    context.toastOnUi(
                        context.getString(R.string.dual_update_check_failed, message)
                    )
                }
            }
            .onFinally {
                updateCheckRunning = false
            }
    }

    private fun handleAboutKey(code: Int): Boolean {
        return when {
            DualKeyBindings.matches(context, DualKeyBindings.CONFIRM, code) -> {
                checkAboutUpdate()
                true
            }

            DualKeyBindings.matches(context, DualKeyBindings.DETAIL, code) -> {
                openAboutGithub()
                true
            }

            DualKeyBindings.matches(context, DualKeyBindings.MULTI, code) -> {
                copyAboutQqNumber()
                true
            }

            code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_DOWN -> {
                val delta = dp(72) * if (code == KeyEvent.KEYCODE_DPAD_DOWN) 1 else -1
                aboutBinding.svAboutContent.smoothScrollBy(0, delta)
                true
            }

            code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT -> true
            else -> false
        }
    }

    private fun openAboutGithub() {
        context.openUrl(context.getString(R.string.dual_about_github_url))
    }

    private fun copyAboutQqNumber() {
        context.sendToClip(context.getString(R.string.dual_about_qq_number))
    }

    private fun renderStaticText(titleRes: Int, content: String) = staticBinding.run {
        tvStaticTitle.setText(titleRes)
        llStaticContent.removeAllViews()
        val text = TextView(context)
        text.text = content
        text.textSize = 14f
        text.setTextColor(ContextCompat.getColor(context, R.color.primaryText))
        text.setLineSpacing(dp(4).toFloat(), 1f)
        text.setPadding(dp(4), dp(4), dp(4), dp(12))
        llStaticContent.addView(text)
    }

    // ---- 宿主回调 ----

    fun openBookEditFromHost() {
        val book = displayBooks.firstOrNull { it.bookUrl == selectedUrl }
            ?: books.firstOrNull { it.bookUrl == selectedUrl }
            ?: displayBooks.firstOrNull()
        if (book != null) openBookEdit(book)
    }

    fun restorePageAfterConfigChanged() {
        if (page == Page.APPEARANCE) upAppearanceValues()
    }

    // ---- 格式化 ----

    private fun formatDuration(millis: Long): String {
        if (millis <= 0) return context.getString(R.string.dual_duration_seconds, 0)
        val totalSeconds = millis / 1000
        if (totalSeconds < 60) {
            return context.getString(R.string.dual_duration_seconds, totalSeconds)
        }
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        if (hours <= 0) return context.getString(R.string.dual_duration_minutes, minutes)
        return if (minutes == 0L) {
            context.getString(R.string.dual_duration_hours, hours)
        } else {
            context.getString(R.string.dual_duration_hours_minutes, hours, minutes)
        }
    }

    private fun formatRelativeTime(millis: Long): String {
        return DateUtils.getRelativeTimeSpanString(
            millis,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS,
            DateUtils.FORMAT_ABBREV_RELATIVE
        ).toString()
    }

    private fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(Locale.US, "%.0f KB", kb)
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.1f MB", mb)
    }

    private fun formatSpeed(value: Int): String = formatFloat((value + 5) / 10f)

    private fun formatFloat(value: Float): String = String.format(Locale.US, "%.1f", value)

    private fun formatInt(value: Float): String = value.toInt().toString()

    // ---- 按键 ----

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        return handleKey(event) || super.dispatchKeyEvent(event)
    }

    override fun onBackPressed() {
        if (isImeVisible()) {
            hideSoftInput()
            return
        }
        when {
            webDavDialogShowing -> hideWebDavDialog()
            inputDialogShowing -> hideInputDialog()
            searchDialogShowing -> hideSearchDialog()
            cacheDialogShowing -> hideCacheDialog()
            else -> goBack()
        }
    }

    fun handleKey(event: KeyEvent): Boolean {
        screenshotResultOverlay?.takeIf { it.isShowing }?.let {
            return it.handleKey(event)
        }
        updateDialogOverlay?.takeIf { it.isShowing }?.let {
            return it.handleKey(event)
        }
        coverPickerDialog?.takeIf { it.isShowing }?.let {
            return it.handleKey(event)
        }
        if (!embeddedUpper &&
            event.action == KeyEvent.ACTION_DOWN &&
            event.repeatCount == 0 &&
            event.keyCode == KeyEvent.KEYCODE_BUTTON_SELECT
        ) {
            host.onShelfScreenshotRequested()
            return true
        }
        if (event.action == KeyEvent.ACTION_DOWN &&
            event.repeatCount == 0 &&
            ImeInputHelper.isBackKey(context, event.keyCode) &&
            isImeVisible()
        ) {
            hideSoftInput()
            return true
        }
        if (binaryPrompt.isShowing) {
            return binaryPrompt.handleKey(event)
        }
        if (webDavDialogShowing) {
            return handleWebDavDialogKey(event)
        }
        if (inputDialogShowing) {
            return handleInputDialogKey(event)
        }
        if (searchDialogShowing) {
            return handleSearchDialogKey(event)
        }
        if (cacheDialogShowing) {
            return handleCacheDialogKey(event)
        }
        if (!embeddedUpper && host.isUpperSecondaryActive()) {
            return host.handleUpperSecondaryKey(event)
        }
        if (event.action != KeyEvent.ACTION_DOWN) return true
        val code = event.keyCode
        if (hostModalCallback != null) {
            return handleHostModalKey(code, event)
        }
        val capture = capturingAction
        if (capture != null) {
            if (event.repeatCount == 0) {
                DualKeyBindings.setKey(context, capture, code)
                capturingAction = null
                context.toastOnUi(R.string.dual_key_bound)
                if (page == Page.KEYMAP) renderKeymap()
            }
            return true
        }
        if (DualKeyBindings.matches(context, DualKeyBindings.BACK, code)) {
            if (event.repeatCount != 0) return true
            // 同一物理按键可能同时经上屏分发和下屏窗口到达，避免一次返回退两层。
            if (event.eventTime != 0L && event.eventTime == lastBackEventTime) return true
            lastBackEventTime = event.eventTime
            if (sourceTypeFilterFocused) {
                clearSourceTypeFilterFocus()
            } else if (headerFocus >= 0) {
                clearHeaderFocus()
            } else if (page == Page.SHELF && multiMode) {
                toggleMulti(false)
            } else if (page == Page.SHELF &&
                shelfPageBinding.searchRow.visibility == View.VISIBLE
            ) {
                hideSoftInputFrom(shelfPageBinding.etShelfSearch)
                closeSearch()
            } else {
                goBack()
            }
            return true
        }
        if (page == Page.CHOOSER) {
            return handleModalKey(code, event)
        }
        if (event.repeatCount == 0 && !embeddedUpper && stack.size == 1) {
            if (DualKeyBindings.matches(context, DualKeyBindings.TAB_PREV, code)) {
                switchTab(-1)
                return true
            }
            if (DualKeyBindings.matches(context, DualKeyBindings.TAB_NEXT, code)) {
                switchTab(1)
                return true
            }
            if (DualKeyBindings.matches(context, DualKeyBindings.MANAGE, code)) {
                openRoot(Page.MANAGE)
                return true
            }
        }
        when (page) {
            Page.SHELF -> return handleShelfKey(code, event)
            Page.EXPLORE_BOOKS -> return handleExploreGridKey(code, event)
            Page.DISCOVER -> return handleDiscoverKey(code, event)
            Page.MANAGE -> return handleManageKey(code)
            Page.SETTINGS -> return handleSettingsKey(code)
            Page.GROUPS, Page.SOURCES, Page.IMPORT, Page.REPLACE, Page.BACKUP,
            Page.STORAGE, Page.RSS, Page.RSS_SORTS,
            Page.RSS_ARTICLES, Page.RSS_SOURCES, Page.RULE_SUB, Page.READ_RECORDS,
            Page.BOOKMARKS, Page.DICT_RULES, Page.TXT_RULES, Page.THEME, Page.OTHER,
            Page.MORE, Page.REMOTE_BOOKS, Page.FILE_MANAGE, Page.READER_PREFS,
            Page.KEYMAP, Page.CHOOSER, Page.PADDING, Page.TIP, Page.FONT_SELECT,
            Page.READER_MORE -> return handleListKey(code, event)

            Page.TTS -> return handleTtsKey(code)
            Page.ABOUT -> return handleAboutKey(code)
            Page.APPEARANCE -> return handleAppearanceKey(code)
            Page.BOOK_EDIT -> return handleBookEditKey(code)
            Page.EDITOR -> return handleEditorKey(code)
            Page.TEXT_INPUT -> return handleTextInputKey(code)
            else -> return when {
                code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_DOWN ||
                    code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT -> true

                DualKeyBindings.matches(context, DualKeyBindings.CONFIRM, code) ||
                    DualKeyBindings.matches(context, DualKeyBindings.DETAIL, code) ||
                    DualKeyBindings.matches(context, DualKeyBindings.MULTI, code) -> true
                else -> false
            }
        }
    }

    private fun switchTab(delta: Int) {
        val tabs = listOf(Page.SHELF, Page.DISCOVER, Page.RSS, Page.MANAGE, Page.SETTINGS)
        val current = activeRootTab()
        val index = tabs.indexOf(current).let { if (it < 0) 0 else it }
        openRoot(tabs[(index + delta + tabs.size) % tabs.size])
    }

    private fun handleShelfKey(code: Int, event: KeyEvent): Boolean {
        if (headerFocus >= 0) return handleHeaderFocusKey(code, event)
        if (code == KeyEvent.KEYCODE_DPAD_UP) {
            val span = (shelfPageBinding.rvShelf.layoutManager as? GridLayoutManager)?.spanCount ?: 4
            if (displayBooks.indexOfFirst { it.bookUrl == selectedUrl } < span) {
                val buttons = visibleHeaderActions()
                val index = if (multiMode) buttons.indexOf(shelfPageBinding.btnMultiSelectAll)
                    else buttons.indexOfFirst { it.tag == activeGroupId }
                setHeaderFocus(index.coerceAtLeast(0))
                return true
            }
        }
        val confirm = DualKeyBindings.matches(context, DualKeyBindings.CONFIRM, code)
        val detail = DualKeyBindings.matches(context, DualKeyBindings.DETAIL, code)
        val multi = DualKeyBindings.matches(context, DualKeyBindings.MULTI, code)
        val isDpad = code == KeyEvent.KEYCODE_DPAD_LEFT ||
            code == KeyEvent.KEYCODE_DPAD_RIGHT ||
            code == KeyEvent.KEYCODE_DPAD_UP ||
            code == KeyEvent.KEYCODE_DPAD_DOWN
        if (multiMode) {
            when {
                confirm -> {
                    if (event.repeatCount != 0) return true
                    selectedBook()?.let { handleShelfBookClick(it) }
                    return true
                }

                multi -> {
                    if (event.repeatCount == 0) assignCheckedToGroup()
                    return true
                }

                detail -> {
                    if (event.repeatCount == 0) {
                        val allSelected = displayBooks.isNotEmpty() &&
                            displayBooks.all { checked.contains(it.bookUrl) }
                        openShelfMultiMenu(allSelected)
                    }
                    return true
                }

                isDpad -> {
                    moveShelfSelection(code)
                    return true
                }
            }
            return false
        }
        when {
            isDpad -> {
                moveShelfSelection(code)
                return true
            }

            confirm -> {
                if (event.repeatCount != 0) return true
                val book = selectedBook() ?: displayBooks.firstOrNull()
                if (book != null) {
                    if (book.bookUrl == selectedUrl) {
                        host.onShelfBookActivated(book)
                    } else {
                        selectedUrl = book.bookUrl
                        shelfAdapter.setSelected(book.bookUrl)
                        host.onShelfBookSelected(book)
                    }
                }
                return true
            }

            detail -> {
                if (event.repeatCount == 0) {
                    val book = selectedBook() ?: displayBooks.firstOrNull()
                    if (book != null) openShelfBookMenu(book)
                }
                return true
            }

            multi -> {
                if (event.repeatCount == 0) toggleMulti(true)
                return true
            }

            else -> return false
        }
    }

    private fun selectedBook(): Book? {
        return displayBooks.firstOrNull { it.bookUrl == selectedUrl }
    }

    private fun moveShelfSelection(code: Int) {
        if (displayBooks.isEmpty()) return
        val span = (shelfPageBinding.rvShelf.layoutManager as? GridLayoutManager)?.spanCount ?: 4
        val current = displayBooks.indexOfFirst { it.bookUrl == selectedUrl }.let {
            if (it < 0) 0 else it
        }
        val next = when (code) {
            KeyEvent.KEYCODE_DPAD_LEFT -> current - 1
            KeyEvent.KEYCODE_DPAD_RIGHT -> current + 1
            KeyEvent.KEYCODE_DPAD_UP -> current - span
            KeyEvent.KEYCODE_DPAD_DOWN -> current + span
            else -> current
        }.coerceIn(0, displayBooks.lastIndex)
        val book = displayBooks[next]
        if (book.bookUrl != selectedUrl) {
            selectedUrl = book.bookUrl
            shelfAdapter.setSelected(book.bookUrl)
            host.onShelfBookSelected(book)
            shelfPageBinding.rvShelf.scrollToPosition(next)
        }
    }

    private fun handleManageKey(code: Int): Boolean {
        return handleHubKey(hubAdapter, managePageBinding.rvHub, code)
    }

    private fun handleSettingsKey(code: Int): Boolean {
        return handleHubKey(settingsAdapter, settingsBinding.rvHub, code)
    }

    private fun handleHubKey(
        adapter: DualHubAdapter,
        rv: RecyclerView,
        code: Int
    ): Boolean {
        if (adapter.itemCount() == 0) return true
        when {
            code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT ||
                code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_DOWN -> {
                val current = adapter.selectedPositionIndex()
                val next = when (code) {
                    KeyEvent.KEYCODE_DPAD_LEFT -> current - 1
                    KeyEvent.KEYCODE_DPAD_RIGHT -> current + 1
                    KeyEvent.KEYCODE_DPAD_UP -> current - 2
                    KeyEvent.KEYCODE_DPAD_DOWN -> current + 2
                    else -> current
                }.coerceIn(0, adapter.itemCount() - 1)
                adapter.setSelected(next)
                rv.scrollToPosition(next)
                return true
            }

            DualKeyBindings.matches(context, DualKeyBindings.CONFIRM, code) -> {
                adapter.activateSelected()
                return true
            }

            else -> return false
        }
    }

    private fun openDiscoverSourceMenu(part: BookSourcePart) {
        val rows = mutableListOf<DualRowItem>()
        rows.add(
            DualRowItem(
                id = "edit",
                title = context.getString(R.string.edit),
                iconRes = R.drawable.ic_edit,
                color = 0xFF5B5BFF.toInt()
            )
        )
        rows.add(
            DualRowItem(
                id = "top",
                title = context.getString(R.string.to_top),
                iconRes = R.drawable.ic_arrow_drop_up,
                color = 0xFF3F7EE8.toInt()
            )
        )
        if (part.hasLoginUrl) {
            rows.add(
                DualRowItem(
                    id = "login",
                    title = context.getString(R.string.login),
                    iconRes = R.drawable.ic_settings,
                    color = 0xFFC04F9F.toInt()
                )
            )
        }
        rows.add(
            DualRowItem(
                id = "check",
                title = "检验此源",
                iconRes = R.drawable.ic_dual_check_source,
                color = 0xFF5B5BFF.toInt()
            )
        )
        rows.add(
            DualRowItem(
                id = "search",
                title = context.getString(R.string.search),
                iconRes = R.drawable.ic_search,
                color = 0xFF0E8F9E.toInt()
            )
        )
        rows.add(
            DualRowItem(
                id = "refresh",
                title = context.getString(R.string.refresh),
                iconRes = R.drawable.ic_refresh_black_24dp,
                color = 0xFF1F9478.toInt()
            )
        )
        rows.add(
            DualRowItem(
                id = "delete",
                title = context.getString(R.string.delete),
                iconRes = R.drawable.ic_baseline_close,
                color = 0xFFE07B39.toInt()
            )
        )
        requestChooser(title = part.bookSourceName, rows = rows) { id ->
            when (id) {
                "edit" -> editBookSourcePart(part)
                "top" -> runIo({
                    val minOrder = appDb.bookSourceDao.minOrder
                    appDb.bookSourceDao.upOrder(part.bookSourceUrl, minOrder - 1)
                }, {
                    renderDiscover()
                })

                "login" -> host.onShelfOpenSourceLogin(part.bookSourceUrl)
                "check" -> checkSingleBookSource(part)
                "search" -> openSearchPage("", part)
                "refresh" -> runIo({
                    part.clearExploreKindsCache()
                }, {
                    context.toastOnUi(R.string.dual_source_refreshed)
                    if (discoverExpandedUrl == part.bookSourceUrl) {
                        loadDiscoverSourceKinds(part)
                    } else {
                        renderDiscover()
                    }
                })

                "delete" -> confirmDeleteSource(part)
            }
        }
    }

    private fun confirmDeleteSource(part: BookSourcePart, fromSourceManagement: Boolean = false) {
        requestChooser(
            title = context.getString(R.string.delete),
            summary = context.getString(R.string.sure_del) + "\n" + part.bookSourceName,
            rows = listOf(
                DualRowItem(
                    id = "yes",
                    title = context.getString(R.string.yes),
                    iconRes = R.drawable.ic_check,
                    color = 0xFFE07B39.toInt()
                ),
                DualRowItem(
                    id = "no",
                    title = context.getString(R.string.no),
                    iconRes = R.drawable.ic_baseline_close,
                    color = 0xFF5C6274.toInt()
                )
            )
        ) { id ->
            if (id == "yes") {
                runIo({
                    SourceHelp.deleteBookSource(part.bookSourceUrl)
                }, {
                    if (discoverExpandedUrl == part.bookSourceUrl) {
                        discoverExpandedUrl = null
                        discoverExpandedPart = null
                        discoverExpandedSource = null
                        discoverExpandedKinds = emptyList()
                    }
                    discoverLoadingUrl = null
                    discoverFocusIsKinds = false
                    if (discoverSelectedUrl == part.bookSourceUrl) discoverSelectedUrl = null
                    context.toastOnUi(R.string.dual_deleted)
                    if (fromSourceManagement) {
                        if (page == Page.SOURCES) {
                            renderSources(preservePosition = true)
                            host.onShelfShowModuleContext("sources")
                        }
                    } else if (page == Page.DISCOVER) {
                        renderDiscover()
                    }
                })
            }
        }
    }

    private fun handleListKey(code: Int, event: KeyEvent): Boolean {
        if (sourceTypeFilterFocused) return handleSourceTypeFilterKey(code, event)
        if (headerFocus >= 0) return handleHeaderFocusKey(code, event)
        val headerButtons = visibleHeaderActions()
        if (listAdapter.itemCount() == 0) {
            when {
                code == KeyEvent.KEYCODE_DPAD_UP && sourceTypeFilterVisible() -> {
                    focusSourceTypeFilter()
                    return true
                }
                code == KeyEvent.KEYCODE_DPAD_UP && headerButtons.isNotEmpty() -> {
                    setHeaderFocus(0)
                    return true
                }

                DualKeyBindings.matches(context, DualKeyBindings.DETAIL, code) -> {
                    if (event.repeatCount == 0) openListMoreMenu()
                    return true
                }

                else -> return true
            }
        }
        when {
            code == KeyEvent.KEYCODE_DPAD_UP -> {
                val current = listAdapter.selectedPositionIndex()
                if (current == 0 && sourceTypeFilterVisible()) {
                    focusSourceTypeFilter()
                    return true
                }
                if (current == 0 && headerButtons.isNotEmpty()) {
                    setHeaderFocus(0)
                    return true
                }
                listAdapter.setSelected((current - 1).coerceAtLeast(0))
                listPageBinding.rvRows.scrollToPosition(listAdapter.selectedPositionIndex())
                return true
            }

            code == KeyEvent.KEYCODE_DPAD_DOWN -> {
                listAdapter.setSelected(
                    (listAdapter.selectedPositionIndex() + 1).coerceAtMost(listAdapter.itemCount() - 1)
                )
                listPageBinding.rvRows.scrollToPosition(listAdapter.selectedPositionIndex())
                return true
            }

            DualKeyBindings.matches(context, DualKeyBindings.CONFIRM, code) -> {
                if (event.repeatCount == 0) handleListActivate()
                return true
            }

            DualKeyBindings.matches(context, DualKeyBindings.DETAIL, code) -> {
                if (event.repeatCount == 0) openListMoreMenu()
                return true
            }

            else -> return false
        }
    }

    private fun sourceTypeFilterVisible(): Boolean =
        page == Page.SOURCES && listPageBinding.llSourceTypeRow.visibility == View.VISIBLE

    private fun focusSourceTypeFilter() {
        if (!sourceTypeFilterVisible()) return
        headerFocus = -1
        sourceTypeFilterFocused = true
        updateSourceTypeChips()
    }

    private fun clearSourceTypeFilterFocus() {
        if (!sourceTypeFilterFocused) return
        sourceTypeFilterFocused = false
        updateSourceTypeChips()
    }

    private fun handleSourceTypeFilterKey(code: Int, event: KeyEvent): Boolean {
        when (code) {
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                val order = SourceSearchTypes.filterOrder
                val current = order.indexOf(sourceTypeFilter).coerceAtLeast(0)
                val delta = if (code == KeyEvent.KEYCODE_DPAD_RIGHT) 1 else -1
                val next = (current + delta + order.size) % order.size
                selectSourceTypeFilter(order[next])
                updateSourceTypeChips()
                return true
            }
            KeyEvent.KEYCODE_DPAD_UP -> {
                clearSourceTypeFilterFocus()
                if (visibleHeaderActions().isNotEmpty()) setHeaderFocus(0)
                return true
            }
            KeyEvent.KEYCODE_DPAD_DOWN -> {
                clearSourceTypeFilterFocus()
                if (listAdapter.itemCount() > 0) {
                    listAdapter.setSelected(0)
                    listPageBinding.rvRows.scrollToPosition(0)
                }
                return true
            }
            KeyEvent.KEYCODE_DPAD_CENTER -> {
                clearSourceTypeFilterFocus()
                return true
            }
        }
        if (DualKeyBindings.matches(context, DualKeyBindings.CONFIRM, code) ||
            code == KeyEvent.KEYCODE_ENTER ||
            code == KeyEvent.KEYCODE_NUMPAD_ENTER
        ) {
            clearSourceTypeFilterFocus()
            return true
        }
        return true
    }

    private fun visibleHeaderActions(): List<View> {
        if (page == Page.SHELF) return shelfPageBinding.run {
            if (multiMode) {
                listOf(btnMultiExit, btnMultiSelectAll, btnMultiAssign, btnMultiRemove)
            } else {
                List(llGroupChips.childCount) { llGroupChips.getChildAt(it) }
            }
        }
        if (page == Page.DISCOVER) return listOf(discoverPageBinding.btnDiscoverManage)
        if (listPageBinding.pageHeader.visibility != View.VISIBLE) return emptyList()
        val list = mutableListOf<TextView>()
        if (listPageBinding.btnPageAction.visibility == View.VISIBLE) {
            list.add(listPageBinding.btnPageAction)
        }
        if (listPageBinding.btnPagePrimary.visibility == View.VISIBLE) {
            list.add(listPageBinding.btnPagePrimary)
        }
        return list
    }

    private fun setHeaderFocus(index: Int) {
        val buttons = visibleHeaderActions()
        headerFocus = if (index in buttons.indices) index else -1
        if (page == Page.SHELF || page == Page.DISCOVER || page == Page.RSS) {
            buttons.forEachIndexed { i, button ->
                button.foreground = if (i == headerFocus) {
                    GradientBorderDrawable(dp(3).toFloat(), dp(12).toFloat())
                } else null
            }
            buttons.getOrNull(headerFocus)?.let { button ->
                button.post {
                    if (button.foreground != null) {
                        button.requestRectangleOnScreen(Rect(0, 0, button.width, button.height))
                    }
                }
            }
            when (page) {
                Page.SHELF -> shelfAdapter.setSelected(if (headerFocus < 0) selectedUrl else null)
                Page.DISCOVER -> discoverAdapter.setSelection(
                    if (headerFocus < 0) discoverSourceIndex else -1, -1
                )
                Page.RSS -> listAdapter.showSelection = headerFocus < 0
                else -> Unit
            }
            return
        }
        val actionFocused = headerFocus >= 0 &&
            buttons.getOrNull(headerFocus) === listPageBinding.btnPageAction
        val primaryFocused = headerFocus >= 0 &&
            buttons.getOrNull(headerFocus) === listPageBinding.btnPagePrimary
        listPageBinding.btnPageAction.setBackgroundResource(
            when {
                actionFocused && listActionIconOnly -> R.drawable.bg_dual_more_button_focus
                actionFocused -> R.drawable.bg_dual_chip_focus
                listActionIconOnly -> R.drawable.bg_dual_more_button
                else -> R.drawable.bg_dual_action_chip
            }
        )
        listPageBinding.btnPagePrimary.setBackgroundResource(
            if (primaryFocused) R.drawable.bg_dual_primary_focus else R.drawable.bg_dual_primary_button
        )
    }

    private fun clearHeaderFocus() {
        setHeaderFocus(-1)
    }

    private fun handleHeaderFocusKey(code: Int, event: KeyEvent): Boolean {
        val buttons = visibleHeaderActions()
        if (buttons.isEmpty()) {
            clearHeaderFocus()
            return true
        }
        when {
            code == KeyEvent.KEYCODE_DPAD_LEFT -> {
                setHeaderFocus((headerFocus - 1 + buttons.size) % buttons.size)
                return true
            }

            code == KeyEvent.KEYCODE_DPAD_RIGHT -> {
                setHeaderFocus((headerFocus + 1) % buttons.size)
                return true
            }

            code == KeyEvent.KEYCODE_DPAD_UP &&
                (page == Page.SHELF || page == Page.DISCOVER || page == Page.RSS) -> return true

            code == KeyEvent.KEYCODE_DPAD_UP ||
                code == KeyEvent.KEYCODE_DPAD_DOWN -> {
                clearHeaderFocus()
                if (code == KeyEvent.KEYCODE_DPAD_DOWN && sourceTypeFilterVisible()) {
                    focusSourceTypeFilter()
                }
                return true
            }

            DualKeyBindings.matches(context, DualKeyBindings.CONFIRM, code) -> {
                if (event.repeatCount == 0) {
                    val button = buttons.getOrNull(headerFocus)
                    clearHeaderFocus()
                    button?.performClick()
                }
                return true
            }

            else -> return false
        }
    }

    private fun openListMoreMenu() {
        if (page == Page.SOURCES) {
            val selected = listAdapter.itemAt(listAdapter.selectedPositionIndex()) ?: return
            val part = selected.payload as? BookSourcePart ?: return
            openSourceMenu(part)
            return
        }
        if (page == Page.DISCOVER) {
            val selected = listAdapter.itemAt(listAdapter.selectedPositionIndex()) ?: return
            val part = when (val payload = selected.payload) {
                is BookSourcePart -> payload
                is ExploreKind -> discoverExpandedPart
                else -> null
            } ?: return
            openDiscoverSourceMenu(part)
            return
        }
        if (page == Page.RSS_ARTICLES || page == Page.RSS_SORTS) {
            currentRssSource?.let(::openRssSourceMenu) ?: return
            return
        }
        val rows = mutableListOf<DualRowItem>()
        listPrimaryTitle?.let { title ->
            rows.add(
                DualRowItem(
                    id = "primary",
                    title = title,
                    iconRes = R.drawable.ic_check,
                    color = 0xFF5B5BFF.toInt()
                )
            )
        }
        listActionTitle?.let { title ->
            rows.add(
                DualRowItem(
                    id = "action",
                    title = title,
                    iconRes = R.drawable.ic_edit,
                    color = 0xFF0E8F9E.toInt()
                )
            )
        }
        val item = listAdapter.itemAt(listAdapter.selectedPositionIndex())
        val canEdit = page == Page.SOURCES || page == Page.REPLACE ||
            page == Page.RSS_SOURCES || page == Page.RULE_SUB ||
            page == Page.DICT_RULES || page == Page.TXT_RULES ||
            page == Page.FILE_MANAGE
        if (canEdit && item != null) {
            rows.add(
                DualRowItem(
                    id = "edit",
                    title = context.getString(
                        if (page == Page.FILE_MANAGE) R.string.delete else R.string.edit
                    ),
                    iconRes = R.drawable.ic_edit,
                    color = 0xFFC77A1A.toInt()
                )
            )
        }
        if (rows.isEmpty()) return
        val selected = item
        requestChooser(
            title = context.getString(R.string.dual_action_more),
            rows = rows
        ) { id ->
            goBack()
            when (id) {
                "primary" -> listPrimaryAction?.invoke()
                "action" -> listAction?.invoke()
                "edit" -> selected?.let { handleRowEdit(it) }
            }
        }
    }

    private fun handleTtsKey(code: Int): Boolean {
        if (DualKeyBindings.matches(context, DualKeyBindings.DETAIL, code)) {
            requestChooser(
                title = context.getString(R.string.dual_tts_manage_title),
                rows = listOf(
                    DualRowItem(
                        id = "test",
                        title = context.getString(R.string.dual_tts_test),
                        iconRes = R.drawable.ic_read_aloud,
                        color = 0xFFC04F9F.toInt()
                    )
                )
            ) { id ->
                goBack()
                if (id == "test") ttsTestAction?.invoke()
            }
            return true
        }
        when {
            code == KeyEvent.KEYCODE_DPAD_UP -> {
                ttsAdapter.setSelected((ttsAdapter.selectedPositionIndex() - 1).coerceAtLeast(0))
                return true
            }

            code == KeyEvent.KEYCODE_DPAD_DOWN -> {
                ttsAdapter.setSelected(
                    (ttsAdapter.selectedPositionIndex() + 1).coerceAtMost(ttsAdapter.itemCount() - 1)
                )
                return true
            }

            code == KeyEvent.KEYCODE_DPAD_LEFT -> {
                val p = (ttsBinding.sbTtsManageSpeed.progress - 1).coerceAtLeast(0)
                ttsBinding.sbTtsManageSpeed.progress = p
                return true
            }

            code == KeyEvent.KEYCODE_DPAD_RIGHT -> {
                val p = (ttsBinding.sbTtsManageSpeed.progress + 1).coerceAtMost(
                    ttsBinding.sbTtsManageSpeed.max
                )
                ttsBinding.sbTtsManageSpeed.progress = p
                return true
            }

            DualKeyBindings.matches(context, DualKeyBindings.CONFIRM, code) -> {
                ttsAdapter.activateSelected()
                return true
            }

            else -> return false
        }
    }

}
