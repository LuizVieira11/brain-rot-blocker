package com.luizvieira11.brainrotblocker

import com.luizvieira11.brainrotblocker.regras.EstadoSenha
import com.luizvieira11.brainrotblocker.regras.ITERACOES_PBKDF2
import com.luizvieira11.brainrotblocker.regras.TAMANHO_SAL
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

private const val BITS_HASH = 256

/** RN-40. Só `java.*` e `javax.crypto`: roda no teste de host. Chamar fora da thread principal. */
object SenhaHasher {

    fun criar(senha: String, iteracoes: Int = ITERACOES_PBKDF2): EstadoSenha {
        val sal = ByteArray(TAMANHO_SAL).also { SecureRandom().nextBytes(it) }
        val estado = EstadoSenha(sal = Base64.getEncoder().encodeToString(sal), iteracoes = iteracoes)
        return estado.copy(hash = Base64.getEncoder().encodeToString(derivar(senha, sal, estado)))
    }

    /** Usa as iterações e o algoritmo gravados. */
    fun confere(senha: String, estado: EstadoSenha): Boolean {
        val hash = estado.hash ?: return false
        val sal = estado.sal ?: return false
        val decodificador = Base64.getDecoder()
        return MessageDigest.isEqual(derivar(senha, decodificador.decode(sal), estado), decodificador.decode(hash))
    }

    private fun derivar(senha: String, sal: ByteArray, estado: EstadoSenha): ByteArray {
        val chave = PBEKeySpec(senha.toCharArray(), sal, estado.iteracoes, BITS_HASH)
        return try {
            SecretKeyFactory.getInstance(estado.algoritmo).generateSecret(chave).encoded
        } finally {
            chave.clearPassword()
        }
    }
}
