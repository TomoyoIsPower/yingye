package com.yingye.comics.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 模糊搜索、子目录大小汇总、按名称/修改时间/大小排序的纯 JVM 测试。 */
class SearchSortTest {

    @Test
    fun fuzzyMatchIsCaseInsensitiveAndAllTokensMustMatch() {
        assertTrue(fuzzyMatches("Bleach 死神", "bleach"))
        assertTrue(fuzzyMatches("The Blue Archive", "blue arch"))
        assertTrue(fuzzyMatches("The Blue Archive", "  ARCHIVE   the  "))
        assertFalse(fuzzyMatches("One Piece", "one punch"))
        assertFalse(fuzzyMatches("", "abc"))
        // 空查询视为匹配全部
        assertTrue(fuzzyMatches("任意", "   "))
    }

    @Test
    fun aggregateFolderSizesSumsFolderAndAllDescendants() {
        val idx = listOf(
            ArchiveMeta("a", "x/y", size = 100, modifiedAt = 1),
            ArchiveMeta("b", "x", size = 50, modifiedAt = 2),
            ArchiveMeta("c", "z", size = 30, modifiedAt = 3),
            ArchiveMeta("d", "", size = 20, modifiedAt = 4),
        )
        val map = aggregateFolderSizes(idx)
        assertEquals(100L, map["x/y"])
        assertEquals(150L, map["x"])
        assertEquals(30L, map["z"])
        assertEquals(200L, map[""])
    }

    @Test
    fun sanitizePathSegmentReplacesIllegalFileSystemCharacters() {
        assertEquals("a_b_c", sanitizePathSegment("a/b:c"))
        assertEquals("未命名", sanitizePathSegment("   "))
        assertEquals("name", sanitizePathSegment("name."))
        assertEquals("a_b", sanitizePathSegment(" a\\b "))
        assertFalse(sanitizePathSegment("a*b?c\"d<e>f|g").contains('*'))
    }

    private fun comic(id: String, title: String, size: Long, modified: Long) = DirEntry.Comic(
        ref = ComicRef(id = id, directoryId = "d", title = title, kind = COMIC_KIND_SMB, remotePath = "/" + id, size = size),
        modifiedAt = modified,
    )

    @Test
    fun sortDirEntriesByNameModifiedAndSizeKeepsFoldersFirst() {
        val entries = listOf(
            DirEntry.Folder("B", "B", modifiedAt = 20),
            DirEntry.Folder("A", "A", modifiedAt = 10),
            comic("c1", "zeta", size = 100, modified = 30),
            comic("c2", "alpha", size = 50, modified = 40),
        )
        val sizes = mapOf("A" to 300L, "B" to 100L, "" to 400L)
        val provider: (String) -> Long = { sizes[it] ?: 0L }

        val byNameAsc = sortDirEntries(entries, foldersFirst = true, field = SortField.NAME, ascending = true, folderSizeProvider = provider)
        assertEquals(listOf("A", "B", "alpha", "zeta"), byNameAsc.map { if (it is DirEntry.Folder) it.name else (it as DirEntry.Comic).ref.title })

        val byNameDesc = sortDirEntries(entries, foldersFirst = true, field = SortField.NAME, ascending = false, folderSizeProvider = provider)
        assertEquals(listOf("B", "A", "zeta", "alpha"), byNameDesc.map { if (it is DirEntry.Folder) it.name else (it as DirEntry.Comic).ref.title })

        // 修改时间升序：文件夹 A(10)<B(20) 在前，漫画旧(30)→新(40) 在后；降序各自反转，但文件夹仍在前
        val byModAsc = sortDirEntries(entries, foldersFirst = true, field = SortField.MODIFIED, ascending = true, folderSizeProvider = provider)
        assertEquals(listOf("A", "B", "c1", "c2"), byModAsc.map { if (it is DirEntry.Folder) it.name else (it as DirEntry.Comic).ref.id })
        val byModDesc = sortDirEntries(entries, foldersFirst = true, field = SortField.MODIFIED, ascending = false, folderSizeProvider = provider)
        assertEquals(listOf("B", "A", "c2", "c1"), byModDesc.map { if (it is DirEntry.Folder) it.name else (it as DirEntry.Comic).ref.id })

        // 大小升序：文件夹按后代漫画总大小 B(100)<A(300)；漫画小(50)→大(100)
        val bySizeAsc = sortDirEntries(entries, foldersFirst = true, field = SortField.SIZE, ascending = true, folderSizeProvider = provider)
        assertEquals(listOf("B", "A", "c2", "c1"), bySizeAsc.map { if (it is DirEntry.Folder) it.name else (it as DirEntry.Comic).ref.id })
        val bySizeDesc = sortDirEntries(entries, foldersFirst = true, field = SortField.SIZE, ascending = false, folderSizeProvider = provider)
        assertEquals(listOf("A", "B", "c1", "c2"), bySizeDesc.map { if (it is DirEntry.Folder) it.name else (it as DirEntry.Comic).ref.id })
    }
}
