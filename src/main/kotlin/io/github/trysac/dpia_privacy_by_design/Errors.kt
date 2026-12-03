package io.github.trysac.dpia_privacy_by_design

/** Throws a [DpiaException] with the given [code] and [message]. */
internal fun fail(
    code: String,
    message: String,
): Nothing = throw DpiaException(code, message)
