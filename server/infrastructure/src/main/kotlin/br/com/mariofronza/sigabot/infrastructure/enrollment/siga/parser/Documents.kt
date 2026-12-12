package br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser

import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.SigaFailure
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

internal fun Document.requireElementById(id: String): Element =
    getElementById(id) ?: throw SigaFailure.LayoutChanged("SIGA page has no element #$id")
