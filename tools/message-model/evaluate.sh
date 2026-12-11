#!/bin/sh
set -eu
root=$(git -C "$(dirname "$0")" rev-parse --show-toplevel)
cd "$root"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
gradle_cache="${GRADLE_USER_HOME:-$HOME/.gradle}/caches/modules-2/files-2.1"
jar() {
    find "$gradle_cache/$1" -name "$2" -type f -print | head -n 1
}
compiler=$(jar org.jetbrains.kotlin/kotlin-compiler-embeddable kotlin-compiler-embeddable-2.2.10.jar)
stdlib=$(jar org.jetbrains.kotlin/kotlin-stdlib kotlin-stdlib-2.2.10.jar)
coroutines=$(jar org.jetbrains.kotlinx/kotlinx-coroutines-core-jvm 'kotlinx-coroutines-core-jvm-*.jar')
annotations=$(jar org.jetbrains/annotations 'annotations-*.jar')
test -n "$compiler" && test -n "$stdlib" && test -n "$coroutines" && test -n "$annotations"
src=android/app/src/main/java/com/scamguard/app/domain
git show "5f25d83:$src/LocalAnalysis.kt" | sed 's/package com.scamguard.app.domain/package com.scamguard.app.baseline/' > "$work/Legacy.kt"
java -cp "$compiler:$stdlib:$coroutines:$annotations" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler \
    -no-stdlib -no-reflect -classpath "$stdlib:$annotations" -d "$work/out" \
    "$work/Legacy.kt" "$src/LocalAnalysis.kt" "$src/MessageAnalysis.kt" "$src/MessageClassifier.kt" tools/message-model/Evaluate.kt
java -cp "$work/out:$stdlib" EvaluateKt tools/message-model/held-out.tsv android/app/src/main/assets/message-solicitation-v1.tsv
