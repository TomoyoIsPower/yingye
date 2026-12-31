package com.yingye.comics.data

/** SMB 连接默认值：不内置任何服务器 IP、共享/路径、用户名或密码，全部由用户在导入或设置界面手动填写。 */
object SmbDefaults {
    const val HOST = ""
    const val PORT = "445"
    /** 共享名（如 E、F 或自定义共享名）不预填。 */
    const val SHARE = ""
    /** 共享内起始目录不预填。 */
    const val START_PATH = ""
    const val USERNAME = ""
    const val PASSWORD = ""
}

/**
 * 最近一次成功导入使用的 SMB 连接信息（仅内存/偏好结构，**刻意不包含目录/路径字段**）。
 * 主机、共享名、用户名、密码、端口在用户首次成功导入后保存，下次打开 SMB 导入时回填；目录始终由用户重新填写。
 */
data class SmbLastConnection(
    val host: String,
    val port: Int,
    val share: String,
    val username: String,
    val password: String,
)
