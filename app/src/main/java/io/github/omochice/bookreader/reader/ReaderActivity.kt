package io.github.omochice.bookreader.reader

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.commitNow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.omochice.bookreader.BookReaderApp
import io.github.omochice.bookreader.R
import kotlinx.coroutines.launch
import org.readium.r2.navigator.epub.EpubNavigatorFactory
import org.readium.r2.navigator.epub.EpubNavigatorFragment

/** Shows one book in a Readium navigator, scrolling vertically. */
class ReaderActivity : FragmentActivity() {
    private val viewModel: ReaderViewModel by viewModels {
        val app = application as BookReaderApp
        val bookId = intent.getLongExtra(EXTRA_BOOK_ID, -1)
        viewModelFactory { initializer { ReaderViewModel(bookId, app.repository, app.bookSource) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // The navigator fragment needs the publication to be instantiated, which is only available
        // after an asynchronous open, so restoring it here would crash.
        // The reading position lives in the database, so nothing is lost by recreating it.
        super.onCreate(null)
        val container = FrameLayout(this).apply { id = View.generateViewId() }
        setContentView(container)

        lifecycleScope.launch {
            val opened = viewModel.open()
            if (opened == null) {
                Toast.makeText(this@ReaderActivity, R.string.reader_open_failed, Toast.LENGTH_LONG)
                    .show()
                finish()
                return@launch
            }
            showNavigator(container.id, opened)
        }
    }

    @OptIn(org.readium.r2.shared.ExperimentalReadiumApi::class)
    private fun showNavigator(containerId: Int, opened: OpenedBook) {
        supportFragmentManager.fragmentFactory =
            EpubNavigatorFactory(opened.publication)
                .createFragmentFactory(
                    initialLocator = opened.initialLocator,
                    initialPreferences = epubPreferences(),
                )
        supportFragmentManager.commitNow {
            add(containerId, EpubNavigatorFragment::class.java, Bundle(), NAVIGATOR_TAG)
        }
        val navigator =
            supportFragmentManager.findFragmentByTag(NAVIGATOR_TAG) as EpubNavigatorFragment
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
