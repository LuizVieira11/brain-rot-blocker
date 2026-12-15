package com.luizvieira11.brainrotblocker.sites

internal expect fun <T> sincronizado(lock: Any, bloco: () -> T): T
