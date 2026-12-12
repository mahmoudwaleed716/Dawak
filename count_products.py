import urllib.request
import json

supabase_url = "https://tvzlkamwdxtjespmoteg.supabase.co"
anon_key = "sb_publishable_C2ll8oB09Y8kq2MMkNnUfg_adgeKPFc"

req = urllib.request.Request(
    f"{supabase_url}/rest/v1/products?select=id",
    headers={
        "apikey": anon_key,
        "Authorization": f"Bearer {anon_key}",
        "Prefer": "count=exact",
        "Range": "0-0"
    }
)
with urllib.request.urlopen(req) as resp:
    print("Content-Range:", resp.headers.get("Content-Range"))
