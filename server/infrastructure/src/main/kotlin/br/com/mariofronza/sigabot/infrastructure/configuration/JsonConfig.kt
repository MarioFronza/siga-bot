package br.com.mariofronza.sigabot.infrastructure.configuration

import br.com.mariofronza.sigabot.api.ApiJson
import kotlinx.serialization.json.Json

val ServerJson = Json(ApiJson) { explicitNulls = true }
