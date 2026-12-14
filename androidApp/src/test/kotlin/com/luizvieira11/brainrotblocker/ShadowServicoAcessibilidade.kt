package com.luizvieira11.brainrotblocker

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowAccessibilityService

/** O shadow padrão não guarda o `serviceInfo`: sem isto `aplicarConfig` lê nulo. */
@Implements(AccessibilityService::class)
class ShadowServicoAcessibilidade : ShadowAccessibilityService() {
    private var info = AccessibilityServiceInfo()

    @Implementation
    protected fun getServiceInfo(): AccessibilityServiceInfo = info

    @Implementation
    protected fun setServiceInfo(novo: AccessibilityServiceInfo) {
        info = novo
    }
}
