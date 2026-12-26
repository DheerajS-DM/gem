package com.gem.assistant.api;

import android.content.Context;
import android.content.SharedPreferences;

import com.gem.assistant.BuildConfig;

public final class AiConfig {
    public static final String PROVIDER_GEMINI = "GEMINI";
    public static final String PROVIDER_GROQ = "GROQ";

    private static final String PREFS_NAME = "gem_ai_prefs";
    private static final String KEY_PROVIDER = "ai_provider";
    private static final String KEY_GEMINI_MODEL = "gemini_model";
    private static final String KEY_GROQ_MODEL = "groq_model";
    private static final String KEY_GEMINI_KEY = "byo_gemini_key";
    private static final String KEY_GROQ_KEY = "byo_groq_key";

    // Versatile defaults; editable directly in the Settings tab
    public static final String DEFAULT_GEMINI_MODEL = "gemini-2.5-flash";
    public static final String DEFAULT_GROQ_MODEL = "llama-3.3-70b-versatile";

    private AiConfig() {}

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static String getProvider(Context ctx) {
        return prefs(ctx).getString(KEY_PROVIDER, PROVIDER_GEMINI);
    }

    public static void setProvider(Context ctx, String provider) {
        prefs(ctx).edit().putString(KEY_PROVIDER, provider).apply();
    }

    public static String getModel(Context ctx) {
        if (PROVIDER_GROQ.equals(getProvider(ctx))) {
            return prefs(ctx).getString(KEY_GROQ_MODEL, DEFAULT_GROQ_MODEL);
        }
        return prefs(ctx).getString(KEY_GEMINI_MODEL, DEFAULT_GEMINI_MODEL);
    }

    public static void setModel(Context ctx, String provider, String model) {
        String key = PROVIDER_GROQ.equals(provider) ? KEY_GROQ_MODEL : KEY_GEMINI_MODEL;
        prefs(ctx).edit().putString(key, model.trim()).apply();
    }

    public static String getApiKey(Context ctx, String provider) {
        if (PROVIDER_GROQ.equals(provider)) {
            String userKey = prefs(ctx).getString(KEY_GROQ_KEY, "");
            return userKey.isEmpty() ? BuildConfig.GROQ_API_KEY : userKey;
        }
        String userKey = prefs(ctx).getString(KEY_GEMINI_KEY, "");
        return userKey.isEmpty() ? BuildConfig.GEMINI_API_KEY : userKey;
    }

    public static String getSavedByoKey(Context ctx, String provider) {
        String key = PROVIDER_GROQ.equals(provider) ? KEY_GROQ_KEY : KEY_GEMINI_KEY;
        return prefs(ctx).getString(key, "");
    }

    public static void setByoKey(Context ctx, String provider, String apiKey) {
        String key = PROVIDER_GROQ.equals(provider) ? KEY_GROQ_KEY : KEY_GEMINI_KEY;
        prefs(ctx).edit().putString(key, apiKey.trim()).apply();
    }

    public static void clearAll(Context ctx) {
        prefs(ctx).edit().clear().apply();
    }
}
