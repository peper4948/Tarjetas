#!/usr/bin/env bash
# Ejecuta exclusivamente las pruebas puras de dominio; no arranca Spring ni MySQL.
set -euo pipefail
ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
classes="$(mktemp -d)"
trap 'rm -rf -- "$classes"' EXIT
release="${JDK_RELEASE:-17}"
domains=(billing carddesign loyalty wallet)
sources=()
for domain in "${domains[@]}"; do
  main_dir="$ROOT/src/main/java/com/cards/$domain"
  test_dir="$ROOT/src/test/java/com/cards/$domain"
  [[ -d "$main_dir" && -d "$test_dir" ]] || { echo "Módulo incompleto: $domain" >&2; exit 1; }
  find "$main_dir" -type f -name '*.java' -print0 > "$classes/sources-list"
  find "$test_dir" -type f -name '*Checks.java' -print0 >> "$classes/sources-list"
  while IFS= read -r -d '' path; do
    sources+=("$path")
  done < "$classes/sources-list"
done

echo "Compilador: $(javac -version 2>&1). Target de estas pruebas: Java $release."
sources+=("$ROOT/src/test/java/com/cards/integration/DomainFlowChecks.java")
javac --release "$release" -encoding UTF-8 -Xlint:all -Werror -d "$classes" "${sources[@]}"
for class in \
  com.cards.billing.BillingChecks \
  com.cards.carddesign.CardDesignChecks \
  com.cards.loyalty.LoyaltyChecks \
  com.cards.wallet.WalletChecks \
  com.cards.integration.DomainFlowChecks; do
  java -cp "$classes" "$class"
done
echo "Dominio: todas las unidades verificadas."
