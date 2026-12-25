package app.aced.core.content

/** A source like "murphy5:53A" in words for the user. It has a unit or a page, but no number like "#2". */
data class BookPlace(
    /** The id of the book if the exam does not know it. */
    val title: String,
    val author: String?,
    val unit: String?,
    val page: String?,
)

fun ExamModule.findPlace(source: String): BookPlace {
    val bookId = source.substringBefore(":")
    val place = source.substringAfter(":").substringBefore("#")

    val book = books.find { it.id == bookId }
    val isPage = place.startsWith("p")

    return BookPlace(
        title = book?.title ?: bookId,
        author = book?.author,
        unit = place.takeUnless { isPage },
        page = place.removePrefix("p").takeIf { isPage },
    )
}
