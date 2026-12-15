package com.luizvieira11.brainrotblocker.sites

internal actual fun <T> sincronizado(lock: Any, bloco: () -> T): T = synchronized(lock, bloco)
