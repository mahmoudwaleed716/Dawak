import urllib.request
import json

supabase_url = "https://tvzlkamwdxtjespmoteg.supabase.co"
anon_key = "sb_publishable_C2ll8oB09Y8kq2MMkNnUfg_adgeKPFc"

# Try querying storage.buckets via PostgREST if exposed
req = urllib.request.Request(
    f"{supabase_url}/rest/v1/storage_buckets?select=*",
    headers={
        "apikey": anon_key,
        "Authorization": f"Bearer {anon_key}"
    }
)
try:
    with urllib.request.urlopen(req) as resp:
        print(resp.read().decode())
except Exception as e:
    print("Error:", e)
