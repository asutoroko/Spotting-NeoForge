from pathlib import Path
import csv, wave
import pyopenjtalk
import numpy as np
import os

# HTS on Windows cannot open some non-ASCII absolute paths.
pyopenjtalk.DEFAULT_HTS_VOICE = os.fsencode(os.path.relpath(os.fsdecode(pyopenjtalk.DEFAULT_HTS_VOICE)))

base = Path(__file__).resolve().parent
out = base.parent / '.work' / 'wav'
out.mkdir(parents=True, exist_ok=True)
with (base / 'voices.tsv').open(encoding='utf8') as script:
    for line in csv.DictReader(script, delimiter='\t'):
        data, rate = pyopenjtalk.tts(line['ja'], speed=1.12)
        with wave.open(str(out / ('ja-' + line['id'] + '.wav')), 'wb') as dest:
            dest.setparams((1, 2, rate, 0, 'NONE', 'NONE'))
            dest.writeframes(np.clip(data, -32768, 32767).astype('<i2').tobytes())
