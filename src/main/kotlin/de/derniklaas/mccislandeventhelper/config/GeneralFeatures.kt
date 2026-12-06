package de.derniklaas.mccislandeventhelper.config

object GeneralFeatures : FeatureCategory("general", remoteSwitchable = false) {
    val remoteData = toggle("remote_data", EventHelperConfig::remoteData)
    val updateNotices = toggle("update_notices", EventHelperConfig::updateNotices, parent = remoteData)
}
