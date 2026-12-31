"""Original wardrobe briefs. Each key keeps its own styling when another cast is added."""
from random import Random
import re

# Tailoring, headwear, personal prop, colour. All patterns drawn in atelier.py.
ISLANDS='2088b7 57864c e5a138 c78e56 119798 943f30 956242 f7bd30 754285 403856 db8722 9558b3 b32f26 26877a 34436e'.split()
STOPS=[2,3,6,9,12,15,19,23,27,31,34,39,44,49,54]
LIGHTS="""bib knot net
admiral sailor compass
cardigan braid book
sail scarf rope
bib goggles wrench
flight goggles wings
wrap scarf flask
bib cap rope
cloak visor sun
wader helmet wrench
parka hood rain
admiral knot wave
apron goggles ingot
bib band glove
coat beard chain
vest cap fossil
bib peaked rail
apron braid hammer
parka beard rope
flight goggles coil
vest cap wrench
jersey braid bolt
parka visor bolt
wrap silver lamp
wader beanie flask
cardigan knot wave
cloak hood bell
coat silver moon
tailcoat glasses clock
flight visor orbit
admiral silver moon
apron sunhat honey
vest goggles leaf
admiral braid honey
cardigan glasses gem
tailcoat monocle gem
wrap band mirror
vest peaked gem
coat silver prism
apron goggles ash
flight knot flame
bib scarf coal
jersey band lava
cloak braid flame
wrap knot wave
vest glasses sun
parka silver ice
flight visor bolt
cloak hood stars
admiral beard ring
coat knot arch
tailcoat peaked shield
sash braid banner
crown silver stars""".splitlines()
PORTO=dict(line.split(':') for line in """spawn:flight knot map 247b78
p01:admiral beard bell 28445b
p02:lab glasses flask f3e6cb
p03:medic nurse kit edeee4
p04:tailcoat knot clock 324859
p05:apron cap tag 186678
p06:vest goggles key 834d77
p07:cardigan glasses book 913e52
p08:flight peaked map 365273
p09:hoodie beanie cards 43689c
f01:admiral sailor lamp 234565
f02:sail beanie wave 247b78
f03:coat helmet key 695145
r01:sail band radio 357a91
r02:wader sailor rope 285b77
r03:vest cap binocular 367188
r04:wrap sunhat leaf 528052
r05:bib helmet hammer 766356
r06:parka goggles coil dea42d
r07:cloak hood flask 784d8a
r08:coat glasses moon 56477a
r09:tailcoat peaked shield 304468
c01:flight band radio 284668
c02:ref cap whistle 4986af
c03:ref peaked whistle c86551
c04:vest knot book 446087
c05:jersey visor radio 3d7991
c06:tailcoat braid banner 38436a
c07:tailcoat glasses shield 24517a
c08:jersey cap book 267771
c09:flight visor stars 38445f
s01:vest sunhat map b28c53
s02:wrap hood binocular 467249
s03:cloak scarf flask bf7750
s04:dive goggles wave 177a8c
s05:parka beanie ice 67a8b8
s06:vest sunhat fossil b7894a
s07:coat helmet shield 6b487d
s08:flight visor map d7993e
s09:vest cap rope 658344
e01:vest knot net 618646
e02:apron visor hammer 9c5239
e03:parka hood bolt e8ae35
e04:wrap cap binocular 3e79a3
e04b:vest braid binocular 54824d
e04c:flight sunhat binocular ba8237
e05:coat helmet shield 344a56
e06:vest sunhat fossil b59161
e06b:bib glasses fossil 2a7875
e07:cloak silver moon 51467e
e08:parka beanie ice a13b43
e09:admiral peaked book 1a546b
pescador_porto:sail beard fish 147779
bma_vigia:vest cap binocular 31788a
bma_lago:dive knot whistle 287bb1
bma_bosque:bib braid leaf 639148
bma_basalto:apron beard hammer 756459
bma_serra:flight goggles bolt e3b12e
bma_brejo:cloak hood lamp 6f508e
bma_eclipse:coat silver moon 413b60
bma_rota_04:flight visor bolt 3b74b9
bma_rota_09:vest knot rope b77144
bma_rota_18:jersey band shield 306e53
bma_rota_45:wrap braid wave 258590
bma_rota_46:coat helmet ash 803c34
bma_rota_47:parka silver ice 68a6bc
bma_rota_48:flight visor bolt 404c59
bma_rota_49:cloak hood fossil 293957
bma_rota_50:parka knot ice e0eced
bma_rota_51:sash band glove 513b35
bma_rota_52:tailcoat silver orbit 314373
bma_rota_53:flight goggles wings 773b50
bma_rota_54:crown braid stars 203740
nacar:admiral silver lamp e4d4b2
guardiao_coroa:crown helmet shield 294a6b
lm_archie_npc:flight sailor compass 246785
lm_colress_npc:lab goggles coil c2e3e1
lm_faba_npc:vest glasses flask 4d996c
lm_legendary_npc:cloak hood stars 433870
lm_maxie_npc:parka cap lava b15438
lm_mustard_npc:sash beard glove c19a44
lm_zinnia_npc:wrap braid wings 735a85
lm_water_kouhai_npc:jersey band wave 48a0c0
lm_water_senpai_npc:sash knot wave 337baf
lm_water_shihandai_npc:coat silver wave 2b507d
lm_darkness_kouhai_npc:jersey visor moon 85568a
lm_darkness_senpai_npc:sash braid moon 623d6a
lm_darkness_shihandai_npc:coat scarf moon 362e4e
trainer_association:tailcoat peaked map 304e75""".splitlines())
REGION='357aa3 57864c 926549 d7a133 754285 403856 284567 554879 d3c49e'.split()
for i,prop in enumerate('wave leaf fossil bolt lamp moon book orbit stars'.split(),1):
    PORTO[f'g0{i}']=('ref' if i<7 else 'tailcoat')+' '+['cap','braid','helmet','visor','knot','silver','peaked','glasses','beard'][i-1]+' '+prop+' '+REGION[i-1]
for i,brief in enumerate(['sail wave','vest leaf','apron hammer','bib wrench','wrap flask','cloak moon','medic kit','','cardigan key'],1):
    if not brief:continue
    cut,prop=brief.split()
    for n in ([0,*range(1,7)] if i in (7,9) else [0,i]):
        hat='knot braid cap glasses band silver beanie'.split()[n]
        PORTO[f'v0{i}'+(f'_{n}' if n else '')]=f'{cut} {hat} {prop} '+('efeee4' if i==7 else REGION[(n or i)-1])
ROUTES={x:y for x,y in enumerate('x x x x x leaf coil flame fossil rope wave flask rain wings rope fossil net flame shield x glove bolt fish x moon bolt flask x wings net goggles x wave coil flame kit rope fish ice glove leaf bolt rain hammer moon'.split())}
STYLES=[
('swimmer|tuber|water','dive wader','goggles band','wave fish'),
('sailor|fish','sail wader bib','sailor beard cap','rope fish net'),
('doctor|nurse','medic lab','nurse glasses','kit flask'),
('science|scientist|prof|nerd','lab vest','glasses goggles silver','flask coil book'),
('worker|engineer|biker|steel','bib apron flight','helmet goggles','wrench hammer coil'),
('snow|ski|boarder|ice','parka','beanie goggles hood','ice rope'),
('hiker|rock|ruin|ground','vest bib parka','sunhat cap beard','fossil rope map'),
('bird|dragon|fly','flight sail','goggles visor','wings rope'),
('aroma|garden|breed|ranch|cowgirl|bug|camper|ranger|grass|picnic','vest bib wrap','sunhat cap braid','net leaf binocular'),
('artist|painter|waitress|office|merchant','apron cardigan vest','knot cap glasses','book tag cards'),
('psychic|channel|ghost|dark|shadow|ninja|poison','wrap cloak coat','hood silver scarf','moon lamp orbit'),
('lady|madame|gentle|rich|collector|beauty|model|fairy','cardigan tailcoat wrap','knot braid monocle','gem clock prism'),
('police|gatekeeper|commander|leader|elite|champ|boss|admin|veteran|defense','admiral coat tailcoat','peaked silver beard','shield stars ring'),
('fight|black_belt|crush|tamer|jogger|battle_girl|fire','sash jersey','band knot braid','glove flame'),
('school|kid|lass|young|teacher','cardigan hoodie','glasses cap knot','book cards'),
('guitar|rocker|electric|reporter|camera|idol','flight vest hoodie','band visor beanie','radio bolt'),
('rocket|thug|burglar|roughneck|galactic','coat flight','band beanie goggles','coal shield')]
# Profissões RCT são identificadores completos. Nomes próprios nunca escolhem uniforme.
FAMILIES = [
 ('police gatekeeper','coat admiral','peaked','radio shield whistle','274467 264956 36475c'),
 ('team_rocket_grunt','flight coat','band beanie goggles','coal shield','742b43 392b3f 883542'),
 ('rocket_admin team_rocket_admin','admiral tailcoat','peaked silver monocle','chain ring','591e32 283142'),
 ('rocker','flight vest','band visor','radio bolt','953365 484577 c15530'),
 ('battleground black_emboar black_ferrothorn terror_granbull','sash flight vest','band hood visor','glove shield bolt','563c68 355477 944239'),
 ('light_of_ruin light_of_ruin_admin','cloak coat','hood silver monocle','lamp prism orbit','564779 48366c 2f526e'),
 ('cyclist','jersey flight','helmet visor','bolt wrench clock','26758a b83343 d98a30'),
 ('friendly_coach expert','ref jersey coat','peaked visor glasses','whistle clock','335078 ac4537 217568'),
 ('interviewers','vest flight','glasses cap','radio book','a4632f 367879'),
 ('gambler cue_ball','vest tailcoat','monocle beard glasses','cards ring clock','6d3650 3a4164 25665e'),
 ('juggler clown','sash bib jersey','knot cap band','stars cards orbit','c14659 276b9f a15286'),
 ('parasol','cardigan wrap','sunhat','rain sun','4e759d 994e82 369488'),
 ('pi','coat vest','glasses peaked','clock book','75573a 395066'),
 ('twins sis_and_bro','cardigan hoodie','braid knot cap','stars cards','367e92 c76f47 b45166'),
 ('double_team cool_couple','flight jersey','band visor','ring bolt','414c82 9d4955'),
 ('friendly_maniac pokemaniac pokefan poke_fan','hoodie bib','cap beanie glasses','cards kit stars','a94847 367995 47764c'),
 ('game_freaks','cardigan vest','glasses cap','book cards','444e70 21716d'),
 ('mega_trainer sucessor','cloak flight sash','visor silver knot','gem prism ring','604c87 36769e 9b4c67'),
]
SPECIAL={role:(cut,hat,prop,colors) for roles,cut,hat,prop,colors in FAMILIES for role in roles.split()}
GENERAL={'ace_trainer','pokemon_trainer','trainer','rival','player','dumbass'}
BADGES={
 'water':'sail admiral|sailor braid|wave|226b8a', 'grass':'wrap cloak|sunhat knot|leaf|347754',
 'electric':'flight tailcoat|visor goggles|bolt|b5782b', 'fire':'coat jersey|band scarf|flame|ab4839',
 'dragon':'flight admiral|visor silver|wings|41447a', 'ghost':'cloak wrap|hood silver|lamp|564278',
 'steel':'coat bib|helmet glasses|ingot|496478', 'rock':'vest coat|cap helmet|fossil|975f42',
 'ground':'bib vest|sunhat scarf|hammer|9d6139', 'dark':'cloak tailcoat|hood monocle|moon|343654',
 'fairy':'cardigan tailcoat|braid knot|gem|99476b','ice':'parka cloak|goggles beanie|ice|327d99',
 'psychic':'wrap tailcoat|glasses silver|prism|83497f','fighting':'sash jersey|band knot|glove|9c4542',
 'bug':'vest wrap|sunhat goggles|net|507b48','flying':'flight coat|visor goggles|wings|386e9c',
 'poison':'lab cloak|glasses hood|flask|734674','normal':'coat cardigan|cap glasses|ring|7d6049'}
def direction(row):
    k=row['id'].removeprefix('bmc_ruinas_')
    r=Random(k)
    if k in PORTO:return PORTO[k].split()
    if k.startswith('luzes_bmc_'):
        i=int(k[-2:])
        return LIGHTS[i-1].split()+[ISLANDS[next(j for j,end in enumerate(STOPS) if i<=end)]]
    if row['kind']=='Farol':
        grade=k.split('_')[-1]
        return [('cloak' if k.startswith('eco') else 'admiral'),dict(facil='sailor',medio='hood',dificil='beard',impossivel='silver')[grade],'lamp',('508a92' if k.startswith('eco') else '463859' if k.startswith('mare') else '274461')]
    role=(row['role']+' '+row['name']+' '+k).lower()
    if row['kind']=='RCT':
        role=row['role']
        if role in ('leader','gym_leader','sinnoh_leader','elite_four','champion') and row.get('theme') in BADGES:
            return [r.choice(v.split()) for v in BADGES[row['theme']].split('|')]
        if role=='team_galactic':
            return [r.choice(v.split()) for v in ['flight cloak coat','goggles beanie hood','orbit stars coil','333e68 246678 5b4479']]
        if role in SPECIAL:
            return [r.choice(v.split()) for v in SPECIAL[role]]
        if role not in GENERAL and not any(re.search(pattern,role) for pattern,*_ in STYLES):
            raise ValueError('Profissão sem direção de arte: '+role)
    if row['kind']=='Jornada':
        cut,hat,prop=next((c,h,p) for area,c,h,p in [('rios','wader sail dive','sailor cap braid','wave'),('montanhas','parka bib vest','beanie goggles helmet','rope'),('savanas e','vest bib flight','sunhat cap band','flask'),('florestas e','wrap vest hoodie','cap braid beanie','leaf'),('','flight hoodie jersey cardigan','cap knot visor','map')] if area in role)
        prop=ROUTES[int(k[-2:])]
    else:
        cut,hat,prop=next(((c,h,p) for pattern,c,h,p in STYLES if re.search(pattern,role)),('flight hoodie jersey vest cardigan sash','cap visor band beanie braid knot','cards bolt map kit glove'))
    return [r.choice(v.split()) for v in (cut,hat,prop)]+[r.choice('237d78 356ca0 c34d42 954e87 48678c 643c77 498258 cd7b3f 33445c b04961 937347 577995 94533a 4e5594'.split())]
