package br.com.mariofronza.sigabot.infrastructure

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import io.kotest.core.spec.style.FunSpec

class ArchitectureTest : FunSpec({

    val root = "br.com.mariofronza.sigabot"

    fun module(name: String) = Konsist.scopeFromProduction(moduleName = "server/$name")
        .also { check(it.files.isNotEmpty()) { "Konsist found no files in server/$name" } }

    test("the domain depends on nothing but the language") {
        module("domain").imports.assertTrue { import ->
            listOf("$root.domain.", "java.", "kotlin.", "arrow.").any { import.name.startsWith(it) }
        }
    }

    test("use cases never reach into the infrastructure") {
        module("application").imports.assertFalse { it.name.startsWith("$root.infrastructure.") }
    }

    test("use cases depend only on the domain, the language, coroutines and a logging facade") {
        val allowed = listOf("$root.domain.", "$root.application.", "java.", "kotlin.", "kotlinx.coroutines.", "arrow.", "org.slf4j.")
        module("application").imports.assertTrue { import -> allowed.any { import.name.startsWith(it) } }
    }

    test("production code runs without Spring") {
        Konsist.scopeFromProduction().imports.assertFalse { it.name.startsWith("org.springframework.") }
    }

    test("production code never blocks a thread on a coroutine") {
        Konsist.scopeFromProduction().files.assertFalse { it.text.contains("runBlocking") }
    }

    test("nullability is handled without the double-bang operator") {
        val doubleBang = Regex("!{2}")
        Konsist.scopeFromProject().files.assertFalse { doubleBang.containsMatchIn(it.text) }
    }
})
