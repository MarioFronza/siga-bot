package br.com.mariofronza.sigabot.infrastructure.enrollment.siga.parser

import br.com.mariofronza.sigabot.infrastructure.enrollment.siga.SigaFailure
import com.fleeksoft.ksoup.nodes.Document
import com.fleeksoft.ksoup.nodes.Element

internal fun Document.requireElementById(id: String): Element =
    getElementById(id) ?: throw SigaFailure.LayoutChanged("SIGA page has no element #$id")
