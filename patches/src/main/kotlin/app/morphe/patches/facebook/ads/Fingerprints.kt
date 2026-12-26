/*
* Copyright 2026 De-Vanced
* [https://github.com/RookieEnough/De-Vanced](https://github.com/RookieEnough/De-Vanced)
*/

package app.morphe.patches.facebook.ads

import app.morphe.patcher.Fingerprint
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

object FeedUnitCollectionInsertFingerprint : Fingerprint(
    name = "addNewEdgeToCollection",
    returnType = "Z",
    parameters = listOf(
        "Lcom/google/common/collect/ImmutableList\$Builder;",
        "Lcom/facebook/graphql/model/GraphQLFeedUnitEdge;",
        "L",
    ),
    strings = listOf(
        "FeedUnitCollectionManager",
        "Edge not added to FUC",
    ),
)

object VideoHomeFeedUnitSectionItemsFingerprint : Fingerprint(
    returnType = "Ljava/util/ArrayList;",
    parameters = listOf(
        "Lcom/facebook/auth/usersession/FbUserSession;",
        "L",
        "L",
        "L",
        "L",
        "Z",
    ),
    strings = listOf("VideoHomeFeedUnitSectionComponent"),
)

object StoryBucketCardsFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/stories/model/StoryBucket;",
    returnType = "Lcom/google/common/collect/ImmutableList;",
    parameters = emptyList(),
)

object ReelsCollectionSingleInsertFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("L", "I"),
    strings = listOf("add"),
    custom = { method, _ ->
        val references = method.implementation?.instructions
            ?.mapNotNull {
                (it as? ReferenceInstruction)?.reference
                    as? MethodReference
            }
            ?: emptyList()
        references.any {
            it.definingClass == "Ljava/util/List;" &&
                it.name == "add" &&
                it.parameterTypes.map(CharSequence::toString) ==
                listOf("I", "Ljava/lang/Object;")
        } &&
            references.any {
                it.definingClass == "Ljava/util/Collections;" &&
                    it.name == "singleton"
            }
    },
)

object ReelsCollectionBulkInsertFingerprint : Fingerprint(
    classFingerprint = ReelsCollectionSingleInsertFingerprint,
    returnType = "Z",
    parameters = listOf("Ljava/util/Collection;"),
)

object ReelsCollectionReplaceFingerprint : Fingerprint(
    classFingerprint = ReelsCollectionSingleInsertFingerprint,
    returnType = "Z",
    parameters = listOf("L", "I"),
    custom = { method, _ ->
        method.implementation?.instructions?.any {
            val reference =
                (it as? ReferenceInstruction)?.reference
                    as? MethodReference
            reference?.definingClass == "Ljava/util/List;" &&
                reference.name == "set" &&
                reference.parameterTypes.map(CharSequence::toString) ==
                listOf("I", "Ljava/lang/Object;")
        } == true
    },
)

object ReelsItemCollectionAdd580Fingerprint : Fingerprint(
    definingClass = "LX/4Xt;",
    name = "A07",
    returnType = "V",
    parameters = listOf("LX/6iZ;", "I"),
)

object ReelsItemCollectionAddAll580Fingerprint : Fingerprint(
    definingClass = "LX/4Xt;",
    name = "A05",
    returnType = "Z",
    parameters = listOf("LX/4Xt;", "Ljava/util/Collection;"),
)

object ReelsItemCollectionAddAllAtIndex580Fingerprint : Fingerprint(
    definingClass = "LX/4Xt;",
    name = "A04",
    returnType = "Z",
    parameters = listOf("I", "Ljava/util/Collection;"),
)

object Reels580AdsRootRenderFingerprint : Fingerprint(
    definingClass = "LX/BDJ;",
    name = "render",
    returnType = "LX/3Q5;",
    parameters = listOf("LX/2Px;"),
    strings = listOf("FbShortsAdsRootKComponent"),
)

object Reels580BannerAdsRenderFingerprint : Fingerprint(
    definingClass = "LX/MBR;",
    name = "A1F",
    returnType = "LX/3Q5;",
    parameters = listOf("LX/3Qd;"),
    strings = listOf("ReelsBannerAdsComponent"),
)

object Reels580RealTimeIntentRenderFingerprint : Fingerprint(
    definingClass = "LX/T6v;",
    name = "render",
    returnType = "LX/3Q5;",
    parameters = listOf("LX/2Px;"),
    strings = listOf("FbShortsAdsRealTimeIntentComponent"),
)

object Reels580SponsoredInfoRowFingerprint : Fingerprint(
    definingClass = "LX/BFL;",
    name = "A00",
    returnType = "LX/2wL;",
    parameters = listOf(
        "Lcom/facebook/auth/usersession/FbUserSession;",
        "LX/88I;",
        "LX/5PU;",
        "LX/CHf;",
        "LX/3Qd;",
        "LX/Cv5;",
        "Ljava/lang/Boolean;",
    ),
    strings = listOf("FbShortsAdsSponsoredInfoRowAnimationKey"),
)

object AudienceNetworkRemoteActivityCreateFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/ads/internal/ipc/AudienceNetworkRemoteActivity;",
    name = "onCreate",
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;"),
)
