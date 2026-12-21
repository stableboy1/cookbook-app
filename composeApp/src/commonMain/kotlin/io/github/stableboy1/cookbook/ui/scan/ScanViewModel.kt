package io.github.stableboy1.cookbook.ui.scan

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.stableboy1.cookbook.data.CaptionParser
import io.github.stableboy1.cookbook.data.PageText
import io.github.stableboy1.cookbook.data.ParsedCaption
import io.github.stableboy1.cookbook.data.RecipeRepository
import io.github.stableboy1.cookbook.platform.TextBlock
import io.github.stableboy1.cookbook.platform.readPageText
import io.github.stableboy1.cookbook.platform.recipePhotoFromScan
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Scanning cookbook pages: photos are read on the device, one after the other, then joined in order. */
class ScanViewModel(private val repository: RecipeRepository) : ViewModel() {

    /** [blocks] null while reading; [failed] when the text couldn't be read. */
    data class Page(val id: Int, val photoPath: String, val blocks: List<TextBlock>? = null, val failed: Boolean = false)

    val pages = mutableStateListOf<Page>()
    var usePagePhoto by mutableStateOf(true)
    var showText by mutableStateOf(false)
    var preparing by mutableStateOf(false)
        private set

    private var nextId = 1
    private val reading = Mutex()

    val busy: Boolean get() = pages.any { it.blocks == null && !it.failed }

    /** All pages' text, in order (the pages still being read are left out). */
    val text: String get() = PageText.join(pages.mapNotNull { it.blocks })

    val parsed: ParsedCaption get() = CaptionParser.parse(text)

    /** True when pages were read but nothing readable was found. */
    val nothingFound: Boolean get() = pages.isNotEmpty() && !busy && text.isBlank()

    fun addPage(photoPath: String) {
        val page = Page(nextId++, photoPath)
        pages.add(page)
        viewModelScope.launch {
            // One at a time: reading takes a lot of memory (on iPhone especially).
            val blocks = reading.withLock {
                try {
                    readPageText(photoPath)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    null
                }
            }
            val index = pages.indexOfFirst { it.id == page.id }
            if (index >= 0) pages[index] = page.copy(blocks = blocks.orEmpty(), failed = blocks == null)
        }
    }

    fun removePage(id: Int) {
        val page = pages.firstOrNull { it.id == id } ?: return
        pages.remove(page)
        viewModelScope.launch { runCatching { repository.deletePhoto(page.photoPath) } }
    }

    fun retry(id: Int) {
        val page = pages.firstOrNull { it.id == id } ?: return
        pages.remove(page)
        addPage(page.photoPath)
    }

    /** Makes the recipe photo (from the first page, if wanted) and hands over the text. */
    fun finish(onDone: (text: String, photoPath: String?) -> Unit) {
        if (preparing) return
        preparing = true
        viewModelScope.launch {
            val photo = if (usePagePhoto) pages.firstOrNull()?.let { runCatching { recipePhotoFromScan(it.photoPath) }.getOrNull() } else null
            val result = text
            preparing = false
            onDone(result, photo)
        }
    }

    /** The large scan photos are only needed here. */
    override fun onCleared() {
        val leftovers = pages.map { it.photoPath }
        pages.clear()
        if (leftovers.isNotEmpty()) {
            @OptIn(kotlinx.coroutines.DelicateCoroutinesApi::class)
            GlobalScope.launch { leftovers.forEach { runCatching { repository.deletePhoto(it) } } }
        }
    }
}
