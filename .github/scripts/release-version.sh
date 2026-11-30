#!/usr/bin/env bash
# Déduit la version à publier à partir de la branche release, pour les workflows
# Play Store et App Store.
#
# Branches acceptées : release/X.Y.Z (piste production) ou release/<piste>/X.Y.Z
# avec <piste> parmi internal, alpha, beta, production. Un « v » initial est toléré.
#
# Entrées (variables d'environnement) :
#   GITHUB_EVENT_NAME, GITHUB_REF_NAME, GITHUB_RUN_NUMBER  fournies par GitHub Actions
#   VERSION_CODE_OFFSET   ajouté au numéro du run pour obtenir le numéro de build
#   INPUT_VERSION_NAME    optionnel (lancement manuel), force la version
#   INPUT_TRACK           optionnel (lancement manuel), force la piste
# Sorties (dans $GITHUB_OUTPUT si défini) : name, code, track
set -euo pipefail

track="${INPUT_TRACK:-production}"
version_name="${INPUT_VERSION_NAME:-}"
if [ "$GITHUB_EVENT_NAME" = "push" ]; then
  rest="${GITHUB_REF_NAME#release/}"
  case "$rest" in
    */*)
      track="${rest%%/*}"
      rest="${rest#*/}"
      ;;
  esac
  [ -z "$version_name" ] && version_name="$rest"
elif [ -z "$version_name" ]; then
  case "$GITHUB_REF_NAME" in
    release/*) version_name="${GITHUB_REF_NAME##*/}" ;;
  esac
fi
version_name="${version_name#v}"

case "$track" in
  internal|alpha|beta|production) ;;
  *) echo "::error::Piste inconnue « $track » (internal, alpha, beta ou production)."; exit 1 ;;
esac
if ! echo "$version_name" | grep -Eq '^[0-9]+\.[0-9]+(\.[0-9]+)?$'; then
  echo "::error::Version invalide « $version_name ». Nomme la branche release/X.Y.Z ou release/<piste>/X.Y.Z (ex: release/internal/1.6.0)."
  exit 1
fi
version_code=$(( VERSION_CODE_OFFSET + GITHUB_RUN_NUMBER ))

if [ -n "${GITHUB_OUTPUT:-}" ]; then
  {
    echo "name=$version_name"
    echo "code=$version_code"
    echo "track=$track"
  } >> "$GITHUB_OUTPUT"
fi
echo "version=$version_name build=$version_code track=$track"
