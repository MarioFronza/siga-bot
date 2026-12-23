package br.com.mariofronza.sigabot.app

import androidx.compose.ui.unit.dp
import br.com.mariofronza.sigabot.app.design.WindowWidth
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class WindowWidthTest : FunSpec({
    test("follows the material window size classes") {
        WindowWidth.of(599.dp) shouldBe WindowWidth.Compact
        WindowWidth.of(600.dp) shouldBe WindowWidth.Medium
        WindowWidth.of(839.dp) shouldBe WindowWidth.Medium
        WindowWidth.of(840.dp) shouldBe WindowWidth.Expanded
        WindowWidth.of(1199.dp) shouldBe WindowWidth.Expanded
        WindowWidth.of(1200.dp) shouldBe WindowWidth.Large
    }
})
