import urllib.request
import urllib.error
import json

supabase_url = "https://tvzlkamwdxtjespmoteg.supabase.co"
anon_key = "sb_publishable_C2ll8oB09Y8kq2MMkNnUfg_adgeKPFc"

test_data = b'RIFF\x1a\x00\x00\x00WEBPVP8X\n\x00\x00\x00\x10\x00\x00\x00\x01\x00\x01\x00\x01\x00\x00\x00ALPH\x02\x00\x00\x00\x01\x00VP8 \x07\x00\x00\x00d\x01\x00\x00\x01\x00\x01\x00\x00\x00\xfe\x02\x01>\x00\x00'

upload_url = f"{supabase_url}/storage/v1/object/product-images/test_upload.webp"
req = urllib.request.Request(
    upload_url,
    data=test_data,
    headers={
        "apikey": anon_key,
        "Authorization": f"Bearer {anon_key}",
        "Content-Type": "image/webp",
        "x-upsert": "true"
    },
    method="POST"
)

try:
    with urllib.request.urlopen(req) as resp:
        print("Upload status:", resp.status, resp.read().decode())
except urllib.error.HTTPError as e:
    print("HTTPError:", e.code, e.reason)
    print("Error body:", e.read().decode('utf-8'))
except Exception as e:
    print("Error:", e)
