package com.luizvieira11.brainrotblocker

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowNetwork
import org.robolectric.util.ReflectionHelpers
import org.robolectric.util.ReflectionHelpers.ClassParameter

/** Entrega aos callbacks registrados em [context] uma rede com o DNS Privado em [hostname] (null = Automático). */
internal fun entregarDnsPrivado(context: Context, hostname: String?) {
    val propriedades = LinkProperties()
    ReflectionHelpers.callInstanceMethod<Unit>(
        propriedades,
        "setUsePrivateDns",
        ClassParameter.from(Boolean::class.javaPrimitiveType!!, true),
    )
    if (hostname != null) {
        ReflectionHelpers.callInstanceMethod<Unit>(
            propriedades,
            "setPrivateDnsServerName",
            ClassParameter.from(String::class.java, hostname),
        )
    }
    val callbacks = shadowOf(context.getSystemService(ConnectivityManager::class.java)).networkCallbacks
    check(callbacks.isNotEmpty()) { "nenhum callback de rede registrado" }
    callbacks.forEach { it.onLinkPropertiesChanged(ShadowNetwork.newInstance(1), propriedades) }
}
