import com.scamguard.app.domain.*
import com.scamguard.app.baseline.LocalAnalysis as Legacy
import java.io.File

private data class Case(val language: String, val scam: Boolean, val category: String, val text: String)
private data class Prediction(val scam: Boolean, val labels: Set<String> = emptySet())

fun main(args: Array<String>) {
    val cases = File(args[0]).readLines(Charsets.UTF_8).map {
        val (language, scam, category, text) = it.split('\t', limit = 4)
        Case(language, scam == "1", category, text)
    }
    val model = File(args[1]).inputStream().use(MessageClassifier::load)
    val noModel = MessageAnalysis()
    val hybrid = MessageAnalysis { model }
    val variants: Map<String, (Case) -> Prediction> = linkedMapOf(
        "legacy" to { row -> Prediction(Legacy.message(row.text).score > 0) },
        "rules" to { row -> noModel.analyze(row.text).let { Prediction(it.score > 0, MessageCategory.from(it.signals).map { c -> c.name }.toSet()) } },
        "classifier" to { row -> Prediction(model.score(row.text) >= model.threshold) },
        "hybrid" to { row -> hybrid.analyze(row.text).let { Prediction(it.score > 0, MessageCategory.from(it.signals).map { c -> c.name }.toSet()) } }
    )
    variants.forEach { (name, predict) ->
        val pairs = cases.map { it to predict(it) }
        (listOf("all") + cases.map { it.language }.distinct()).forEach { lang ->
            val rows = pairs.filter { lang == "all" || it.first.language == lang }
            val tp = rows.count { (expected, result) -> expected.scam && result.scam }
            val tn = rows.count { (expected, result) -> !expected.scam && !result.scam }
            val fp = rows.count { (expected, result) -> !expected.scam && result.scam }
            val fn = rows.count { (expected, result) -> expected.scam && !result.scam }
            println("$name $lang tp=$tp tn=$tn fp=$fp fn=$fn acc=${(tp + tn).toDouble() / rows.size} f1=${2.0 * tp / maxOf(1, 2 * tp + fp + fn)}")
        }
        if (name in setOf("rules", "hybrid")) {
            println("$name categories " + pairs.groupBy { it.first.category }.mapValues { (_, rows) ->
                "${rows.count { (e, r) -> e.category in r.labels }}/${rows.size}"
            })
            println("$name mismatch rows " + pairs.mapIndexedNotNull { i, (e, r) -> if (e.scam != r.scam) i + 1 else null })
        }
    }
    repeat(300) { hybrid.analyze(cases[it % cases.size].text) }
    val times = List(1500) {
        val start = System.nanoTime()
        hybrid.analyze(cases[it % cases.size].text)
        (System.nanoTime() - start) / 1000
    }.sorted()
    println("Host JVM hybrid durations in µs (warm): p50=${times[times.size / 2]} p95=${times[times.size * 95 / 100]}")
}
