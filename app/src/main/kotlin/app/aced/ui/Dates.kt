package app.aced.ui

import java.time.format.DateTimeFormatter
import java.util.Locale

/** For example "Friday 1 January". */
val dayFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH)

/** For example "1 January 2027, 21:30". */
val momentFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy, HH:mm", Locale.ENGLISH)
