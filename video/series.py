"""Render the original client captures at 20 ticks/s. Replays repeat frames without interpolation."""
from pathlib import Path
import os
import subprocess
import sys
from music import score

scene=sys.argv[1]
title_font = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
body_font = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
source = sorted(Path(scene).glob("tempo*.png"))
frames=list(source)
filters = ["scale=1280:720:flags=lanczos","setsar=1"]
navy="0x081521"
white="0xFFFFFF"
def box(x,y,w,h,col):
    return f"drawbox=x={x}:y={y}:w={w}:h={h}:color={col}:t=fill"
def text(x,y,label,size,col=white,font=title_font):
    return f"drawtext=fontfile={font}:text='{label}':fontcolor={col}:fontsize={size}:x={x}:y={y}"
def show(a,b,*items):
    for item in items:
        filters.append(item+f":enable='between(n,{a},{b-1})'")
def header(index,accent):
    global color
    color=accent
    filters.extend([box(0,0,1280,91,navy),box(0,0,7,91,color),
        text(32,15,"TEMPO",31,color),text(33,55,"1.1.0   /   FABRIC",15,"0xCEDDE6"),
        box(195,18,2,54,"0x385061"),text(1155,21,index,27,color),text(1156,55,"1.21.11",15,"0xCEDDE6")])
def step(a,b,title,hint):
    show(a,b,text(222,14,title,28),text(222,53,hint,20,"0xE2ECF4",body_font))
def key(a,b,label,w):
    show(a,b,box(31,114,w,57,navy+"@0.94"),box(31,168,w,3,color),text(48,128,label,25,color))
def replay(start,stop,rate):
    n=len(frames)
    frames.extend(f for f in source[start:stop] for _ in range(rate))
    key(n,len(frames),"REPLAY   /   1"+chr(47)+str(rate)+"×",248)

if scene=="resgate":
    assert len(source)==210, len(source)
    name="Tempo-01-Resgate"
    header("01 / 03","0x67F5C4")
    step(0,60,"Resgate automático","Sobrevivência   /   Normal   /   Sem armadura")
    step(60,125,"O Creeper está perto demais","O jogador está a 1,65 blocos do Creeper. O resgate dispensa a tecla R.")
    step(125,210,"O mod evitou a morte","O jogador voltou 5 segundos e a trilha ficou intacta.")
    replay(106,151,3)
    step(210,267,"O instante da explosão","O dano seria fatal. O servidor procura um lugar seguro.")
    step(267,345,"De volta à trilha","A mensagem na tela confirma o resgate automático.")
    jumps=[125,267]
elif scene=="queda":
    assert len(source)==245, len(source)
    name="Tempo-02-Queda"
    header("02 / 03","0x83D9FF")
    step(0,80,"Uma ponte a 56 blocos do chão","O histórico começa antes de o jogador sair do ponto de partida.")
    step(80,164,"A ponte termina aqui","Durante a queda, segure Shift e pressione R.")
    step(164,245,"De volta ao início da ponte","O retorno de 10 segundos interrompeu a queda.")
    key(164,202,"SHIFT + R",185)
    replay(143,189,2)
    step(245,287,"Queda livre","Observe a distância até o chão.")
    step(287,337,"Retorno manual","Shift + R recupera a posição de 10 segundos atrás.")
    jumps=[164,287]
elif scene=="ponto":
    assert len(source)==315, len(source)
    name="Tempo-03-Ponto"
    header("03 / 03","0xFFD285")
    step(0,66,"Marque um ponto na plataforma","Agache e aperte V. O local fica salvo neste mundo.")
    key(27,63,"SHIFT + V",184)
    step(66,137,"Um mergulho de 23 blocos","O ponto continua marcado no alto da plataforma.")
    step(137,185,"Subindo à superfície","Aperte V para retornar ao ponto marcado.")
    step(185,260,"De volta ao alto","O retorno inicia uma recarga de 5 minutos.")
    key(185,225,"V",56)
    step(260,315,"E se apertar V de novo?","Acima dos corações, o jogo mostra quanto tempo falta.")
    key(260,295,"V",56)
    jumps=[27,185]
else:
    raise ValueError(scene)
out=Path(scene+"-seq")
out.mkdir(exist_ok=True)
for i,src in enumerate(frames):
    dest=out/f"{i:04d}.png"
    if not dest.exists(): os.link(src,dest)
score(scene,len(frames),jumps)
print("FILM",name,len(frames),len(frames)/20)
subprocess.run(["ffmpeg","-v","error","-y","-framerate","20","-i",str(out/"%04d.png"),
                "-i",scene+".wav","-vf",",".join(filters),"-c:v","libx264","-crf","16","-preset","fast",
                "-pix_fmt","yuv420p","-c:a","aac","-b:a","192k","-movflags","+faststart",name+".mp4"],check=True)
