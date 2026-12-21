#!/usr/bin/env bash
# Sign-up mail and app links, set on the Supabase project in $SUPABASE_PROJECT_REF (beta or production):
# the "confirm your account" mail gets a button (opens the app signed in) and a code, and the
# app's own link (yummi://login, beta: yummibeta://login) and the web app may be used as redirects.
# Only adds to the allowed redirects; never removes any. Needs SUPABASE_ACCESS_TOKEN.
set -euo pipefail
REF="$SUPABASE_PROJECT_REF"; TARGET="$1"
if [ "$TARGET" = prod ]; then SCHEME=yummi; SITE=https://seppes-cookbook.pages.dev; else SCHEME=yummibeta; SITE=https://beta.seppes-cookbook.pages.dev; fi
API="https://api.supabase.com/v1/projects/$REF/config/auth"
curl -fsS "$API" -H "Authorization: Bearer $SUPABASE_ACCESS_TOKEN" -o auth.json
# Only non-secret settings go in the log.
echo "::notice::Auth: confirm email $(jq -r 'if .mailer_autoconfirm then "OFF" else "on" end' auth.json), code length $(jq -r '.mailer_otp_length' auth.json), site $(jq -r '.site_url' auth.json)"
LIST=$(jq -r '.uri_allow_list // ""' auth.json)
for url in "$SCHEME://login" "$SITE/app/**"; do
  case ",$LIST," in *",$url,"*) ;; *) LIST="${LIST:+$LIST,}$url" ;; esac
done
jq -n --arg list "$LIST" --rawfile body supabase/templates/confirm-signup.html \
  '{uri_allow_list: $list, mailer_subjects_confirmation: "Confirm your Yummi account / Bevestig je Yummi-account", mailer_templates_confirmation_content: $body}' > patch.json
code=$(curl -sS -o out.json -w '%{http_code}' -X PATCH "$API" -H "Authorization: Bearer $SUPABASE_ACCESS_TOKEN" -H "Content-Type: application/json" --data @patch.json)
rm -f auth.json patch.json
if [ "$code" -ge 300 ]; then echo "::error::Auth settings: Supabase answered $code: $(head -c 400 out.json)"; rm -f out.json; exit 1; fi
rm -f out.json
echo "::notice::Allowed redirects: $LIST"
