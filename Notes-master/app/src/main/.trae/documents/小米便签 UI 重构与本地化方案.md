# 小米便签 UI 重构与功能升级计划

根据您的要求，我制定了以下重构计划，旨在实现双主界面设计、极简黑白灰风格、以及全面的本地化适配，同时遵循高内聚、低耦合的软件工程原则。

## 1. 资源准备与本地化 (Resource & Localization)

### 图标与图片

* **重命名图标文件**: 将 `res/drawable-hdpi/小米.png` 重命名为 `res/drawable-hdpi/ic_new_launcher.png` (符合 Android 资源命名规范)。

* **更新应用图标**: 修改 `AndroidManifest.xml`，将应用图标指向新的资源。

* **背景优化**: 创建或修改背景资源，移除旧的纹理背景，使用纯色或极简风格的黑白灰背景。

### 汉化与文案优化

* **全量汉化**: 修改 `res/values/strings.xml`，将所有英文字符串替换为中文。

  * `Add note` -> `创建笔记`

  * `Search` -> `搜索`

  * `Settings` -> `设置`

  * `Call` -> `拨打电话` 等。

* **语境适配**: 针对特定词汇进行优化（如 `lock` -> `加密`）。

## 2. 界面布局重构 (Layout Refactoring)

### 双主界面架构 (Dual Interface Architecture)

* **引入 ViewPager**: 修改主界面结构，使用 `ViewPager` 实现 "AI智签" 与 "写便签" 两个界面的左右滑动切换。

* **新建布局文件**:

  * `layout/activity_dual_main.xml` (或重用并修改 `note_list.xml`): 作为新的顶级容器，包含 `ViewPager` 和 `底部导航栏`。

  * `layout/page_ai_note.xml`: "AI智签" 的占位界面。

  * `layout/page_note_list.xml`: 原有的便签列表界面，经过 UI 改造后作为 `ViewPager` 的一页。

### 顶部栏与列表改造 (Top Bar & List Redesign)

* **顶部布局调整**: 在 `page_note_list.xml` 中重构顶部区域。

  * 移除旧的 `TextView` 标题栏。

  * 创建一个新的水平容器，将 `SearchBar` (搜索栏) 放置于左侧（占据主要宽度），`新建按钮` (+) 放置于最右侧。

* **新建按钮样式**: 将 "Add note" 按钮改为 "+" 号图标设计，保持极简风格。

* **列表样式**: 调整 `ListView` 的分割线和背景，使其融入整体背景，使用浅色横线分隔。

### 底部导航栏 (Bottom Bar)

* **可视化切换**: 在主界面底部增加导航栏，分为左右两部分，指示当前所处界面（AI智签 / 写便签），并随滑动切换状态。

## 3. 代码逻辑重构 (Code Refactoring)

### NotesListActivity 改造

* **视图初始化**: 修改 `onCreate` 方法，不再直接加载单一列表布局，而是初始化 `ViewPager` 和 `PagerAdapter`。

* **适配器模式**: 创建 `MainPagerAdapter` 类，负责管理 AI 页面和 便签列表页面的实例化。

* **逻辑解耦 (Information Hiding)**:

  * 保持 `NotesListActivity` 的核心业务逻辑（查询、删除、移动笔记）不变。

  * 修改视图查找逻辑：确保 `mNotesListView`、`mSearchBar` 等控件从 `ViewPager` 的 "写便签" 页面中查找，而不是直接从 Activity 根布局查找。

* **功能保留**: 确保长按 "+" 号（原新建按钮）触发模板功能的逻辑继续生效。

## 4. 样式与主题 (Styling & Theme)

* **黑白灰主色调**: 修改 `colors.xml` 和 `styles.xml`。

  * 定义新的颜色调色板：主背景色（白色/浅灰）、文字颜色（黑色/深灰）、强调色（灰色）。

  * 去除原有的暖色调/黄色调设计。

## 5. 验证计划 (Verification)

* **编译检查**: 确保资源重命名和代码修改后编译通过。

* **功能测试**:

  * 左右滑动是否顺滑切换。

  * 新建笔记（点击 +）和模板功能（长按 +）是否正常。

  * 搜索功能是否可用且位置正确。

  * 所有文本是否已正确显示为中文。

  * 应用图标是否已更新。

请确认以上计划，我将开始执行代码修改。
