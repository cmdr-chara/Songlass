package dev.cmdrchara.songlass.core.tags

/**
 * The platform can still obtain write access to exactly this file through its own consent prompt
 * (Android: the write-mode open was rejected and `MediaStore.createWriteRequest` can grant it).
 *
 * A writer must throw this only where that consent would actually change the outcome. Every other
 * authorization failure, including a plain `SecurityException` from a read, a provider query or a
 * recovery step, keeps its original type: asking for write consent there cannot fix the failure
 * and would widen the app's write access for no reason.
 */
class TagWriteConsentRequiredException(
    val uri: String,
    cause: Throwable? = null,
) : Exception("The platform requires write consent for this file", cause)
