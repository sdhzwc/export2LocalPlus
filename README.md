# export2LocalPlus

export2LocalPlus 是一款 IntelliJ IDEA 插件，用于把项目视图中选中的文件或文件夹按层级导出到本地目录。它适合在排查问题、交付代码片段、整理 Maven 项目的源码与编译产物时快速打包所需内容。

作者：xiaokenai

![export2LocalPlus 图标](resources/META-INF/pluginIcon.svg)

![export2LocalPlus 导出界面](docs/screenshots/export2localplus-dialog.png)

## 功能特性

- 支持从 Project 视图右键唤出，也支持快捷键唤出，默认快捷键为 `Ctrl+Alt+E`。
- 支持按文件树层级勾选导出范围，可单独选择文件、文件夹或整棵子树。
- 支持导出 Java 源码、Maven 编译产物以及其他资源文件。
- 支持中文和英文界面切换，检索中文文件名、英文文件名和路径片段。
- 支持检索结果上一个/下一个定位，并可一键勾选匹配项。
- 支持统计已选择的文件夹数量和文件数量。
- 支持显示或隐藏完整路径，默认隐藏路径，让导出范围更易扫读。
- 支持在 IDEA 设置页中配置默认语言和快捷键。

## 安装

1. 获取或构建 `export2LocalPlus.jar`。
2. 打开 IntelliJ IDEA。
3. 进入 `Settings/Preferences > Plugins`。
4. 点击齿轮按钮，选择 `Install Plugin from Disk...`。
5. 选择 `export2LocalPlus.jar` 并重启 IDE。

## 使用方式

1. 在 IDEA 的 Project 视图中选择一个或多个文件/文件夹。
2. 右键选择 `导出到本地`，或按 `Ctrl+Alt+E`。
3. 选择保存位置。
4. 勾选导出类型：`Java 源码`、`编译产物`。
5. 在 `导出范围` 中按层级勾选需要导出的内容。
6. 可输入关键字检索文件名或路径，使用 `上一个` / `下一个` 定位结果。
7. 点击 `开始导出`。

## 配置

配置入口位于：

`Settings/Preferences > Tools > export2LocalPlus`

可配置内容：

- 默认语言：`中文` / `English`
- 唤出快捷键：可录入新的快捷键组合，也可清空快捷键

如果当前 Keymap 不允许直接修改，请先在 IDEA 的 Keymap 设置中复制一份自定义 Keymap，再重新配置快捷键。

## 导出规则

- 选中 `Java 源码` 时，会把 `src/main/java` 和 `src/main/resources` 中对应内容导出到本地源码目录。
- 选中 `编译产物` 时，会把 Maven 项目中 `target/classes` 对应的 `.class` 文件或资源导出到本地目标目录。
- 非 Maven 标准路径下的普通文件会按原路径结构复制。
- 如果选择了编译产物但项目尚未构建，请先执行 Maven/IDEA 构建后再导出。

## 构建

项目为 IntelliJ IDEA 插件工程，可直接使用 IDEA 打开并构建插件包。也可以使用 IDEA 自带 JBR 和 IDEA SDK 依赖进行命令行编译打包：

```bash
IDEA_HOME="/Applications/IntelliJ IDEA.app/Contents"
mkdir -p build/classes
"$IDEA_HOME/jbr/Contents/Home/bin/javac" -encoding UTF-8 --release 8 \
  -cp "$IDEA_HOME/lib/*:$IDEA_HOME/plugins/java/lib/*:$IDEA_HOME/plugins/uiDesigner/lib/*:$IDEA_HOME/plugins/maven/lib/maven3/lib/commons-lang3-3.12.0.jar" \
  -d build/classes \
  src/Export2LocalPlusAction.java src/Export2LocalPlusDialog.java src/Export2LocalPlusConfigurable.java
jar cf export2LocalPlus.jar -C build/classes . -C resources META-INF
```

## 兼容性

- IntelliJ Platform since-build: `173.0`，不设置 `until-build`，用于覆盖更多 IDEA 后续大版本。
- 插件字节码目标：Java 8，便于兼容较早版本的 IntelliJ Platform。
- 运行时避免依赖非必要的新平台 API，项目根目录、Keymap、配置存储等能力均采用较稳定的 IntelliJ Platform API。
- 同时提供 `pluginIcon.svg` / `pluginIcon_dark.svg` 和 PNG 兜底图标资源，兼顾新旧 IDE 的插件图标展示。
- 编译产物导出逻辑主要面向 Maven 标准目录结构。

## License

This project is licensed under the Apache License 2.0. See [LICENSE](LICENSE) for details.
