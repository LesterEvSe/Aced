package app.aced.core.content

private val ID = Regex("[a-z0-9-]+")

// murphy5:53A, destination-b2:17 or destination-b2:p198
private val SOURCE = Regex("[a-z0-9-]+:(\\d+[A-Z]?|p\\d+)")

internal fun isId(text: String): Boolean = ID.matches(text)

/** Reads a name made of lowercase letters, digits and hyphens. */
internal fun JsonFields.id(name: String): String {
    val id = text(name)

    if (!isId(id)) {
        throw BadContentException("\"$name\" may have only lowercase letters, digits and hyphens")
    }

    return id
}

internal fun JsonFields.source(): String {
    val source = text("source")
    checkSource(source)

    return source
}

/** Checks only how a source is written. It does not know which books and units exist. */
internal fun checkSource(source: String) {
    if (!SOURCE.matches(source)) {
        throw BadContentException("The source \"$source\" is not written like murphy5:53A or destination-b2:p198")
    }
}
