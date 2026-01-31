我已详细分析了您的新需求，并结合 RAG (检索增强生成) 与 Function Calling 的特性制定了以下分步实施计划。

### **核心任务概览**

1. **主动式 RAG 搜索 (Retrieval)**：

   * 在输入框上方添加RAG 搜索开关，按钮中的文字就是”基于便签回答“，点击时亮起，再次点此变灰

   * 实现 SQLite `LIKE` 检索（基于现有 `NotesProvider` 逻辑，作为轻量级方案）。

   * 将检索到的 Top 5 笔记作为上下文拼接到 System Prompt 中。
2. **解释性 RAG 展示 (Citation)**：

   * 在 UI 上展示“参考来源”气泡。

   * 支持点击来源跳转到对应笔记。
3. **高级 Function Calling (Note Operation)**：

   * 在 AI 消息下方添加“执行操作”按钮（如“写入便签”）。

   * **修复缺陷**：支持操作“主文件夹”（`ID_ROOT_FOLDER`）和“删除空便签”等复杂指令。

   * 新增 `delete_note` 工具。

***

### **详细实施步骤**

#### **阶段一：UI 与 RAG 开关 (UI & Switch)**

1. **修改** **`ai_chat_layout.xml`**

   * 在输入框上方（`HorizontalScrollView` 附近）添加一个 `CheckBox` 或 `Switch`，文案为“🔎 参考我的笔记”。这是一个开关，你需要将它置于首位

   * 添加状态监听器，控制是否开启 RAG 模式。
2. **更新** **`NotesListActivity`**

   * 维护 `mIsRagEnabled` 布尔变量。

   * 在点击发送时，检查该变量。

#### **阶段二：RAG 检索逻辑 (Retrieval Logic)**

1. **扩展** **`NoteTool`**

   * 新增 `searchNotes(Context context, String query)` 方法。

   * 利用 `NotesProvider` 现有的 `URI_SEARCH` 逻辑（或直接构造 SQL 查询），查询 `note` 表和 `data` 表。

   * 返回 Top 5 匹配笔记的 `ID`、`Title` 和 `Content`。
2. **构建 RAG Prompt**

   * 在 `sendMessage` 中，如果 RAG 开启：

     1. 调用 `NoteTool.searchNotes` 获取相关笔记。
     2. 构建上下文 Prompt：

        ```
        [参考资料]
        1. {Title}: {Content}
        2. ...
        [用户问题]
        {User Query}
        请根据参考资料回答...
        ```
     3. 将此 Prompt 发送给 DeepSeek，但**在 UI 上只显示用户原始问题**（保持界面整洁）。

#### **阶段三：解释性 RAG 展示 (Citation UI)**

1. **更新** **`Message`** **数据模型**

   * 新增 `List<NoteSource> sources` 字段，存储引用的笔记信息（ID, Title）。
2. **更新** **`DeepSeekClient`**

   * 解析过程保持不变，因为来源信息是我们自己在本地检索阶段注入的。

   * **关键点**：我们需要将检索到的来源列表手动附加到 AI 的回复消息对象中，以便 Adapter 渲染。
3. **更新** **`item_chat_ai.xml`** **和** **`ChatAdapter`**

   * 在 AI 气泡底部增加一个 `LinearLayout` 用于显示来源。

   * 动态添加来源小气泡（图标+标题），点击触发 `openNote(id)`。

#### **阶段四：增强 Function Calling (Fix & Expand)**

1. **修复“主文件夹”问题**

   * 在 `NoteTool.createNote` 和 `createFolder` 中，增加对特殊文件夹名称的处理：

     * 如果 `folderName` 为 "主文件夹"、"根目录"、"默认" 等，直接映射到 `Notes.ID_ROOT_FOLDER` (0)。
2. **新增** **`delete_note`** **工具**

   * 定义 Schema：`delete_note(note_ids)` 或 `delete_notes_by_condition(condition)`。

   * 鉴于 LLM 可能无法直接返回 ID，建议定义 `delete_empty_notes`（无参数）作为专用工具，或让 LLM 先检索再删除。

   * **简化方案**：定义 `delete_empty_notes` 工具，专门处理“删除空便签”需求。
3. **操作确认按钮**

   * 当 AI 返回 `tool_calls` 时，不再自动执行（或者对于破坏性操作如删除），改为在聊天界面显示一个“执行操作”的卡片/按钮。

   * 用户点击后才真正调用 `NoteTool` 方法。

**确认说明：**
确认后，我将优先实现 **RAG 开关** 和 **检索逻辑**，然后修复 **主文件夹** 写入问题，最后添加 **删除空便签** 的功能。
