package org.schabi.newpipe.error

import android.content.Context
import androidx.annotation.StringRes
import org.schabi.newpipe.R

/**
 * Racconta un errore in parole normali, per la pagina degli errori. Il testo tecnico completo
 * resta in quello che si copia o si manda con la segnalazione.
 */
object PlainError {
    private val responseCode = Regex("""Response code: (\d{3})""")
    private val link = Regex("""https?://[^\s\]]+""")

    /**
     * @return cosa è andato storto, dal problema che si è visto fino alla sua causa, senza doppioni
     */
    fun steps(context: Context, stackTraces: Array<String>): List<String> {
        val steps = stackTraces.flatMap { trace -> causes(trace) }
            .mapNotNull { (name, message) -> describe(context, name, message) }
            .distinct()
        return steps.ifEmpty { listOf(context.getString(R.string.vt_err_internal)) }
    }

    /** @return l'indirizzo della pagina che si stava aprendo, se c'è */
    fun link(request: String): String? = link.find(request)?.value

    /**
     * Le righe con il nome di un errore: la prima e quelle "Caused by"; il resto è l'elenco dei
     * punti del programma.
     *
     * @return nome dell'errore (senza pacchetto) e suo messaggio
     */
    internal fun causes(stackTrace: String): List<Pair<String, String>> {
        val lines = stackTrace.lines()
        return lines.filterIndexed { i, line -> i == 0 || line.startsWith("Caused by: ") }
            .map { it.removePrefix("Caused by: ") }
            .filter { it.isNotBlank() }
            .map { line ->
                val name = line.substringBefore(':').trim()
                name.substringAfterLast('.').substringAfterLast('$') to
                    line.substringAfter(':', "").trim()
            }
    }

    private fun describe(context: Context, name: String, message: String): String? {
        if (name == "InvalidResponseCodeException") {
            val code = responseCode.find(message)?.groupValues?.get(1)?.toInt() ?: 0
            return when (code) {
                403 -> context.getString(R.string.vt_err_refused)
                404, 410 -> context.getString(R.string.vt_err_gone)
                429 -> context.getString(R.string.vt_err_too_many)
                in 500..599 -> context.getString(R.string.vt_err_site_down)
                else -> context.getString(R.string.vt_err_site_answer)
            }
        }
        return phrase(name)?.let { context.getString(it) }
    }

    @StringRes
    internal fun phrase(name: String): Int? = when (name) {
        "UnknownHostException", "ConnectException", "NoRouteToHostException" ->
            R.string.vt_err_offline

        "SocketTimeoutException", "TimeoutException" -> R.string.vt_err_slow

        "SocketException", "HttpDataSourceException", "ProtocolException", "EOFException",
        "StreamResetException", "ConnectionShutdownException" -> R.string.vt_err_dropped

        "SSLException", "SSLHandshakeException", "SSLPeerUnverifiedException" ->
            R.string.vt_err_secure

        "InterruptedIOException", "InterruptedException" -> R.string.vt_err_interrupted

        "ExoPlaybackException", "PlaybackException" -> R.string.vt_err_player

        "DecoderInitializationException", "MediaCodecDecoderException", "CodecException",
        "MediaCodecVideoDecoderException" -> R.string.vt_err_format

        "FailedMediaSourceException", "MediaSourceResolutionException", "StreamInfoLoadException",
        "ResolverException" -> R.string.vt_err_no_stream

        "ReCaptchaException", "SignInConfirmNotBotException" -> R.string.vt_err_robot

        "AgeRestrictedContentException" -> R.string.vt_err_age

        "GeographicRestrictionException", "UnsupportedContentInCountryException" ->
            R.string.vt_err_country

        "PaidContentException", "YoutubeMusicPremiumContentException",
        "SoundCloudGoPlusContentException" -> R.string.vt_err_paid

        "PrivateContentException" -> R.string.vt_err_private

        "AccountTerminatedException" -> R.string.vt_err_account

        "ContentNotAvailableException" -> R.string.vt_err_unavailable

        "ContentNotSupportedException" -> R.string.vt_err_unsupported

        "ParsingException", "ExtractionException", "JsonParserException", "RegexException",
        "FoundAdException", "JavaScriptException", "EvaluatorException" -> R.string.vt_err_reading

        "OutOfMemoryError" -> R.string.vt_err_memory

        "FileNotFoundException", "ErrnoException" -> R.string.vt_err_file

        "SecurityException" -> R.string.vt_err_permission

        // "contenitori" di altri errori: quello che conta è la causa dentro
        "RuntimeException", "CompositeException", "ExecutionException", "IOException",
        "UndeliverableException", "OnErrorNotImplementedException", "CompositeExceptionCausalChain",
        "UnexpectedLoaderException" -> null

        else -> if (name.startsWith("SQLite")) R.string.vt_err_saved else R.string.vt_err_internal
    }

    @StringRes
    fun action(action: UserAction): Int = when (action) {
        UserAction.USER_REPORT -> R.string.vt_act_report

        UserAction.UI_ERROR -> R.string.vt_act_using

        UserAction.DATABASE_IMPORT_EXPORT -> R.string.vt_act_backup

        UserAction.SUBSCRIPTION_CHANGE, UserAction.SUBSCRIPTION_UPDATE,
        UserAction.SUBSCRIPTION_GET, UserAction.SUBSCRIPTIONS -> R.string.vt_act_subscriptions

        UserAction.SUBSCRIPTION_IMPORT_EXPORT -> R.string.vt_act_import

        UserAction.LOAD_IMAGE -> R.string.vt_act_image

        UserAction.SEARCHED, UserAction.GET_SUGGESTIONS -> R.string.vt_act_search

        UserAction.REQUESTED_STREAM -> R.string.vt_act_open_video

        UserAction.PLAY_STREAM, UserAction.PLAY_ON_POPUP -> R.string.vt_act_watch

        UserAction.REQUESTED_CHANNEL -> R.string.vt_act_channel

        UserAction.REQUESTED_PLAYLIST, UserAction.REQUESTED_BOOKMARK ->
            R.string.vt_act_playlist

        UserAction.REQUESTED_KIOSK, UserAction.GETTING_MAIN_SCREEN_TAB -> R.string.vt_act_home

        UserAction.REQUESTED_COMMENTS, UserAction.REQUESTED_COMMENT_REPLIES ->
            R.string.vt_act_comments

        UserAction.REQUESTED_FEED, UserAction.NEW_STREAMS_NOTIFICATIONS -> R.string.vt_act_feed

        UserAction.DELETE_FROM_HISTORY -> R.string.vt_act_history

        UserAction.DOWNLOAD_OPEN_DIALOG, UserAction.DOWNLOAD_POSTPROCESSING,
        UserAction.DOWNLOAD_FAILED -> R.string.vt_act_download

        UserAction.PREFERENCES_MIGRATION -> R.string.vt_act_settings

        UserAction.SHARE_TO_NEWPIPE -> R.string.vt_act_shared

        UserAction.CHECK_FOR_NEW_APP_VERSION -> R.string.vt_act_update

        UserAction.OPEN_INFO_ITEM_DIALOG, UserAction.SOMETHING_ELSE -> R.string.vt_act_using
    }
}
