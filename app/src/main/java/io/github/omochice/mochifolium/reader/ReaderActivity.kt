package io.github.omochice.mochifolium.reader

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.insets.GradientProtection
import androidx.core.view.insets.ProtectionLayout
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.commitNow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.omochice.mochifolium.R
import io.github.omochice.mochifolium.theme.LeafTheme
import kotlinx.coroutines.launch
import org.readium.r2.navigator.Navigator
import org.readium.r2.navigator.epub.EpubNavigatorFragment
import org.readium.r2.shared.ExperimentalReadiumApi

/** Shows one book in a Readium navigator, scrolling vertically. */
class ReaderActivity : FragmentActivity() {
    private val viewModel: ReaderViewModel by viewModels {
        val app = application as ReaderDependencies
        val bookId = intent.getLongExtra(EXTRA_BOOK_ID, -1)
        viewModelFactory {
            initializer {
                ReaderViewModel(bookId, app.readerStore, app.bookFiles, app.bookSource)
            }
        }
    }

    private lateinit var root: ViewGroup

    override fun onCreate(savedInstanceState: Bundle?) {
        // The navigator fragment needs the publication to be instantiated, which is only available
        // after an asynchronous open, so restoring it here would crash.
        // The reading position lives in the database, so nothing is lost by recreating it.
        super.onCreate(null)
        // Not the automatic style, because the page stays white in dark mode.
        val barStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
        val container =
            FrameLayout(this).apply {
                id = View.generateViewId()
                setBackgroundColor(Color.WHITE)
            }
        // Not a solid bar, which would cut the page off below the clock.
        val fade = GradientProtection(WindowInsetsCompat.Side.TOP, Color.WHITE)
        root = ProtectionLayout(this, listOf(fade)).apply { addView(container) }
        setContentView(root)

        showDownloads(container)

        // Not opened right away, because a book kept across a rotation is ready before the window
        // knows how much the status bar covers.
        container.post { openBook(container) }
    }

    private fun showDownloads(container: FrameLayout) {
        val view = ComposeView(this)
        view.setContent {
            val download by viewModel.download.collectAsStateWithLifecycle()
            // Light even in dark mode, like the page that takes its place.
            LeafTheme(isDark = false) { download?.let { DownloadScreen(it, onCancel = ::finish) } }
        }
        container.addView(view)
    }

    private fun openBook(container: FrameLayout) {
        lifecycleScope.launch {
            when (val result = viewModel.open()) {
                is OpenedBook -> show(result, container)
                OpenFailure.UNREADABLE -> giveUp(R.string.reader_open_failed)
                OpenFailure.NOT_DOWNLOADED -> giveUp(R.string.reader_download_failed)
            }
        }
    }

    private fun show(book: OpenedBook, container: FrameLayout) {
        val spec = navigatorSpecFor(book, container.coveredTopInDp())
        if (spec == null) {
            giveUp(R.string.reader_open_failed)
            return
        }
        val covered = mutableStateOf(CoveredSides())
        container.padForSystemBars(spec.scrollsBehindStatusBar) { covered.value = it }
        val navigator = showNavigator(container.id, spec)
        val coveredTop = if (spec.scrollsBehindStatusBar) container.coveredTopInDp() else 0f
        val contents = TableOfContents(book.publication, navigator, coveredTop)
        // Not inside the container, which would cut the button off at the sides of the page.
        root.addView(controlsFor(contents, covered))
    }

    private fun controlsFor(contents: TableOfContents, covered: State<CoveredSides>): View {
        val places = ButtonPlaceStore(getSharedPreferences("reader", MODE_PRIVATE))
        return ComposeView(this).apply {
            setContent {
                // Light even in dark mode, like the page below.
                LeafTheme(isDark = false) {
                    val (all, cutout) = covered.value
                    with(LocalDensity.current) {
                        ReaderControls(
                            contents,
                            places,
                            CutoutSides(cutout.left.toDp(), cutout.right.toDp()),
                            Modifier.padding(
                                all.left.toDp(),
                                all.top.toDp(),
                                all.right.toDp(),
                                all.bottom.toDp(),
                            ),
                        )
                    }
                }
            }
        }
    }

    private fun giveUp(@StringRes reason: Int) {
        Toast.makeText(this, reason, Toast.LENGTH_LONG).show()
        finish()
    }

    override fun onStop() {
        viewModel.flushProgress()
        super.onStop()
    }

    @OptIn(ExperimentalReadiumApi::class)
    private fun showNavigator(containerId: Int, spec: NavigatorSpec): Navigator {
        supportFragmentManager.fragmentFactory = spec.fragmentFactory
        supportFragmentManager.commitNow {
            add(containerId, spec.fragmentClass, Bundle(), NAVIGATOR_TAG)
        }
        val navigator = supportFragmentManager.findFragmentByTag(NAVIGATOR_TAG) as Navigator
        if (spec.swipedChapters.isNotEmpty() && navigator is EpubNavigatorFragment) {
            navigator.addInputListener(
                ChapterSwipeListener(
                    navigator,
                    spec.swipedChapters,
                    resources.displayMetrics.density,
                )
            )
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                navigator.currentLocator.collect(viewModel::onLocatorChanged)
            }
        }
        return navigator
    }

    /** Builds intents for this screen. */
    companion object {
        private const val EXTRA_BOOK_ID = "bookId"
        private const val NAVIGATOR_TAG = "navigator"

        /** @return an intent that opens the book with [bookId]. */
        fun intent(context: Context, bookId: Long): Intent =
            Intent(context, ReaderActivity::class.java).putExtra(EXTRA_BOOK_ID, bookId)
    }
}
