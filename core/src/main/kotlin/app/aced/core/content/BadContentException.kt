package app.aced.core.content

/** Something in a file breaks the rules of the guides. The user sees the reason. */
class BadContentException(val reason: String) : Exception(reason)
