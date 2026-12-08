import json,re,sys
t=json.load(open(sys.argv[1]))['parse']['wikitext']['*']
t=re.sub(r'<ref[^>]*/>','',t); t=re.sub(r'<ref.*?</ref>','',t,flags=re.S)
rows=t.split('\n|-\n')[1:]
out=[]
for r in rows:
    cells=[c.strip() for c in re.split(r'\n\| ?',('\n'+r).strip('\n|}').rstrip())][1:] if False else None
    lines=[l for l in r.split('\n') if l.startswith('|') and not l.startswith('|}')]
    cells=[l[1:].strip() for l in lines]
    if len(cells)<6: continue
    name=re.sub(r'\[\[(?:[^|\]]*\|)?([^\]]*)\]\]',r'\1',cells[1])
    rar=re.search(r'\{\{(\w+)',cells[2]).group(1).upper()
    def items(c):
        res=[]
        for m in re.finditer(r'\{\{Item\|([^}|]+)((?:\|[^}]*)?)\}\}',c,re.I):
            a=re.search(r'amount=([\d,.-]+)',m.group(2))
            res.append({'name':m.group(1).strip(),'amount':a.group(1) if a else '1'})
        return res
    bonus=cells[5]
    out.append({'npc':name,'rarity':rar,'wanted':items(cells[4]),'bonus':items(bonus),'bonusRaw':bonus if '{{bc}}' not in bonus else ''})
json.dump(out,open(sys.argv[2],'w'),indent=1)
print(len(out)); [print(o['npc'],o['bonus'],o['bonusRaw'][:120]) for o in out if o['bonusRaw']]
