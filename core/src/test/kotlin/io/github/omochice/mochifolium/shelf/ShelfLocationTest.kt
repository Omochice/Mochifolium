package io.github.omochice.mochifolium.shelf

import org.junit.Assert.assertEquals
import org.junit.Test

class ShelfLocationTest {
    @Test
    fun `child directories are the next path segment under the parent`() {
        val dirs = listOf("", "b", "a/x", "a/y/z", "a")

        assertEquals(listOf("a", "b"), childDirs(dirs, ""))
        assertEquals(listOf("x", "y"), childDirs(dirs, "a"))
        assertEquals(listOf("z"), childDirs(dirs, "a/y"))
    }

    @Test
    fun `a directory whose name starts like another is not its child`() {
        assertEquals(emptyList<String>(), childDirs(listOf("ab/c"), "a"))
    }

    @Test
    fun `going up from a subfolder reaches the folder and then the top`() {
        val deep = ShelfLocation.InFolder(1, "a/b")

        assertEquals(ShelfLocation.InFolder(1, "a"), deep.parent)
        assertEquals(ShelfLocation.InFolder(1, ""), deep.parent.parent)
        assertEquals(ShelfLocation.Root, deep.parent.parent?.parent)
    }
}
