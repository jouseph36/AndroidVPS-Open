from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter
import sys

# One master icon for both platforms. Opaque square; the OS applies its mask.
N = 1024
im = Image.new("RGB", (N, N))
d = ImageDraw.Draw(im)
for y in range(N):
    t = y / (N - 1)
    d.line((0, y, N, y), fill=(int(12+10*t), int(29-15*t), int(54+20*t)))
im = im.convert("RGBA")

def glow(mask, color, blur, opacity=170):
    global im
    layer = Image.new("RGBA", (N,N), color)
    layer.putalpha(mask.filter(ImageFilter.GaussianBlur(blur)).point(lambda p: p*opacity//255))
    im = Image.alpha_composite(im, layer)

# Cloud silhouette and illuminated edge.
cloud = Image.new("L", (N,N))
c = ImageDraw.Draw(cloud)
c.ellipse((159, 336, 452, 640), fill=255)
c.ellipse((300, 164, 693, 565), fill=255)
c.ellipse((573, 325, 863, 635), fill=255)
c.rounded_rectangle((209, 420, 810, 687), radius=118, fill=255)
glow(cloud, (0, 144, 255), 36, 125)
outer = cloud.filter(ImageFilter.MaxFilter(19))
layer = Image.new("RGBA", (N,N), (66, 193, 255, 255))
layer.putalpha(outer)
im = Image.alpha_composite(im,layer)
layer = Image.new("RGBA", (N,N), (19, 47, 84, 255))
layer.putalpha(cloud)
im = Image.alpha_composite(im,layer)
d = ImageDraw.Draw(im)

# Android head: simple, recognisable at launcher sizes.
head = (63, 226, 146, 255)
d.line((406, 371, 369, 306), fill=head, width=21)
d.ellipse((359, 296, 379, 316), fill=head)
d.line((618, 371, 655, 306), fill=head, width=21)
d.ellipse((645, 296, 665, 316), fill=head)
d.pieslice((322, 342, 702, 722), 180, 360, fill=head)
d.rectangle((322, 525, 702, 538), fill=head)
d.ellipse((417, 440, 453, 476), fill=(12, 34, 42))
d.ellipse((571, 440, 607, 476), fill=(12, 34, 42))

# Three dark server trays with ports and illuminated status lights.
for i in range(3):
    y = 558 + i * 94
    d.rounded_rectangle((264, y+7, 760, y+91), radius=24, fill=(7, 15, 30))
    d.rounded_rectangle((263, y, 761, y+81), radius=22, fill=(28, 61, 103), outline=(89, 170, 237), width=5)
    d.rounded_rectangle((287, y+21, 412, y+60), radius=15, fill=(8, 21, 39))
    d.ellipse((664, y+23, 696, y+55), fill=(71, 226, 255))
    d.ellipse((715, y+23, 737, y+55), fill=(88, 237, 172))

# A small orbital swoosh makes remote connectivity part of the mark.
orbit = Image.new("RGBA", (N,N))
o = ImageDraw.Draw(orbit)
o.arc((105, 338, 920, 727), 22, 165, fill=(63, 213, 251, 255), width=19)
orbit = orbit.rotate(27, resample=Image.Resampling.BICUBIC)
im = Image.alpha_composite(im, orbit)
master = im.convert("RGB")
out = Path(sys.argv[1] if len(sys.argv)>1 else "brand")
out.mkdir(parents=True, exist_ok=True)
master.save(out/"AndroidVPS-logo.png", optimize=True)
for size, name in [(120,"AppIcon60x60@2x.png"), (180,"AppIcon60x60@3x.png")]:
    master.resize((size,size), Image.Resampling.LANCZOS).save(out/name, optimize=True)
for density, size in [("mdpi",48),("hdpi",72),("xhdpi",96),("xxhdpi",144),("xxxhdpi",192)]:
    target = out/"res"/("mipmap-"+density)
    target.mkdir(parents=True, exist_ok=True)
    master.resize((size,size), Image.Resampling.LANCZOS).save(target/"ic_launcher.png", optimize=True)
print("Generated shared RGB PNG icons for iOS and Android.")
