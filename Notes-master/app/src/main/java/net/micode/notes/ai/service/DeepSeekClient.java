package net.micode.notes.ai.service;

import android.os.AsyncTask;
import android.util.Log;

import net.micode.notes.ai.data.Message;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;

public class DeepSeekClient {
    private static final String BASE_URL = "https://api.deepseek.com/chat/completions";
    private static DeepSeekClient instance;

    private DeepSeekClient() {
    }

    public static synchronized DeepSeekClient getInstance() {
        if (instance == null) {
            instance = new DeepSeekClient();
        }
        return instance;
    }

    public interface Callback {
        void onSuccess(Message message);
        void onFailure(Throwable t);
    }

    public AsyncTask chatCompletions(final String apiKey, final List<Message> messages, final Callback callback) {
        return chatCompletions(apiKey, messages, null, callback);
    }

    public AsyncTask chatCompletions(final String apiKey, final List<Message> messages, final JSONArray tools, final Callback callback) {
        return new AsyncTask<Void, Void, Object>() {
            @Override
            protected Object doInBackground(Void... voids) {
                HttpURLConnection conn = null;
                try {
                    URL url = new URL(BASE_URL);
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setRequestProperty("Content-Type", "application/json");
                    conn.setRequestProperty("Authorization", apiKey);
                    conn.setConnectTimeout(60000); // Increased to 60s
                    conn.setReadTimeout(90000);    // Increased to 90s
                    conn.setDoOutput(true);

                    // Build JSON
                    JSONObject jsonBody = new JSONObject();
                    jsonBody.put("model", "deepseek-chat");
                    jsonBody.put("stream", false);

                    JSONArray messagesArray = new JSONArray();
                    for (Message msg : messages) {
                        JSONObject msgObj = new JSONObject();
                        msgObj.put("role", msg.getRole());
                        msgObj.put("content", msg.getContent());
                        messagesArray.put(msgObj);
                    }
                    jsonBody.put("messages", messagesArray);

                    if (tools != null && tools.length() > 0) {
                        jsonBody.put("tools", tools);
                    }

                    // Write Body
                    try (OutputStream os = conn.getOutputStream()) {
                        byte[] input = jsonBody.toString().getBytes("utf-8");
                        os.write(input, 0, input.length);
                    }

                    // Read Response
                    int code = conn.getResponseCode();
                    if (code >= 200 && code < 300) {
                        try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "utf-8"))) {
                            StringBuilder response = new StringBuilder();
                            String responseLine = null;
                            while ((responseLine = br.readLine()) != null) {
                                response.append(responseLine.trim());
                            }
                            return response.toString();
                        }
                    } else {
                        try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getErrorStream(), "utf-8"))) {
                            StringBuilder response = new StringBuilder();
                            String responseLine = null;
                            while ((responseLine = br.readLine()) != null) {
                                response.append(responseLine.trim());
                            }
                            return new Exception("HTTP " + code + ": " + response.toString());
                        }
                    }

                } catch (Exception e) {
                    return e;
                } finally {
                    if (conn != null) {
                        conn.disconnect();
                    }
                }
            }

            @Override
            protected void onPostExecute(Object result) {
                if (result instanceof String) {
                    try {
                        JSONObject jsonResponse = new JSONObject((String) result);
                        JSONArray choices = jsonResponse.getJSONArray("choices");
                        if (choices.length() > 0) {
                            JSONObject choice = choices.getJSONObject(0);
                            JSONObject messageObj = choice.getJSONObject("message");
                            String content = messageObj.optString("content", "");
                            String role = messageObj.getString("role");
                            
                            String toolCallsStr = null;
                            if (messageObj.has("tool_calls")) {
                                toolCallsStr = messageObj.getJSONArray("tool_calls").toString();
                            }
                            
                            callback.onSuccess(new Message(role, content, toolCallsStr));
                        } else {
                            callback.onFailure(new Exception("No choices in response"));
                        }
                    } catch (Exception e) {
                        callback.onFailure(e);
                    }
                } else if (result instanceof Exception) {
                    callback.onFailure((Exception) result);
                } else {
                    callback.onFailure(new Exception("Unknown error"));
                }
            }
        }.execute();
    }
}
