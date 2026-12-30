#!/usr/bin/env bash
# Start an independent Ubuntu host for this run, reachable only via loopback.
set -euo pipefail
umask 077
cd "$RUNNER_TEMP"
mkdir -p guest
cd guest
sudo apt-get -qq update
sudo apt-get -y -qq install --no-install-recommends \
  qemu-system-x86 qemu-utils cloud-image-utils seabios ipxe-qemu acl
base=https://cloud-images.ubuntu.com/noble/current
disk=noble-server-cloudimg-amd64.img
curl -fsSL --retry 4 "$base/SHA256SUMS" -o sums
curl -fsSL --retry 4 "$base/$disk" -o "$disk"
awk -v file="$disk" '$2==file || $2=="*"file {print}' sums | sha256sum -c -
qemu-img resize "$disk" 12G
ssh-keygen -q -t ed25519 -N '' -f login
ssh-keygen -q -t ed25519 -N '' -f host
printf '[127.0.0.1]:2222 %s\n' "$(cat host.pub)" > known_hosts
cat > user-data <<EOF
#cloud-config
ssh_pwauth: false
users:
  - name: deploy
    shell: /bin/bash
    sudo: ALL=(ALL) NOPASSWD:ALL
    ssh_authorized_keys:
      - $(cat login.pub)
ssh_keys:
  ed25519_private: |
$(sed 's/^/    /' host)
  ed25519_public: $(cat host.pub)
EOF
printf 'instance-id: status-guest\nlocal-hostname: status-vm\n' > meta-data
cloud-localds seed.img user-data meta-data
cmd=(qemu-system-x86_64 -accel tcg -cpu max)
if [[ -c /dev/kvm && ! -w /dev/kvm && "$GITHUB_ACTIONS" == true ]]; then
  # Limit KVM access to this job user on the disposable hosted VM.
  sudo setfacl -m "u:$(id -un):rw" /dev/kvm
fi
if [[ -w /dev/kvm ]]; then
  cmd=(qemu-system-x86_64 -accel kvm -cpu host)
fi
"${cmd[@]}" -m 2560 -smp 2 -display none -vga none -daemonize -pidfile vm.pid \
  -drive "file=$disk,if=virtio,format=qcow2" \
  -drive file=seed.img,if=virtio,format=raw,readonly=on \
  -netdev user,id=net0,hostfwd=tcp:127.0.0.1:2222-:22 \
  -device virtio-net-pci,netdev=net0,romfile= -serial file:console.log
remote=(ssh -p 2222 -i login -o BatchMode=yes -o ConnectTimeout=4
        -o IdentitiesOnly=yes -o StrictHostKeyChecking=yes
        -o UserKnownHostsFile="$PWD/known_hosts" deploy@127.0.0.1)
for i in {1..120}; do
  if "${remote[@]}" true 2>/dev/null; then break; fi
  sleep 3
done
"${remote[@]}" 'set -e
  sudo cloud-init status --wait || test "$?" -eq 2
  hostname
  sudo apt-get -o Acquire::Retries=4 update -qq
  sudo env DEBIAN_FRONTEND=noninteractive apt-get -y -qq \
    -o Acquire::Retries=4 install docker.io python3-requests
  sudo usermod -aG docker deploy
  sudo systemctl enable --now docker'
"${remote[@]}" 'docker version --format "Guest Docker {{.Server.Version}}"'
echo "SSH_KEY_FILE=$PWD/login" >> "$GITHUB_ENV"
echo "DEPLOY_PORT=2222" >> "$GITHUB_ENV"
echo "DEPLOY_HOST=127.0.0.1" >> "$GITHUB_ENV"
echo "DEPLOY_USER=deploy" >> "$GITHUB_ENV"
echo "ANSIBLE_SSH_ARGS=-o UserKnownHostsFile=$PWD/known_hosts -o StrictHostKeyChecking=yes -o IdentitiesOnly=yes" >> "$GITHUB_ENV"
