package com.scamguard.app.domain

import java.io.InputStream
import java.text.Normalizer
import java.util.Locale

/** Quantized logistic regression. Its decision value is an index, not a probability. */
class MessageClassifier private constructor(
    val threshold: Int,
    private val bias: Int,
    private val weights: Map<String, Int>
) {
    fun score(input: String): Int {
        val words = token.findAll(Normalizer.normalize(input, Normalizer.Form.NFKC).lowercase(Locale.ROOT))
            .map { it.value }.take(256).toList()
        val seen = HashSet<String>()
        var score = bias
        fun add(feature: String) {
            val weight = weights[feature] ?: return
            if (seen.add(feature)) score += weight
        }
        words.forEach { word ->
            if (word.length <= 40) add("w:$word")
            if (word.length in 4..24) {
                val bounded = "^$word$"
                for (i in 0..bounded.length - 4) add("c:" + bounded.substring(i, i + 4))
            }
        }
        for (i in 1 until words.size) {
            val previous = words[i - 1]
            val current = words[i]
            if (previous.length + current.length <= 40) add("b:${previous}_$current")
        }
        return score
    }

    companion object {
        const val ASSET = "message-solicitation-v1.tsv"
        private val token = Regex("[a-z0-9]+")

        fun load(input: InputStream): MessageClassifier = input.bufferedReader(Charsets.UTF_8).useLines { lines ->
            val reader = lines.iterator()
            val header = reader.next().split('\t')
            require(header.size == 3 && header[0] == "scamguard-solicitation-v1")
            val weights = mutableMapOf<String, Int>()
            reader.forEachRemaining { row ->
                val entries = row.split('\t')
                require(entries.size == 2 && entries[0].length <= 64 && weights.size < 4000)
                val value = entries[1].toInt()
                require(value in -10000..10000 && weights.put(entries[0], value) == null)
            }
            require(weights.isNotEmpty())
            val bias = header[1].toInt()
            val threshold = header[2].toInt()
            require(bias in -10000..10000 && threshold in 0..100000)
            MessageClassifier(threshold, bias, weights)
        }
    }
}
