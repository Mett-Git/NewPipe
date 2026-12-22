package org.schabi.newpipe.util;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.schabi.newpipe.App;
import org.schabi.newpipe.extractor.InfoItem;
import org.schabi.newpipe.extractor.stream.StreamInfoItem;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Quali video sono Shorts. YouTube lo dice solo in alcune pagine (scheda Shorts, ricerca) e il
 * database delle Novità non lo salva: qui si ricordano quelli incontrati, così hanno l'anteprima
 * verticale in tutti gli elenchi.
 */
public final class VetroShorts {
    private static final String FILE = "vetro_shorts";
    private static final String KEY = "urls";
    private static final int MAX = 1500;

    @Nullable
    private static Set<String> urls;

    private VetroShorts() {
    }

    /**
     * @param items elementi appena caricati; quelli che non sono Shorts si ignorano
     */
    public static synchronized void remember(@Nullable final List<? extends InfoItem> items) {
        if (items == null) {
            return;
        }
        final Set<String> known = known();
        boolean changed = false;
        for (final InfoItem item : items) {
            if (item instanceof StreamInfoItem && ((StreamInfoItem) item).isShortFormContent()) {
                changed |= known.add(item.getUrl());
            }
        }
        if (!changed) {
            return;
        }
        if (known.size() > MAX) {
            // via i più vecchi
            final List<String> newest = new ArrayList<>(known);
            known.clear();
            known.addAll(newest.subList(newest.size() - MAX, newest.size()));
        }
        prefs().edit().putString(KEY, String.join("\n", known)).apply();
    }

    /**
     * @param item un video di un elenco
     * @return true se è uno Short
     */
    public static boolean isShort(@NonNull final StreamInfoItem item) {
        return item.isShortFormContent() || isShort(item.getUrl());
    }

    /**
     * @param url l'indirizzo di un video
     * @return true se è uno Short già incontrato
     */
    public static synchronized boolean isShort(@Nullable final String url) {
        return url != null && (url.contains("/shorts/") || known().contains(url));
    }

    @NonNull
    private static Set<String> known() {
        if (urls == null) {
            urls = new LinkedHashSet<>();
            final String saved = prefs().getString(KEY, "");
            if (!saved.isEmpty()) {
                urls.addAll(Arrays.asList(saved.split("\n")));
            }
        }
        return urls;
    }

    private static SharedPreferences prefs() {
        return App.getInstance().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }
}
