"""Build a captioned clip from one actual Minecraft client frame per game tick."""
from pathlib import Path
import subprocess
import struct

frames = sorted(Path("frames").glob("tempo*.png"))
width, height = struct.unpack(">II", frames[0].read_bytes()[16:24])
print(f"VIDEO {width}x{height}, {len(frames)} frames")
assert len(frames) == 229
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
step(0,94,"1×","Creeper em Sobrevivência","Dificuldade Normal   /   Sem armadura   /   10 corações")
step(94,124,"1×","O Creeper vai explodir","Observe a barra de vida.")
step(124,157,"1×","Restou um coração","A explosão tirou 9 corações. Agora aperte R.")
step(157,229,"1×","Retorno manual de 5 segundos","O jogador recuperou os 10 corações e voltou à posição anterior.")
step(229,293,"0,5×","Replay da explosão","A ampliação mostra a barra de vida do próprio jogo.")
step(293,359,"0,5×","Um coração antes do retorno","A volta foi ativada pela tecla R.")
step(359,425,"0,5×","Vida cheia de novo","A vida voltou de 2 para 20. A cratera continuou no mundo.")

def key(a,b):
    show(a,b,box(34,109,64,64,navy+"@0.94"),box(34,170,64,3,cyan),text(54,124,"R",32))
key(157,185)
key(359,395)
# Replay only the decisive moments, magnifying the actual hearts from the same frames.
graph = (
    "[0:v]scale=1280:720:flags=lanczos,setsar=1,split=2[full][later];"
    "[later]trim=start_frame=92:end_frame=190,setpts=2*(PTS-STARTPTS),fps=20,split=2[replay][hud];"
    "[hud]crop=248:48:378:597,scale=496:96:flags=neighbor,pad=502:102:3:3:color=0x56F3D9[zoom];"
    "[replay][zoom]overlay=x=746:y=109:shortest=1[detail];"
    "[full][detail]concat=n=2:v=1:a=0,fps=20," + ",".join(filters) + "[vid]"
)
subprocess.run(["ffmpeg","-v","error","-y","-framerate","20","-i","frames/tempo%04d.png",
                "-filter_complex",graph,"-map","[vid]","-an","-c:v","libx264","-crf","16","-preset","fast",
                "-pix_fmt","yuv420p","-movflags","+faststart","Tempo-Creeper.mp4"],check=True)
