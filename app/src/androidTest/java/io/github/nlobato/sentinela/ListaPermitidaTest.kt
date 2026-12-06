package io.github.nlobato.sentinela

import android.app.UiAutomation
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.nlobato.sentinela.monitor.Classificador
import io.github.nlobato.sentinela.monitor.Componente
import io.github.nlobato.sentinela.monitor.LeitorDeEstado
import io.github.nlobato.sentinela.monitor.Leitura
import io.github.nlobato.sentinela.monitor.ListaPermitida
import io.github.nlobato.sentinela.monitor.ServicoAcessibilidade
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * E1-04: o serviço falso (instalado "pelo usuário") faz o papel do malware.
 * Critério: fora da lista ele é marcado como novo; depois de aceito, deixa de ser.
 */
@RunWith(AndroidJUnit4::class)
class ListaPermitidaTest {

    private val instrumentacao = InstrumentationRegistry.getInstrumentation()
    private val contexto = instrumentacao.targetContext
    private val leitor = LeitorDeEstado(contexto)
    private val lista = ListaPermitida(contexto)
    private val componenteFalso =
        "${instrumentacao.context.packageName}/${ServicoFalso::class.java.name}"

    private val automacao: UiAutomation by lazy {
        instrumentacao.getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)
    }

    private var originalServicos = ""
    private var originalLigada = ""

    private fun shell(comando: String): String {
        val pfd = automacao.executeShellCommand(comando)
        return ParcelFileDescriptor.AutoCloseInputStream(pfd).bufferedReader().use { it.readText() }.trim()
    }

    private fun restaurar(chave: String, original: String) {
        if (original == "null" || original.isEmpty()) shell("settings delete secure $chave")
        else shell("settings put secure $chave $original")
    }

    private fun ativos(): List<ServicoAcessibilidade> =
        (leitor.ler().servicosPorSettings as Leitura.Ok).valor

    @Before
    fun preparar() {
        originalServicos = shell("settings get secure enabled_accessibility_services")
        originalLigada = shell("settings get secure accessibility_enabled")
        shell("settings delete secure enabled_accessibility_services")
        lista.limpar()
    }

    @After
    fun limpar() {
        restaurar("enabled_accessibility_services", originalServicos)
        restaurar("accessibility_enabled", originalLigada)
        lista.limpar()
    }

    @Test
    fun servicoForaDaListaEhNovoEDepoisDeAceitoNaoEhMais() {
        assertFalse(lista.configurada())

        // Configuração inicial com o celular "limpo".
        val proposta = Classificador.propostaInicial(ativos())
        lista.concluirConfiguracao(proposta.aceitosAutomaticamente.map { it.componente })
        assertTrue(lista.configurada())

        // Ataque: o "malware" ganha Acessibilidade.
        shell("settings put secure enabled_accessibility_services $componenteFalso")
        shell("settings put secure accessibility_enabled 1")

        val depoisDoAtaque = Classificador.classificar(ativos(), lista.componentes())
        Log.i(ETIQUETA, "E1-04 novos=${depoisDoAtaque.novos.map { it.rotulo }}")
        assertEquals(1, depoisDoAtaque.novos.size)
        assertTrue(Componente.mesmoServico(depoisDoAtaque.novos.single().componente, componenteFalso))

        // O usuário reconhece e aceita.
        lista.aceitar(componenteFalso)
        val depoisDeAceitar = Classificador.classificar(ativos(), lista.componentes())
        assertTrue(depoisDeAceitar.novos.isEmpty())

        // E remove de novo.
        lista.remover(componenteFalso)
        assertEquals(1, Classificador.classificar(ativos(), lista.componentes()).novos.size)
    }

    @Test
    fun servicoInstaladoPeloUsuarioNaoEntraSozinhoNaProposta() {
        shell("settings put secure enabled_accessibility_services $componenteFalso")
        shell("settings put secure accessibility_enabled 1")

        val proposta = Classificador.propostaInicial(ativos())
        Log.i(ETIQUETA, "E1-04 para confirmar=${proposta.paraConfirmar.map { it.rotulo }}")
        assertTrue(proposta.aceitosAutomaticamente.none { Componente.mesmoServico(it.componente, componenteFalso) })
        assertTrue(proposta.paraConfirmar.any { Componente.mesmoServico(it.componente, componenteFalso) })
    }

    @Test
    fun listaSobreviveANovaInstanciaComFormaCurta() {
        lista.concluirConfiguracao(listOf("${instrumentacao.context.packageName}/.ServicoFalso"))
        // Simula o app reaberto: nova instância lendo as mesmas preferências.
        val reaberta = ListaPermitida(contexto)
        assertTrue(reaberta.configurada())
        assertTrue(reaberta.componentes().any { Componente.mesmoServico(it, "${instrumentacao.context.packageName}/.ServicoFalso") })
    }

    companion object {
        const val ETIQUETA = "SentinelaPoC"
    }
}
