import json,re,sys
rows=json.load(open(sys.argv[1]))
def clean(s):
    s=re.sub(r'<!--.*?-->','',s,flags=re.S)
    s=re.sub(r'\{\{CS[BS]?\|[^}]*\}\}|\{\{CSB[^}]*\}\}|<div>.*?</div>','',s,flags=re.S)
    s=re.sub(r'rowspan="\d+" \|','',s)
    s=re.sub(r'\{\{Chance\|([^|}]+)[^}]*\}\}',r'(\1)',s)
    s=re.sub(r'\{\{Skill XP\|([^}]*)\}\}',r'\1 XP',s)
    s=re.sub(r'\{\{(Copper|Pelts|Sowdust|Bits)\|?([^}]*)\}\}',lambda m:(m.group(2)+' ' if m.group(2) else '')+m.group(1),s)
    s=re.sub(r'\{\{(Mithril Powder|Gemstone Powder|Sowdust)\}\}',r'\1',s)
    s=re.sub(r'\{\{RD\|([^}]*)\}\}',r'\1',s)
    s=re.sub(r'\{\{Ench\|([^|}]*)[^}]*\}\}',r'\1 book',s)
    s=re.sub(r'\{\{PotN\|([^}]*)\}\}',r'\1',s)
    s=re.sub(r'\{\{Item\|([^}|]+)(\|[^}]*)?\}\}',r'\1',s)
    s=re.sub(r'\{\{\w+\|([^}|]*)[^}]*\}\}',r'\1',s)
    s=re.sub(r'\{\{[^}]*\}\}','',s)
    s=re.sub(r'\[\[(?:[^|\]]*\|)?([^\]]*)\]\]',r'\1',s)
    s=re.sub(r'<br\s*/?>|<hr\s*/?>','; ',s)
    s=re.sub(r'<[^>]+>','',s)
    return re.sub(r'\s+',' ',s).strip(' ;')
out=[]
for r in rows:
    if not r['bonusRaw']: continue
    out.append({'npc':r['npc'].strip(),'rarity':r['rarity'],'bonus':[{'name':b['name'],'amount':b['amount']} for b in r['bonus']],'note':clean(r['bonusRaw'])})
json.dump(out,open(sys.argv[2],'w'),indent=1,ensure_ascii=False)
for o in out: print(o['npc'],'|',o['note'][:110])
