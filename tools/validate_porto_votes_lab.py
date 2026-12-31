#!/usr/bin/env python3
"""Exercise the exact Porto vote candidate in the existing isolated BigMonCraft lab."""

import argparse
import hashlib
from pathlib import Path
import re
import socket
import sys

HOME = Path("/home/pedro")
WORK = HOME / "Documentos/ChatGPT/bigbangcraft"
SOURCE = WORK / "candidatos/gemas47/lab12.py"
HISTORIC = WORK / "cobblemon/validacoes/votacao-20261227"
SKILLS = HOME / "Documentos/java/BigBangSkills/fabric/build/libs/bigbangskills-fabric-0.1.0-hml.26-retro.pokemon.4.jar"
CLIENT_SHA = "3423f6e234a691f14c39849ec96f50ad0dcdfb77becd6127081f2a577a3dbf8d"
PORTO_SHA = "88653fc1dd8f41510a9ae5f877feeadfe8c6c7331fb6c2ee2e089bf58f5248d3"
VERSION = "0.8.22+porto.galeria.votes.7.avisos.1.caixa.1.integracao.1"
ESSENTIALS_SHA = "c74ff0e2fbb6af50d1fa3126214cd2cb1b8a17069f5946b912e3c6f02a1a61a7"

BOT_INSTRUMENTATION = r'''
// Mineflayer's windowOpen event also depends on inventory synchronization.
c.prependListener('open_window', packet => {
  const title = JSON.stringify(packet.windowTitle);
  if (title.includes('BigMon') && title.includes('Gemas')) {
    console.log('GEMS_OPEN_PACKET', packet.windowId, packet.inventoryType);
  }
});
bot.on('windowOpen', window => {
  if (JSON.stringify(window.title).includes('Votação')) console.log('VOTE_MENU_READY');
});
bot.on('death', () => console.log('FIXTURE_DEATH'));
const fixtureX = process.argv[3] === 'VoteObserver' ? 1949.5 : 1946.5;
let stableTicks = 0;
bot.on('physicsTick', () => {
  const entity = bot.entity;
  const pos = entity.position;
  const atFixture = Math.abs(pos.x - fixtureX) < 0.45 && Math.abs(pos.y - 65) < 0.1
    && Math.abs(pos.z + 2418.5) < 0.45;
  const floor = atFixture && bot.blockAt(pos.offset(0, -1, 0));
  if (bot.health <= 0 || bot.game.gameMode !== 'survival' || !entity.onGround || !floor || floor.name !== 'stone') {
    stableTicks = 0;
  } else if (++stableTicks === 20) {
    console.log('FIXTURE_GROUNDED_SURVIVAL', pos.x, pos.y, pos.z);
  }
});
'''

SCENARIO = r'''
 import runpy
 history=WORK/'cobblemon/validacoes/votacao-20261227'
 historical=runpy.run_path(str(history/'run.py'))
 make_key=secrets.token_hex
 vote=historical['vote']
 vote_dir=cfg/'bigbangvotes'
 tokens=vote_dir/'tokens'
 if tokens.exists():
  raise RuntimeError('A cópia de laboratório já contém tokens de votação')
 tokens.mkdir(mode=0o700)
 first_key,second_key,api_key=(make_key(32) for _ in range(3))
 for label,key in [('first',first_key),('second',second_key),('minecraftmp-api',api_key)]:
  token=tokens/(label+'.secret')
  with os.fdopen(os.open(token,os.O_WRONLY|os.O_CREAT|os.O_EXCL,0o600),'w') as stream:stream.write(key+'\n')
 with socket.socket() as reserve:
  reserve.bind(('127.0.0.1',0))
  vote_port=reserve.getsockname()[1]
 fixture=lambda name,service:dict(id=name,name=service,service=service,url='https://example.invalid/fixture',
     enabled=True,rollingHours=8,testIdentityVerified=True,testNames=['VoteObserver'])
 ballot=dict(enabled=True,menuOnly=False,publicLinks=True,minecraftMpApi=True,bind='127.0.0.1',port=vote_port,
     sites=[fixture('first','Fixture'),fixture('second','OtherFixture'),
          dict(id='minecraftmp',name='Minecraft-MP',enabled=False,url='https://example.invalid/vote')],
     rewards=[dict(prize='DUNGEON_TICKET',weight=1)])
 (vote_dir/'votes.json').write_text(json.dumps(ballot))
 bot_script=base/'vote-client.cjs'
 bot_source=(history/'client.cjs').read_text()
 assert bot_source.count("username: 'VoteFixture'")==1
 bot_script.write_text(bot_source.replace("username: 'VoteFixture'","username: process.argv[3]")+'\n'+BOT_INSTRUMENTATION)
 observers=[]

 def server_up(number):
  running=start(args,backend,number)
  wait(running,number,'For help, type "help"',300)
  wait(running,number,'Votação iniciada com 2 site(s)',20)
  print('skillsadmin status',file=running.stdin,flush=True)
  wait(running,number,'activeContext=true',25)
  if 'Classic gameplay suspended' in read(number):raise RuntimeError('Contexto clássico suspenso')
  return running

 def login(name,logfile):
  proc=start(['node','--max-old-space-size=235',str(bot_script),'26181',name],base,logfile,
      env={**os.environ,'NODE_PATH':str(HOME/'Documentos/java/BigBangDungeon/local/bots/node_modules')})
  observers.append(proc)
  wait(proc,logfile,'FIXTURE_SPAWN',150)
  target_x=1949.5 if name=='VoteObserver' else 1946.5
  send(f'spawnpoint {name} {int(target_x)} 65 -2419')
  send(f'tp {name} {target_x} 65 -2418.5 0 0')
  tail(proc,logfile,'FIXTURE_GROUNDED_SURVIVAL',0,35)
  return proc

 def tail(proc,logfile,needle,begin,seconds=20):
  until=time.monotonic()+seconds
  while time.monotonic()<until:
   check()
   transcript=read(logfile)
   if 'FIXTURE_DEATH' in transcript:raise RuntimeError(f'{logfile}: morte da conta de laboratório')
   if needle in transcript[begin:]:return
   if proc.poll()!=None:break
   time.sleep(.1)
  raise RuntimeError(f'{logfile}: faltou {needle}')

 def prepare_platform(logfile):
  send('forceload add 1936 -2432 1960 -2400')
  send('gamerule spawnRadius 0')
  send('gamerule doMobSpawning false')
  for _ in range(5):
   begin=len(read(logfile))
   send('fill 1936 64 -2432 1960 64 -2400 minecraft:stone')
   send('fill 1943 65 -2422 1952 68 -2415 minecraft:air')
   send('execute if block 1946 64 -2419 minecraft:stone if block 1949 64 -2419 minecraft:stone '
        'if block 1946 65 -2419 minecraft:air if block 1949 65 -2419 minecraft:air')
   try:
    tail(server,logfile,'Test passed',begin,3)
    break
   except RuntimeError:
    if server.poll()!=None:raise
  else:raise RuntimeError('A plataforma de chegada não foi confirmada pelo servidor')
  send('setworldspawn 1946 65 -2419')

 def command(proc,logfile,line,needle):
  begin=len(read(logfile))
  print(line,file=proc.stdin,flush=True)
  tail(proc,logfile,needle,begin)

 def receipts():
  return [entry for file in (backend/'world/bigbangvotes/players').glob('*.json')
          for entry in json.loads(file.read_text())['entries']]

 def require_inventory(amount,logfile):
  begin=len(read(logfile))
  send('clear VoteFixture bigminecraftaddons:ticket_de_expedicao 0')
  tail(server,logfile,f'Found {amount} matching item',begin)

 assert not (backend/'world/bigbangvotes').exists(), 'O mundo de laboratório já possui ledger'
 announcement='O jogador VoteFixture acabou de votar no servidor e ganhou uma recompensa! Use /votar.'
 try:
  server=server_up('vote-server-1.log')
  prepare_platform('vote-server-1.log')
  v=start(['/usr/lib/jvm/java-25-openjdk-amd64/bin/java','-Duser.home='+str(proxy),
      '-Xmx320m','-XX:ActiveProcessorCount=2','-jar',str(HOME/'Documentos/java/context/proxy/velocity.jar')],
      proxy,'vote-velocity.log')
  wait(v,'vote-velocity.log','Done (',50)
  observer=login('VoteObserver','vote-observer.log')
  player=login('VoteFixture','vote-player-1.log')
  command(player,'vote-player-1.log','/votar','VOTE_MENU_READY')
  command(player,'vote-player-1.log','click 10','VOTE_CLICK_EVENT')
  assert receipts()==[]
  mark=len(read('vote-observer.log'))
  now=int(time.time()*1000)
  assert vote(vote_port,now,key=second_key)=='error'
  assert vote(vote_port,now,key=make_key(32))=='error'
  assert vote(vote_port,now,key=first_key,challenge_override='invalid')=='error'
  assert vote(vote_port,now,key=first_key,name='VoteObserver')=='ok'
  assert vote(vote_port,now,key=first_key,test=True)=='ok'
  assert receipts()==[] and announcement not in read('vote-observer.log')[mark:]
  cleanup(player,'quit')
  wait(server,'vote-server-1.log','VoteFixture lost connection',25)
  now=int(time.time()*1000)
  assert vote(vote_port,now,key=first_key)=='ok'
  assert vote(vote_port,now,key=first_key)=='ok'
  pending,=receipts()
  assert pending['settled'] is False
  player=login('VoteFixture','vote-player-2.log')
  send('clear VoteFixture')
  before=len(read('vote-server-1.log'))
  send('give VoteFixture minecraft:cobblestone 2304')
  tail(server,'vote-server-1.log','Gave 2304',before)
  command(player,'vote-player-2.log','/votar','VOTE_MENU_READY')
  command(player,'vote-player-2.log','click 22','Inventário sem espaço')
  assert receipts()==[pending] and announcement not in read('vote-observer.log')[mark:]
  send('clear VoteFixture minecraft:cobblestone 64')
  command(player,'vote-player-2.log','click 22','Resgatado: 1 × Ingresso de Dungeon')
  tail(observer,'vote-observer.log',announcement,mark)
  require_inventory(1,'vote-server-1.log')
  delivered,=receipts()
  assert delivered['settled'] is True and delivered['receipt']==pending['receipt']
  image=next(f for f in (backend/'world/playerdata').glob('*.dat')
             if delivered['receipt'].encode() in gzip.decompress(f.read_bytes()))
  assert b'bigminecraftaddons:ticket_de_expedicao' in gzip.decompress(image.read_bytes())
  assert read('vote-observer.log')[mark:].count(announcement)==1
  cleanup(player,'quit')
  cleanup(observer,'quit')
  cleanup(server,'stop')
  server=server_up('vote-server-2.log')
  prepare_platform('vote-server-2.log')
  assert vote(vote_port,now,key=first_key)=='ok'
  player=login('VoteFixture','vote-player-3.log')
  require_inventory(1,'vote-server-2.log')
  assert receipts()==[delivered]
  assert announcement not in read('vote-player-3.log')
  for logfile in ('vote-observer.log','vote-player-1.log','vote-player-2.log','vote-player-3.log'):
   assert 'FIXTURE_DEATH' not in read(logfile),logfile
  log('VOTE_PORTO_FLOW_PASS')
  command(player,'vote-player-3.log','/gemas','GEMS_OPEN_PACKET')
  log('VOTE_PORTO_INTEGRATION_PASS')
 finally:
  for proc in reversed(observers):cleanup(proc,'quit')
'''


def checked(path, digest):
    data = path.read_bytes()
    if hashlib.sha256(data).hexdigest() != digest:
        raise ValueError(f"Base divergente: {path.name}")
    return data


def once(text, old, new):
    if text.count(old) != 1:
        raise ValueError(f"Âncora inesperada na receita de boot: {old[:70]}")
    return text.replace(old, new)


def verify_network_namespace(parent):
    pattern = r"net:\[[1-9][0-9]*\]"
    if parent is None or re.fullmatch(pattern, parent) is None:
        raise ValueError("--parent-netns deve registrar o namespace pai antes de unshare")
    child = str(Path("/proc/self/ns/net").readlink())
    if re.fullmatch(pattern, child) is None or child == parent:
        raise ValueError("O namespace de rede do ensaio deve ser diferente do pai")
    if socket.if_nameindex() != [(1, "lo")]:
        raise ValueError("O namespace de rede do ensaio deve conter somente lo")
    return child


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--candidate", type=Path, required=True)
    parser.add_argument("--output", type=Path)
    parser.add_argument("--parent-netns", help="Identificador de /proc/self/ns/net, lido antes de unshare")
    parser.add_argument("--check", action="store_true", help="Valida hashes e compila a receita, sem gravar ou iniciar processos")
    args = parser.parse_args()
    client, = (WORK / "candidatos/gemas47").glob("*vitrine.5-client.jar")
    essentials, = (WORK / "candidatos/gemas47/entrega").glob("*build.1699.jar")
    checked(args.candidate, PORTO_SHA)
    checked(client, CLIENT_SHA)
    checked(essentials, ESSENTIALS_SHA)
    checked(SKILLS, "30a89712c704e1cbebdfbae841218e2862c8439e59892d932910effe04ab24c8")
    checked(WORK / "candidatos/gemas47/par31/gyms.jar",
            "0e8a42da21d3ea14ddb0f0c9f8426b947e86b589f0cb4b3bf479df2bb3a7e728")
    checked(HISTORIC / "run.py", "9830c6ba3dc1776154afe8f25ab3bb7fd41ab8a7c6203ce7fbdfa8b97938d240")
    checked(HISTORIC / "client.cjs", "ae01a7c36df6e7f554114c7475f120b202350c4f15d7880ffc677c410d4da985")
    source = checked(SOURCE, "fbcdea69df9af7f3ea1baddd77ce9a7313523aeb0a066ef1f29c88de5758cda1").decode()
    begin = source.index(" server=start(args,backend,'server.log')")
    end = source.rindex("\nfinally:\n")
    source = source[:begin] + SCENARIO + source[end:]
    source = once(source, "shutil.copyfile(new,backend/'mods'/new.name)", "shutil.copyfile(PORTO,backend/'mods'/new.name)")
    source = once(source, "assert sha(addon)=='8193dc2a5c73096b690be740adcff1da24381fbe55919375a52046850350476d'",
                  "assert sha(addon)==PORTO_SHA")
    source = once(source, "assert ids['bigminecraftaddons']=='0.8.22+porto.galeria.votes.7.avisos.1.caixa.1'+('.chegada.1' if out.name=='run11' else '')",
                  "assert ids['bigminecraftaddons']==VERSION")
    compiled = compile(source, str(SOURCE), "exec")
    if args.check:
        print("VOTE_PORTO_PREFLIGHT_PASS")
        return
    if args.output is None or args.output.parent.resolve() != Path("/tmp") or args.output.exists():
        parser.error("--output deve ser um diretório novo diretamente em /tmp")
    try:
        child_netns = verify_network_namespace(args.parent_netns)
    except (OSError, ValueError) as error:
        parser.error(f"Isolamento de rede não comprovado: {error}")
    print(f"VOTE_PORTO_NETNS_PASS parent={args.parent_netns} child={child_netns} interfaces=lo", flush=True)
    sys.dont_write_bytecode = True
    sys.argv = [str(SOURCE), str(args.output), str(SKILLS), str(client),
                "bigbangleaderboards-0.3.0.jar", str(essentials)]
    scope = {"__name__": "__main__", "__file__": str(SOURCE), "HOME": HOME, "WORK": WORK,
             "PORTO": args.candidate.resolve(), "PORTO_SHA": PORTO_SHA, "VERSION": VERSION,
             "BOT_INSTRUMENTATION": BOT_INSTRUMENTATION}
    exec(compiled, scope)


if __name__ == "__main__":
    main()
