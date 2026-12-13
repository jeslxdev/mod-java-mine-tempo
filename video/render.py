"""Build a captioned clip from one actual Minecraft client frame per game tick."""
from pathlib import Path
import subprocess
import struct

frames = sorted(Path("frames").glob("tempo*.png"))
width, height = struct.unpack(">II", frames[0].read_bytes()[16:24])
print(f"VIDEO {width}x{height}, {len(frames)} frames")
assert len(frames) == 380
title_font = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
body_font = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
filters = []
def box(x,y,w,h,col):
    return f"drawbox=x={x}:y={y}:w={w}:h={h}:color={col}:t=fill"
def text(x,y,label,size=26,col="white",font=title_font):
    return f"drawtext=fontfile={font}:text='{label}':fontcolor={col}:fontsize={size}:x={x}:y={y}"
def show(start,stop,*items):
    for item in items:
        filters.append(item+f":enable='between(n,{start},{stop-1})'")
cyan="0x56F3D9"
navy="0x07151F"
filters += [box(0,0,1280,85,navy+"@0.91"),text(34,17,"TEMPO",30,cyan),text(36,53,"FABRIC   /   1.21.11",14,"0xC1D3DF"),box(226,17,2,49,"0x405562")]
def step(a,b,no,label,hint):
    show(a,b,text(254,14,label,26),text(255,49,hint,19,"0xDFE9ED",body_font),text(1120,31,no,19,cyan))
step(0,44,"01 / 04","Marque um ponto","Agache e pressione V em um lugar seguro.")
step(44,94,"02 / 04","Caminhe até a casa","Sobrevivência   /   Dificuldade Normal   /   Sem armadura")
step(94,124,"02 / 04","Um Creeper no caminho","Observe o chão e a barra de vida.")
step(124,157,"02 / 04","Restou um coração","O Creeper abriu uma cratera na trilha.")
step(157,229,"02 / 04","Volte 5 segundos","A tecla R recupera os corações e reconstrói a trilha.")
step(229,270,"03 / 04","Caminho restaurado","A cratera desapareceu. Podemos seguir pela trilha.")
step(270,309,"03 / 04","Retorne ao ponto","Pressione V para voltar ao local marcado no início.")
step(309,380,"04 / 04","Recarga de 5 minutos","Outra tentativa com V mostra o tempo restante.")
def key(a,b,label,w):
    show(a,b,box(34,109,w,58,navy+"@0.94"),box(34,165,w,3,cyan),text(49,122,label,28))
key(11,42,"SHIFT + V",186)
key(157,190,"R",54)
key(270,300,"V",54)
key(335,372,"V",54)
graph = "scale=1280:720:flags=lanczos,setsar=1," + ",".join(filters)
subprocess.run(["ffmpeg","-v","error","-y","-framerate","20","-i","frames/tempo%04d.png",
                "-vf",graph,"-an","-c:v","libx264","-crf","16","-preset","fast",
                "-pix_fmt","yuv420p","-movflags","+faststart","Tempo-Ambiente.mp4"],check=True)
