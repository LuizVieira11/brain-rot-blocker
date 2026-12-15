package com.luizvieira11.brainrotblocker

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : ComponentActivity() {
    // A resposta aparece sozinha: a tela relê as permissões ao voltar.
    private val pedirNotificacoes = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}
    private var aoResultadoVpn: ((Boolean) -> Unit)? = null
    private val pedirVpn = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val callback = aoResultadoVpn
        aoResultadoVpn = null
        callback?.invoke(res.resultCode == Activity.RESULT_OK)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // DESIGN 4.9: a senha de controle não se preenche nem se salva; não há outro campo no app.
        window.decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS

        val sistema = SistemaAndroid(
            this,
            pedirPermissaoVpn = { intent, aoResultado ->
                aoResultadoVpn = aoResultado
                pedirVpn.launch(intent)
            },
            pedirPermissaoNotificacoes = { pedirNotificacoes.launch(Manifest.permission.POST_NOTIFICATIONS) },
        )
        setContent {
            App(sistema) { ativo, aoVoltar -> BackHandler(ativo, aoVoltar) }
        }
    }
}
