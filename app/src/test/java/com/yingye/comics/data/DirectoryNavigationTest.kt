package com.yingye.comics.data

import com.yingye.comics.ui.parentPathWithinRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DirectoryNavigationTest {

    @Test
    fun homepageDirectoryWalksUpNormallyUntilLibraryRoot() {
        assertNull(parentPathWithinRoot("", ""))
        assertEquals("", parentPathWithinRoot("a", ""))
        assertEquals("a", parentPathWithinRoot("a/b", ""))
        assertEquals("a/b", parentPathWithinRoot("a/b/c", ""))
    }

    @Test
    fun favoriteFolderIsReturnBoundaryAndNeverEscapesToParentDirectory() {
        val favoritePath = "shelf/fav-folder"
        // 收藏页直接打开收藏子目录：初始即边界，返回 null => onBack 回到收藏页
        assertNull(parentPathWithinRoot(favoritePath, favoritePath))
        // 允许在收藏目录内部进入更深子目录并逐级返回
        assertEquals(favoritePath, parentPathWithinRoot("$favoritePath/nested", favoritePath))
        assertEquals("$favoritePath/nested", parentPathWithinRoot("$favoritePath/nested/deep", favoritePath))
        assertEquals(favoritePath, parentPathWithinRoot("$favoritePath/nested", favoritePath))
        assertNull(parentPathWithinRoot("$favoritePath/nested", "$favoritePath/nested"))
    }

    @Test
    fun trimsSlashesAndProtectsAgainstEscapingRoot() {
        assertNull(parentPathWithinRoot("/a/b/", "/a/b/"))
        assertEquals("a/b", parentPathWithinRoot("/a/b/c", "a/b"))
        assertNull(parentPathWithinRoot("other/place", "a/b"))
    }
}
