# 萤页第三方开源组件说明 / Third-Party Notices

本应用使用以下第三方库（按各自许可证分发）：

- **AndroidX / Jetpack Compose / Material 3** — Apache License 2.0
- **Kotlin / kotlinx.coroutines** — Apache License 2.0
- **SMBJ** — Apache License 2.0
- **BouncyCastle** — MIT 类许可证
- **SLF4J** — MIT License
- **JUnit**（仅单元测试） — Eclipse Public License 1.0
- **7-Zip-JBinding-4Android** (`com.sorrowblue.sevenzipjbinding:7-Zip-JBinding-4Android:16.02-2.03`)
  - 许可证：**GNU Lesser General Public License v2.1 (LGPL-2.1)**（内含 7-Zip 引擎，需遵守 7-Zip 许可证中的 unRAR restriction）。
  - 项目地址：https://github.com/SorrowBlue/7-Zip-JBinding-4Android
  - 上游 7-Zip-JBinding：https://sevenzipjbind.sourceforge.net/ ；7-Zip：https://www.7-zip.org/
  - 本应用以未修改的预编译 AAR 形式打包其中的 Java 封装与四种 ABI 的原生库（`arm64-v8a`、`armeabi-v7a`、`x86`、`x86_64`）。萤页自身代码采用独立模块实现归档读取（`SevenZipArchiveSource` / `SmbSevenZipArchiveSource`），未修改该库。
  - 如需该组件的完整许可证文本与源码，请参阅其发行包/项目仓库；如需重新链接或替换该库版本，可自行从上述坐标构建。

> 本文件为一般性归属说明，不构成法律意见；发布者应结合分发地区与方式核对完整许可证文本。
