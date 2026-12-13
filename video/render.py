"""Build a captioned clip from one actual Minecraft client frame per game tick."""
from pathlib import Path
import subprocess
import struct

frames = sorted(Path("frames").glob("tempo*.png"))
width, height = struct.unpack(">II", frames[0].read_bytes()[16:24])
print(f"VIDEO {width}x{height}, {len(frames)} frames")
assert len(frames) == 573
title_font = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
body_font = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
filters = ["scale=1280:720:force_original_aspect_ratio=decrease:flags=lanczos",
           "pad=1280:720:(ow-iw)/2:(oh-ih)/2:color=0x0A141E","setsar=1"]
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
    show(a,b,text(254,14,label,26),text(255,49,hint,19,"0xDFE9ED",body_font),text(1145,29,no+" / 03",23,cyan))
step(0,111,"01","Voltar 5 segundos","Primeiro, fique em terra firme por 5 s. Use R ou digite /voltar.")
step(111,161,"01","De volta ao início","O jogador voltou 16 blocos, até o arco azul.")
step(161,292,"02","Voltar 10 segundos","Após gravar 10 s de histórico, segure a tecla de agachar e aperte R.")
step(292,342,"02","Retorno de 10 segundos","O jogador voltou 23 blocos. No chat, digite /voltar 10.")
step(342,524,"03","Teste de queda fatal","O resgate automático procura chão seguro de 5 a 10 s atrás.")
step(524,573,"03","Resgate automático","De volta à ponte com a vida cheia. Consulte /voltar status antes de arriscar.")
def key(a,b,label,x,w):
    show(a,b,box(x,109,w,56,navy+"@0.9"),box(x,163,w,3,cyan),text(x+14,123,label,27))
key(30,105,"W",34,59)
key(111,130,"R",34,50)
key(177,286,"W",34,59)
key(286,316,"SHIFT",34,120)
key(292,316,"+ R",161,79)
key(354,498,"W",34,59)
subprocess.run(["ffmpeg","-v","error","-y","-framerate","20","-i","frames/tempo%04d.png",
                "-vf",",".join(filters),"-an","-c:v","libx264","-crf","17","-preset","fast",
                "-pix_fmt","yuv420p","-movflags","+faststart","Tempo-demo.mp4"],check=True)
