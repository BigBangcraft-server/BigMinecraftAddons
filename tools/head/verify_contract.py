"""Static contract check. Arguments are the Skills and Essentials worktree roots."""
from pathlib import Path
import json
import re
import sys

skills, essentials = map(Path, sys.argv[1:])
classic = (skills/'common/src/main/java/com/bigbangcraft/bigbangskills/common/skill/DefaultSkills.java').read_text()
pokemon = (skills/'fabric/src/main/java/com/bigbangcraft/bigbangskills/fabric/pokemon/PokemonSkill.java').read_text()
api = (essentials/'common/src/main/java/com/pedrodalben/bigbangessentials/economy/gems/shop/HeadSkillXp.java').read_text()
classic_ids = set(re.findall(r'"([a-z]+)"', classic.split('new String[]{')[1].split('}')[0]))
pokemon_ids = set(re.findall(r'^    [A-Z]+\("([a-z]+)"', pokemon, re.M))
assert len(classic_ids) == 19 and len(pokemon_ids) == 4
expected = dict(re.findall(r'Map.entry\("(head_[a-z]+)", "([a-z]+)"\)', api))
assert len(expected) == 23 and set(expected.values()) == classic_ids | pokemon_ids
assert 'PRICE_GEMS = 15L' in api
offers = json.loads(Path('docs/head/offers.json').read_text())
catalog = json.loads(Path('src/client/resources/assets/bigminecraftaddons/head/catalog.json').read_text())
assert {item['id']: item['skill'] for item in catalog['items']} == expected
assert len(offers) == 23 and {o['id']:o['skill'] for o in offers} == expected
for o in offers:
    assert o['price'] == 15 and o['permanent'] and not o['salesEnabled']
    assert o['proposedPercent'] == 10
    assert o['xpTarget'] == ('practice' if o['derived'] else 'skill')
    assert o['derived'] == (o['skill'] in ('salvage','smelting'))
print('OK: Skills 19+4, Essentials and Addons agree, 23 permanent offers, sales off')
