import urllib.request
import urllib.error
import json

supabase_url = "https://tvzlkamwdxtjespmoteg.supabase.co"
anon_key = "sb_publishable_C2ll8oB09Y8kq2MMkNnUfg_adgeKPFc"

create_bucket_url = f"{supabase_url}/storage/v1/bucket"
payload = json.dumps({
    "id": "product-images",
    "name": "product-images",
    "public": True
}).encode('utf-8')

req = urllib.request.Request(
    create_bucket_url,
    data=payload,
    headers={
        "apikey": anon_key,
        "Authorization": f"Bearer {anon_key}",
        "Content-Type": "application/json"
    },
    method="POST"
)

try:
    with urllib.request.urlopen(req) as resp:
        print("Create bucket status:", resp.status, resp.read().decode())
except urllib.error.HTTPError as e:
    print("HTTPError:", e.code, e.reason)
    print("Error body:", e.read().decode('utf-8'))
except Exception as e:
    print("Error:", e)
