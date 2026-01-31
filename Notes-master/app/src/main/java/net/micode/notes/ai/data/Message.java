package net.micode.notes.ai.data;

public class Message {
    private String role;
    private String content;
    private String toolCalls; // JSON String of tool_calls array
    private java.util.List<net.micode.notes.ai.tool.NoteTool.NoteSource> sources;

    public Message(String role, String content) {
        this.role = role;
        this.content = content;
    }

    public Message(String role, String content, String toolCalls) {
        this.role = role;
        this.content = content;
        this.toolCalls = toolCalls;
    }

    public void setSources(java.util.List<net.micode.notes.ai.tool.NoteTool.NoteSource> sources) {
        this.sources = sources;
    }

    public java.util.List<net.micode.notes.ai.tool.NoteTool.NoteSource> getSources() {
        return sources;
    }

    public boolean hasSources() {
        return sources != null && !sources.isEmpty();
    }

    public String getRole() {
        return role;
    }

    public String getContent() {
        return content;
    }

    public String getToolCalls() {
        return toolCalls;
    }

    public boolean hasToolCalls() {
        return toolCalls != null && !toolCalls.isEmpty();
    }
}
