package io.github.omochice.mochifolium.reader

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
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
import io.github.omochice.mochifolium.MochifoliumApp
import io.github.omochice.mochifolium.R
import io.github.omochice.mochifolium.theme.LeafTheme
import kotlinx.coroutines.launch
import org.readium.r2.navigator.Navigator
import org.readium.r2.navigator.epub.EpubNavigatorFragment
import org.readium.r2.shared.ExperimentalReadiumApi

/** Shows one book in a Readium navigator, scrolling vertically. */
class ReaderActivity : FragmentActivity() {
    private val viewModel: ReaderViewModel by viewModels {
        val app = application as MochifoliumApp
        val bookId = intent.getLongExtra(EXTRA_BOOK_ID, -1)
        viewModelFactory { initializer { ReaderViewModel(bookId, app.repository, app.bookSource) } }
    }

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
        setContentView(ProtectionLayout(this, listOf(fade)).apply { addView(container) })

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

    private fun openBook(container: View) {
        lifecycleScope.launch {
            when (val result = viewModel.open()) {
                is OpenedBook -> show(result, container)
                OpenFailure.UNREADABLE -> giveUp(R.string.reader_open_failed)
                OpenFailure.NOT_DOWNLOADED -> giveUp(R.string.reader_download_failed)
            }
        }
    }

    private fun show(book: OpenedBook, container: View) {
        val spec = navigatorSpecFor(book, container.coveredTopInDp())
        if (spec == null) {
            giveUp(R.string.reader_open_failed)
            return
        }
        container.padForSystemBars(isTopLeftToPage = spec.scrollsBehindStatusBar)
        showNavigator(container.id, spec)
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
    private fun showNavigator(containerId: Int, spec: NavigatorSpec) {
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
