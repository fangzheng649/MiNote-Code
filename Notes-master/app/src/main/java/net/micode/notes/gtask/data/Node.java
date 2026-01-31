/*
 * Copyright (c) 2010-2011, The MiCode Open Source Community (www.micode.net)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package net.micode.notes.gtask.data;

import android.database.Cursor;

import org.json.JSONObject;
/*
| 常量名                               | 值   | 设计意图与命名拆解                                                           |
| --------------------------------- | --- | ------------------------------------------------------------------- |
| **`SYNC_ACTION_NONE`**            | `0` | \*\* 无操作 **。值为 `0` 表示** 默认状态 \*\*，在 C 语言传统中，`0` 代表"成功/无事发生"，减少初始化开销 |
| **`SYNC_ACTION_ADD_REMOTE`**      | `1` | \*\* 新增到云&#x7AEF;**。`ADD` 强调"创建"语义，`REMOTE` 表明**数据流向：本地→云端\*\*      |
| **`SYNC_ACTION_ADD_LOCAL`**       | `2` | \*\* 从云端新增到本地 \*\*。方向相反，与 `ADD_REMOTE` 形成镜像操作                       |
| **`SYNC_ACTION_DEL_REMOTE`**      | `3` | \*\* 删除云&#x7AEF;**。`DEL` 是 `DELETE` 的** 缩写 \*\*，节省代码宽度，同时保持清晰       |
| **`SYNC_ACTION_DEL_LOCAL`**       | `4` | \*\* 删除本地 \*\*。在同步逻辑中，这通常表示"云端已删，本地需清理"                             |
| **`SYNC_ACTION_UPDATE_REMOTE`**   | `5` | \*\* 更新到云端 **。`UPDATE` 区别于 `ADD`，表示** 实体已存在 \*\*，只需 PATCH           |
| **`SYNC_ACTION_UPDATE_LOCAL`**    | `6` | \*\* 从云端更新到本地 **。与 `UPDATE_REMOTE` 共同构成** 双向同步 \*\*闭环               |
| **`SYNC_ACTION_UPDATE_CONFLICT`** | `7` | \*\* 冲突 **。`CONFLICT` 是特殊状态，表示** 双向同时修改 \*\*，需人工或策略介入               |
| **`SYNC_ACTION_ERROR`**           | `8` | \*\* 错误 **。作为** 兜底状态 \*\*，捕获所有未知异常，防止状态机卡死                          |

 */

public abstract class Node {
    public static final int SYNC_ACTION_NONE = 0;

    public static final int SYNC_ACTION_ADD_REMOTE = 1;

    public static final int SYNC_ACTION_ADD_LOCAL = 2;

    public static final int SYNC_ACTION_DEL_REMOTE = 3;

    public static final int SYNC_ACTION_DEL_LOCAL = 4;

    public static final int SYNC_ACTION_UPDATE_REMOTE = 5;

    public static final int SYNC_ACTION_UPDATE_LOCAL = 6;

    public static final int SYNC_ACTION_UPDATE_CONFLICT = 7;

    public static final int SYNC_ACTION_ERROR = 8;

    private String mGid;

    private String mName;

    private long mLastModified;

    private boolean mDeleted;

    public Node() {
        mGid = null;
        mName = "";
        mLastModified = 0;
        mDeleted = false;
    }

    public abstract JSONObject getCreateAction(int actionId);

    public abstract JSONObject getUpdateAction(int actionId);

    public abstract void setContentByRemoteJSON(JSONObject js);

    public abstract void setContentByLocalJSON(JSONObject js);

    public abstract JSONObject getLocalJSONFromContent();

    public abstract int getSyncAction(Cursor c);

    public void setGid(String gid) {
        this.mGid = gid;
    }

    public void setName(String name) {
        this.mName = name;
    }

    public void setLastModified(long lastModified) {
        this.mLastModified = lastModified;
    }

    public void setDeleted(boolean deleted) {
        this.mDeleted = deleted;
    }

    public String getGid() {
        return this.mGid;
    }

    public String getName() {
        return this.mName;
    }

    public long getLastModified() {
        return this.mLastModified;
    }

    public boolean getDeleted() {
        return this.mDeleted;
    }

}
