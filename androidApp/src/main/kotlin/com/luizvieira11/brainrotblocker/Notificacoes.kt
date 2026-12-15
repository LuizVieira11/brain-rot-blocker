package com.luizvieira11.brainrotblocker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.luizvieira11.brainrotblocker.deteccao.AppAlvo
import com.luizvieira11.brainrotblocker.regras.TextoNotificacao
import com.luizvieira11.brainrotblocker.regras.TextoPausa

private const val CANAL_AVISOS = "avisos"
private const val CANAL_PAUSA = "pausa"
private const val CANAL_VPN = "vpn"

/** Fora do intervalo de `AppAlvo.ordinal`, usado pelos avisos da RN-13. */
private const val ID_PAUSA = 100
private const val ID_SENHA = 101
private const val ID_SITES = 102
internal const val ID_VPN = 103
private const val ID_AVISO_TEMPO = 104
private const val ID_ADMIN = 105

private fun abrirApp(context: Context): PendingIntent = PendingIntent.getActivity(
    context,
    0,
    Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
    PendingIntent.FLAG_IMMUTABLE,
)

/** RN-27 e DESIGN 5.5: some sozinha no fim. */
internal fun notificarPausa(context: Context, textos: TextoPausa, fimEpochMs: Long) {
    val restante = fimEpochMs - System.currentTimeMillis()
    if (restante <= 0) return
    val gerente = context.getSystemService(NotificationManager::class.java)
    gerente.createNotificationChannel(
        NotificationChannel(CANAL_PAUSA, textos.canal, NotificationManager.IMPORTANCE_LOW),
    )
    val retomar = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, PausaReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE,
    )
    gerente.notify(
        ID_PAUSA,
        Notification.Builder(context, CANAL_PAUSA)
            .setSmallIcon(R.drawable.ic_notificacao)
            .setContentTitle(textos.titulo)
            .setWhen(fimEpochMs)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setTimeoutAfter(restante)
            .setOngoing(true)
            .setContentIntent(abrirApp(context))
            .addAction(Notification.Action.Builder(null, textos.acao, retomar).build())
            .build(),
    )
}

internal fun cancelarNotificacaoPausa(context: Context) {
    context.getSystemService(NotificationManager::class.java).cancel(ID_PAUSA)
}

/** RN-13. Sem a permissão, o Android descarta em silêncio. Uma por app. */
internal fun notificarQuebrada(context: Context, app: AppAlvo, textos: TextoNotificacao) =
    avisar(context, app.ordinal, textos)

/** RN-44. */
internal fun notificarSenhaRemovida(context: Context, textos: TextoNotificacao) = avisar(context, ID_SENHA, textos)

/** RN-53, RN-56 e RN-58: expira automaticamente após [timeoutMs]. */
internal fun notificarSites(context: Context, textos: TextoNotificacao, timeoutMs: Long = 60_000L) =
    avisar(context, ID_SITES, textos, timeoutMs)

/** RN-24 e RN-27: aviso de 1 minuto restante (limite diário ou pausa). */
internal fun notificarAvisoTempo(context: Context, textos: TextoNotificacao) =
    avisar(context, ID_AVISO_TEMPO, textos)

/** RN-45: administrador desativado. */
internal fun notificarAdminDesativado(context: Context, textos: TextoNotificacao) =
    avisar(context, ID_ADMIN, textos)

/** Notificação contínua do serviço VPN em primeiro plano. */
internal fun notificacaoVpn(context: Context, textos: TextoNotificacao): Notification {
    val gerente = context.getSystemService(NotificationManager::class.java)
    gerente.createNotificationChannel(
        NotificationChannel(CANAL_VPN, textos.canal, NotificationManager.IMPORTANCE_LOW),
    )
    return Notification.Builder(context, CANAL_VPN)
        .setSmallIcon(R.drawable.ic_notificacao)
        .setContentTitle(textos.titulo)
        .setContentText(textos.texto)
        .setOngoing(true)
        .setContentIntent(abrirApp(context))
        .build()
}

private fun avisar(context: Context, id: Int, textos: TextoNotificacao, timeoutMs: Long? = null) {
    val gerente = context.getSystemService(NotificationManager::class.java)
    gerente.createNotificationChannel(
        NotificationChannel(CANAL_AVISOS, textos.canal, NotificationManager.IMPORTANCE_DEFAULT),
    )
    val builder = Notification.Builder(context, CANAL_AVISOS)
        .setSmallIcon(R.drawable.ic_notificacao)
        .setContentTitle(textos.titulo)
        .setContentText(textos.texto)
        .setStyle(Notification.BigTextStyle().bigText(textos.texto))
        .setContentIntent(abrirApp(context))
        .setAutoCancel(true)
    if (timeoutMs != null) builder.setTimeoutAfter(timeoutMs)
    gerente.notify(id, builder.build())
}
