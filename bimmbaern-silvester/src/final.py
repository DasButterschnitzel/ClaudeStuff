import sys; from PIL import Image, ImageFilter; from post import finish
k,f=sys.argv[1:]; W,H=(1080,1350) if f=='4x5' else (1080,1920); kw={'bloom':.38,'thr':.93,'vig':.10} if k=='n' else {}
im=finish(f'fin/{k}1_{f}.png',None,**kw).resize((W,H),Image.LANCZOS).filter(ImageFilter.UnsharpMask(.8,45,2)); im.save(f"fin/{'Silvester' if k=='r' else 'Neujahr'}_{f}.png",optimize=True)
