我已详细分析了您的UI改进需求，并制定了以下分步实施计划。此计划旨在不引入外部重型依赖的前提下，利用原生Android能力实现美观、流畅且符合小米设计语言的AI交互界面。

### **第一阶段：视觉基础与资源准备 (Visual Foundation)**

1. **定义品牌色系 (`colors.xml`)**

   * 新增核心色：`xiaomi_orange` (#FF6700), `xiaomi_orange_dark` (#E55C00), `xiaomi_orange_light` (#FFF2E8).这里的颜色采用不用橙色，这与我们的简约主题不相符，可采用科技蓝安卓绿简约白色系

   * 新增辅助色：`ai_bubble_bg` (#F5F5F5), `user_bubble_text` (#FFFFFF), `text_primary` (#333333).

   * 新增功能色：`stop_red` (#FF6B6B), `recording_red` (#FF3B30).
2. **绘制矢量图形与背景 (`drawables`)**

   * **气泡背景**：

     * `bg_chat_user.xml`: 圆角矩形，小米橙色渐变/纯色。

     * `bg_chat_ai.xml`: 圆角矩形，浅灰色。

   * **按钮样式**：

     * `btn_circle_orange.xml`: 发送/语音按钮背景。不用语音按钮

     * `不需要附件按钮`

     * `bg_input_field.xml`: 输入框胶囊形背景。

   * **图标资源**：

     * 使用 `VectorDrawable` 绘制/引入：麦克风、发送箭头、停止方块、回形针、AI头像占位符。

### **第二阶段：布局重构 (Layout Refactoring)**

1. **重写主聊天界面 (`ai_chat_layout.xml`)**

   * **顶部**：添加自定义Toolbar（包含“新建”、“更多”）。

   * **中间**：`RecyclerView` 负责消息流展示。

   * **底部输入区**：

     * **快捷提示栏**：`HorizontalScrollView` + `LinearLayout` 存放常用Prompt胶囊按钮。

     * **操作栏**：包含 \[主输入框] + \[发送/停止按钮] 的水平布局。无需语音按钮和附件按钮
2. **设计消息单元布局**

   * **`item_chat_user.xml`**：右对齐布局，包含气泡、文本、发送状态图标（发送中/失败）。

   * **`item_chat_ai.xml`**：左对齐布局，包含头像、气泡、文本/Markdown容器、操作按钮区（复制/待办）。

### **第三阶段：核心交互逻辑 (Core Interaction Logic)**

1. **适配器升级 (`ChatAdapter.java`)**

   * 支持多视图类型 (`VIEW_TYPE_USER`, `VIEW_TYPE_AI`, `VIEW_TYPE_THINKING`)。

   * 实现“打字机”流式效果：通过 `Handler` 逐步刷新文本显示。

   * 支持“思考中”状态：显示脉冲动画或Skeleton Loading。
2. **Activity 逻辑增强 (`NotesListActivity.java`)**

   * **输入框逻辑**：监听输入状态，动态切换发送/停止按钮样式。

   * **快捷指令**：点击Prompt胶囊自动填入输入框或直接发送。

   * **空状态处理**：当列表为空时，显示欢迎语和引导卡片。

   * **流式控制**：实现“停止生成”功能（中断网络请求或停止UI刷新）。

### **第四阶段：动画与细节 (Animations & Polish)**

1. **微交互动画**

   * 按钮点击的缩放效果 (`ScaleAnimation`)。

   * 发送/停止按钮的图标切换动画。
2. **暗色模式适配**

   * 检查并确保所有颜色引用支持 `night` 资源限定符（若项目已有暗色模式基础）。

**确认说明：**
确认后，我将按照上述阶段顺序执行，优先保证界面结构和核心视觉效果的落地，随后完善交互逻辑。你需要先尝试引入大型Markdown库，只要你编译通过就行，如果编译不通过再采用原生方式。若无法引入大型Markdown库，你再使用原生 `Html.fromHtml` 配合自定义 `Span` 来实现基础的富文本渲染（粗体、标题、列表）。\
另外deepseek不用开深度思考，就用最快的模型，保证快速的反馈。\
最后完成任务后你需要编译一下，若有问题你需要解决
