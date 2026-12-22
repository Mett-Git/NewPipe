package org.schabi.newpipe.fragments.detail;

import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.text.HtmlCompat;

import org.schabi.newpipe.R;
import org.schabi.newpipe.databinding.FragmentVideoDetailBinding;
import org.schabi.newpipe.databinding.VetroCommentPreviewBinding;
import org.schabi.newpipe.extractor.comments.CommentsInfo;
import org.schabi.newpipe.extractor.comments.CommentsInfoItem;
import org.schabi.newpipe.extractor.stream.Description;
import org.schabi.newpipe.extractor.stream.StreamInfo;
import org.schabi.newpipe.util.DeviceUtils;
import org.schabi.newpipe.util.ExtractorHelper;
import org.schabi.newpipe.util.Localization;
import org.schabi.newpipe.util.image.CoilHelper;
import org.schabi.newpipe.util.text.TextLinkifier;

import java.util.ArrayList;
import java.util.List;

import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.disposables.Disposable;
import io.reactivex.rxjava3.schedulers.Schedulers;

/**
 * La pagina del video tutta insieme, come su YouTube: niente schede, sotto i tasti c'è un
 * riquadro con i commenti (che si alternano) e poi direttamente i video correlati. La descrizione
 * si apre sotto il titolo; toccando i commenti o "Altri dettagli" si apre la loro pagina, sotto
 * al video.
 */
final class VideoPagePanels {
    /** Ogni quanto cambia il commento nel riquadro, e quanto dura il passaggio. */
    private static final long COMMENT_EVERY_MILLIS = 10_000;
    private static final long COMMENT_FADE_MILLIS = 450;

    private final FragmentVideoDetailBinding binding;
    private final TabAdapter pages;
    private final String relatedTag;
    private final String descriptionTag;
    private final String commentsTag;
    private boolean open = false;
    @Nullable
    private Disposable commentsLoader;
    private final CompositeDisposable descriptionLinks = new CompositeDisposable();
    private final List<CommentsInfoItem> comments = new ArrayList<>();
    private int comment = 0;
    private VetroCommentPreviewBinding shownComment;
    private VetroCommentPreviewBinding nextComment;
    private final Runnable changeComment = this::changeComment;

    VideoPagePanels(@NonNull final FragmentVideoDetailBinding binding,
                    @NonNull final TabAdapter pages,
                    @NonNull final String relatedTag,
                    @NonNull final String descriptionTag,
                    @NonNull final String commentsTag) {
        this.binding = binding;
        this.pages = pages;
        this.relatedTag = relatedTag;
        this.descriptionTag = descriptionTag;
        this.commentsTag = commentsTag;
        binding.viewPager.setSwipeEnabled(false);
        shownComment = binding.detailCommentFirst;
        nextComment = binding.detailCommentSecond;
        binding.detailDescriptionDetails.setOnClickListener(v ->
                openPanel(descriptionTag, R.string.description_tab_description));
        binding.detailCommentsBox.setOnClickListener(v ->
                openPanel(commentsTag, R.string.comments_tab_description));
        binding.detailPanelClose.setOnClickListener(v -> close());
    }

    /**
     * Riempie i riquadri col video appena caricato.
     *
     * @param info            il video
     * @param showDescription false se la descrizione è spenta nelle impostazioni
     * @param showComments    false se i commenti sono spenti o il servizio non li ha
     */
    void bind(@NonNull final StreamInfo info, final boolean showDescription,
              final boolean showComments) {
        dispose();
        // la descrizione resta chiusa finché non si tocca "...altro" sotto il titolo
        binding.detailDescriptionBox.setVisibility(View.GONE);
        binding.detailMetaMore.setText(R.string.vt_more);
        binding.detailMetaMore.setVisibility(showDescription ? View.VISIBLE : View.GONE);
        binding.detailMetaRow.setEnabled(showDescription);
        if (plainText(info.getDescription()).isEmpty()) {
            binding.detailDescriptionPreview.setVisibility(View.GONE);
        } else {
            binding.detailDescriptionPreview.setVisibility(View.VISIBLE);
            TextLinkifier.fromDescription(binding.detailDescriptionPreview, info.getDescription(),
                    HtmlCompat.FROM_HTML_MODE_LEGACY, info.getService(), info.getUrl(),
                    descriptionLinks, TextLinkifier.SET_LINK_MOVEMENT_METHOD);
        }

        binding.detailCommentsBox.setVisibility(showComments ? View.VISIBLE : View.GONE);
        binding.detailCommentsCount.setText("");
        binding.detailCommentPreview.setVisibility(View.GONE);
        if (showComments) {
            commentsLoader = ExtractorHelper
                    .getCommentsInfo(info.getServiceId(), info.getUrl(), false)
                    .subscribeOn(Schedulers.io())
                    .observeOn(AndroidSchedulers.mainThread())
                    .subscribe(this::showComments, error -> { });
        }
    }

    private void showComments(@NonNull final CommentsInfo info) {
        if (info.isCommentsDisabled()) {
            binding.detailCommentsCount.setText(R.string.comments_are_disabled);
            return;
        }
        if (info.getCommentsCount() > 0) {
            binding.detailCommentsCount.setText(Localization.shortCount(
                    binding.getRoot().getContext(), info.getCommentsCount()));
        }
        for (final CommentsInfoItem item : info.getRelatedItems()) {
            if (!plainText(item.getCommentText()).isEmpty()) {
                comments.add(item);
            }
        }
        if (comments.isEmpty()) {
            return;
        }
        fill(shownComment, comments.get(0));
        reset(shownComment.getRoot(), 1f);
        reset(nextComment.getRoot(), 0f);
        binding.detailCommentPreview.setVisibility(View.VISIBLE);
        if (comments.size() > 1) {
            // già pronto (foto compresa) prima che tocchi a lui
            fill(nextComment, comments.get(1));
            binding.getRoot().postDelayed(changeComment, COMMENT_EVERY_MILLIS);
        }
    }

    // il commento che c'è sale e svanisce mentre il prossimo arriva dal basso
    private void changeComment() {
        binding.getRoot().postDelayed(changeComment, COMMENT_EVERY_MILLIS);
        if (!binding.detailCommentPreview.isShown() || !binding.getRoot().hasWindowFocus()) {
            return; // nessuno lo sta guardando
        }
        comment = (comment + 1) % comments.size();
        final VetroCommentPreviewBinding leaving = shownComment;
        shownComment = nextComment;
        nextComment = leaving;

        final float distance = binding.detailCommentPreview.getHeight() * 0.8f;
        final View entering = shownComment.getRoot();
        entering.setTranslationY(distance);
        entering.animate().alpha(1f).translationY(0f).setDuration(COMMENT_FADE_MILLIS).start();
        final CommentsInfoItem following = comments.get((comment + 1) % comments.size());
        leaving.getRoot().animate().alpha(0f).translationY(-distance)
                .setDuration(COMMENT_FADE_MILLIS)
                .withEndAction(() -> fill(leaving, following)).start();
    }

    private static void fill(@NonNull final VetroCommentPreviewBinding view,
                             @NonNull final CommentsInfoItem item) {
        view.commentText.setText(plainText(item.getCommentText()));
        CoilHelper.INSTANCE.loadAvatar(view.commentAvatar, item.getUploaderAvatars());
    }

    private static void reset(@NonNull final View view, final float alpha) {
        view.animate().cancel();
        view.setTranslationY(0f);
        view.setAlpha(alpha);
    }

    /** Apre o chiude la descrizione subito sotto il titolo. */
    void toggleDescription() {
        final boolean show = binding.detailDescriptionBox.getVisibility() != View.VISIBLE;
        binding.detailDescriptionBox.setVisibility(show ? View.VISIBLE : View.GONE);
        binding.detailMetaMore.setText(show ? R.string.vt_less : R.string.vt_more);
        if (show) {
            binding.detailDescriptionBox.setAlpha(0f);
            binding.detailDescriptionBox.animate().alpha(1f).setDuration(200).start();
        }
    }

    private void openPanel(@NonNull final String tag, @StringRes final int title) {
        final int position = pages.getItemPositionByTitle(tag);
        if (position < 0) {
            return;
        }
        open = true;
        binding.viewPager.setCurrentItem(position, false);
        binding.detailContentRootLayout.setVisibility(View.GONE);
        binding.detailPanelTitle.setText(title);
        binding.detailPanelHeader.setVisibility(View.VISIBLE);
        slideIn();
    }

    /**
     * Chiude descrizione o commenti e torna alla pagina del video.
     *
     * @return true se c'era qualcosa aperto
     */
    boolean close() {
        if (!open) {
            return false;
        }
        open = false;
        binding.detailPanelHeader.setVisibility(View.GONE);
        binding.detailContentRootLayout.setVisibility(View.VISIBLE);
        final int position = pages.getItemPositionByTitle(relatedTag);
        if (position >= 0) {
            binding.viewPager.setCurrentItem(position, false);
        }
        slideIn();
        return true;
    }

    private void slideIn() {
        binding.viewPager.setAlpha(0f);
        binding.viewPager.setTranslationY(
                DeviceUtils.dpToPx(40, binding.getRoot().getContext()));
        binding.viewPager.animate().alpha(1f).translationY(0f).setDuration(260).start();
    }

    void dispose() {
        if (commentsLoader != null) {
            commentsLoader.dispose();
            commentsLoader = null;
        }
        descriptionLinks.clear();
        binding.getRoot().removeCallbacks(changeComment);
        comments.clear();
        comment = 0;
    }

    // testo semplice su una riga sola, per le anteprime
    @NonNull
    private static String plainText(@Nullable final Description description) {
        if (description == null || description.content() == null) {
            return "";
        }
        final CharSequence text = description.type() == Description.Type.HTML
                ? HtmlCompat.fromHtml(description.content(),
                        HtmlCompat.FROM_HTML_MODE_COMPACT)
                : description.content();
        return text.toString().replaceAll("\\s+", " ").trim();
    }
}
