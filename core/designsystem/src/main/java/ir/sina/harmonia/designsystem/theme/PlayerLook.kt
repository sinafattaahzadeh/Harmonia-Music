package ir.sina.harmonia.designsystem.theme

enum class PlayerBackdrop(val label: String) {
    Lights("Light show"),
    Aurora("Aurora"),
    Artwork("Artwork"),
    Solid("Solid")
}

enum class VizStyle(val label: String) {
    Rings("Rings"),
    Bars("Bars"),
    Off("Off")
}

data class PlayerLook(
    val podcastMode: Boolean = false,
    val skipBack: Int = 10,
    val skipForward: Int = 30,
    val backdrop: PlayerBackdrop = PlayerBackdrop.Lights,
    val backdropColor: Long = 0xFF8E9BFFL,
    val viz: VizStyle = VizStyle.Rings,
    val intensity: Float = 0.7f,
    val coverRadius: Float = 36f
)

data class Profile(
    val name: String = "Music Lover",
    val bio: String = "",
    val avatar: String? = null,
    val color: Long = 0xFF6C63E8L
)

data class LookState(
    val look: PlayerLook = PlayerLook(),
    val profile: Profile = Profile()
)

val ColorPresets = listOf(
    0xFF8E9BFFL, 0xFF6C9CFFL, 0xFFB388FFL, 0xFFFF8FB1L,
    0xFF5FD6B5L, 0xFFFFB86BL, 0xFF67D4F1L, 0xFF9AA5B8L
)
val SkipOptions = listOf(5, 10, 15, 30, 45, 60)
val SpeedOptions = listOf(0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)
val SleepOptions = listOf(0, 5, 10, 15, 30, 45, 60)
