from PIL import Image, ImageDraw, ImageFont
from pathlib import Path
W,H=1740,1280
im=Image.new('RGB',(W,H),'#080f1e');d=ImageDraw.Draw(im)
fontdir=Path('/usr/share/fonts/truetype/dejavu')
def F(n,b=False):return ImageFont.truetype(str(fontdir/('DejaVuSans-Bold.ttf' if b else 'DejaVuSans.ttf')),n)
def txt(x,y,s,n=23,c='#f0f4fc',bold=False):d.text((x,y),s,font=F(n,bold),fill=c)
def rounded(box,fill,outline=None,r=22,w=1):d.rounded_rectangle(box,r,fill,outline,width=w)
def wrap(x,y,s,maxw,n=23,c='#adbed5',bold=False,step=None):
  ft=F(n,bold);a='';lines=[]
  for word in s.split(' '):
    q=(a+' '+word).strip()
    if d.textlength(q,font=ft)>maxw and a:lines.append(a);a=word
    else:a=q
  if a:lines.append(a)
  for i,line in enumerate(lines):txt(x,y+i*(step or n+8),line,n,c,bold)
  return y+len(lines)*(step or n+8)
MINT='#69e5c1'; LAV='#aebbff'; MUT='#adbed5'; CARD='#17263b'; BORDER='#294159'; BG='#0b1323'; WHITE='#f1f5fc'
txt(60,35,'SIGNBRIDGE',45,MINT,True);txt(62,94,'INDIAN SIGN LANGUAGE  /  NATIVE ANDROID',19,LAV,True)
txt(1240,50,'DESIGN PREVIEW',25,WHITE,True);txt(1243,88,'Not a live camera result',17,MUT)
def phone(x,title,active):
  y=145; w=510; h=1080
  rounded((x,y,x+w,y+h),'#111c2e','#415470',38,3)
  rounded((x+9,y+9,x+w-9,y+h-9),BG,None,30)
  rounded((x+188,y+19,x+322,y+30),'#24334b',None,8)
  txt(x+30,y+38,'9:41',16,WHITE,True);txt(x+405,y+38,'● ▮▮',16,WHITE)
  txt(x+29,y+77,'SignBridge',34,WHITE,True);txt(x+323,y+86,'● ISL  ·  OFFLINE',14,MINT,True)
  yy=y+h-81
  d.rounded_rectangle((x+10,yy,x+w-10,y+h-10),20,CARD)
  for i,label in enumerate(['Translate','Teach','Phrases','History']):
    bx=x+21+i*119
    if label==active:rounded((bx,yy+13,bx+112,yy+58),MINT,None,12)
    txt(bx+8,yy+26,label,17,BG if label==active else MUT,True)
  return x+30,y+137,w-60
def section(x,y,w,title,h):
  rounded((x,y,x+w,y+h),CARD,BORDER,20,2);txt(x+18,y+15,title,22,WHITE,True);return x+18,y+56,w-36
def btn(x,y,w,s,primary=True):
  rounded((x,y,x+w,y+48),MINT if primary else CARD,None if primary else BORDER,13,2);ft=F(17,True);d.text((x+(w-d.textlength(s,font=ft))/2,y+14),s,font=ft,fill=BG if primary else WHITE)
def camera(x,y,w,h):
  rounded((x,y,x+w,y+h), '#0a1424', BORDER,14,2)
  # dashed framing corners, stylized two hands as trackable point diagram.
  for cx,cy,sx,sy in [(x+21,y+19,1,1),(x+w-21,y+19,-1,1),(x+21,y+h-20,1,-1),(x+w-21,y+h-20,-1,-1)]:
    d.line((cx,cy,cx+sx*32,cy),fill=MINT,width=3);d.line((cx,cy,cx,cy+sy*32),fill=MINT,width=3)
  center=x+w//2
  for offset,sgn in [(-68,-1),(68,1)]:
    wrist=(center+offset,y+h-48); palm=(center+offset,y+h-103)
    pts=[(palm[0]+sgn*42,palm[1]-40),(palm[0]+sgn*19,palm[1]-84),(palm[0],palm[1]-94),(palm[0]-sgn*19,palm[1]-75),(palm[0]-sgn*37,palm[1]-38)]
    d.line([wrist,palm],fill=LAV,width=5)
    for pt in pts:
      d.line([palm,pt],fill=LAV,width=3);d.ellipse((pt[0]-5,pt[1]-5,pt[0]+5,pt[1]+5),fill=MINT)
    d.ellipse((palm[0]-7,palm[1]-7,palm[0]+7,palm[1]+7),fill=MINT)
  txt(x+19,y+13,'CAMERA FRAME',15,MUT,True);txt(x+19,y+h-28,'Illustrative landmark overlay',14,MUT)
# screen 1
x,y,w=phone(56,'Translate','Translate');txt(x,y,'ISOLATED ISL RECOGNITION',15,MINT,True);txt(x,y+31,'Make your signs heard',28,WHITE,True)
wrap(x,y+68,'Capture a taught sign, review and speak your message.',w,18)
a,b,c=section(x,y+125,w,'Camera workspace',430);txt(a,b,'Camera off · awaiting permission',16,MUT);camera(a,b+28,c,230);btn(a,b+271,(c-8)//2,'Start camera');btn(a+(c+8)//2,b+271,(c-8)//2,'Flip camera',False);btn(a,b+331,c,'Recognize a sign')
a,b,c=section(x,y+569,w,'Recognition result',155);txt(a,b,'No sign captured yet',22,LAV,True);txt(a,b+37,'Review suggestions before speaking.',15,MUT)
a,b,c=section(x,y+738,w,'Message',130);txt(a,b,'Type or add confirmed signs',17,MUT);btn(a,b+32,c,'Speak message')
# screen 2
x,y,w=phone(615,'Teach','Teach');txt(x,y,'TRAIN ON YOUR DEVICE',15,MINT,True);txt(x,y+31,'Teach your ISL signs',29,WHITE,True);wrap(x,y+70,'Record 5 varied examples from a fluent signer. At least 3 are needed.',w,18)
a,b,c=section(x,y+136,w,'Sign label',151);rounded((a,b,a+c,b+46),BG,BORDER,10);txt(a+12,b+11,'e.g. Thank you',18,MUT);txt(a,b+58,'0 samples  ·  Learn a sign first',16,MINT)
a,b,c=section(x,y+301,w,'Capture a training example',381);camera(a,b,c,245);btn(a,b+259,c,'Record training example')
a,b,c=section(x,y+697,w,'My ISL library',160);wrap(a,b,'No trained signs yet. Capture examples to build your own library.',c,18);txt(a,b+75,'Local templates, not saved video.',15,MINT)
# screen 3
x,y,w=phone(1174,'Phrases','Phrases');txt(x,y,'QUICK COMMUNICATION',15,MINT,True);txt(x,y+31,'Say it your way',30,WHITE,True);wrap(x,y+72,'Ready-to-speak text shortcuts. English and Hindi voice options.',w,18)
a,b,c=section(x,y+136,w,'Speech language',132);btn(a,b,c,'English selected · Change')
for i,(label,tag) in enumerate([('Hello','Greeting'),('I need help','Assistance'),('I need water','Daily needs'),('Please write it down','Communication')]):
  top=y+284+i*135;a,b,c=section(x,top,w,label,123);txt(a,b-2,tag,15,LAV);btn(a,b+25,(c-8)//2,'Speak');btn(a+(c+8)//2,b+25,(c-8)//2,'Add to message',False)
txt(60,1251,'Design preview  •  ISL-first  •  Native Android  •  Offline hand tracking + personal training  •  No raw video storage',18,MUT)
im.save('docs/SignBridge-ISL-preview.png')
