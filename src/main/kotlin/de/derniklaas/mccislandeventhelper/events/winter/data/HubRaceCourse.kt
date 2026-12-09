package de.derniklaas.mccislandeventhelper.events.winter.data

enum class HubRaceCourse(val key: String, vararg val minutes: Int) {
    SNOW_SPRINT("snow_sprint", 15, 45),
    ICY_SKATE("icy_skate", 0, 30),
    ;

    companion object {
        val BY_MINUTE: Map<Int, HubRaceCourse> = entries.flatMap { course -> course.minutes.map { it to course } }.toMap()
    }
}
