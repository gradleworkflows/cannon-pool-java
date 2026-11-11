"""Appends animator_pro.js to the bench pages (idempotent): python3 inject_pro.py"""
import re
js=open('animator_pro.js').read()
for f in ('rig_template.html','rig_bench.html'):
    s=open(f).read()
    s=re.sub(r'\n// ======== ANIMATOR PRO.*?\}\)\(\);\n(?=</script>)','\n',s,flags=re.S)
    i=s.rindex('</script>'); s=s[:i]+js+s[i:]
    open(f,'w').write(s); print(f,len(s)//1024,'KB')
