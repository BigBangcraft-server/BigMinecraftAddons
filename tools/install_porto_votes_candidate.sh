#!/usr/bin/env bash
set -euo pipefail
umask 077

usage() {
  echo "Uso no diretório do backend: $0 <candidato.jar> [--apply|--rollback] [--max-online 0|1|2]" >&2
  exit 2
}
die() { echo "$*" >&2; exit 1; }
candidate=${1:-}
mode=${2:---check}
max_online=0
[[ -n "$candidate" && ( "$mode" == --check || "$mode" == --apply || "$mode" == --rollback ) ]] || usage
case $# in
  0|1|2) ;;
  4) [[ "$mode" == --apply && "$3" == --max-online && "$4" =~ ^[012]$ ]] || usage
     max_online=$4 ;;
  *) usage ;;
esac
candidate=$(realpath -- "$candidate")
root=$PWD
addon=mods/big-minecraft-addons-0.8.8-server.jar
skills=mods/bigbangskills-fabric-0.1.0-hml.16-public.jar
gyms=mods/bigbanggyms-0.5.4.jar
config=config/bigbangvotes/votes.json
base_hash=8193dc2a5c73096b690be740adcff1da24381fbe55919375a52046850350476d
candidate_hash=88653fc1dd8f41510a9ae5f877feeadfe8c6c7331fb6c2ee2e089bf58f5248d3
skills_hash=30a89712c704e1cbebdfbae841218e2862c8439e59892d932910effe04ab24c8
gyms_hash=0e8a42da21d3ea14ddb0f0c9f8426b947e86b589f0cb4b3bf479df2bb3a7e728
pane='=bigmoncraft:0'
from_hash=$base_hash
to_hash=$candidate_hash
if [[ "$mode" == --rollback ]]; then
  from_hash=$candidate_hash
  to_hash=$base_hash
fi
tm() { tmux -S /tmp/tmux_shared "$@"; }

pin() {
  [[ -f "$1" && ! -L "$1" ]] || { echo "Arquivo ausente ou inválido: $1" >&2; return 1; }
  printf '%s  %s\n' "$2" "$1" | sha256sum --quiet -c -
}

profile() {
  python3 - "$config" <<'PY'
import json
from pathlib import Path
import stat
import sys

path = Path(sys.argv[1])
profile = json.loads(path.read_text())
expected = {"enabled": False, "menuOnly": True, "publicLinks": True, "minecraftMpApi": True}
if any(profile.get(key) is not value for key, value in expected.items()):
    raise SystemExit("O perfil ativo não é o piloto Minecraft-MP sem callbacks.")
sites = profile.get("sites", [])
if {site["id"] for site in sites} != {"minevotes", "minecraftmp", "minecraftserversorg", "ceugg"}:
    raise SystemExit("A lista de provedores ativa mudou.")
if len(sites) != 4 or any(site.get("enabled") is not False for site in sites):
    raise SystemExit("Callbacks ativos ou provedores duplicados.")
key = path.parent / "tokens/minecraftmp-api.secret"
mode = key.lstat().st_mode
if not stat.S_ISREG(mode) or stat.S_IMODE(mode) not in {0o400, 0o600}:
    raise SystemExit("Arquivo privado do piloto ausente ou sem permissões privadas.")
print("Perfil conferido: links, piloto Minecraft-MP ativo, quatro callbacks desligados.")
PY
}

preflight() {
  [[ "$(tm display-message -p -t "$pane" '#{pane_current_path}')" == "$root" ]] ||
    die "O painel tmux não corresponde ao diretório do backend."
  [[ ! -e ops/watchdog-pausado && ! -e ops/parada-intencional ]] ||
    die "Outra manutenção está em curso."
  pin "$addon" "$from_hash"
  pin "$skills" "$skills_hash"
  pin "$gyms" "$gyms_hash"
  pin "$candidate" "$to_hash"
  sha256sum --quiet -c ops/rede.sha256
  if awk -v jar="$addon" '{ p=$2; sub(/^[*]/,"",p); sub(/^\.\//,"",p); if (p==jar) found=1 } END { exit !found }' ops/rede.sha256; then
    die "O manifesto de rede também fixa o Porto. Coordene o repin antes da parada."
  fi
  profile
}

players() {
  timeout 7 python3 - <<'PY'
import runpy
status = runpy.run_path("ops/ping-watchdog.py")["status"]
online = status["players"]["online"]
if type(online) is not int or online < 0:
    raise SystemExit("Contagem de jogadores inválida.")
print(online)
PY
}

within_window_limit() {
  local online
  online=$(players)
  (( online <= max_online )) ||
    die "Janela interrompida: $online jogador(es) online, limite autorizado $max_online."
  printf 'Janela conferida com %s jogador(es) online, limite %s.\n' "$online" "$max_online"
}

announce() {
  tm send-keys -t "$pane" "tellraw @a {\"text\":\"[BigMonCraft] $1\",\"color\":\"gold\"}" Enter
}

preflight
online=$(players)
printf 'Jogadores online: %s\n' "$online"
[[ "$mode" != --check ]] || exit 0

exec 7>ops/reinicio-agendado.lock
flock -n 7 || die "Outra operação já possui a trava da janela."
exec 9>ops/watchdog.lock
flock -w 10 9 || die "Não foi possível obter a trava do watchdog."
preflight
within_window_limit
stage=$(mktemp -d "$root/ops/votos-integracao-1.XXXXXX")
cp -p -- "$addon" "$stage/porto-anterior.jar"
cp -p -- "$config" "$stage/votes-anterior.json"
pin "$stage/porto-anterior.jar" "$from_hash"
cmp -s "$config" "$stage/votes-anterior.json"
(cd "$stage"; sha256sum porto-anterior.jar votes-anterior.json > backup.sha256)
printf 'Backup verificado: %s\n' "$stage"

announce 'Manutenção de votação em 60 segundos. Aguarde no lobby.'
sleep 45
within_window_limit
announce 'Manutenção de votação em 15 segundos. Volte pelo /server bigmoncraft após a partida.'
sleep 15
preflight
cmp -s "$config" "$stage/votes-anterior.json"
within_window_limit
restore_service() {
  local rc=$?
  flock -u 8 2>/dev/null || true
  flock -u 9
  if ! bash ops/watchdog.sh --recuperar-parada; then
    echo "O watchdog não confirmou a tentativa de partida. Verifique o backend." >&2
    [[ "$rc" != 0 ]] || rc=1
  fi
  exit "$rc"
}
trap restore_service EXIT
bash ops/parar.sh

exec 8>ops/servidor.lock
flock -n 8 || die "O launcher ainda mantém a trava."
if tm has-session -t '=bigmoncraft'; then die "A sessão continua ativa."; fi
pin "$addon" "$from_hash"
cmp -s "$config" "$stage/votes-anterior.json"
temp=$(mktemp --tmpdir=mods .porto-votos.XXXXXX)
cp -- "$candidate" "$temp"
chmod --reference="$addon" "$temp"
pin "$temp" "$to_hash"
mv -T -- "$temp" "$addon"
if ! pin "$addon" "$to_hash" || ! sha256sum --quiet -c ops/rede.sha256; then
  temp=$(mktemp --tmpdir=mods .porto-retorno.XXXXXX)
  cp -p -- "$stage/porto-anterior.jar" "$temp"
  pin "$temp" "$from_hash"
  mv -T -- "$temp" "$addon"
  die "Validação da troca falhou e o Porto anterior foi restaurado."
fi
printf 'PORTO_VOTOS_SWAP_OK %s\n' "$to_hash"
