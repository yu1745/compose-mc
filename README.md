# Compose MC · NeoForge 1.21.1

用于 Minecraft 客户端的 Compose 渲染前置和菜单组件。目标版本为 Minecraft 1.21.1、NeoForge 21.1.265 至 21.2 之前、Java 21。Compose Desktop 1.10.1 通过 Skiko 0.9.37.4 绘制到 Minecraft 主 framebuffer。

| 模块 | Mod ID | 职责 |
| --- | --- | --- |
| [`compose-mc`](compose-mc/) | `composemc` | 平台载荷、隔离类加载、Skia 渲染与 GL 状态恢复、键盘和剪贴板、原生 `ItemStack` 混排和裁剪、Java 与 Kotlin 接入 |
| [`menu`](menu/) | `menumod` | 可嵌入的 `MenuPanel`、`GlDemoScreen` 和 `/menu4` 物料演示 |

`:menu` 使用 Gradle 项目依赖 `:compose-mc`，并在 NeoForge 元数据声明客户端必需前置。菜单 jar 只包含自己的 JVM 字节码和模组元数据。

## 构建和安装

```bash
./gradlew clean build dist
./gradlew dist -Pplatform=windows-x64
./gradlew dist -Pplatforms=linux-x64,windows-x64
./gradlew dist -Pplatforms=all
./gradlew :compose-mc:publishToMavenLocal
```

`dist` 默认选择构建 JVM 的平台，并刷新 `dist/` 中的本次产物。目录包含每个所选平台的 `compose-mc-<版本>-<平台>.jar`、一份通用的 `menumod-<版本>.jar` 和记录字节数及 SHA-256 的 `build-info.json`。玩家在客户端 `mods/` 放入与游戏 JVM 匹配的一份 Compose MC jar 和菜单 jar，进世界执行 `/menu4`。

Skiko 0.9.37.4 在 Maven Central 通过不同的 artifact ID 发布这六个变体。

| 平台 | Skiko Maven artifact ID | 包内原生文件 |
| --- | --- | --- |
| `linux-x64` | `skiko-awt-runtime-linux-x64` | `libskiko-linux-x64.so` |
| `linux-arm64` | `skiko-awt-runtime-linux-arm64` | `libskiko-linux-arm64.so` |
| `windows-x64` | `skiko-awt-runtime-windows-x64` | `skiko-windows-x64.dll`、`icudtl.dat` |
| `windows-arm64` | `skiko-awt-runtime-windows-arm64` | `skiko-windows-arm64.dll`、`icudtl.dat` |
| `macos-x64` | `skiko-awt-runtime-macos-x64` | `libskiko-macos-x64.dylib` |
| `macos-arm64` | `skiko-awt-runtime-macos-arm64` | `libskiko-macos-arm64.dylib` |

每个包包含公共 Compose JVM 载荷和目标平台的原生文件。Skiko 的 macOS 上游 jar 同时包含两种架构，本项目只提取目标架构。加载 mod 时会校验游戏 JVM 平台，装错时报告当前平台和 jar 目标平台。第一次打开面板会解包到 `<游戏目录>/.composemc-cache/<载荷哈希>-<平台>/`。xz 解码器由 NeoForge Jar-in-Jar 加载。

## 发布到 Maven 镜像

把 `yu1745/maven` 检出到 `../maven`，执行下面的命令，再提交并推送该仓库。改动发布内容前先升 `gradle.properties` 的 `mod_version`，不要覆盖已发布的版本。

```bash
./gradlew :compose-mc:publishComposeMcPublicationToMirrorRepository -Pplatforms=all -PmirrorDir=../maven
```

## 纯 Java 模组接入

在下游 NeoForge 项目按下列方式配置，从公开的 Maven 镜像 [`yu1745/maven`](https://github.com/yu1745/maven) 下载，不需要登录。改前置源码时换成 `mavenLocal()`，并先执行 `publishToMavenLocal`。运行时也可直接把对应平台的发布 jar 放入开发客户端和玩家的 `mods/`。

```groovy
repositories {
    maven {
        url = 'https://raw.githubusercontent.com/yu1745/maven/main'
        content { includeGroup 'com.menumod' }
    }
}

dependencies {
    compileOnly 'com.menumod:compose-mc:4.0.0-alpha.3'
    runtimeOnly 'com.menumod:compose-mc:4.0.0-alpha.3:linux-x64'
}
```

普通 Maven 坐标提供 Java 编译 API，`sources` 是源码包，平台 classifier 提供可安装的前置 Mod。`publishToMavenLocal` 同样接受 `-Pplatform` 或 `-Pplatforms`。下游模组的 `neoforge.mods.toml` 声明客户端依赖。

```toml
[[dependencies.yourmod]]
modId="composemc"
type="required"
versionRange="[4.0.0-alpha.3]"
ordering="AFTER"
side="CLIENT"
```

在客户端线程创建面板。Java 入口使用 Minecraft 和 Java 类型。

```java
import com.menumod.api.ComposePanels;
import com.menumod.api.PanelCallbacks;
import com.menumod.api.PanelModel;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.List;

var minecraft = Minecraft.getInstance();
var model = new PanelModel(
    "物料库存", "当前产线",
    new PanelModel.Input("搜索物料", ""),
    List.of(new PanelModel.ItemRow("iron", "铁锭", new ItemStack(Items.IRON_INGOT, 64), "产线 A"))
);
minecraft.setScreen(ComposePanels.createScreen(minecraft.screen, Component.literal("物料库存"), model,
    new PanelCallbacks() {
        @Override
        public void onItemClicked(String rowId) {
            // 用 rowId 查询客户端同步状态，或由下游发送业务请求。
        }
    }));
```

- `ComposePanels.createView(model, callbacks)` 返回可嵌入自定义 `Screen` 的 `PanelView`。将渲染矩形和默认屏幕坐标的 `GuiGraphics` 交给 `render`，将相对面板左上角的鼠标坐标和键盘事件交给视图。界面移除时调用 `close()`。
- `PanelView.setModel` 提交新的快照。行 ID 应保持稳定且唯一，悬停和点击回调使用该 ID。模型持有 `ItemStack` 副本。设置 `input` 为 `null` 可隐藏输入框。刷新数据时可用 `onInputChanged` 回传最新文字。

## Kotlin Composable 接入

用与前置一致的 Kotlin Compose 编译插件和 Compose 版本，并设置 `compileOnly 'com.menumod:compose-mc:4.0.0-alpha.3:composable'` 和 `compileOnly 'org.jetbrains.compose.foundation:foundation-desktop:1.10.1'`。Compose 依赖可从 Maven Central 与 Google Maven 解析，运行时由前置提供。

入口实现 `com.menumod.runtime.ComposableContent`，提供公开的无参构造函数。将入口与布局类放在独立包，从模组入口类调用 `ComposePanels.createComposableScreen(parent, title, ModClient.class, "yourmod.layout.Content")` 或 `createComposableView`。用 `MinecraftItemSlot` 嵌入原生物品，或用 `ModelPanelState.Content` 绘制模型驱动的面板。组件库可用 `registerComposablePackage` 将指定布局包公开给其他模组，例如 `menu` 提供的 `com.menumod.menu.MenuPanel`。布局类通过隔离场景加载，普通模组入口通过 Java 类型发起调用。

## 实机冒烟

```bash
DISPLAY=:0 ./gradlew :menu:runClient
scripts/smoke.sh --world qa --display :0
scripts/prod-smoke.sh --world qa --display :0
```

脚本需要 X11 显示、`wmctrl`、`jq` 以及 `mdb` 或 `mcdebug`。脚本复制 `run/saves/<世界>` 到独立游戏目录，执行 `/menu4`，检查中文提交、滚动后的原生物品绘制及窗口调整后重绘，然后正常保存退出。在游戏目录或 `--out` 指定位置查看初始面板、中文输入、滚动裁剪和窗口缩放截图。生产脚本将两个发行 jar 同时复制到独立游戏目录的 `mods/`，禁用开发源码注入。

中文显示依赖系统字体。Minecraft 的字符回调提供已提交的 Unicode 文本，Compose 场景暂未接入系统 IME 的预编辑串和候选框定位。实机冒烟覆盖 Linux x64 和 AMD Mesa。

## 许可证

项目代码以 MIT 许可证发布，见 [`LICENSE`](LICENSE)。平台 jar 内的第三方组件（Compose、Kotlin、Skiko，以及 Skiko 原生库静态链接的 Skia、ICU、FreeType 等）的清单、版本和许可证见 [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md)，许可证原文位于 [`licenses/`](licenses/)。平台 jar 中对应文件在 `META-INF/licenses/compose-mc/` 下；`api`、`composable`、`sources` jar 只含 `META-INF/LICENSE`。
