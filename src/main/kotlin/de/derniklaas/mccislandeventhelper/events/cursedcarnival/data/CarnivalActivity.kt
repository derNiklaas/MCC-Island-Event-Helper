package de.derniklaas.mccislandeventhelper.events.cursedcarnival.data

enum class CarnivalActivity(val displayName: String, val minute: Int) {
    CRYPT_COLLECTORS("Crypt Collectors", 0),
    TRICKY_TOWER("Tricky Tower", 15),
    CREEPY_CRITTERS("Creepy Critters", 30),
    SCARECROW_SPRINT("Scarecrow Sprint", 45),
    ;
}
