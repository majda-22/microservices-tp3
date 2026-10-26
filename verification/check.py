"""Vérification réelle du producteur, du consumer et des fenêtres Kafka Streams."""
from httpcheck import *
import uuid
ROOT=Path(__file__).resolve().parent
base='http://localhost:8383'
s,snapshot=wait_json(base+'/api/analytics',lambda s,b:s==200 and b.get('ready') is True,timeout=180);check('Kafka window store is queryable',True)
unique='CHECK-'+uuid.uuid4().hex[:8]
s,b=request(base+'/api/events','POST',{'name':unique,'user':'Majda','duration':250});check('REST producer accepts event',s==202 and b['topic']=='T2',b)
s,b=wait_json(base+'/api/consumed',lambda s,b:s==200 and any(e['name']==unique for e in b['recent']));check('Functional consumer receives REST event',True)
name='WINDOW-'+uuid.uuid4().hex[:8]
for i in range(3):
 s,b=request(base+'/api/events?analytics=true','POST',{'name':name,'user':'Majda','duration':200+i});check(f'Analytics event {i+1} accepted',s==202)
s,b=wait_json(base+'/api/analytics',lambda s,b:s==200 and sum(r['count'] for r in b['rows'] if r['page']==name)==3)
check('Windowed state counts three published events',True,[r for r in b['rows'] if r['page']==name])
filtered='FILTER-'+uuid.uuid4().hex[:8]
s,b=request(base+'/api/events?analytics=true','POST',{'name':filtered,'user':'Majda','duration':50});check('Short event accepted at ingress',s==202)
time.sleep(2)
s,b=request(base+'/api/analytics');check('Duration filter excludes visits under 100ms',not any(r['page']==filtered for r in b['rows']))
check('Supplier produces P1 or P2 automatically',any(r['page'] in ['P1','P2'] for r in b['rows']))
s,b=request(base+'/api/events','POST',{'name':'','user':'Majda','duration':-1});check('Invalid producer payload rejected',s==400)
with urllib.request.urlopen(base+'/analytics',timeout=15) as stream:
 for line in stream:
  if line.startswith(b'data:'):
   event=json.loads(line.decode()[5:].strip());check('SSE delivers actual queryable state',event['ready'] is True and isinstance(event['rows'],list));break
 else:raise AssertionError('No SSE snapshot')
s,doc=request(base+'/v3/api-docs');check('OpenAPI documents producer and analytics',s==200 and '/api/events' in doc['paths'])
s,ui=wait_json('http://localhost:9083',lambda s,b:s==200,timeout=120);check('Kafka browser console responds',True)
save(ROOT/'results.json')
