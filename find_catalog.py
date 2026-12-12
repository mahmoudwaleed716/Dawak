import glob, fitz, pytesseract
from PIL import Image

pdf_path = glob.glob('public/assets/aistudio/*.pdf')[0]
doc = fitz.open(pdf_path)

for p_num in [5, 10, 15, 20, 25]:
    if p_num >= len(doc): continue
    page = doc[p_num]
    zoom = 150 / 72
    mat = fitz.Matrix(zoom, zoom)
    pix = page.get_pixmap(matrix=mat)
    img = Image.frombytes("RGB", [pix.width, pix.height], pix.samples)
    text = pytesseract.image_to_string(img, lang='eng+ara')
    print(f"=== Page {p_num+1} OCR snippet ===")
    print(text[:300].replace('\n', ' '))
