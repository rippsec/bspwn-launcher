package dev.intuitile.launcher;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Where the search page sends what was typed: a search engine in the browser, an
 * installed AI app, or whatever app is picked from Android's share window.
 * A key is an engine name, "app:package" or "share".
 */
final class Targets {
    private static final String[][] ASSISTANTS = {
            {"Claude", "com.anthropic.claude"},
            {"Gemini", "com.google.android.apps.bard"},
            {"ChatGPT", "com.openai.chatgpt"},
            {"Copilot", "com.microsoft.copilot"},
            {"Perplexity", "ai.perplexity.app.android"},
            {"DeepSeek", "com.deepseek.chat"},
            {"Le Chat", "ai.mistral.chat"},
            {"Grok", "ai.x.grok"},
            {"Poe", "com.poe.android"},
    };

    private Targets() {}

    private static Intent text(String typed) {
        return new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, typed);
    }

    /** Key to name, in menu order. Assistants appear only when installed. */
    static Map<String, String> all(Context c) {
        Map<String, String> out = new LinkedHashMap<>();
        for (String engine : Web.ENGINES) {
            out.put(engine, engine.equals("duckduckgo") ? "DuckDuckGo" : Palette.title(engine));
        }
        for (String[] ai : ASSISTANTS) {
            if (c.getPackageManager().resolveActivity(text("").setPackage(ai[1]), 0) != null) {
                out.put("app:" + ai[1], ai[0]);
            }
        }
        out.put("share", "Another app (ask each time)");
        return out;
    }

    static boolean isEngine(String key) {
        return !key.startsWith("app:") && !key.equals("share");
    }

    /** What to start; throws ActivityNotFoundException from startActivity if it is gone. */
    static Intent send(String key, String typed) {
        Intent i;
        if (key.startsWith("app:")) {
            i = text(typed).setPackage(key.substring(4));
        } else if (key.equals("share")) {
            i = Intent.createChooser(text(typed), "Send to");
        } else {
            i = new Intent(Intent.ACTION_VIEW, Uri.parse(Web.address(key, typed)))
                    .addCategory(Intent.CATEGORY_BROWSABLE);
        }
        return i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }
}
