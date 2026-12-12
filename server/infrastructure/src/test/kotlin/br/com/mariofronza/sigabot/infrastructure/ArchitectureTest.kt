package br.com.mariofronza.sigabot.infrastructure

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoParentDeclaration
import com.lemonappdev.konsist.api.ext.list.withNameEndingWith
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import io.kotest.core.spec.style.FunSpec

class ArchitectureTest : FunSpec({

    val root = "br.com.mariofronza.sigabot"
    val useCaseBases = setOf("UseCase", "UnitUseCase", "NullaryUseCase")

    fun module(name: String) = Konsist.scopeFromProduction(moduleName = "server/$name")
        .also { check(it.files.isNotEmpty()) { "Konsist found no files in server/$name" } }

    fun KoParentDeclaration.base() = name.substringBefore('<').substringBefore('(')

    val useCases by lazy {
        module("application").classes(includeNested = false)
            .filter { it.hasAbstractModifier && it.parents().any { parent -> parent.base() in useCaseBases } }
            .also { check(it.isNotEmpty()) { "Konsist found no use cases" } }
    }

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

    test("every gateway interface lives in the domain") {
        Konsist.scopeFromProduction().interfaces().withNameEndingWith("Gateway")
            .also { check(it.isNotEmpty()) { "Konsist found no gateways" } }
            .assertTrue { it.resideInPackage("$root.domain..") }
    }

    test("every gateway implementation lives in the infrastructure") {
        Konsist.scopeFromProduction().classes()
            .filter { it.parents().any { parent -> parent.base().endsWith("Gateway") } }
            .also { check(it.isNotEmpty()) { "Konsist found no gateway implementations" } }
            .assertTrue { it.resideInPackage("$root.infrastructure..") }
    }

    test("every use case has a default implementation in its own folder") {
        val classes = module("application").classes()
        useCases.assertTrue { useCase ->
            classes.any { it.name == "Default${useCase.name}" && it.packagee?.name == useCase.packagee?.name }
        }
    }

    test("commands and outputs live in the folder of their use case") {
        val folders = useCases.mapNotNull { it.packagee?.name }.toSet()
        module("application").classes(includeNested = false)
            .filter { it.name.endsWith("Command") || it.name.endsWith("Output") }
            .assertTrue { it.packagee?.name in folders }
    }

    test("a use case that takes a command finds it in its own folder") {
        val classes = module("application").classes()
        useCases.filter { it.parents().none { parent -> parent.base() == "NullaryUseCase" } }
            .filter { it.text.contains("Command") }
            .assertTrue { useCase -> classes.any { it.name.endsWith("Command") && it.packagee?.name == useCase.packagee?.name } }
    }

    test("controllers call use cases, never gateways") {
        Konsist.scopeFromProduction().files
            .filter { it.packagee?.name == "$root.infrastructure.api.controllers" }
            .also { check(it.isNotEmpty()) { "Konsist found no controllers" } }
            .flatMap { it.imports }
            .assertFalse { it.name.endsWith("Gateway") }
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
