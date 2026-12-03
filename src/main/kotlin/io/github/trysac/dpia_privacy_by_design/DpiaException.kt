package io.github.trysac.dpia_privacy_by_design

/** Base error of the library; [code] is a stable machine-readable identifier. */
public open class DpiaException(
    /** Stable machine-readable error code. */
    public val code: String,
    message: String,
) : IllegalArgumentException(message)
