我已详细分析了您的需求，并制定了以下分步实施计划，旨在通过 DeepSeek API 的 Function Calling 能力实现 AI 对便签的智能操作（创建、分类、润色）。

### **第一阶段：工具层基础设施建设 (Infrastructure)**

1.  **构建 `NoteTool` 工具类**
    *   **位置**: `net.micode.notes.ai.tool` 包。
    *   **核心方法**:
        *   `createNote(Context context, String title, String content, String folderName)`:
            *   根据 `folderName` 查询现有文件夹 ID，若不存在则调用 `createFolder`。
            *   构建 `ContentValues`，插入 `Notes.TYPE_NOTE` 类型数据。
            *   同时插入 `Notes.DataColumns` 数据（若有详细内容）。
        *   `createFolder(Context context, String folderName)`:
            *   插入 `Notes.TYPE_FOLDER` 类型数据，`SNIPPET` 字段存名称。
        *   `getFolderList(Context context)`:
            *   辅助方法，用于获取当前所有文件夹名称，供 Prompt 使用。
2.  **增强 `DeepSeekClient` (Networking)**
    *   **支持 Tools 参数**: 修改 `chatCompletions` 方法签名，增加 `JSONArray tools` 参数。
    *   **构建 Request JSON**: 按照 OpenAI 兼容格式，将 `tools` 数组加入请求体。
    *   **解析 Tool Calls**: 修改响应解析逻辑，检查 `choices[0].message.tool_calls` 字段。若存在，解析出 `function_name` 和 `arguments`。

### **第二阶段：Prompt Engineering 与业务逻辑 (Business Logic)**

1.  **定义 System Prompt**
    *   **角色设定**: "你是一个智能便签助手，可以帮用户管理便签。你可以直接回复文本，也可以调用工具来操作便签。"
    *   **上下文注入**: 每次请求前，动态获取当前文件夹列表，注入到 System Prompt 中："当前已有的文件夹：[工作, 日记, 生活]..."。
2.  **定义 JSON Schema (Tools Definition)**
    *   在 `NotesListActivity` 中定义 `create_note` 的 Schema：
        ```json
        {
          "type": "function",
          "function": {
            "name": "create_note",
            "description": "Create a new note. If the user asks to polish/rewrite, put the rewritten content here.",
            "parameters": {
              "type": "object",
              "properties": {
                "title": {"type": "string", "description": "The title of the note"},
                "content": {"type": "string", "description": "The body content of the note"},
                "folder_name": {"type": "string", "description": "The target folder name. Choose from existing folders or create a new one if suitable."}
              },
              "required": ["content"]
            }
          }
        }
        ```

### **第三阶段：交互流程集成 (Integration)**

1.  **修改 `NotesListActivity` 的消息处理**
    *   **发送前**: 构建包含 `tools` 的请求。
    *   **接收后 (`onSuccess`)**:
        *   **情况 A (纯文本)**: 照常显示 AI 回复。
        *   **情况 B (工具调用)**:
            1.  解析 `tool_calls`。
            2.  在 UI 上显示“正在执行操作...”状态。
            3.  调用 `NoteTool.createNote(...)` 执行本地数据库操作。
            4.  执行成功后，**自动刷新列表**（触发 `mNotesListAdapter.changeCursor`）。
            5.  向用户展示执行结果卡片（如“✅ 已创建便签到 [日记] 文件夹”）。
            6.  (可选) 将执行结果回传给 AI 以完成对话闭环。

### **第四阶段：润色与分类场景实战 (Scenario: Polish & Classify)**

*   **Prompt 策略**: 当用户输入“润色日记并保存”时，AI 会：
    1.  **内部思考**: 先生成润色后的文本。
    2.  **决策**: 判断属于“日记”分类。
    3.  **输出**: 直接返回 `tool_calls`，其中 `content` 字段为润色后的文本，`folder_name` 为“日记”。
*   **无需二次请求**: 利用 Function Calling 的特性，让 AI 在一次响应中完成“生成内容”+“构造指令”两个动作。

**确认说明：**
确认后，我将优先创建 `NoteTool` 类和更新 `DeepSeekClient`，随后集成到 UI 中并进行测试。
