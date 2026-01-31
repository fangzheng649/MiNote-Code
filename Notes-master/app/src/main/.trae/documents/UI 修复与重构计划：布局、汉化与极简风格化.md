# UI 调整与功能修复计划

根据您的反馈，我制定了以下修复与重构计划，以解决界面遮挡、汉化缺失、样式不符以及编辑页重构的问题。

## 1. 主界面布局修复 (Main Interface Layout Fix)

* **问题**: 界面内容出现遮挡现象（参考图片1）。

* **分析**: 可能是 `ListView` 被顶部或底部导航栏遮挡，或者 `fitsSystemWindows` 未正确处理导致状态栏遮挡。

* **方案**:

  * 检查并调整 `note_list.xml`（主容器）和 `page_note_list.xml`（便签列表页）的 Padding 和 Margins。

  * 确保 `ViewPager` 拥有足够的空间，且底部导航栏不会覆盖列表底部内容。底部栏目两个界面的按键不需要中间以横线划分

  * 在 `page_note_list.xml` 中，检查顶部 `Top Bar` 的高度和布局，防止与系统状态栏重叠。

## 2. 密码弹窗汉化 (Password Dialog Localization)

* **问题**: 设置密码弹窗仍为英文。

* **方案**:

  * 修改 `PasswordDialog.java` 和 `dialog_set_password.xml`。

  * 将硬编码的英文字符串（如 "Set Password", "Enter password", "Confirm", "Cancel" 等）替换为 `R.string` 资源引用。

  * 在 `strings.xml` 中添加对应的中文翻译：

    * `Set Password` -> `设置密码`

    * `Enter password` -> `输入密码`

    * `Confirm password` -> `确认密码`

    * `Password hint` -> `密码提示（选填）`

    * `Confirm` -> `确认`

    * `Cancel` -> `取消`

    * `Password cannot be empty` -> `密码不能为空`

    * `Passwords do not match` -> `两次输入的密码不一致`

## 3. 主界面便签样式重构 (List Item Styling)

* **问题**: 便签样式不符合极简黑白灰风格（参考图片2）。

* **方案**:

  * 修改 `note_item.xml`：

    * 移除原有的彩色卡片背景（`list_background` 等）。

    * 设置为透明或纯白背景。

    * 添加底部浅色分割线（如果 `ListView` 的 `divider` 不够明显，可手动添加）。这个横线参照图片中，不完全连接屏幕两端

    * 调整字体颜色为黑色/深灰，时间颜色为浅灰。

    * 移除不需要的图标（如文件夹背景图），改用极简图标。

  * 修改 `NotesListAdapter.java`：

    * 不禁用动态背景色设置逻辑（`setBackgroundResource`），强制使用统一的极简风格背景。但是默认背景色调整为白色

## 4. 写便签界面顶部栏重构 (Edit Interface Top Bar)

* **问题**: 顶部栏冗余，需要换成返回按键，背景与便签一致。

* **方案**:

  * 修改 `note_edit.xml`：

    * 完全重写顶部布局 `R.id.note_title`。

    * **移除**: 修改时间显示、原有的背景色选择按钮。

    * **新增**:

      * **左侧**: 返回按钮（`<ImageButton>`，图标为箭头）。

      * **右侧**: 功能按钮组（搜索、提醒/铃铛、加密/锁）。

    * 设置顶部栏背景为透明或与编辑器背景一致（`@null` 或 `@color/primary_bg_color`）。

    * 默认背景色改为白色而不是黄色

  * 修改 `NoteEditActivity.java`：

    * 在 `initResources` 中绑定新的按钮。

    * 为返回按钮添加点击事件：调用 `onBackPressed()` 或 `finish()`。

    * 为搜索、提醒、加密按钮添加点击事件，复用原有的菜单逻辑（`menu_search`, `menu_alert`, `menu_lock`）。

    * 移除 `onCreateOptionsMenu` 中关于这些功能的旧代码（如果不再需要 Options Menu）。

## 5. 验证计划

* 编译运行，确保无报错。

* 检查主界面列表是否不再被遮挡。

* 检查密码弹窗是否全中文。

* 检查便签列表项是否变为黑白灰极简风格。

* 检查写便签页面顶部栏是否包含返回、搜索、提醒、加密按钮，且功能正常。

