package br.com.mariofronza.sigabot.infrastructure.extraction.parser

import br.com.mariofronza.sigabot.infrastructure.extraction.SigaFailure
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

internal fun Document.requireElementById(id: String): Element =
    getElementById(id) ?: throw SigaFailure.LayoutChanged("SIGA page has no element #$id")
