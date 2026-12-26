"""Grava os sons em src/main/resources. Uso: python3 tools/sound/build.py (precisa de numpy e ffmpeg)."""
import json, os, subprocess
import sounds, synth
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.abspath(HERE + '/../../src/main/resources/assets/mechanica/sounds')
def save(name, x):
    os.makedirs(OUT, exist_ok=True); pcm = (x * 32767).astype('<i2').tobytes()
    subprocess.run(['ffmpeg', '-loglevel', 'error', '-y', '-f', 's16le', '-ar', str(synth.RATE), '-ac', '1', '-i', '-', '-map_metadata', '-1', '-fflags', '+bitexact', '-flags:a', '+bitexact', '-serial_offset', '7', '-c:a', 'libvorbis', '-q:a', '3', f'{OUT}/{name}.ogg'], input=pcm, check=True)
# ate onde se ouve (blocos): os mesmos valores de Noise e ModSounds
RANGES = {'engine_compact': 40, 'engine': 48, 'engine_heavy': 64, 'engine_electric': 32, 'propeller': 64, 'jet': 96, 'plasma': 64, 'rolling': 24, 'wake': 40, 'fuel_engine': 20, 'gears': 10, 'turbine': 24, 'electric': 14, 'pump': 14, 'crushing': 18,
          'cutting': 18, 'mixing': 16, 'belt': 10, 'engine_crank': 32, 'horn': 48, 'engine_start': 32, 'engine_stop': 32, 'halt': 32, 'core_on': 32, 'core_off': 32}
def index():
    out = {}
    for name in list(sounds.LOOPS) + list(sounds.ONCE):
        event = name.rstrip('2'); out.setdefault(event, {'subtitle': 'subtitles.mechanica.' + event, 'sounds': []})
        out[event]['sounds'].append({'name': 'mechanica:' + name, 'attenuation_distance': RANGES.get(event, 16)})
    with open(OUT + '/../sounds.json', 'w') as f: json.dump(out, f, indent=2); f.write('\n')
if __name__ == '__main__':
    for name in list(sounds.LOOPS) + list(sounds.ONCE): save(name, sounds.make(name))
    index()
