/*
* Copyright 2026 De-Vanced
* [https://github.com/RookieEnough/De-Vanced](https://github.com/RookieEnough/De-Vanced)
*/

package app.morphe.patches.facebook.analytics

import app.morphe.patcher.Fingerprint

private fun componentClassFingerprint(definingClass: String) = Fingerprint(
    definingClass = definingClass,
    name = "<init>",
)

internal val telemetryComponentClassFingerprints = listOf(
    componentClassFingerprint(
        "Lcom/facebook/analytics2/fabric/onefabric/FFAlarmUploadJobService;",
    ),
    componentClassFingerprint(
        "Lcom/facebook/analytics2/logger/GooglePlayUploadService;",
    ),
    componentClassFingerprint(
        "Lcom/facebook/analytics2/logger/service/LollipopUploadSafeService;",
    ),
    componentClassFingerprint(
        "Lcom/facebook/analytics2/logger/legacy/uploader/LollipopUploadService;",
    ),
    componentClassFingerprint(
        "Lcom/facebook/analytics2/logger/legacy/uploader/AlarmBasedUploadService;",
    ),
    componentClassFingerprint(
        "Lcom/facebook/analytics2/logger/legacy/uploader/HighPriUploadRetryReceiver;",
    ),
    componentClassFingerprint(
        "Lcom/facebook/googleplay/GooglePlayInstallReferrerReceiver;",
    ),
    componentClassFingerprint(
        "Lcom/google/android/gms/analytics/AnalyticsReceiver;",
    ),
    componentClassFingerprint(
        "Lcom/google/android/gms/analytics/AnalyticsService;",
    ),
    componentClassFingerprint(
        "Lcom/google/android/gms/analytics/AnalyticsJobService;",
    ),
)
