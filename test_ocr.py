import os, glob, fitz, pytesseract
from PIL import Image

pdf_path = os.path.abspath(glob.glob('public/assets/aistudio/*.pdf')[0])
doc = fitz.open(pdf_path)
page = doc[1] # Page 2

zoom = 200 / 72
mat = fitz.Matrix(zoom, zoom)
pix = page.get_pixmap(matrix=mat)
img = Image.frombytes("RGB", [pix.width, pix.height], pix.samples)

print("Page image size:", img.size)

# Let's inspect 4x6 grid estimation
width, height = img.size
# Assuming margins and gaps
# Let's sample card (r=0, c=0)
# A typical layout has margins around the grid
# Let's crop a card and OCR it
card_w = width // 4
card_h = height // 6

for r in range(2):
    for c in range(4):
        x0 = int(c * card_w + 20)
        y0 = int(r * card_h + 20)
        x1 = int((c + 1) * card_w - 20)
        y1 = int((r + 1) * card_h - 20)
        card_img = img.crop((x0, y0, x1, y1))
        text = pytesseract.image_to_string(card_img, lang='eng+ara')
        print(f"--- Card (r={r}, c={c}) ---")
        print(text.strip()[:200])
