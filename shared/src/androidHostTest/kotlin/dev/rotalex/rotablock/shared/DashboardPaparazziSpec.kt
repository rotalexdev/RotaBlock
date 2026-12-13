package dev.rotalex.rotablock.shared

import app.cash.paparazzi.Paparazzi
import app.cash.paparazzi.TestName
import dev.rotalex.rotablock.lang.json.TreeSitterJson
import io.kotest.core.spec.style.StringSpec

class DashboardPaparazziSpec : StringSpec() {
    private val paparazzi = Paparazzi()

    init {
        beforeSpec {
            paparazzi.setup(
                TestName(
                    packageName = "dev.rotalex.rotablock.shared",
                    className = "DashboardPaparazziSpec",
                    methodName = "documentsDashboard",
                ),
            )
        }
        afterSpec { paparazzi.teardown() }

        "documentsDashboard" {
            paparazzi.snapshot {
                RotaBlockTheme {
                    DocumentsScreen(
                        documents = listOf(
                            SessionDocument("sample", "sample.json", TreeSitterJson.id, "{\"a\": 1}"),
                        ),
                        onOpen = {},
                        onNew = {},
                        onOpenFile = {},
                        onRemove = {},
                        onNewPattern = {},
                        onSelectTab = {},
                        onSettings = {},
                        onAbout = {},
                    )
                }
            }
        }
    }
}
