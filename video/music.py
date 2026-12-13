"""Original synthesized backing track, rendered separately from the game."""
import numpy as np
import wave

def score(scene, frames, jumps):
    rate = 44100
    length = frames/20
    stereo = np.zeros((int(rate*length),2))
    tau = 2*np.pi
    def place(start, signal, pan):
        a = int(start*rate)
        b = min(len(stereo), a+len(signal))
        if b>a:
            stereo[a:b,0] += signal[:b-a]*np.sqrt(1-pan)
            stereo[a:b,1] += signal[:b-a]*np.sqrt(pan)
    def note(start, pitch, volume, decay, pan=.5, attack=.012):
        f = 440*2**((pitch-69)/12)
        t = np.arange(int(rate*decay*5))/rate
        phase = tau*f*t
        body = (np.sin(phase)+.27*np.sin(2.002*phase)*np.exp(-5*t)+.13*np.sin(3*phase))
        env = (1-np.exp(-t/attack))*np.exp(-t/decay)
        tone = volume*body*env
        place(start,tone,pan)
        place(start+.31,tone*.17,1-pan)
        place(start+.63,tone*.08,pan)
    chords = {
        "resgate":[(38,57,62,65,69),(34,53,60,62,65),(41,57,60,65,69),(36,55,60,64,67)],
        "queda":[(33,52,57,60,64),(41,53,57,60,64),(36,55,60,64,67),(31,55,59,62,69)],
        "ponto":[(38,54,57,62,66),(33,52,57,61,64),(35,54,59,62,66),(31,55,59,62,69)]
    }[scene]
    beat = dict(resgate=.48,queda=.43,ponto=.54)[scene]
    for i in range(int(length/(beat*4))+1):
        start = i*beat*4
        chord = chords[i%4]
        note(start,chord[0],.13,1,.5,.065)
        for j,pitch in enumerate(chord[1:]):
            note(start+.03*j,pitch,.046,1.15,.26+.16*j,.19)
        for j,k in enumerate([1,3,2,4,3,2,4,3]):
            if j in (1,5,7) and scene=="ponto": continue
            note(start+j*beat/2,chord[k]+12,.059 if j%2==0 else .033,.23,.34+.32*(j%2))
    # Reverse swell resolving into a three-note figure at each time jump.
    for frame in jumps:
        t=np.arange(int(.69*rate))/rate
        sweep=np.sin(tau*(110*t+320*t*t))*np.sin(np.pi*t/.69)**2
        place(frame/20-.58,.094*sweep,.5)
        for j,pitch in enumerate([74,81,86]):
            note(frame/20+.072*j,pitch,.086,.41,.3+.2*j)
    fade=int(.8*rate)
    stereo[-fade:]*=np.linspace(1,0,fade)[:,None]
    stereo[:1000]*=np.linspace(0,1,1000)[:,None]
    stereo *= .55/max(.35,np.max(np.abs(stereo)))
    with wave.open(scene+".wav","wb") as w:
        w.setparams((2,2,rate,0,"NONE","not compressed"))
        w.writeframes(np.int16(stereo*32767).tobytes())
