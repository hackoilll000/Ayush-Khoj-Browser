package com.example.privacy

import androidx.core.net.toUri

/**
 * Strips known advertising and cross-site tracking query parameters before loading or sharing URLs.
 */
object UrlTrackingStripper {

    private val exactTrackingParams = setOf(
        "fbclid", "gclid", "gclsrc", "dclid", "yclid", "msclkid", "twclid", "ttclid",
        "mc_cid", "mc_eid", "igshid", "si", "s_kwcid", "wickedid", "oly_anon_id",
        "oly_enc_id", "_openstat", "vero_id", "vero_conv", "nr_email_referer",
        "ref_src", "ref_url", "mkt_tok", "spm", "scm", "aff_platform", "aff_trace_key",
        "guccounter", "guce_referrer", "guce_referrer_sig", "__hsfp", "__hssc", "__hstc",
        "_hsenc", "_hsmi", "hsCtaTracking"
    )

    private val prefixTrackingParams = listOf(
        "utm_", "ga_", "pk_", "mtm_", "matomo_", "ref_", "icid", "wt_", "cmp_"
    )

    fun strip(rawUrl: String): String {
        if (!rawUrl.startsWith("http://", true) && !rawUrl.startsWith("https://", true)) return rawUrl
        if (!rawUrl.contains('?')) return rawUrl
        return runCatching {
            val uri = rawUrl.toUri()
            val paramNames = uri.queryParameterNames
            if (paramNames.isEmpty()) return rawUrl

            val cleanBuilder = uri.buildUpon().clearQuery()
            var removedAny = false
            paramNames.forEach { name ->
                val lower = name.lowercase()
                val shouldStrip = exactTrackingParams.contains(lower) ||
                    prefixTrackingParams.any { lower.startsWith(it) }
                if (shouldStrip) {
                    removedAny = true
                } else {
                    uri.getQueryParameters(name).forEach { value ->
                        cleanBuilder.appendQueryParameter(name, value)
                    }
                }
            }
            if (removedAny) cleanBuilder.build().toString() else rawUrl
        }.getOrDefault(rawUrl)
    }
}
