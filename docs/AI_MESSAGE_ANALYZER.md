# ScamGuard on-device Message Analyzer

## Model selection

**ScamGuard Solicitation v1** is a project-authored binary logistic classifier for suspicious financial solicitations in Indonesian and English. The APK contains the 7,066-byte integer-weight model in `assets/message-solicitation-v1.tsv`. No third-party weights, dataset licensing obligations, native runtime, API key, or service are added. The project owner's [license](../LICENSE) applies to the model and the original synthetic fixtures.

LiteRT is an option for larger models with exported operators. This deployment only needs sparse integer additions across 623 learned features. A small Kotlin evaluator supports the same Android ABI set as the rest of the app without introducing an interpreter or increasing minSdk. The model is a classifier, with no generated text. Word bigrams and within-word character 4-grams represent limited local context and spelling variants. They have no understanding of sender identity, relationship, or broader conversation.

Two alternatives were reviewed. Horizon Labs' Apache-2.0 mmBERT phishing detector has relevant multilingual objectives and about 300 million parameters, with documented false alarms on real notification traffic. Laya's Apache-2.0 ONNX model prioritizes Chinese and English and lists hundreds of megabytes even when quantized. Their size and the lack of directly comparable Indonesian validation on the project's cases outweighed their additional semantic capacity for this release. [Horizon model card](https://huggingface.co/Horizon-Labs/phishing-scam-detector-base) · [Laya model card](https://huggingface.co/LiChace/laya-scam-detector-onnx-v3)

## Data, processing and hybrid decision

All 96 training, 12 calibration and 48 evaluation cases are project-authored synthetic text. They contain no personal messages, account details or private datasets. Training fits binary logistic regression with L2 regularization using Python's standard library. Quantized weights and bias use thousandths of a decision unit. The 12 separate calibration cases determine the threshold by F1 with a false-positive tie break. Evaluation examples, including the user's examples, are excluded from training and calibration. The underlying scenario topics overlap across sets by design, with different texts.

Rules use NFKC, case folding, Unicode format-character removal, clause boundaries and tokenization, a local slang/abbreviation map, narrowly bounded single-edit matching for selected words, and explicit exclusions for prevention or example language. They combine context around loans, deposits, investment returns, fees, OTP, impersonation, extortion, threats and links. Local URL risk indicators do not establish maliciousness. Threat indicators have zero fraud points and a separate safety warning.

The model uses bounded word, word-pair and character features, with at most 256 tokens. A decision that passes calibration may add one 25-point **suspicious solicitation** indicator when there is a money or payment cue and contextual rules produced fewer than 25 points. Educational and intimidation cases are excluded from model escalation. No model point is added after stronger rule evidence. The 25 points map to the existing Medium threshold and express a reason to verify, without moving a message to High based on the classifier alone. A missing or malformed model falls back to rules. Loading is lazy and analysis runs on the Default dispatcher. Neither raw text nor model scores are sent to a server or saved.

## Held-out evaluation

One binary decision per message. Positive means the analyzer raised a fraud-related warning. Safety-only threats count as negative for this metric and are assessed separately. The baseline was compiled from commit `5f25d83`.

| Method | Accuracy | Precision | Recall | F1 | FP / FN |
| --- | ---: | ---: | ---: | ---: | ---: |
| Previous rules | 60.4% | 69.2% | 37.5% | 0.486 | 4 / 15 |
| Improved rules | 83.3% | 90.0% | 75.0% | 0.818 | 2 / 6 |
| Classifier alone | 72.9% | 86.7% | 54.2% | 0.667 | 2 / 11 |
| Hybrid | 91.7% | 88.5% | 95.8% | 0.920 | 3 / 1 |

Hybrid Indonesian F1 was 0.929 over 27 cases and English F1 was 0.909 over 21. Both safety-only threat samples were identified without raising a fraud score. Category hits on this set included investment 5/5, OTP 3/3, employment 2/2, extortion 2/2, violence 2/2 and generic suspicious solicitations 5/6. See [raw summary](evidence/message-model-evaluation.txt) for all categories. These counts are too small to estimate real-world accuracy. Hybrid caught five of six misses from improved rules while adding one false positive. Ambiguous language and ordinary payment requests can still be misclassified.

Replay with `python3 tools/message-model/train.py` and `sh tools/message-model/evaluate.sh` after Gradle has populated its Kotlin compiler cache. The model identifier and binary decision score describe an implementation; the score is not a probability that the message is a scam.

## Android performance

On the ARM64 Pixel 7 emulator, reading and parsing the asset took 1.04 ms. Across 240 warm mixed inputs, hybrid analysis took 0.183 ms at p50 and 26.8 ms at p95. One of the four alternating inputs was a deliberately long 8,000-character string. Samples include both rules and the model when the gate applies. A force-stopped cold launch took 419 ms to display the activity. Whole-app PSS snapshots were about 41 MiB after startup and 56 MiB after the password and history flow. They include Android UI and libraries, so these readings cannot isolate the model's retained memory. Native responsiveness and memory pressure on Android 8 hardware were not measured.

A separate profiling run of the same 240-iteration workload measured 1.41 ms for asset load, 0.145 ms at p50 and 19.2 ms at p95. The test process accumulated 1,394 ms of CPU time. Its PSS was 32,234 KiB after warm-up and 35,269 KiB afterward. CPU time and PSS cover the full test process and are sensitive to emulator and runtime load.
