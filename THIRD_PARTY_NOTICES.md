# 第三方组件与许可证

本文件列出 compose-mc 各平台 jar（`compose-mc-<版本>-<平台>.jar`）实际打包的第三方组件，以及 `api`、`composable`、`sources` 发布物中未打包第三方代码的说明。许可证原文和需要保留的声明在 [`licenses/`](licenses/)。

打包位置：

- 平台 jar：`META-INF/licenses/compose-mc/` 下含 `LICENSE`、`THIRD_PARTY_NOTICES.md` 和 `licenses/`。
- `api`、`composable`、`sources` jar：`META-INF/LICENSE`，只含本项目的 MIT 许可证。

项目自身代码以 MIT 许可证发布，见 [`LICENSE`](LICENSE)。下表版本以 `4.0.0-alpha.3` 的 Gradle 解析结果为准（`compose-mc/gradle/payload.gradle` 与 `compose-mc/build.gradle`）。

## 1. 总览

| 类别 | 数量 | 说明 |
| --- | --- | --- |
| Java 运行时闭包（payload） | 35 | 压缩进平台 jar 的 `composemc-payload/libs.bin.xz`，全部为 Apache-2.0 |
| JarJar 嵌入的 xz | 1 | `org.tukaani:xz:1.10`，0BSD |
| Skiko 原生运行时 | 6 | 每个平台一个 artifact，Apache-2.0；Skiko 自身代码 |
| 原生库静态链接的第三方组件 | 15 | 见第 3 节，随 Skiko 0.9.37.4 预编译的 Skia 构建包一起链接进原生库 |

合计 57 项。许可证分布：Apache-2.0 44 项，BSD 系 4 项（Skia、libwebp、libjpeg-turbo、Vulkan 头文件许可证），MIT 3 项（HarfBuzz、expat、D3D12MemoryAllocator），0BSD 1 项，zlib 1 项，libpng 1 项，ICU 1 项，FreeType（FTL）1 项，Adobe DNG SDK 1 项。没有 GPL、LGPL 或 AGPL 组件。

## 2. Java 运行时闭包与 Skiko

以下 35 个 jar 按 `compose-mc/gradle/payload.gradle` 的 `payload` 配置解析，`transitive = false`，清单即完整闭包。payload 容器里另有一个项目自己的 `panel.jar`，不属于第三方组件。坐标列为实际解析到的 jar（例如 `androidx.annotation:annotation` 在运行时解析为 `annotation-jvm`）。许可证以 POM 的 `licenses` 段为准，全部为 Apache-2.0；POM 地址列为核对所用的来源。

| 序号 | 坐标 | 版本 | 许可证 | 来源 |
| --- | --- | --- | --- | --- |
| 1 | `androidx.arch.core:core-common` | 2.2.0 | Apache-2.0 | [POM](https://dl.google.com/dl/android/maven2/androidx/arch/core/core-common/2.2.0/core-common-2.2.0.pom) |
| 2 | `org.jetbrains.runtime:jbr-api` | 1.5.0 | Apache-2.0 | [POM](https://repo1.maven.org/maven2/org/jetbrains/runtime/jbr-api/1.5.0/jbr-api-1.5.0.pom) |
| 3 | `org.jspecify:jspecify` | 1.0.0 | Apache-2.0 | [POM](https://repo1.maven.org/maven2/org/jspecify/jspecify/1.0.0/jspecify-1.0.0.pom) |
| 4 | `org.jetbrains.kotlin:kotlin-stdlib` | 2.3.20 | Apache-2.0 | [POM](https://repo1.maven.org/maven2/org/jetbrains/kotlin/kotlin-stdlib/2.3.20/kotlin-stdlib-2.3.20.pom) |
| 5 | `org.jetbrains.kotlinx:kotlinx-coroutines-core-jvm` | 1.10.2 | Apache-2.0 | [POM](https://repo1.maven.org/maven2/org/jetbrains/kotlinx/kotlinx-coroutines-core-jvm/1.10.2/kotlinx-coroutines-core-jvm-1.10.2.pom) |
| 6 | `androidx.annotation:annotation-jvm` | 1.9.1 | Apache-2.0 | [POM](https://dl.google.com/dl/android/maven2/androidx/annotation/annotation-jvm/1.9.1/annotation-jvm-1.9.1.pom) |
| 7 | `androidx.collection:collection-jvm` | 1.5.0 | Apache-2.0 | [POM](https://dl.google.com/dl/android/maven2/androidx/collection/collection-jvm/1.5.0/collection-jvm-1.5.0.pom) |
| 8 | `androidx.compose.runtime:runtime-desktop` | 1.10.2 | Apache-2.0 | [POM](https://dl.google.com/dl/android/maven2/androidx/compose/runtime/runtime-desktop/1.10.2/runtime-desktop-1.10.2.pom) |
| 9 | `androidx.compose.runtime:runtime-annotation-jvm` | 1.10.2 | Apache-2.0 | [POM](https://dl.google.com/dl/android/maven2/androidx/compose/runtime/runtime-annotation-jvm/1.10.2/runtime-annotation-jvm-1.10.2.pom) |
| 10 | `androidx.compose.runtime:runtime-retain-desktop` | 1.10.2 | Apache-2.0 | [POM](https://dl.google.com/dl/android/maven2/androidx/compose/runtime/runtime-retain-desktop/1.10.2/runtime-retain-desktop-1.10.2.pom) |
| 11 | `androidx.compose.runtime:runtime-saveable-desktop` | 1.10.2 | Apache-2.0 | [POM](https://dl.google.com/dl/android/maven2/androidx/compose/runtime/runtime-saveable-desktop/1.10.2/runtime-saveable-desktop-1.10.2.pom) |
| 12 | `androidx.lifecycle:lifecycle-common-jvm` | 2.9.4 | Apache-2.0 | [POM](https://dl.google.com/dl/android/maven2/androidx/lifecycle/lifecycle-common-jvm/2.9.4/lifecycle-common-jvm-2.9.4.pom) |
| 13 | `androidx.lifecycle:lifecycle-runtime-desktop` | 2.9.4 | Apache-2.0 | [POM](https://dl.google.com/dl/android/maven2/androidx/lifecycle/lifecycle-runtime-desktop/2.9.4/lifecycle-runtime-desktop-2.9.4.pom) |
| 14 | `androidx.lifecycle:lifecycle-runtime-compose-desktop` | 2.9.4 | Apache-2.0 | [POM](https://dl.google.com/dl/android/maven2/androidx/lifecycle/lifecycle-runtime-compose-desktop/2.9.4/lifecycle-runtime-compose-desktop-2.9.4.pom) |
| 15 | `androidx.lifecycle:lifecycle-viewmodel-desktop` | 2.9.4 | Apache-2.0 | [POM](https://dl.google.com/dl/android/maven2/androidx/lifecycle/lifecycle-viewmodel-desktop/2.9.4/lifecycle-viewmodel-desktop-2.9.4.pom) |
| 16 | `androidx.lifecycle:lifecycle-viewmodel-savedstate-desktop` | 2.9.4 | Apache-2.0 | [POM](https://dl.google.com/dl/android/maven2/androidx/lifecycle/lifecycle-viewmodel-savedstate-desktop/2.9.4/lifecycle-viewmodel-savedstate-desktop-2.9.4.pom) |
| 17 | `androidx.navigationevent:navigationevent-desktop` | 1.0.2 | Apache-2.0 | [POM](https://dl.google.com/dl/android/maven2/androidx/navigationevent/navigationevent-desktop/1.0.2/navigationevent-desktop-1.0.2.pom) |
| 18 | `androidx.savedstate:savedstate-desktop` | 1.3.3 | Apache-2.0 | [POM](https://dl.google.com/dl/android/maven2/androidx/savedstate/savedstate-desktop/1.3.3/savedstate-desktop-1.3.3.pom) |
| 19 | `androidx.savedstate:savedstate-compose-desktop` | 1.3.3 | Apache-2.0 | [POM](https://dl.google.com/dl/android/maven2/androidx/savedstate/savedstate-compose-desktop/1.3.3/savedstate-compose-desktop-1.3.3.pom) |
| 20 | `org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose-desktop` | 2.9.6 | Apache-2.0 | [POM](https://repo1.maven.org/maven2/org/jetbrains/androidx/lifecycle/lifecycle-runtime-compose-desktop/2.9.6/lifecycle-runtime-compose-desktop-2.9.6.pom) |
| 21 | `org.jetbrains.androidx.savedstate:savedstate-compose-desktop` | 1.3.6 | Apache-2.0 | [POM](https://repo1.maven.org/maven2/org/jetbrains/androidx/savedstate/savedstate-compose-desktop/1.3.6/savedstate-compose-desktop-1.3.6.pom) |
| 22 | `org.jetbrains.compose.animation:animation-desktop` | 1.10.1 | Apache-2.0 | [POM](https://repo1.maven.org/maven2/org/jetbrains/compose/animation/animation-desktop/1.10.1/animation-desktop-1.10.1.pom) |
| 23 | `org.jetbrains.compose.animation:animation-core-desktop` | 1.10.1 | Apache-2.0 | [POM](https://repo1.maven.org/maven2/org/jetbrains/compose/animation/animation-core-desktop/1.10.1/animation-core-desktop-1.10.1.pom) |
| 24 | `org.jetbrains.compose.foundation:foundation-desktop` | 1.10.1 | Apache-2.0 | [POM](https://repo1.maven.org/maven2/org/jetbrains/compose/foundation/foundation-desktop/1.10.1/foundation-desktop-1.10.1.pom) |
| 25 | `org.jetbrains.compose.foundation:foundation-layout-desktop` | 1.10.1 | Apache-2.0 | [POM](https://repo1.maven.org/maven2/org/jetbrains/compose/foundation/foundation-layout-desktop/1.10.1/foundation-layout-desktop-1.10.1.pom) |
| 26 | `org.jetbrains.compose.runtime:runtime-desktop` | 1.10.1 | Apache-2.0 | [POM](https://repo1.maven.org/maven2/org/jetbrains/compose/runtime/runtime-desktop/1.10.1/runtime-desktop-1.10.1.pom) |
| 27 | `org.jetbrains.compose.runtime:runtime-saveable-desktop` | 1.10.1 | Apache-2.0 | [POM](https://repo1.maven.org/maven2/org/jetbrains/compose/runtime/runtime-saveable-desktop/1.10.1/runtime-saveable-desktop-1.10.1.pom) |
| 28 | `org.jetbrains.compose.ui:ui-desktop` | 1.10.1 | Apache-2.0 | [POM](https://repo1.maven.org/maven2/org/jetbrains/compose/ui/ui-desktop/1.10.1/ui-desktop-1.10.1.pom) |
| 29 | `org.jetbrains.compose.ui:ui-backhandler-desktop` | 1.10.1 | Apache-2.0 | [POM](https://repo1.maven.org/maven2/org/jetbrains/compose/ui/ui-backhandler-desktop/1.10.1/ui-backhandler-desktop-1.10.1.pom) |
| 30 | `org.jetbrains.compose.ui:ui-geometry-desktop` | 1.10.1 | Apache-2.0 | [POM](https://repo1.maven.org/maven2/org/jetbrains/compose/ui/ui-geometry-desktop/1.10.1/ui-geometry-desktop-1.10.1.pom) |
| 31 | `org.jetbrains.compose.ui:ui-graphics-desktop` | 1.10.1 | Apache-2.0 | [POM](https://repo1.maven.org/maven2/org/jetbrains/compose/ui/ui-graphics-desktop/1.10.1/ui-graphics-desktop-1.10.1.pom) |
| 32 | `org.jetbrains.compose.ui:ui-text-desktop` | 1.10.1 | Apache-2.0 | [POM](https://repo1.maven.org/maven2/org/jetbrains/compose/ui/ui-text-desktop/1.10.1/ui-text-desktop-1.10.1.pom) |
| 33 | `org.jetbrains.compose.ui:ui-unit-desktop` | 1.10.1 | Apache-2.0 | [POM](https://repo1.maven.org/maven2/org/jetbrains/compose/ui/ui-unit-desktop/1.10.1/ui-unit-desktop-1.10.1.pom) |
| 34 | `org.jetbrains.compose.ui:ui-util-desktop` | 1.10.1 | Apache-2.0 | [POM](https://repo1.maven.org/maven2/org/jetbrains/compose/ui/ui-util-desktop/1.10.1/ui-util-desktop-1.10.1.pom) |
| 35 | `org.jetbrains.skiko:skiko-awt` | 0.9.37.4 | Apache-2.0 | [POM](https://repo1.maven.org/maven2/org/jetbrains/skiko/skiko-awt/0.9.37.4/skiko-awt-0.9.37.4.pom) |

另有 Skiko 原生运行时 6 个 artifact（同一版本 0.9.37.4，Apache-2.0，POM 已核对）：

| 平台 | 坐标 | 包内原生文件 |
| --- | --- | --- |
| linux-x64 | `org.jetbrains.skiko:skiko-awt-runtime-linux-x64` | `libskiko-linux-x64.so` |
| linux-arm64 | `org.jetbrains.skiko:skiko-awt-runtime-linux-arm64` | `libskiko-linux-arm64.so` |
| windows-x64 | `org.jetbrains.skiko:skiko-awt-runtime-windows-x64` | `skiko-windows-x64.dll`、`icudtl.dat` |
| windows-arm64 | `org.jetbrains.skiko:skiko-awt-runtime-windows-arm64` | `skiko-windows-arm64.dll`、`icudtl.dat` |
| macos-x64 | `org.jetbrains.skiko:skiko-awt-runtime-macos-x64` | `libskiko-macos-x64.dylib` |
| macos-arm64 | `org.jetbrains.skiko:skiko-awt-runtime-macos-arm64` | `libskiko-macos-arm64.dylib` |

来源：`https://repo1.maven.org/maven2/org/jetbrains/skiko/`。Skiko 仓库 `v0.9.37.4` 标签的 `skiko/gradle.properties` 固定 `dependencies.skia=m138-80d088a-1`，没有按平台覆盖，因此六个平台使用同一 Skia 版本。Skiko 源码仓库根目录的 `NOTICE` 为 Apache-2.0 要求的上游声明，已原样收录于 [`licenses/Skiko-NOTICE.txt`](licenses/Skiko-NOTICE.txt)。

JarJar 嵌入的 xz：

| 坐标 | 版本 | 许可证 | 来源 |
| --- | --- | --- | --- |
| `org.tukaani:xz` | 1.10 | 0BSD | [POM](https://repo1.maven.org/maven2/org/tukaani/xz/1.10/xz-1.10.pom)；源码头部 SPDX 标识 `0BSD` |

## 3. 原生库静态链接的第三方组件

Skiko 原生库由 JetBrains 预编译的 Skia 构建包（[`skia-pack` 发布 `m138-80d088a-1`](https://github.com/JetBrains/skia-pack/releases/tag/m138-80d088a-1)）静态链接而成。Skia 源码为 [JetBrains/skia](https://github.com/JetBrains/skia) 在 `80d088a` 的提交，其 `DEPS` 固定了各第三方库的版本。构建脚本 `script/build.py` 中 `skia_use_system_*` 全部为 `false`，即所有依赖都用 Skia 自带的源码构建，没有使用系统库。

各组件是否编入、编入哪些平台，依据 Skia 构建包中 `out/Release-<平台>/` 下的静态库清单（`.a` / `.lib`）；版本依据构建包里的头文件宏或二进制中的版本字符串；许可证原文取自构建包内的上游文件，或取自 `DEPS` 固定的上游提交。

| 组件 | 版本 | 许可证 | 编入平台 | 确认依据 | 来源（DEPS 固定的提交） |
| --- | --- | --- | --- | --- | --- |
| Skia（含 skcms、skottie、skparagraph、bentleyottmann、jsonreader 等 Skia 自身模块） | m138-80d088a | BSD-3-Clause | 全部 | `libskia.a` 等；`LICENSE` 来自 JetBrains/skia@80d088a | https://github.com/JetBrains/skia @80d088a |
| ICU | 74.2 | ICU License 与 Unicode License V3 | 全部（Windows 另含 `icudtl.dat`） | `libicu.a` / `icu.lib`；`uvernum.h` 中 `U_ICU_VERSION "74.2"`；原生库中符号经 `icu_skiko` 命名空间重命名 | https://chromium.googlesource.com/chromium/deps/icu @364118a1 |
| HarfBuzz | 11.2.1 | HarfBuzz 的 "Old MIT" 许可证 | 全部 | `libharfbuzz.a` / `harfbuzz.lib`；`hb-version.h` 中 `11.2.1`；二进制含 `hb_` 符号 | https://github.com/harfbuzz/harfbuzz @08b52ae2 |
| FreeType | 2.13.3 | FTL（FreeType License，与 GPLv2 双许可，本项目选 FTL） | Linux、Linux arm64（Windows 与 macOS 不含） | `libfreetype2.a`；`freetype.h` 中 `2.13.3`；Linux 原生库含 `FT_` 符号 | https://chromium.googlesource.com/chromium/src/third_party/freetype2 @702e4a1d |
| libpng | 1.6.43 | libpng License | 全部 | `libpng.a` / `libpng.lib`；`png.h` 与二进制字符串 `libpng version 1.6.43` | https://skia.googlesource.com/third_party/libpng @ed217e3e |
| zlib | 1.3.0.1-motley（Chromium 分支，二进制字符串 `deflate 1.3.0.1`） | zlib License | 全部 | `libzlib.a` / `zlib.lib`；`zlib.h` 中 `ZLIB_VERSION "1.3.0.1-motley"` | https://chromium.googlesource.com/chromium/src/third_party/zlib @646b7f56 |
| libwebp | 版本未能确认（见第 4 节） | BSD-3-Clause，外加 PATENTS 专利授权 | 全部 | `libwebp.a` / `libwebp.lib`；二进制含 `WebP*` 符号 | https://chromium.googlesource.com/webm/libwebp @845d5476 |
| libjpeg-turbo | 3.1.0 | BSD-3-Clause、IJG、zlib 三种条款（见 `libjpeg-turbo-LICENSE.md` 和 `libjpeg-turbo-README.ijg`） | 全部 | `libjpeg.a`、`libjpeg12.a`、`libjpeg16.a` / 对应 `.lib`；二进制字符串 `libjpeg-turbo version 3.1.0` | https://chromium.googlesource.com/chromium/deps/libjpeg_turbo @e14cbfaa |
| expat | 2.7.1 | MIT | Linux、macOS、Windows | `libexpat.a` / `expat.lib`；二进制字符串 `expat_2.7.1` | https://github.com/libexpat/libexpat @8e49998f |
| wuffs | 版本未能确认（见第 4 节） | Apache-2.0 | 全部 | `libwuffs.a` / `wuffs.lib`；二进制含 `wuffs_` 符号 | https://github.com/google/wuffs @e3f919cc |
| piex | 版本未能确认（见第 4 节） | Apache-2.0 | Linux、macOS（Windows 不含） | `libpiex.a`；二进制含 `piex::` 符号 | https://android.googlesource.com/platform/external/piex @bb217acd |
| Adobe DNG SDK | 1.4（`NOTICE` 自述） | Adobe DNG SDK License（非 OSI 许可证，见第 5 节） | Linux、macOS（Windows 不含） | `libdng_sdk.a`；二进制含 `dng_` 符号（Linux 约 300 个，macOS 约 1300 个） | https://android.googlesource.com/platform/external/dng_sdk @dbe0a676 |
| SPIRV-Cross | 上游提交 b8fcf307 | Apache-2.0 | Windows | `spirv_cross.lib`；Windows 原生库含 SPIRV-Cross 的诊断字符串 | https://github.com/KhronosGroup/SPIRV-Cross @b8fcf307 |
| D3D12MemoryAllocator | 上游提交 169895d5 | MIT | Windows | `d3d12allocator.lib`；未在二进制中找到其符号，见第 4 节 | https://github.com/GPUOpen-LibrariesAndSDKs/D3D12MemoryAllocator @169895d5 |
| Vulkan 头文件许可证（Skia 随附的 `include/third_party/vulkan/LICENSE`，Google BSD 三条款） | 随 Skia m138 | BSD 类（Google） | 全部（仅头文件，编译时使用） | 构建包 `include/third_party/vulkan/LICENSE` | 同 Skia |

未编入、因此未收录的组件：ANGLE（`angle2`）与 SwiftShader。构建包的 `out/` 中没有对应的静态库，构建包里只有它们的 `LICENSE` 与头文件，原生库中没有其代码。

## 4. 未能确认的地方

- **libwebp、wuffs、piex 的版本号**：二进制中没有取到版本字符串，目前只能确定到 Skia 锁定的上游提交（分别为 `845d5476`、`e3f919cc`、`bb217acd`）。
- **skcms**：Skia 源码中 `modules/skcms` 的单独 `LICENSE` 没有在 JetBrains/skia@80d088a 中取到（路径返回 404），目前按 Skia 根目录的 BSD-3-Clause 许可证归入 Skia 一项，未单独核对其版权行。
- **Vulkan 头文件许可证**：使用的是 Skia 构建包内的副本，没有与上游 Vulkan-Headers 提交比对（chromium 镜像上对应路径返回 404）。
- **D3D12MemoryAllocator**：Windows 构建包里有 `d3d12allocator.lib`，但在 `skiko-windows-x64.dll` 中没有找到它的符号，无法确认是否实际链接。为保守起见仍然收录其 MIT 许可证。
- **Java 组件的许可证**：以 POM 的 `licenses` 段为准，没有逐个对照上游仓库的 `LICENSE` 文件。35 个 jar 中都没有 `NOTICE` 文件。
- **Apache-2.0 的上游 NOTICE**：只有 Skiko 有 `NOTICE`，已收录。对其他 Apache-2.0 组件，只核对了 jar 内容，以及部分上游仓库（Kotlin、kotlinx.coroutines、jspecify、compose-multiplatform-core、wuffs、SPIRV-Cross）按猜测的标签或主干路径查询，未命中 `NOTICE`。这不能完全保证上游没有 `NOTICE`；jbr-api 与 androidx 的上游仓库未核对。
- **0BSD 原文**：来自 SPDX 官方的 `0BSD.txt`，其中的 `Copyright (C) YEAR by AUTHOR EMAIL` 是 SPDX 模板行。xz 的实际版权声明见 [`licenses/xz-COPYRIGHT.txt`](licenses/xz-COPYRIGHT.txt)（摘自源码头部）。xz 的上游 git 仓库（git.tukaani.org）本次没有访问成功。

## 5. 需要注意的许可证条款

- **Adobe DNG SDK（仅 Linux 与 macOS 原生库）**：这不是 OSI 认可的许可证。它要求在分发的副本中保留版权和声明（第 2 条）；如果在商业产品中分发，要为 Adobe 承担赔偿责任（第 5 条）；限制使用 Adobe 与 DNG 商标（第 6 条）；适用加利福尼亚州法律（第 8 条）。它不是 GPL 式的传染性许可证，但与 MIT 发布相比多出了赔偿义务，需要法务确认。如果不能接受，可在 Skia 构建配置中去掉 DNG（`skia_use_dng_sdk`），这需要重新构建 Skiko 原生库，不属于本仓库的改动。
- **FreeType（仅 Linux 原生库）**：FTL 与 GPLv2 双许可，本项目按 FTL 使用，没有选择 GPLv2。FTL 要求在文档中致谢，原句见下面的“致谢”。
- **libjpeg-turbo**：按其许可证第 2 条，在产品文档中需要包含 "This software is based in part on the work of the Independent JPEG Group." 这句声明，见下面的“致谢”。
- **Apache-2.0 组件**：分发时需要保留许可证文本和 NOTICE，Skiko 的 `NOTICE` 已收录。

### 致谢

- Portions of this software are copyright © 2024 The FreeType Project (www.freetype.org). All rights reserved.（仅 Linux 平台 jar）
- This software is based in part on the work of the Independent JPEG Group.

## 6. 许可证文件

所有许可证原文位于 [`licenses/`](licenses/)：

| 文件 | 对应组件 |
| --- | --- |
| `Apache-2.0.txt` | 所有 Apache-2.0 组件（Java 闭包、Skiko、wuffs、piex、SPIRV-Cross） |
| `Skiko-NOTICE.txt` | Skiko 的上游 NOTICE |
| `0BSD.txt`、`xz-COPYRIGHT.txt` | xz |
| `Skia-BSD-3-Clause.txt` | Skia（含 skcms） |
| `Skia-vulkan-headers-LICENSE.txt` | Skia 随附的 Vulkan 头文件许可证 |
| `ICU-LICENSE.txt` | ICU（含 `icudtl.dat`） |
| `HarfBuzz-COPYING.txt` | HarfBuzz |
| `FreeType-FTL.TXT`、`FreeType-LICENSE.TXT` | FreeType（GPLv2 选项未采用，文本未收录） |
| `libpng-LICENSE.txt` | libpng |
| `zlib-LICENSE.txt` | zlib |
| `libwebp-COPYING.txt`、`libwebp-PATENTS.txt` | libwebp |
| `libjpeg-turbo-LICENSE.md`、`libjpeg-turbo-README.ijg`（IJG 许可证正文） | libjpeg-turbo |
| `expat-COPYING.txt` | expat |
| `Adobe-DNG-SDK-LICENSE.txt`、`Adobe-DNG-SDK-NOTICE.txt` | Adobe DNG SDK |
| `D3D12MemoryAllocator-LICENSE.txt` | D3D12MemoryAllocator |
