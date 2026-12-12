import os, glob, fitz

pdf_path = os.path.abspath(glob.glob('public/assets/aistudio/*.pdf')[0])
doc = fitz.open(pdf_path)
page = doc[1] # Page 2
words = page.get_text("words")
print(f"Total words on page 2: {len(words)}")
for w in words[:30]:
    print(w)
