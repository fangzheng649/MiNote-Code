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

package net.micode.notes.model;

/**
 * 富文本样式类型枚举类，定义支持的各种文本样式
 */
public enum StyleType {
    /**
     * 加粗样式
     */
    BOLD("bold", "b"),
    
    /**
     * 斜体样式
     */
    ITALIC("italic", "i"),
    
    /**
     * 下划线样式
     */
    UNDERLINE("underline", "u"),
    
    /**
     * 删除线样式
     */
    STRIKETHROUGH("strikethrough", "del");
    
    /**
     * 样式名称
     */
    private final String name;
    
    /**
     * 对应HTML标签
     */
    private final String tag;
    
    /**
     * 构造方法
     * @param name 样式名称
     * @param tag 对应HTML标签
     */
    StyleType(String name, String tag) {
        this.name = name;
        this.tag = tag;
    }
    
    /**
     * 获取样式名称
     * @return 样式名称
     */
    public String getName() {
        return name;
    }
    
    /**
     * 获取对应HTML标签
     * @return HTML标签
     */
    public String getTag() {
        return tag;
    }
    
    /**
     * 根据HTML标签获取样式类型
     * @param tag HTML标签
     * @return 样式类型，若未找到则返回null
     */
    public static StyleType getByTag(String tag) {
        for (StyleType styleType : values()) {
            if (styleType.tag.equalsIgnoreCase(tag)) {
                return styleType;
            }
        }
        return null;
    }
}