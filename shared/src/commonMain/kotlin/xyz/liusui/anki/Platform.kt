package xyz.liusui.anki

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform