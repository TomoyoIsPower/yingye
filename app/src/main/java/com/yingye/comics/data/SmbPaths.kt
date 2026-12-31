package com.yingye.comics.data

/**
 * SMB 输入解析（纯 Kotlin，可单元测试）。
 *
 * 崩溃复盘：旧实现用 `Regex.replace(input, "\\")` 折叠反斜杠，Java 的替换串把单独反斜杠当作转义前缀，
 * 抛出 IllegalArgumentException("character to be escaped is missing")。这里改为逐字符折叠，不再使用替换串。
 */
object SmbPaths {

    /** 把 `/` 统一为 `\`、合并连续分隔符、去掉首尾分隔符。 */
    fun normalize(path: String): String {
        val sb = StringBuilder(path.length)
        var lastWasSep = false
        for (raw in path.trim()) {
            if (raw == '/' || raw == '\\') {
                if (sb.isNotEmpty() && !lastWasSep) {
                    sb.append('\\')
                    lastWasSep = true
                }
            } else {
                sb.append(raw)
                lastWasSep = false
            }
        }
        var end = sb.length
        while (end > 0 && sb[end - 1] == '\\') end--
        return sb.substring(0, end)
    }

    data class Resolved(val share: String, val directory: String)

    private val DRIVE_ABS = Regex("^([A-Za-z]):[\\\\/]?(.*)$")

    /**
     * 把用户直觉输入的「共享名 / 起始目录」换算为 SMB 语义下的「共享名 + 共享内相对目录」：
     *  - 共享名若被填成 Windows 盘符路径（如 `E:\插画-pixiv`），自动拆成 共享 `E` + 目录 `插画-pixiv`；
     *  - 起始目录若是 `E:\插画-pixiv` 这类服务器本地绝对路径，自动去掉盘符成为相对目录；
     *  - 普通共享名（如 `E`、`comics`）原样保留；含路径分隔符但非盘符的共享名会被拒绝并给出提示。
     */
    fun resolve(shareInput: String, directoryInput: String): Resolved {
        val shareRaw = shareInput.trim()
        val dirRaw = directoryInput.trim()
        if (shareRaw.isEmpty()) error("请输入共享名，例如 E 或 comics")
        val driveMatch = DRIVE_ABS.matchEntire(shareRaw)
        if (driveMatch != null) {
            val drive = driveMatch.groupValues[1].uppercase()
            val fromShare = normalize(driveMatch.groupValues[2])
            val fromDir = relativeUnderDrive(dirRaw)
            val directory = when {
                fromDir.isNotEmpty() && fromShare.isNotEmpty() && !fromDir.startsWith(fromShare, ignoreCase = true) ->
                    normalize(fromShare + "\\" + fromDir)
                fromDir.isNotEmpty() -> fromDir
                fromShare.isNotEmpty() -> fromShare
                else -> ""
            }
            return Resolved(share = drive, directory = directory)
        }
        if (shareRaw.contains('\\') || shareRaw.contains('/')) {
            error("共享名应填 SMB 共享名称（例如 E 或 comics），不能包含路径分隔符；“起始目录”才填共享内的文件夹路径。")
        }
        return Resolved(share = shareRaw, directory = relativeUnderDrive(dirRaw))
    }

    private fun relativeUnderDrive(path: String): String {
        if (path.isEmpty()) return ""
        val m = DRIVE_ABS.matchEntire(path)
        return if (m != null) normalize(m.groupValues[2]) else normalize(path)
    }
}
