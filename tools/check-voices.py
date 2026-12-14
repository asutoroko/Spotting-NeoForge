"""Validate packaged voice paths and fully decode each clip using FFmpeg."""
from pathlib import Path
import concurrent.futures, csv, json, os, subprocess, sys, zipfile, array, math

base = Path(__file__).resolve().parent
with (base / 'voices.tsv').open(encoding='utf8') as script:
    names = {row['id'] for row in csv.DictReader(script, delimiter='\t')}
paths = {'voice/' + lang + '/' + name for name in names for lang in ['en','zh','ja']}
assert 'monster' in names and len(names) == 92
root = 'assets/spotting/'
if len(sys.argv) > 1:
    jar = zipfile.ZipFile(sys.argv[1])
    assert jar.testzip() is None
    read = lambda p: jar.read(root + p)
else:
    read = lambda p: (base.parent / 'common/src/main/resources' / root / p).read_bytes()
index = json.loads(read('sounds.json'))
assert set(index) == paths
def check(key):
    assert index[key]['sounds'][0]['name'] == 'spotting:' + key
    data = read('sounds/' + key + '.ogg')
    assert data[:4] == b'OggS' and b'\x01vorbis\x00\x00\x00\x00\x01' in data[:70], key
    result = subprocess.run([os.environ.get('FFMPEG','ffmpeg'), '-v', 'error', '-xerror',
                             '-i', 'pipe:0', '-f', 's16le', '-ar', '24000', 'pipe:1'],
                             input=data, capture_output=True, check=True)
    pcm = array.array('h', result.stdout)
    duration = len(pcm) / 24000
    assert 0.4 <= duration < 4, (key,duration)
    rms = math.sqrt(sum(v*v for v in pcm)/len(pcm))
    assert rms > 200, (key, rms)
    return duration
with concurrent.futures.ThreadPoolExecutor(5) as pool:
    times = list(pool.map(check, sorted(paths)))
print(f'PASS: {len(times)} mono Vorbis lines, {min(times):.2f}-{max(times):.2f} s, all decodable and audible.')
