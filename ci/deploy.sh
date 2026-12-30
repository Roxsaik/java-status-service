#!/usr/bin/env bash
set -euo pipefail
export ANSIBLE_NOCOLOR=1 ANSIBLE_HOST_KEY_CHECKING=True
umask 077
: "${DEPLOY_IMAGE:?Missing published digest}"
if [[ -z "${SSH_KEY_FILE:-}" ]]; then
  : "${DEPLOY_HOST:?Missing DEPLOY_HOST}" "${DEPLOY_USER:?Missing DEPLOY_USER}"
  : "${SSH_KEY:?Missing DEPLOY_SSH_KEY}" "${HOST_KEYS:?Missing DEPLOY_KNOWN_HOSTS}"
  SSH_KEY_FILE="$RUNNER_TEMP/deploy.key"
  printf '%s\n' "$SSH_KEY" > "$SSH_KEY_FILE"
  printf '%s\n' "$HOST_KEYS" > "$RUNNER_TEMP/known_hosts"
  export ANSIBLE_SSH_ARGS="-o UserKnownHostsFile=$RUNNER_TEMP/known_hosts -o StrictHostKeyChecking=yes -o IdentitiesOnly=yes"
  trap 'rm -f "$SSH_KEY_FILE" "$RUNNER_TEMP/known_hosts"' EXIT
  unset SSH_KEY HOST_KEYS
fi
play=(ansible-playbook -i ansible/inventory.yml ansible/deploy.yml
      --private-key "$SSH_KEY_FILE")
for pass in 1 2; do
  "${play[@]}" | tee "$RUNNER_TEMP/pass-$pass.log"
  echo "### Ansible · $pass" >> "$GITHUB_STEP_SUMMARY"
  grep -E '^target +:|HTTP 200' "$RUNNER_TEMP/pass-$pass.log" >> "$GITHUB_STEP_SUMMARY"
done
grep -Eq '^target +:.*changed=0 +unreachable=0 +failed=0' "$RUNNER_TEMP/pass-2.log"
