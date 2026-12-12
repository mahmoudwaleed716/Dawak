import glob, fitz

pdf_path = glob.glob('public/assets/aistudio/*.pdf')[0]
doc = fitz.open(pdf_path)
print("Total pages:", len(doc))
for i in range(len(doc)):
    text = doc[i].get_text()
    if "ج.م" in text or "LE" in text or "السعر" in text or "ج م" in text:
        print(f"Page {i+1} has price text")
