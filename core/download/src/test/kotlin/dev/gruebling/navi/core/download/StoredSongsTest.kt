package dev.gruebling.navi.core.download

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class StoredSongsTest {
    private val songIds = MutableStateFlow(listOf("a", "b"))
    private val downloaded = MutableStateFlow(emptySet<String>())
    private val measured = ArrayList<List<String>>()

    @Test
    fun `sizes are only read when the collection's own files change`() = runTest {
        val seen = ArrayList<StoredSongs>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            storedSongs(songIds, downloaded) { ids ->
                measured += ids
                ids.size * 10L
            }.toList(seen)
        }

        downloaded.value = setOf("a")
        downloaded.value = setOf("a", "x") // another collection's song
        downloaded.value = setOf("a", "x", "b")
        downloaded.value = setOf("x", "b") // deleted again
        songIds.value = listOf("a", "b", "c") // the playlist grew

        assertEquals(
            listOf(StoredSongs(0, 2, 0), StoredSongs(1, 2, 10), StoredSongs(2, 2, 20), StoredSongs(1, 2, 10), StoredSongs(1, 3, 10)),
            seen,
        )
        assertEquals(listOf(emptyList(), listOf("a"), listOf("a", "b"), listOf("b"), listOf("b")), measured)
    }
}
