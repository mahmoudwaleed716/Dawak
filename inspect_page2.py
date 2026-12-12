import os, glob, fitz

pdf_path = glob.glob('public/assets/aistudio/*.pdf')[0]
doc = fitz.open(pdf_path)
page = doc[1] # Page 2
blocks = page.get_text("blocks")
print(f"Page 2 blocks count: {len(blocks)}")
for i, b in enumerate(blocks[:24]):
    print(f"Block {i}: rect={b[:4]}, text={repr(b[4].strip())}")
