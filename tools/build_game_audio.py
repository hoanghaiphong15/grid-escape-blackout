"""Generate original short electronic WAV cues using only the Python standard library."""
import math,struct,wave
from pathlib import Path
dest=Path(__file__).resolve().parents[1]/'resources/audio';dest.mkdir(exist_ok=True)
for name,notes in {'core':[660,880,1100],'hack':[330,440,660,880],'alert':[700,550,700],'hit':[180,130,90],'win':[440,550,660,880,1100],
                   'warning':[415,523],'unlock':[330,494,659,831,988,1318],'busy':[147,110],
                   'lure':[1047,784,1047,523],'lockdown':[293,440,587,440,293,440,587,440,293,220]}.items():
    samples=[];rate=22050;duration=.075 if name!='hit' else .09
    for frequency in notes:
        count=int(rate*duration)
        for i in range(count):
            envelope=min(1,i/(rate*.006))*(1-i/count)**1.8
            amplitude=(math.sin(2*math.pi*frequency*i/rate)+.16*math.sin(4*math.pi*frequency*i/rate))*.19*envelope
            samples.append(struct.pack('<h',int(amplitude*32767)))
    with wave.open(str(dest/(name+'.wav')),'wb')as f:f.setnchannels(1);f.setsampwidth(2);f.setframerate(rate);f.writeframes(b''.join(samples))
print('Generated 10 original PCM WAV cues:',dest)
