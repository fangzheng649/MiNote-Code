package net.micode.notes.ai.ui;

import android.text.Html;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import net.micode.notes.R;
import net.micode.notes.ai.data.Message;

import java.util.ArrayList;
import java.util.List;

public class ChatAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int VIEW_TYPE_USER = 1;
    private static final int VIEW_TYPE_AI = 2;

    private List<Message> messages = new ArrayList<>();

    public void addMessage(Message message) {
        if ("system".equals(message.getRole())) {
            // Don't show system messages
            return;
        }
        messages.add(message);
        notifyItemInserted(messages.size() - 1);
    }

    @Override
    public int getItemViewType(int position) {
        Message message = messages.get(position);
        if ("user".equals(message.getRole())) {
            return VIEW_TYPE_USER;
        } else {
            return VIEW_TYPE_AI;
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == VIEW_TYPE_USER) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_user, parent, false);
            return new UserViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_ai, parent, false);
            return new AIViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Message message = messages.get(position);
        if (holder instanceof UserViewHolder) {
            ((UserViewHolder) holder).bind(message);
        } else if (holder instanceof AIViewHolder) {
            ((AIViewHolder) holder).bind(message);
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class UserViewHolder extends RecyclerView.ViewHolder {
        TextView messageBody;

        public UserViewHolder(@NonNull View itemView) {
            super(itemView);
            messageBody = itemView.findViewById(R.id.chat_message_content);
        }

        public void bind(Message message) {
            messageBody.setText(message.getContent());
        }
    }

    static class AIViewHolder extends RecyclerView.ViewHolder {
        TextView messageBody;
        ViewGroup itemView; // Store reference to parent

        public AIViewHolder(@NonNull View itemView) {
            super(itemView);
            this.itemView = (ViewGroup) itemView;
            messageBody = itemView.findViewById(R.id.chat_message_content);
        }

        public void bind(final Message message) {
            String content = message.getContent();
            // Process basic Markdown
            content = processMarkdown(content);

            StringBuilder sb = new StringBuilder(content);

            if (message.hasSources()) {
                sb.append("<br/><br/><small><font color='#888888'>引用来源:</font></small><br/>");
                
                for (net.micode.notes.ai.tool.NoteTool.NoteSource source : message.getSources()) {
                    String title = source.snippet;
                    if (title.length() > 15) title = title.substring(0, 15) + "...";
                    sb.append("<small>📄 ").append(title).append("</small><br/>");
                }
            }
            
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                messageBody.setText(Html.fromHtml(sb.toString(), Html.FROM_HTML_MODE_COMPACT));
            } else {
                messageBody.setText(Html.fromHtml(sb.toString()));
            }
        }

        private String processMarkdown(String markdown) {
            if (markdown == null) return "";
            
            // Escape HTML first to prevent XSS or confusion
            // But Html.fromHtml expects HTML, so we should be careful.
            // If we escape everything, <br> we add later won't work.
            // Assuming LLM output is safe-ish text.
            
            // Bold: **text** -> <b>text</b>
            String html = markdown.replaceAll("\\*\\*(.*?)\\*\\*", "<b>$1</b>");
            
            // Italic: *text* -> <i>text</i>
            html = html.replaceAll("\\*(.*?)\\*", "<i>$1</i>");
            
            // Headers: ## text -> <h3>text</h3>
            // Handle start of string or newline
            html = html.replaceAll("(?m)^## (.*?)$", "<h3>$1</h3>");
            html = html.replaceAll("(?m)^# (.*?)$", "<h2>$1</h2>");
            html = html.replaceAll("(?m)^### (.*?)$", "<h4>$1</h4>");
            
            // Bullet points: - text -> • text
            html = html.replaceAll("(?m)^- (.*?)$", "• $1");
            
            // Newlines: \n -> <br>
            html = html.replace("\n", "<br>");
            
            return html;
        }
    }
}