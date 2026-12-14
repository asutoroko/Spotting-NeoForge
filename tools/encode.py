"""Generate mono, positional Ogg/Vorbis lines and the matching sound index."""
import concurrent.futures, csv, json, os, subprocess
from pathlib import Path

base = Path(__file__).resolve().parent
assets = base.parent / "common/src/main/resources/assets/spotting"
ffmpeg = os.environ.get('FFMPEG', 'ffmpeg')
with (base / 'voices.tsv').open(encoding='utf8') as script:
    names = [line['id'] for line in csv.DictReader(script, delimiter='\t')]
entries = [(lang, name) for lang in ('zh','en','ja') for name in names]

def encode(item):
    lang, name = item
    src = base.parent / '.work/wav' / f'{lang}-{name}.wav'
    key = f'voice/{lang}/{name}'
    dest = assets / 'sounds' / (key + '.ogg')
    dest.parent.mkdir(exist_ok=True, parents=True)
    effects = ('silenceremove=start_periods=1:start_duration=0.012:start_threshold=-49dB:start_silence=0.04,'
               'areverse,silenceremove=start_periods=1:start_duration=0.012:start_threshold=-49dB:start_silence=0.08,'
               'areverse,highpass=f=220,lowpass=f=5600,tremolo=f=44:d=0.22,'
               'acompressor=threshold=0.12:ratio=2:attack=4:release=80,'
               'loudnorm=I=-17:TP=-2:LRA=6')
    subprocess.run([ffmpeg, '-nostdin', '-v', 'error', '-y', '-i', src, '-af', effects,
                    '-ar', '24000', '-ac', '1', '-c:a', 'libvorbis', '-q:a', '3', dest], check=True)
    return key, {'sounds': [{'name': 'spotting:' + key, 'attenuation_distance': 48}]}

with concurrent.futures.ThreadPoolExecutor(5) as pool:
    events = dict(pool.map(encode, entries))
(assets / 'sounds.json').write_text(json.dumps(events, indent=2)+'\n', encoding='utf8')
print(f'Encoded {len(events)} sounds.')
