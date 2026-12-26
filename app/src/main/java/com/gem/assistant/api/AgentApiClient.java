package com.gem.assistant.api;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;

import androidx.annotation.Nullable;

import com.gem.assistant.db.ChatMessage;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class AgentApiClient {
    public interface ApiCallback {
        void onSuccess(String responseText);
        void onError(String errorMessage);
    }

    private static final MediaType JSON_MEDIA = MediaType.get("application/json; charset=utf-8");
    private static final long MAX_INLINE_BYTES = 15L * 1024L * 1024L;

    private final OkHttpClient client;
    private final ExecutorService executor;
    private final Handler mainHandler;
    private final Context appContext;

    public AgentApiClient(Context context) {
        this.appContext = context.getApplicationContext();
        this.client = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(90, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .build();
        this.executor = Executors.newFixedThreadPool(2);
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public void sendChatPrompt(List<ChatMessage> history, ApiCallback cb) {
        executor.execute(() -> {
            try {
                String provider = AiConfig.getProvider(appContext);
                String model = AiConfig.getModel(appContext);
                String apiKey = AiConfig.getApiKey(appContext, provider);
                if (apiKey == null || apiKey.isEmpty()) {
                    postError(cb, "Missing API key for " + provider + ". Add it in the SETTINGS tab.");
                    return;
                }
                String reply = AiConfig.PROVIDER_GROQ.equals(provider)
                        ? callGroqChat(apiKey, model, history, false)
                        : callGeminiChat(apiKey, model, history);
                postSuccess(cb, reply);
            } catch (Exception e) {
                postError(cb, e.getMessage() != null ? e.getMessage() : "Request failed");
            }
        });
    }

    public void parseCalendarInput(String textPrompt, @Nullable File mediaFile, @Nullable String mimeType,
                                   String currentDateIso, ApiCallback cb) {
        executor.execute(() -> {
            try {
                String provider = AiConfig.getProvider(appContext);
                String model = AiConfig.getModel(appContext);
                String apiKey = AiConfig.getApiKey(appContext, provider);
                if (apiKey == null || apiKey.isEmpty()) {
                    postError(cb, "Missing API key for " + provider + ". Add it in the SETTINGS tab.");
                    return;
                }
                String systemPrompt = "Today is " + currentDateIso + ". Extract calendar intent from the user input "
                        + "and respond ONLY with valid JSON using this schema: "
                        + "{\"action\":\"add|delete|update|none\",\"title\":\"string\",\"date\":\"YYYY-MM-DD\","
                        + "\"start_time\":\"HH:MM\",\"end_time\":\"HH:MM\",\"notes\":\"string\",\"reply\":\"short confirmation\"}.";

                String result;
                if (AiConfig.PROVIDER_GROQ.equals(provider)) {
                    result = callGroqCalendar(apiKey, model, systemPrompt, textPrompt);
                } else {
                    result = callGeminiCalendar(apiKey, model, systemPrompt, textPrompt, mediaFile, mimeType);
                }
                postSuccess(cb, result);
            } catch (Exception e) {
                postError(cb, e.getMessage() != null ? e.getMessage() : "Calendar parse failed");
            }
        });
    }

    private String callGeminiChat(String apiKey, String model, List<ChatMessage> history) throws Exception {
        JSONArray contents = new JSONArray();
        for (ChatMessage msg : history) {
            JSONObject obj = new JSONObject();
            obj.put("role", "user".equals(msg.role) ? "user" : "model");
            obj.put("parts", new JSONArray().put(new JSONObject().put("text", msg.content)));
            contents.put(obj);
        }
        JSONObject payload = new JSONObject().put("contents", contents);
        String url = "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent?key=" + apiKey;
        return extractGeminiText(executePost(url, payload.toString(), null));
    }

    private String callGeminiCalendar(String apiKey, String model, String systemPrompt, String textPrompt,
                                      @Nullable File mediaFile, @Nullable String mimeType) throws Exception {
        JSONArray parts = new JSONArray();
        if (textPrompt != null && !textPrompt.trim().isEmpty()) {
            parts.put(new JSONObject().put("text", textPrompt.trim()));
        } else {
            parts.put(new JSONObject().put("text", "Extract any calendar event from the attached media."));
        }
        if (mediaFile != null && mediaFile.exists()) {
            if (mediaFile.length() > MAX_INLINE_BYTES) {
                throw new IOException("Media exceeds 15MB inline limit.");
            }
            String b64 = Base64.encodeToString(readAllBytes(mediaFile), Base64.NO_WRAP);
            JSONObject inlineData = new JSONObject()
                    .put("mimeType", mimeType != null ? mimeType : "audio/mp4")
                    .put("data", b64);
            parts.put(new JSONObject().put("inlineData", inlineData));
        }
        JSONObject payload = new JSONObject()
                .put("systemInstruction", new JSONObject().put("parts", new JSONArray().put(new JSONObject().put("text", systemPrompt))))
                .put("contents", new JSONArray().put(new JSONObject().put("role", "user").put("parts", parts)))
                .put("generationConfig", new JSONObject().put("responseMimeType", "application/json"));

        String url = "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent?key=" + apiKey;
        return extractGeminiText(executePost(url, payload.toString(), null));
    }

    private String callGroqChat(String apiKey, String model, List<ChatMessage> history, boolean jsonMode) throws Exception {
        JSONArray messages = new JSONArray();
        for (ChatMessage msg : history) {
            messages.put(new JSONObject()
                    .put("role", "user".equals(msg.role) ? "user" : "assistant")
                    .put("content", msg.content));
        }
        JSONObject payload = new JSONObject()
                .put("model", model)
                .put("messages", messages);
        if (jsonMode) {
            payload.put("response_format", new JSONObject().put("type", "json_object"));
        }
        String url = "https://api.groq.com/openai/v1/chat/completions";
        return extractOpenAiText(executePost(url, payload.toString(), apiKey));
    }

    private String callGroqCalendar(String apiKey, String model, String systemPrompt, String textPrompt) throws Exception {
        JSONArray messages = new JSONArray()
                .put(new JSONObject().put("role", "system").put("content", systemPrompt))
                .put(new JSONObject().put("role", "user").put("content", textPrompt != null ? textPrompt : ""));
        JSONObject payload = new JSONObject()
                .put("model", model)
                .put("messages", messages)
                .put("response_format", new JSONObject().put("type", "json_object"));
        String url = "https://api.groq.com/openai/v1/chat/completions";
        return extractOpenAiText(executePost(url, payload.toString(), apiKey));
    }

    private String executePost(String url, String jsonBody, @Nullable String bearerKey) throws IOException {
        Request.Builder rb = new Request.Builder()
                .url(url)
                .post(RequestBody.create(jsonBody, JSON_MEDIA));
        if (bearerKey != null && !bearerKey.isEmpty()) {
            rb.addHeader("Authorization", "Bearer " + bearerKey);
        }
        try (Response response = client.newCall(rb.build()).execute()) {
            String body = response.body() != null ? response.body().string() : "";
            if (!response.isSuccessful()) {
                throw new IOException("HTTP " + response.code() + ": " + body);
            }
            return body;
        }
    }

    private String extractGeminiText(String rawJson) throws Exception {
        JSONObject root = new JSONObject(rawJson);
        return root.getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text");
    }

    private String extractOpenAiText(String rawJson) throws Exception {
        JSONObject root = new JSONObject(rawJson);
        return root.getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content");
    }

    private byte[] readAllBytes(File file) throws IOException {
        try (FileInputStream in = new FileInputStream(file);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int len;
            while ((len = in.read(buf)) != -1) {
                out.write(buf, 0, len);
            }
            return out.toByteArray();
        }
    }

    private void postSuccess(ApiCallback cb, String text) {
        mainHandler.post(() -> cb.onSuccess(text));
    }

    private void postError(ApiCallback cb, String error) {
        mainHandler.post(() -> cb.onError(error));
    }
}
