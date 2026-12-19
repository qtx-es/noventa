package app.noventa

/** Sessions of [date] not ticked yet; none on rest days. */
fun pendingWorkouts(data: AppData, date: LocalDate): List<String> =
    data.workoutsOn(date).filter { it !in data.day(date).done }
