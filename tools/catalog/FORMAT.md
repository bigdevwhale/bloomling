# Catalogue formats

All files are UTF-8 JSON. Russian is written as a native speaker would (short plain sentences, everyday words,
no calques from English), en dash «–» never em dash «—». Address the user as «ты», and NEVER use gendered past-tense
verbs or adjectives about the user («ты устал/устала» is forbidden → «день вымотал», «сил мало», «тебе было тяжело»).
Residents agree with their name's grammatical gender («Лопух пришёл», «Маковка пришла»).

## species_*.json – a list of species
```json
{
  "key": "burdock_napper",         // lowercase a-z and _ only, unique, ≤ 20 chars
  "ru": "Лопух-соня",          // name in the book
  "en": "Burdock Napper",
  "gift": "REST",                    // one of the 15 gift keys
  "rarity": 0,                       // 0 common, 1 uncommon, 2 rare, 3 legendary
  "season": "",                      // "" any, or SPRING / SUMMER / AUTUMN / WINTER
  "cond": "mood:SAD>=2 & shade:LAZY>=2",
  "treat": "mint",                   // favourite treat key (see below)
  "house": "hammock_tree",           // key of its house in houses.json
  "aboutRu": "Ленится с удовольствием и без капли вины. Учит тому же.",   // 1–2 sentences, book card
  "aboutEn": "...",
  "storyRu": "...",                  // 2–3 sentences told when trust reaches «родная душа»: a small personal story of the resident
  "storyEn": "...",
  "riddleRu": "Приходит после недель, когда хочется только лежать.",  // hint shown on the silhouette before meeting; describes the condition in a gentle, slightly mysterious way, never with numbers
  "riddleEn": "...",
  "desc": "a plump creature wrapped in one huge soft burdock leaf like a blanket, the face on its pale green rolled edge, a purple burr on top",   // ART prompt, 15–35 words, English
  "anatomy": "one rolled-leaf body, two short green stalk legs, two short green stalk arms, two small eyes, no tail, no ears."  // exact body parts
}
```

### Who the residents are: garden folk (Садовый народец)
NOT animals. Every other StillCraft/Lingvale app already uses real animals (fox, owl, raven, hedgehog, snail, capybara…)
and animal-based fantasy beasts, so Bloomling's residents are invented little beings whose WHOLE body is one garden plant
matter, painted with real botanical detail. Each gift is one family of matter (20 residents each):

| gift | family ru / en | matter |
|---|---|---|
| THOUGHT | Скорлупки / Shellkins | nut shells, cones and seed pods: walnut, hazelnut, pine and alder cones, hop cone, pea and bean pods, beechnut, sunflower seed head |
| THANKS | Ягодники / Berryfolk | berries and small fruits: rowan, currant, gooseberry, cranberry, cherry pair, cloudberry, rosehip, plum, crab apple |
| REST | Лопушки / Leaflings | big soft leaves wrapped like blankets: burdock, lamb's ear, hosta, cabbage, lettuce, rhubarb, mullein, water-lily pad |
| WORRY | Колючки / Pricklings | prickly outside, soft inside: chestnut husk, thistle, teasel, burr, sea holly, gooseberry thorn, cardoon |
| MEMORY | Сухоцветы / Keepsakes | dried and kept things: everlasting strawflower, honesty silver discs, dried hydrangea, statice, autumn leaves, pressed petals |
| BODY | Огородники / Veggielings | vegetables and roots: pumpkin, pea, turnip, beet, carrot, potato, cucumber, onion, garlic, kohlrabi, cauliflower |
| PEOPLE | Соцветики / Clusterlings | flowers that grow in many-headed clusters: clover, yarrow, elderflower, phlox, verbena, alyssum, forget-me-not, sweet william |
| COURAGE | Свечки / Spirelings | tall spike flowers that stand up to the sun: hollyhock, foxglove, delphinium, lupin, gladiolus, mullein spike, sunflower |
| DREAM | Маковки / Nightblooms | night and sleepy flowers: poppy, moonflower, evening primrose, night-scented stock, four o'clock, lavender, chamomile |
| STEAM | Перчинки / Peppercorns | hot, stinging, fiery plants: chili, bell pepper, nettle, horseradish, mustard, nasturtium, red-hot poker, ginger |
| QUIET | Колокольчики / Bellings | bell and nodding flowers: bellflower, harebell, lily of the valley, fritillary, fuchsia, bleeding heart, columbine, heather |
| PLAY | Летучки / Flutterseeds | winged and flying seeds and fluff: maple keys, ash keys, linden bract, clematis plumes, birch catkin, milkweed, willowherb fluff |
| MAKE | Прутики / Twiglings | twigs, reeds, straw, bark, wicker, birch bark, cattail, willow catkin, corn husk, hazel rod |
| WONDER | Фонарики / Lanterns | strange pods and globes: physalis lantern, nigella pod, allium globe, passionflower, artichoke, blue globe thistle, honeywort |
| KIND | Лепестки / Petalfolk | soft many-petalled flowers: rose, peony, camellia, sweet pea, ranunculus, cosmos, pansy, carnation, anemone, tulip |

FORBIDDEN motifs (already used by another app): acorn, mushroom / toadstool, dandelion, moss cushion, radish, snowdrop,
fern, mandrake, a sprout or seedling with a face, a water drop, lotus, cherry blossom, ivy, poplar fluff, duckweed, pebble.
Also no fur, no animal ears, snouts, beaks, paws, tails or wings – the folk are not animal-shaped.

### Art rules for desc
- desc says what the body is made of, its colours and shape, and WHERE the face is: the face is painted directly on the
  plant matter (a berry, the inside of a husk, the throat of a bell) – never a human-skin doll face under a flower hat.
- Two small dark eyes; at most a tiny calm mouth. No clothes; at most ONE tiny extra detail (a dew bead, a ladybird spot, a curl of tendril).
- Every resident must look clearly different from every other one: vary the plant, the silhouette, the colours.
  Two residents of the same plant must differ strongly (a green unripe and a red ripe gooseberry, a frosted and a summer rosehip).
- Winter residents are made of matter that lasts in winter (rosehips, cones, dried heads, frost-rimmed leaves, holly berries…).
- Muted, natural colours (no neon). No text.
- anatomy: the exact body parts, e.g. «one round berry-cluster body, two short twig legs, two short twig arms, two small eyes,
  no tail, no ears.» Always exactly two arms and two legs (stems, twigs, roots, tendrils, stalks).

### Conditions (cond) – evaluated on the LAST 7 DAYS
Clauses joined by « & » (all must hold). Counts are numbers of DAYS (a day counts once even with several marks).
- `mood:SAD>=3` – days where any mark had that mood. Moods: JOY CALM LOVE SPARK SAD ANXIOUS ANGRY APATHY
- `shade:LAZY>=2` – days with that shade. Shades: LAZY TENDER DREAMY PLAYFUL INSPIRED TIRED LONELY GRATEFUL PROUD LOST PRICKLY THOUGHTFUL
- `tag:PEOPLE>=3` – days with that tag. Tags: SLEPT PEOPLE WORK MOVE OUTSIDE CREATE HOME UNWELL
- `energy<=2` / `energy>=4` – the average energy of the week's marks
- `arc:SAD>JOY` – a day with the first mood, and LATER in the week a day with the second (things changed)
- `notes>=3` – days with a diary line; `photos>=2` – days with a photo
- `moods>=4` – number of distinct moods in the week; `shades>=6` – distinct shades
- `same>=5` – the most frequent mood covers at least that many days
- `days>=7` – days with any mark; `twice>=3` – days with two or more marks
Keep conditions attainable for a real person. Rarity guide:
- common (0, ~60%): 1–2 clauses, low counts (2–3) – met within the first months
- uncommon (1, ~25%): 2 clauses or an arc
- rare (2, ~10%): 2–3 clauses, or a season, or notes/photos/days>=7
- legendary (3, ~5%): unusual but honest patterns (moods>=5, days>=7 & notes>=7, arc + season…)
Conditions must fit the gift (a REST resident comes on lazy/tired/sad weeks, a THANKS resident on joyful/grateful weeks).

### Treat keys (12)
honey мёд, berries ягоды, nuts орехи, mint мятный чай, apple яблоко, cookie печенье, seeds семечки, carrot морковка,
mushroom грибочек, pear груша, bun булочка с маком, clover клевер

## houses.json – 100 little houses
```json
{ "key": "hammock_tree", "ru": "Гамак между берёз", "en": "Hammock in the Birches", "gift": "REST",
  "desc": "two thin birch trunks with a striped cloth hammock between them and a small pillow" }
```
desc = ART prompt in English, 10–25 words: a small charming dwelling or nook for a little animal (burrow door in a hill,
hollow in a stump, a teacup cottage, a reed hut on stilts, a lantern tower, a mossy log…). Objects only: NO animals,
NO faces, NO text. Each house different. ~6–7 houses per gift, fitting the gift.

## gifts.json – texts per gift
```json
{
  "key": "REST", "ru": "Отдых", "en": "Rest",
  "lineRu": "Разрешает отдыхать без вины.", "lineEn": "...",                    // one line for the book
  "questions": [ {"ru": "Что сегодня можно было не делать?", "en": "..."} ],    // 30 questions of the day
  "help": [ {"ru": "Полежи десять минут, ничего не делая. Я посторожу.", "en": "..."} ],   // 8 tiny actions for a hard day, said by the companion
  "react": {                                                                    // what the companion says after a mark, 3 per mood
     "JOY": [ {"ru": "...", "en": "..."} ], "CALM": [...], "LOVE": [...], "SPARK": [...], "SAD": [...], "ANXIOUS": [...], "ANGRY": [...], "APATHY": [...]
  },
  "letter": [ {"ru": "Смотри, что у меня есть. Это было {date}.", "en": "Look what I kept. It was {date}."} ]  // 3 intros for a letter from a good day; {date} is replaced
}
```
Questions: warm, simple, answerable in one line, not therapy-speak. Help actions: concrete, under 5 minutes, gentle.
Reactions: short (≤ 90 chars), in the companion's voice, never judging the mood; a sad mark is met with warmth, not cheering up.
Companions speak in first person; avoid gendered past tense for the speaker («я сберёг» is not OK → «вот что у меня есть»,
«я принёс» → «вот, держи»). 
