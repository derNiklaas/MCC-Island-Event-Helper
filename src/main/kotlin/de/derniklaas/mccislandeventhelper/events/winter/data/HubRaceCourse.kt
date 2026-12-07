package de.derniklaas.mccislandeventhelper.events.winter.data

enum class HubRaceCourse(val key: String, vararg val minutes: Int) {
    COURSE_1("course_1", 15, 45),
    COURSE_2("course_2", 0, 30),
    ;

    companion object {
        val BY_MINUTE: Map<Int, HubRaceCourse> = entries.flatMap { course -> course.minutes.map { it to course } }.toMap()
    }
}
