package com.luizvieira11.brainrotblocker

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
