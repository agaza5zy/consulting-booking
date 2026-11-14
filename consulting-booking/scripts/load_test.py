"""Read-only smoke load. Set LOAD_TOKEN in the environment, never in arguments or source."""
import os, time, json, statistics, threading
from concurrent.futures import ThreadPoolExecutor
from urllib.request import Request, urlopen
from urllib.error import HTTPError
base = os.getenv('LOAD_BASE_URL','http://127.0.0.1:18080')
token = os.environ['LOAD_TOKEN']
count = int(os.getenv('LOAD_USERS','500'))
barrier = threading.Barrier(count)
def request(index):
    barrier.wait(timeout=30)
    start=time.perf_counter()
    try:
        req=Request(base+'/api/appointments?page=0&size=10',headers={'Authorization':'Bearer '+token})
        with urlopen(req,timeout=60) as response: response.read(); status=response.status
    except HTTPError as error: status=error.code
    except Exception: status=0
    return (status,(time.perf_counter()-start)*1000)
with ThreadPoolExecutor(max_workers=count) as pool: results=list(pool.map(request,range(count)))
times=sorted(t for _,t in results)
report={'requests':count,'success':sum(s==200 for s,_ in results),'statuses':{str(s):sum(x==s for x,_ in results) for s in set(s for s,_ in results)},'latency_ms':{'p50':round(statistics.median(times),1),'p95':round(times[min(count-1,int(count*.95))],1),'max':round(max(times),1)}}
print(json.dumps(report,ensure_ascii=False,indent=2))
if report['success']!=count: raise SystemExit(1)
