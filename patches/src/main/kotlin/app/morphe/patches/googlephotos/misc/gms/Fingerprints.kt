/**
 * Copyright 2026 De-Vanced
 * https://github.com/RookieEnough/De-Vanced/pull/209
 *
 * Forked from:
 * https://gitlab.com/ReVanced/revanced-patches/-/blob/main/patches/src/main/kotlin/app/revanced/patches/googlephotos/misc/gms/Fingerprints.kt
 */
package app.morphe.patches.googlephotos.misc.gms

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.InstructionLocation.MatchAfterImmediately
import app.morphe.patcher.fieldAccess
import app.morphe.patcher.methodCall
import app.morphe.patcher.string
import app.morphe.patches.googlephotos.misc.gms.Constants.PHOTOS_MAIN_ACTIVITY_CLASS_TYPE
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode

internal object HomeActivityOnCreateFingerprint : Fingerprint(
    definingClass = PHOTOS_MAIN_ACTIVITY_CLASS_TYPE,
    name = "onCreate",
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;"),
)

/**
 * Matches GooglePlayServicesUtilLight.isGooglePlayServicesAvailable(Context, int).
 *
 * The bundled check rejects GmsCore's non-Google signature with SERVICE_INVALID even after
 * account authentication succeeds. Match the method using the stable availability-check anchor
 * also used by the upstream ReVanced fix instead of relying on any obfuscated method name.
 */
internal object IsGooglePlayServicesAvailableFingerprint : Fingerprint(
    returnType = "I",
    parameters = listOf("L", "I"),
    strings = listOf(
        "com.google.android.gms.version",
        "com.google.app.id",
    ),
)

internal object IpProtectionManagerImplFingerprint : Fingerprint(
    name = "<clinit>",
    filters = listOf(
        string("IpProtectionManagerImpl")
    )
)

/**
 * Asks GmsCore if the device is compliant (Play Protect certified). If GmsCore answers
 * "not compliant", Photos finishes the current activity and opens UncertifiedDeviceActivity.
 */
internal object IpProtectionCheckFingerprint : Fingerprint(
    classFingerprint = IpProtectionManagerImplFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "L",
    parameters = listOf("L"), // Executor.
    filters = listOf(
        // Server flag that turns on the check.
        methodCall(
            parameters = listOf(),
            returnType = "Z",
            opcode = Opcode.INVOKE_INTERFACE
        ),
        // Returns an immediate future of false when the check is turned off.
        fieldAccess(
            definingClass = "Ljava/lang/Boolean;",
            name = "FALSE",
            opcode = Opcode.SGET_OBJECT
        ),
        methodCall(
            parameters = listOf("Ljava/lang/Object;"),
            opcode = Opcode.INVOKE_STATIC,
            location = MatchAfterImmediately()
        )
    )
)

/**
 * Matches PhenotypeFlag.get(). The check if the Phenotype provider can be used is inlined here.
 */
internal object PhenotypeFlagGetFingerprint : Fingerprint(
    strings = listOf(
        "Must call PhenotypeFlagInitializer.maybeInit() first",
    ),
)

/**
 * Matches androidx.core.provider.FontProvider.getFontFamilyResult(), with getProvider() inlined.
 */
internal object FontProviderCertCheckFingerprint : Fingerprint(
    strings = listOf(
        "FontProvider.getProvider",
        "Found content provider ",
        "No package found for authority: ",
    ),
)

/**
 * Matches the code of MobileDataDownloadImpl.addFileGroupHelper(), which R8 merges into a larger method.
 */
internal object MddAddFileGroupOwnerCheckFingerprint : Fingerprint(
    filters = listOf(
        string("%s: Added group = '%s' with wrong owner package: '%s' v.s. '%s' "),
    ),
)
