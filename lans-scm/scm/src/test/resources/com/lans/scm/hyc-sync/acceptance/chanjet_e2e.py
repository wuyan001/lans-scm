
import datetime, json, subprocess, sys, urllib.error, urllib.parse, urllib.request

app, wm, mysql_bin, mysql_sock, evidence_out = sys.argv[1:6]

import pathlib, time, zipfile, collections, concurrent.futures
cassette_dir, app_log, jar = map(pathlib.Path, sys.argv[6:9])
peer, peer_pid = sys.argv[9], int(sys.argv[10])
responses = []
def http_json(method, url, payload=None, token=None):
    result = request_json(method, url, payload, token)
    if url.startswith((app,peer)):
        responses.append(json.dumps(result))
    return result

def request_json(method, url, payload=None, token=None):
    data = json.dumps(payload).encode("utf-8") if payload is not None else None
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = token
    req = urllib.request.Request(url, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=20) as resp:
            return resp.status, json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        raw = e.read().decode("utf-8", errors="replace")
        try:
            return e.code, json.loads(raw)
        except Exception:
            return e.code, {"raw": raw}

def sql(query):
    out = subprocess.check_output(
        [mysql_bin, f"--socket={mysql_sock}", "-u", "root", "-N", "-B", "lans_scm_e2e", "-e", query],
        text=True,
    )
    return out.strip()

def trigger(scope, full_sync=None):
    payload = {"scope": scope}
    if full_sync is not None:
        payload["fullSync"] = full_sync
    return http_json("POST", f"{app}/hyc/sync/trigger", payload, tok9001)

def save_mapping(mapping_type, hyc_key, lans_value, row_id=None):
    payload = {"mappingType": mapping_type, "hycKey": hyc_key, "lansValue": lans_value}
    if row_id is not None:
        payload["id"] = row_id
    return http_json("POST", f"{app}/hyc/mapping/save", payload, tok9001)

def wm_outbound_push_count():
    st_c, count = http_json("POST", f"{wm}/__admin/requests/count", {
        "method": "POST",
        "urlPath": "/accounting/openapi/cc/salesstockout/add/9001",
    })
    assert st_c == 200, count
    return count["count"]

def expect_rejected(label, response, expected_code):
    assert response.get("code") != 200, f"{label}: expected rejection, got {response}"
    assert expected_code in str(response.get("msg", "")), f"{label}: expected {expected_code}, got {response}"

status_unauth, body_unauth = http_json("GET", f"{app}/hyc/config/get")
assert status_unauth != 200 or body_unauth.get("code") != 200, f"Expected unauth rejection, got {status_unauth} {body_unauth}"

st, login9001 = http_json("POST", f"{app}/login", {"username": "hyc_admin", "password": "pass123"})
assert st == 200 and login9001.get("code") == 200, f"Login failed: {st} {login9001}"
tok9001 = login9001["data"]["accessToken"]
peer_token = http_json("POST",peer+"/login",{"username":"hyc_admin","password":"pass123"})[1]["data"]["accessToken"]

st, login9002 = http_json("POST", f"{app}/login", {"username": "other_admin", "password": "pass123"})
assert st == 200 and login9002.get("code") == 200
tok9002 = login9002["data"]["accessToken"]

cfg_payload = {
    "baseUrl": wm,
    "bookId": "9001",
    "appKey": "hyc-app-key-e2e",
    "appSecret": "super-secret-e2e-2026",
    "adapterMode": "REAL",
    "protocol": "HTTP",
    "timeoutMs": 5000,
    "maxRetries": 2,
    "enabled": True,
    "syncGoods": True,
    "syncSupplier": True,
    "syncWarehouse": True,
    "syncCustomer": True,
    "syncSaleOrder": True,
    "syncSaleOutbound": False,
    "tokenMode": "TICKET",
    "certificate": "fixture-cert-9001",
    "encryptKey": "Abcd1234Efgh5678",
    "masterCron": "0 */30 * * * ?",
    "orderCron": "0 */5 * * * ?",
    "outboundCron": "0 */2 * * * ?",
}
st, saved_cfg = http_json("POST", f"{app}/hyc/config/save", cfg_payload, tok9001)
assert st == 200 and saved_cfg["code"] == 200, saved_cfg
assert saved_cfg["data"]["hasAppSecret"] is True
assert "super-secret-e2e-2026" not in json.dumps(saved_cfg), "Plaintext secret leaked in response!"

enc_secret = sql("SELECT appSecretEncrypted FROM hyc_sync_config WHERE enterpriseId = 9001;")
assert enc_secret.startswith("enc:v1:") and "super-secret-e2e-2026" not in enc_secret, f"Secret not encrypted: {enc_secret}"

st, got_cfg = http_json("GET", f"{app}/hyc/config/get", token=tok9001)
assert st == 200 and "****" in got_cfg["data"]["appSecretMasked"] and "super-secret-e2e-2026" not in json.dumps(got_cfg), got_cfg

def cassette(name):
    return json.loads((cassette_dir / (name+".json")).read_text())

cc = "/accounting/openapi/cc/"
product = cc+"product/list/9001"
orders = cc+"salesorder/list/9001"
add = cc+"salesstockout/add/9001"
stockouts = cc+"salesstockout/list/9001"
gen = "/v1/common/auth/selfBuiltApp/generateToken"
refresh = "/auth/v2/refreshToken"
def stub(path, data, method="POST", match=None, status=200, priority=5, query=None, delay=0):
    req = dict(method=method,urlPath=path,headers={
        "appKey":{"equalTo":cfg_payload["appKey"]},
        "appSecret":{"equalTo":cfg_payload["appSecret"]}})
    if path.startswith(cc):
        req["headers"]["openToken"]={"matches":"fixture-access-0[123]"}
    if match is not None:
        req["bodyPatterns"]=[dict(equalToJson=json.dumps(match),ignoreExtraElements=True)]
    if query:
        req["queryParameters"]={k:dict(equalTo=v) for k,v in query.items()}
    st, res = http_json("POST",wm+"/__admin/mappings",dict(priority=priority,request=req,
        response=dict(status=status,jsonBody=data,fixedDelayMilliseconds=delay)))
    assert st==201
    return res["id"]

def requests_for(path):
    return http_json("POST",wm+"/__admin/requests/find",dict(urlPath=path))[1]["requests"]

def test(**kw):
    return http_json("POST",app+"/hyc/config/test",kw,tok9001)[1]

def auth_status():
    return http_json("GET",app+"/hyc/auth/status",token=tok9001)[1]["data"]

def push(kind,mid,stamp,app_key="hyc-app-key-e2e",key="Abcd1234Efgh5678",ticket="fixture-ticket-01"):
    plain = dict(id=mid,appKey=app_key,msgType=kind,time=stamp,bizContent=dict(appTicket=ticket))
    cipher = subprocess.check_output(["openssl","enc","-aes-128-ecb","-K",key.encode().hex(),"-nosalt","-a","-A"],
                                     input=json.dumps(plain).encode()).decode()
    start=time.monotonic()
    status,msg=http_json("POST",app+"/integration/chanjet/ticket",dict(encryptMsg=cipher))
    return status,msg,round(1000*(time.monotonic()-start),2)

def snapshot():
    return sql("SELECT SHA2(CONCAT_WS('|',appTicketEncrypted,accessTokenEncrypted,refreshTokenEncrypted,tokenVersion,ticketAt,ticketMessageId),256) FROM hyc_auth_state WHERE enterpriseId=9001")

# Subsequent saves retain the encrypted fields.
secret=cfg_payload["appSecret"]
cfg_payload.pop("certificate")
cfg_payload.pop("encryptKey")
def save_cfg(**overrides):
    payload=dict(cfg_payload)
    payload.pop("appSecret")
    payload.update(overrides)
    return http_json("POST",app+"/hyc/config/save",payload,tok9001)

missing=test()
assert missing.get("data",{}).get("errorCode")=="TICKET_MISSING", missing
assert urllib.request.urlopen(app+"/CHANJET_CHECK_e2e.txt").read().strip()==b"chanjet-ok"
assert http_json("GET",app+"/integration/chanjet/ticket")[0] in [401,403]
assert http_json("POST",app+"/integration/chanjet/ticket",dict(encryptMsg="x"*66000))[0]==413
now=int(time.time()*1000)
probe=push("APP_TEST","test",now)
assert probe[:2]==(200,{"result":"success"}) and probe[2]<1000,probe
ticket=push("APP_TICKET","m1",now)
assert ticket[:2]==probe[:2] and ticket[2]<1000,ticket
ready=auth_status()
assert ready["ticketFresh"] and ready["ready"],ready
assert sql("SELECT LEFT(appTicketEncrypted,7) FROM hyc_auth_state")=="enc:v1:"
before=snapshot()
assert push("APP_TICKET","m1",now+100,ticket="duplicate")[:2]==probe[:2]
assert push("APP_TICKET","m2",now-100,ticket="stale")[:2]==probe[:2]
assert push("APP_TICKET","m3",now+200,app_key="wrong")[0]==403
assert push("APP_TICKET","m4",now+300,key="1234567890123456")[0]==403
# A second binding with the same application and key makes the push ambiguous.
sql("""INSERT INTO hyc_sync_config (enterpriseId,baseUrl,bookId,appKey,appSecretEncrypted,encryptKeyEncrypted)
    SELECT 9002,baseUrl,'9002',appKey,appSecretEncrypted,encryptKeyEncrypted FROM hyc_sync_config WHERE enterpriseId=9001""")
assert push("APP_TICKET","ambiguous",now+400)[0]==403
assert sql("SELECT COUNT(*) FROM hyc_auth_state WHERE enterpriseId=9002")=="0"
sql("DELETE FROM hyc_sync_config WHERE enterpriseId=9002")
assert snapshot()==before
stub("/auth/appTicket/resend",{"code":"200"})
assert http_json("POST",app+"/hyc/config/resend-ticket",{},tok9001)[1]["data"]["ok"]
stub(gen,cassette("auth-token"),match=dict(certificate="fixture-cert-9001",appTicket="fixture-ticket-01"))
stub(refresh,dict(code="200",result=dict(access_token="fixture-access-02",refresh_token="fixture-refresh-02",
    expires_in=7200,refresh_expires_in=86400)),"GET",query=dict(grantType="refresh_token",refreshToken="fixture-refresh-01"),delay=400)
stub(cc+"book/findByEnterpriseId",[dict(tenant=dict(id=9001))],"GET",query=dict(queryType="BINDING_TO_THIRD_PLATFORM"))
goods=cassette("goods-page1")
rows=goods["data"]["rows"]
def page(rows):
    return dict(success=True,code="openapi.e0000",data=dict(rows=rows,totalPage=1,count=len(rows)))
stub(product,page(rows[:1]),match=dict(pageNo=1,pageSize=1))
stub(product,page(rows[:1]),match=dict(pageNo=1,pageSize=20,code="HYC-G001"),priority=1)
rows.extend([dict(rows[0],code="EXTRA-%02d"%i,name="extra-%02d"%i,productBarcode="800000000%04d"%i) for i in range(16)])
stub(product,goods,match=dict(pageNo=1,pageSize=20))
stub(product,cassette("goods-page2"),match=dict(pageNo=2,pageSize=20))
for role,name in [(100101,"suppliers"),(100001,"customers")]:
    stub(cc+"party/custvendor/query/9001",cassette(name+"-page1"),match=dict(pageSize=500,partyRoleTypeId=[role,100400]))
stub(cc+"warehouse/list/9001",cassette("warehouses-page1"),match=dict(pageSize=20,isQueryShippingWarehouse=True))
orders_data=cassette("sale-orders-page1")
lines=orders_data["data"]["rows"][0]["voucherDetailList"]
lines.append(dict(lines[0],transQty=1,netPriceWithTax=65,netAmountWithTax=65))
stub(orders,orders_data,match=dict(page=1,pageSize=20,redBlueFlagEnum=dict(value="BLUE")))
details=[dict(id=7001+i,product=dict(code=d["productCode"]),transUomId=dict(uomName=d["transUomName"]),
    warehouse=dict(code=d["warehouseCode"]),transQty=d["transQty"],price=d["netPriceWithTax"],amount=d["netAmountWithTax"]) for i,d in enumerate(lines)]
stub(cc+"salesorder/query/1001/9001",dict(success=True,data=dict(orderItems=details[::-1])),"GET")
test_res=test()
assert test_res.get("data",{}).get("bookVerified") and test_res["data"]["ok"],test_res
assert sql("SELECT tokenVersion FROM hyc_auth_state")=="1"
sql("""INSERT IGNORE INTO hyc_auth_state (enterpriseId,appKey,orgId,userId)
    SELECT 9002,appKey,orgId,userId FROM hyc_auth_state WHERE enterpriseId=9001""")
assert sql("SELECT COUNT(*) FROM hyc_auth_state WHERE enterpriseId=9002")=="0"
sql("UPDATE hyc_auth_state SET accessUntil=NOW()-INTERVAL 1 DAY")
with concurrent.futures.ThreadPoolExecutor(4) as pool:
    concurrent_results=list(pool.map(lambda i: test() if i%2 else
        http_json("POST",peer+"/hyc/config/test",{},peer_token)[1],range(4)))
assert all(r["data"]["ok"] for r in concurrent_results),concurrent_results
assert len(requests_for(refresh))==1
rotation=sql("SELECT tokenVersion,LEFT(accessTokenEncrypted,7),LEFT(refreshTokenEncrypted,7),orgId,userId FROM hyc_auth_state")
assert rotation=="2\tenc:v1:\tenc:v1:\t901\t902",rotation
before=snapshot()
assert test(tokenMode="STATIC",openToken="fixture-access-03")["data"]["ok"]
stub(gen,cassette("auth-token"),match=dict(certificate="fixture-override"),priority=2)
assert test(tokenMode="CERTIFICATE",certificate="fixture-override")["data"]["ok"]
for error in ["4047","4048"]:
    stub(gen,dict(result=False,errorCode=error,message="fixture-override"),match=dict(certificate="probe-"+error),priority=1)
    failed=test(tokenMode="CERTIFICATE",certificate="probe-"+error)["data"]
    assert failed["errorCode"]=="AUTH_"+error and failed["stage"]=="TOKEN" and failed["hint"]
assert snapshot()==before
# A second refresh using the rotated value proves it was actually persisted.
stub(refresh,dict(code="200",result=dict(access_token="fixture-access-03",refresh_token="fixture-refresh-03",expires_in=7200,refresh_expires_in=86400)),
     "GET",query=dict(grantType="refresh_token",refreshToken="fixture-refresh-02"))
sql("UPDATE hyc_auth_state SET accessUntil=NOW()-INTERVAL 1 DAY")
assert test()["data"]["ok"] and sql("SELECT tokenVersion FROM hyc_auth_state")=="3"
assert len(requests_for(refresh))==2
sql("UPDATE hyc_auth_state SET accessUntil=NOW()-INTERVAL 1 DAY,refreshUntil=NOW()-INTERVAL 1 DAY")
stub(gen,dict(result=False,errorCode="4041",message="fixture-refresh-03"),match=dict(appTicket="fixture-ticket-01"),priority=1)
assert test()["data"]["errorCode"]=="AUTH_4041"
assert sql("SELECT appTicketEncrypted IS NULL FROM hyc_auth_state")=="1"
assert push("APP_TICKET","m5",now+500,ticket="fixture-ticket-02")[:2]==probe[:2]
stub(gen,cassette("auth-token"),match=dict(certificate="fixture-cert-9001",appTicket="fixture-ticket-02"))
st,test_res=200,test()

assert st == 200 and test_res["code"] == 200 and test_res["data"]["ok"] is True, test_res

st, ssrf_res = http_json("POST", f"{app}/hyc/config/test", {"baseUrl": "http://127.0.0.1:19999"}, tok9001)
assert ssrf_res.get("code") != 200, f"Expected baseUrl change without appSecret to be rejected, got {ssrf_res}"

sql("""
INSERT INTO goods (enterpriseId, code, name, status, deleteStatus)
VALUES (9001, 'MANUAL-NATIVE-001', '手工原生货品', 1, 0);
""")

st, bad_map = http_json("POST", f"{app}/hyc/mapping/save", {
    "mappingType": "GOODS_USAGE",
    "hycKey": "测试",
    "lansValue": ",",
    "enabled": True,
}, tok9001)
assert bad_map.get("code") != 200, f"Expected comma-only GOODS_USAGE to be rejected, got {bad_map}"

# Integer-coded targets must be real MaterialTypes / SupplierType constants, and
# SUPPLIER_CLASS must be exactly one code.
st, bad_usage = save_mapping("GOODS_USAGE", "销售", "9")
expect_rejected("GOODS_USAGE outside MaterialTypes", bad_usage, "INVALID_MAPPING_VALUE")
st, bad_supplier_class = save_mapping("SUPPLIER_CLASS", "总部供应商", "1,2")
expect_rejected("SUPPLIER_CLASS with several codes", bad_supplier_class, "INVALID_MAPPING_VALUE")

# Permission failure on one archive must leave its watermark untouched and not abort customer sync.
blocked=stub(cc+"warehouse/list/9001",dict(success=False,code="50111",message="fixture-access-01"),priority=1)
partial=trigger("MASTER",True)[1]["data"]["details"]
assert partial["WAREHOUSE"]["failed"]==1 and partial["CUSTOMER"]["synced"]==2,partial
assert sql("SELECT lastWarehouseSyncAt IS NULL FROM hyc_sync_config")=="1"
urllib.request.urlopen(urllib.request.Request(wm+"/__admin/mappings/"+blocked,method="DELETE")).close()
st, master_run1 = http_json("POST", f"{app}/hyc/sync/trigger", {"scope": "MASTER", "fullSync": True}, tok9001)
assert st == 200 and master_run1["code"] == 200, master_run1
assert int(sql("SELECT COUNT(*) FROM goods WHERE enterpriseId = 9001 AND hycCode IS NOT NULL;")) == 21, master_run1
assert int(sql("SELECT COUNT(*) FROM goods WHERE enterpriseId = 9001 AND code = 'MANUAL-NATIVE-001' AND hycCode IS NULL;")) == 1
assert int(sql("SELECT status FROM goods WHERE enterpriseId = 9001 AND hycCode = 'HYC-G004';")) == 0
assert int(sql("SELECT COUNT(*) FROM supplier WHERE enterpriseId = 9001 AND hycCode IS NOT NULL;")) == 3, master_run1
assert int(sql("SELECT type FROM supplier WHERE enterpriseId = 9001 AND hycCode = 'HYC-S001';")) == 3, master_run1
assert int(sql("SELECT COUNT(*) FROM inventory WHERE enterpriseId = 9001 AND hycCode IS NOT NULL;")) == 2
assert int(sql("SELECT deptId FROM inventory WHERE enterpriseId = 9001 AND hycCode = 'HYC-WH01';")) == 90011
# A native warehouse already owns code "HYC-WH01": the synced warehouse gets a
# collision-free local code while hycCode keeps the HYC code.
assert sql("SELECT code FROM inventory WHERE enterpriseId = 9001 AND hycCode = 'HYC-WH01';") == "HYC-WH01-HYC"
assert int(sql("SELECT COUNT(*) FROM inventory WHERE enterpriseId = 9001 AND code = 'HYC-WH01' AND hycCode IS NULL;")) == 1
assert int(sql("SELECT COUNT(*) FROM customer WHERE enterpriseId = 9001 AND hycCode IS NOT NULL;")) == 2
assert int(sql("SELECT COUNT(*) FROM goods WHERE enterpriseId = 9002;")) == 0

st, master_run2 = trigger("MASTER", True)
assert st == 200 and master_run2["code"] == 200
assert int(sql("SELECT COUNT(*) FROM goods WHERE enterpriseId = 9001 AND hycCode IS NOT NULL;")) == 21, master_run1
# The local warehouse code assigned on first sync is kept on later syncs.
assert sql("SELECT code FROM inventory WHERE enterpriseId = 9001 AND hycCode = 'HYC-WH01';") == "HYC-WH01-HYC"

# P1-4: a comma-separated GOODS_USAGE target is flattened end to end
# (save -> load -> map -> persist).
st, multi_usage = save_mapping("GOODS_USAGE", "销售", " 3, 4 ")
assert st == 200 and multi_usage["code"] == 200, multi_usage
usage_rule_id = multi_usage["data"]["id"]
st, master_run_multi = trigger("MASTER", True)
assert st == 200 and master_run_multi["code"] == 200, master_run_multi
assert master_run_multi["data"]["failed"] == 0, master_run_multi
assert sql("SELECT materialTypes FROM goods WHERE enterpriseId = 9001 AND hycCode = 'HYC-G004';") == "3,4"
assert sql("SELECT materialTypes FROM goods WHERE enterpriseId = 9001 AND hycCode = 'HYC-G001';") == "1,3,4"

# P2-1: mapping edits are guarded (duplicate normalized key, unknown id) and
# never leave the mapping table half-written.
st, purchase_rule = save_mapping("GOODS_USAGE", "采购", "4")
assert purchase_rule["code"] == 200, purchase_rule
# Renaming the 采购 row to " 销售 " collides with the 销售 row after trimming.
st, dup_key = save_mapping("GOODS_USAGE", " 销售 ", "4", purchase_rule["data"]["id"])
expect_rejected("duplicate normalized mapping key", dup_key, "DUPLICATE_MAPPING_KEY")
st, purchase_rows = http_json("GET", f"{app}/hyc/mapping/list?mappingType=GOODS_USAGE", token=tok9001)
assert [r["hycKey"] for r in purchase_rows["data"]] == ["销售", "采购"], purchase_rows
st, del_purchase = http_json("POST", f"{app}/hyc/mapping/delete", {"id": purchase_rule["data"]["id"]}, tok9001)
assert del_purchase["code"] == 200, del_purchase
st, unknown_id = save_mapping("UNIT", "千克", "kg", 99999999)
expect_rejected("unknown mapping id", unknown_id, "MAPPING_NOT_FOUND")
assert sql("SELECT COUNT(*) FROM hyc_field_mapping WHERE enterpriseId = 9001 AND mappingType = 'UNIT';") == "0"
st, usage_rows = http_json("GET", f"{app}/hyc/mapping/list?mappingType=GOODS_USAGE", token=tok9001)
assert [r["hycKey"] for r in usage_rows["data"]] == ["销售"], usage_rows
assert usage_rows["data"][0]["lansValue"] == "3,4"

st, del_usage = http_json("POST", f"{app}/hyc/mapping/delete", {"id": usage_rule_id}, tok9001)
assert st == 200 and del_usage["code"] == 200, del_usage
st, master_run_restored = trigger("MASTER", True)
assert master_run_restored["code"] == 200 and master_run_restored["data"]["failed"] == 0, master_run_restored
assert sql("SELECT materialTypes FROM goods WHERE enterpriseId = 9001 AND hycCode = 'HYC-G004';") == "3"
assert sql("SELECT materialTypes FROM goods WHERE enterpriseId = 9001 AND hycCode = 'HYC-G001';") == "1,3"

# P1-3: a logically deleted goods/supplier row still owns the unique
# (enterpriseId, hycCode) key; a re-sync must revive it, not fail on a new insert.
sql("""
UPDATE goods SET deleteStatus = 1 WHERE enterpriseId = 9001 AND hycCode = 'HYC-G004';
UPDATE supplier SET deleteStatus = 1 WHERE enterpriseId = 9001 AND hycCode = 'HYC-S003';
""")
st, master_run_tombstone = trigger("MASTER", True)
assert master_run_tombstone["code"] == 200, master_run_tombstone
assert master_run_tombstone["data"]["details"]["GOODS"]["failed"] == 0, master_run_tombstone
assert master_run_tombstone["data"]["details"]["SUPPLIER"]["failed"] == 0, master_run_tombstone
assert sql("SELECT deleteStatus FROM goods WHERE enterpriseId = 9001 AND hycCode = 'HYC-G004';") == "0"
assert sql("SELECT deleteStatus FROM supplier WHERE enterpriseId = 9001 AND hycCode = 'HYC-S003';") == "0"
assert sql("SELECT materialTypes FROM goods WHERE enterpriseId = 9001 AND hycCode = 'HYC-G004';") == "3"
assert int(sql("SELECT COUNT(*) FROM goods WHERE enterpriseId = 9001 AND hycCode IS NOT NULL;")) == 21, master_run1
assert int(sql("SELECT COUNT(*) FROM supplier WHERE enterpriseId = 9001 AND hycCode IS NOT NULL;")) == 3, master_run1

st, order_run1 = http_json("POST", f"{app}/hyc/sync/trigger", {"scope": "SALE_ORDER", "fullSync": True}, tok9001)
assert st == 200 and order_run1["code"] == 200, order_run1
assert order_run1["data"]["details"]["SALE_ORDER"]["synced"] == 1
assert order_run1["data"]["details"]["SALE_ORDER"]["skipped"] == 1

today = datetime.date.today().isoformat()
qs = urllib.parse.urlencode({
    "currentPage": 1, "pageSize": 20,
    "startDate": "2026-12-18", "endDate": "2026-12-18",
    "orderSource": "CHANJET_SYNC",
})
st, sale_list_hyc = http_json("GET", f"{app}/sale/list?{qs}", token=tok9001)
assert st == 200 and sale_list_hyc["code"] == 200, sale_list_hyc
records = sale_list_hyc["data"]["records"]
assert len(records) == 1 and records[0]["hycOrderCode"] == "HYC-SO-20261218-001", records
assert records[0]["mdId"] == 90012 and records[0]["mdName"], records
sale_order_id = records[0]["id"]
# The imported order must not leak into the previous or next day's list (the
# existing /sale/list uses a closed interval up to the next midnight).
for day in ("2026-12-17", "2026-12-19"):
    qs_single_day = urllib.parse.urlencode({
        "currentPage": 1, "pageSize": 20,
        "startDate": day, "endDate": day,
        "orderSource": "CHANJET_SYNC",
    })
    st, sale_list_other_day = http_json("GET", f"{app}/sale/list?{qs_single_day}", token=tok9001)
    assert st == 200 and len(sale_list_other_day["data"]["records"]) == 0, (day, sale_list_other_day)
assert sql(f"SELECT HOUR(createTime) FROM orders_sale WHERE id = {sale_order_id};") == "12"

qs_internal = urllib.parse.urlencode({
    "currentPage": 1, "pageSize": 20,
    "startDate": today, "endDate": today,
    "orderSource": "INTERNAL",
})
st, sale_list_int = http_json("GET", f"{app}/sale/list?{qs_internal}", token=tok9001)
assert st == 200 and len(sale_list_int["data"]["records"]) == 0

st, sale_list_9002 = http_json("GET", f"{app}/sale/list?{qs_internal}", token=tok9002)
assert st == 200 and len(sale_list_9002["data"]["records"]) == 1

g001_id = int(sql("SELECT id FROM goods WHERE enterpriseId = 9001 AND code = 'HYC-G001';"))
g002_id = int(sql("SELECT id FROM goods WHERE enterpriseId = 9001 AND code = 'HYC-G002';"))
g005_id = int(sql("SELECT id FROM goods WHERE enterpriseId = 9001 AND code = 'HYC-G005';"))
wh02_id = int(sql("SELECT id FROM inventory WHERE enterpriseId = 9001 AND code = 'HYC-WH02';"))

# P1-6: an unchanged upstream payload is still refreshed when the effective
# mapping result changes, and again when the mapping is corrected back.
st, unit_rule = save_mapping("UNIT", "盒", "箱")
assert st == 200 and unit_rule["code"] == 200, unit_rule
st, order_run_remapped = trigger("SALE_ORDER", True)
assert order_run_remapped["code"] == 200, order_run_remapped
assert order_run_remapped["data"]["details"]["SALE_ORDER"]["synced"] == 1, order_run_remapped
assert order_run_remapped["data"]["failed"] == 0, order_run_remapped
assert sql(f"SELECT DISTINCT goodsUnit FROM order_item_sale WHERE orderId = {sale_order_id} AND goodsId = {g001_id};") == "箱"
st, del_unit_rule = http_json("POST", f"{app}/hyc/mapping/delete", {"id": unit_rule["data"]["id"]}, tok9001)
assert del_unit_rule["code"] == 200, del_unit_rule
st, order_run_restored = trigger("SALE_ORDER", True)
assert order_run_restored["data"]["details"]["SALE_ORDER"]["synced"] == 1, order_run_restored
assert sql(f"SELECT DISTINCT goodsUnit FROM order_item_sale WHERE orderId = {sale_order_id} AND goodsId = {g001_id};") == "盒"

# An explicit retry refreshes an unlocked order.
st, retry_order = http_json("POST", f"{app}/hyc/sync/retry", {
    "bizType": "SALE_ORDER", "externalKey": "HYC-SO-20261218-001",
}, tok9001)
assert st == 200 and retry_order["code"] == 200 and retry_order["data"]["ok"] is True, retry_order
assert retry_order["data"]["status"] == "SUCCESS", retry_order

# P1-7: an order must never be persisted with a department of another tenant (or
# a missing one); the order keeps its last good values instead.
sql(f"UPDATE inventory SET deptId = 90020 WHERE enterpriseId = 9001 AND hycCode = 'HYC-WH02';")
st, order_run_foreign_dept = trigger("SALE_ORDER", True)
assert order_run_foreign_dept["code"] == 200, order_run_foreign_dept
assert order_run_foreign_dept["data"]["details"]["SALE_ORDER"]["failed"] == 1, order_run_foreign_dept
assert sql(f"SELECT mdId FROM orders_sale WHERE id = {sale_order_id};") == "90012"
assert sql(f"SELECT mdName FROM orders_sale WHERE id = {sale_order_id};") == "配送中心"
assert sql(f"SELECT COUNT(*) FROM order_item_sale WHERE orderId = {sale_order_id} AND mdId = 90020;") == "0"
sql(f"UPDATE inventory SET deptId = 90011 WHERE enterpriseId = 9001 AND hycCode = 'HYC-WH02';")
st, order_run_own_dept = trigger("SALE_ORDER", True)
assert order_run_own_dept["data"]["details"]["SALE_ORDER"]["failed"] == 0, order_run_own_dept
assert sql(f"SELECT mdId FROM orders_sale WHERE id = {sale_order_id};") == "90011"
assert sql(f"SELECT mdName FROM orders_sale WHERE id = {sale_order_id};") == "加工中心(门店)"
# Back to the original department so the downstream steps keep their fixture.
sql(f"UPDATE inventory SET deptId = 90012 WHERE enterpriseId = 9001 AND hycCode = 'HYC-WH02';")
st, order_run_dept_restored = trigger("SALE_ORDER", True)
assert order_run_dept_restored["data"]["failed"] == 0, order_run_dept_restored
assert sql(f"SELECT mdId FROM orders_sale WHERE id = {sale_order_id};") == "90012"

# P1-5: retry enforces the same switches as trigger, before any HYC access.
st, cfg_off = save_cfg(enabled=False)
assert st == 200 and cfg_off["code"] == 200, cfg_off
st, retry_disabled = http_json("POST", f"{app}/hyc/sync/retry", {
    "bizType": "GOODS", "externalKey": "HYC-G001",
}, tok9001)
expect_rejected("retry while sync is disabled", retry_disabled, "SYNC_DISABLED")
st, trigger_disabled = trigger("GOODS")
expect_rejected("trigger while sync is disabled", trigger_disabled, "SYNC_DISABLED")
st, cfg_goods_off = save_cfg(enabled=True, syncGoods=False, syncSaleOutbound=False)
assert cfg_goods_off["code"] == 200, cfg_goods_off
st, retry_goods_off = http_json("POST", f"{app}/hyc/sync/retry", {
    "bizType": "GOODS", "externalKey": "HYC-G001",
}, tok9001)
expect_rejected("retry with goods switch off", retry_goods_off, "SYNC_SCOPE_DISABLED")
st, retry_outbound_off = http_json("POST", f"{app}/hyc/sync/retry", {
    "bizType": "SALE_OUTBOUND", "externalKey": "IO-NOT-PUSHED",
}, tok9001)
expect_rejected("retry with outbound switch off", retry_outbound_off, "SYNC_SCOPE_DISABLED")
st, cfg_restored = save_cfg()
assert cfg_restored["code"] == 200, cfg_restored
before_retry = requests_for(product)
st, retry_goods_ok = http_json("POST", f"{app}/hyc/sync/retry", {
    "bizType": "GOODS", "externalKey": "HYC-G001",
}, tok9001)
assert retry_goods_ok["code"] == 200 and retry_goods_ok["data"]["ok"] is True, retry_goods_ok

assert len(requests_for(product)) == len(before_retry) + 1
assert json.loads(next(r["body"] for r in requests_for(product) if r not in before_retry))["code"] == "HYC-G001"
assert any(json.loads(r["body"]).get("voucherCode")=="HYC-SO-20261218-001" for r in requests_for(orders))
assert sql("SELECT COUNT(DISTINCT hycOrderDetailId) FROM order_item_sale") == "3"
sql(f"""
INSERT INTO bom (id, goodsId, active, description, enterpriseId) VALUES (9001, {g001_id}, 1, '卤牛肉BOM', 9001);
INSERT INTO bom_item (pid, hasReplace, goodsId, count) VALUES (9001, 0, {g002_id}, 2.0);
""")

st, mrp_preview = http_json("GET", f"{app}/sale/mrp/getMrpBySaleOutItems?orderSaleIds={sale_order_id}", token=tok9001)
assert st == 200 and mrp_preview["code"] == 200 and len(mrp_preview["data"]) == 2, mrp_preview

st, mrp_gen = http_json(
    "POST",
    f"{app}/sale/mrp/generateMrpOrder?projectName=HYC-E2E-MRP&orderSaleIds={sale_order_id}",
    mrp_preview["data"],
    tok9001,
)
assert st == 200 and mrp_gen["code"] == 200, mrp_gen
mrp_id_after = sql(f"SELECT saleMrpId FROM orders_sale WHERE id = {sale_order_id};")
assert mrp_id_after and mrp_id_after != "NULL", f"MRP did not bind saleMrpId: {mrp_id_after}"
assert int(sql("SELECT COUNT(*) FROM pretask WHERE enterpriseId = 9001;")) == 1
assert int(sql("SELECT COUNT(*) FROM orders_purchase WHERE enterpriseId = 9001;")) == 1

st, order_run_locked = http_json("POST", f"{app}/hyc/sync/trigger", {"scope": "SALE_ORDER", "fullSync": True}, tok9001)
assert st == 200 and order_run_locked["data"]["details"]["SALE_ORDER"]["synced"] == 0
assert order_run_locked["data"]["details"]["SALE_ORDER"]["skipped"] == 2
assert sql(f"SELECT saleMrpId FROM orders_sale WHERE id = {sale_order_id};") == mrp_id_after

sql(f"""
INSERT INTO inventory_items (goodsId, inventoryId, deptId, count, costPrice, lastPrice, enterpriseId)
VALUES
  ({g001_id}, {wh02_id}, 90012, '50', '40', '40', 9001),
  ({g005_id}, {wh02_id}, 90012, '50', '70', '70', 9001);
""")
st, out_preview = http_json("GET", f"{app}/sale/mrp/getSaleOUtItemsByOrderIds?orderSaleIds={sale_order_id}", token=tok9001)
assert st == 200 and out_preview["code"] == 200 and len(out_preview["data"]) == 2, out_preview
out_lines = [item for group in out_preview["data"] for item in group["list_children"]]
assert len(out_lines)==3 and all(x["id"] for x in out_lines)
for item in out_lines:
    item["currInvOutCount"] = item["noOutCount"]

st, out_gen = http_json("POST", f"{app}/sale/mrp/generateInvOutOrder?lineClosed=true", out_lines, tok9001)
assert st == 200 and out_gen["code"] == 200, out_gen
assert int(sql("SELECT COUNT(*) FROM orders_sale_outinv WHERE enterpriseId = 9001;")) == 1

outbound_code = sql("SELECT code FROM orders_sale_outinv WHERE enterpriseId = 9001;")

# P1-1: a FAKE (simulated) drill must never mark the real outbound as pushed.
assert trigger("SALE_OUTBOUND")[1]["code"] != 200
cfg_payload.update(syncSaleOutbound=True,outboundEnabledFrom="2099-01-01 00:00:00")
assert save_cfg()[1]["code"] == 200
assert trigger("SALE_OUTBOUND")[1]["data"]["skipped"] == 1
def retry_out():
    return http_json("POST",app+"/hyc/sync/retry",dict(bizType="SALE_OUTBOUND",externalKey=outbound_code),tok9001)[1]
expect_rejected("historical",retry_out(),"OUTBOUND_BEFORE_START")
assert wm_outbound_push_count()==0
cfg_payload.update(outboundEnabledFrom="2026-01-01 00:00:00")
st, cfg_fake = save_cfg(adapterMode="FAKE")
assert cfg_fake["code"] == 200, cfg_fake
st, wb_fake = trigger("SALE_OUTBOUND")
assert wb_fake["code"] == 200, wb_fake
assert wb_fake["data"]["details"]["SALE_OUTBOUND"]["synced"] == 1, wb_fake
assert wm_outbound_push_count() == 0, "FAKE write-back must not reach HYC"
st, reconcile_fake = http_json("GET", f"{app}/hyc/reconcile", token=tok9001)
assert reconcile_fake["code"] == 200, reconcile_fake
assert reconcile_fake["data"]["outboundWriteback"]["writtenBackCount"] == 0, reconcile_fake
assert reconcile_fake["data"]["outboundWriteback"]["pendingOrFailedCodes"] == [outbound_code], reconcile_fake
assert sql(f"SELECT externalKey FROM hyc_sync_idempotency WHERE enterpriseId = 9001 AND bizType = 'SALE_OUTBOUND';") == "FAKE:" + outbound_code

st, cfg_real = save_cfg(adapterMode="REAL")
assert cfg_real["code"] == 200, cfg_real
stub(add,dict(message="fixture-access-01"),status=500)
st,wb_run1=trigger("SALE_OUTBOUND")
def outbound_state():
    return sql("SELECT status FROM hyc_sync_idempotency WHERE bizType='SALE_OUTBOUND' AND externalKey NOT LIKE 'FAKE:%'")
assert outbound_state()=="VERIFY_REQUIRED", (wb_run1,sql("SELECT lastError FROM hyc_sync_idempotency WHERE bizType='SALE_OUTBOUND'"))
assert wm_outbound_push_count()==1
frozen=json.loads(sql("SELECT requestPayload FROM hyc_sync_idempotency WHERE status='VERIFY_REQUIRED'"))
assert frozen==json.loads(requests_for(add)[0]["body"])
assert sql("SELECT SHA2(requestPayload,256)=payloadHash AND claimToken IS NULL FROM hyc_sync_idempotency WHERE status='VERIFY_REQUIRED'")=="1"
assert sorted(int(x["refVoucherDetailId"]) for x in frozen["detailList"])==[7001,7002,7003]
st,wb_run2=trigger("SALE_OUTBOUND")
expect_rejected("manual retry",retry_out(),"OUTBOUND_VERIFY_REQUIRED")
assert wm_outbound_push_count()==1
remote=dict(id=87001,code=outbound_code,soldToCustCode=frozen["soldToCustCode"],bizDate=frozen["bizDate"],
            refVoucherId=frozen["refVoucherId"],voucherDetailList=[dict(x,netAmountWithTax=x["amount"]) for x in frozen["detailList"]])
stub(stockouts,page([remote]),match=dict(voucherCode=[outbound_code]))
def verify(action):
    return http_json("POST",app+"/hyc/outbound/verify",dict(externalKey=outbound_code,action=action),tok9001)[1]
checked=verify("CHECK")
assert checked["data"]["matchCount"]==1 and outbound_state()=="VERIFY_REQUIRED",checked
bad_match=stub(stockouts,page([dict(remote,soldToCustCode="WRONG")]),match=dict(voucherCode=[outbound_code]),priority=1)
expect_rejected("wrong customer",verify("CONFIRM_CREATED"),"VERIFY_MISMATCH")
assert outbound_state()=="VERIFY_REQUIRED"
urllib.request.urlopen(urllib.request.Request(wm+"/__admin/mappings/"+bad_match,method="DELETE")).close()
assert verify("CONFIRM_CREATED")["data"]["statusAfter"]=="SUCCESS"
assert wm_outbound_push_count()==1
# Independent second outbound fixture for the ordinary success path.
out_fixture="""
INSERT INTO orders_sale_outinv(code,orderSaleId,enterpriseId,dbilldate)
 SELECT 'IO-NORMAL',orderSaleId,enterpriseId,CURDATE() FROM orders_sale_outinv LIMIT 1;
INSERT INTO order_item_saleinvout(orderId,goodsId,goodsUnit,inventoryId,invOutCount,price,sum,saleItemId)
 SELECT LAST_INSERT_ID(),goodsId,goodsUnit,inventoryId,invOutCount,price,sum,saleItemId FROM order_item_saleinvout LIMIT 1;
"""
sql(out_fixture)
stub(add,cassette("sale-outbound-create-ok"),match=dict(code="IO-NORMAL"),priority=1)
normal=trigger("SALE_OUTBOUND")[1]
assert normal["data"]["synced"]==1,normal
assert trigger("SALE_OUTBOUND")[1]["data"]["skipped"]==2
wm_count={"count":wm_outbound_push_count()}
assert wm_count["count"]==2
assert sql("SELECT hycBillId FROM hyc_sync_idempotency WHERE externalKey='IO-NORMAL'")=="88001"

# Stop the second JAR after dispatch. The peer cannot persist the delayed 200 acknowledgement.
import os, signal
sql(out_fixture.replace("IO-NORMAL","IO-CRASH"))
stub(add,dict(success=True,data=dict(id=89001)),match=dict(code="IO-CRASH"),priority=1,delay=2700)
with concurrent.futures.ThreadPoolExecutor(1) as pool:
    flight=pool.submit(http_json,"POST",peer+"/hyc/sync/trigger",dict(scope="SALE_OUTBOUND"),peer_token)
    for _ in range(100):
        if sql("SELECT status FROM hyc_sync_idempotency WHERE externalKey='IO-CRASH'")=="SENDING":
            break
        time.sleep(.03)
    else:
        raise AssertionError("peer failed to enter SENDING")
    time.sleep(.55)
    os.kill(peer_pid,signal.SIGKILL)
    try:
        flight.result()
        raise AssertionError("peer returned before simulated crash")
    except (ConnectionError, urllib.error.URLError):
        pass
for _ in range(80):
    if wm_outbound_push_count()==3:
        break
    time.sleep(.1)
assert wm_outbound_push_count()==3
assert sql("SELECT status FROM hyc_sync_idempotency WHERE externalKey='IO-CRASH'")=="SENDING"
sql("UPDATE hyc_sync_idempotency SET sentAt=NOW()-INTERVAL 1 DAY WHERE externalKey='IO-CRASH'")
trigger("SALE_OUTBOUND")
assert sql("SELECT status FROM hyc_sync_idempotency WHERE externalKey='IO-CRASH'")=="VERIFY_REQUIRED"
crash_payload=json.loads(sql("SELECT requestPayload FROM hyc_sync_idempotency WHERE externalKey='IO-CRASH'"))
crash_bill=dict(remote,id=89001,code="IO-CRASH",bizDate=crash_payload["bizDate"],
                voucherDetailList=[dict(x,netAmountWithTax=x["amount"]) for x in crash_payload["detailList"]])
stub(stockouts,page([crash_bill]),match=dict(voucherCode=["IO-CRASH"]))
confirmed=http_json("POST",app+"/hyc/outbound/verify",dict(externalKey="IO-CRASH",action="CONFIRM_CREATED"),tok9001)[1]
assert confirmed["data"]["statusAfter"]=="SUCCESS",confirmed
assert wm_outbound_push_count()==3
wm_count["count"]=3
assert sorted(json.loads(r["body"])["code"] for r in requests_for(add))==sorted([outbound_code,"IO-CRASH","IO-NORMAL"])

st, reconcile = http_json("GET", f"{app}/hyc/reconcile", token=tok9001)
assert st == 200 and reconcile["code"] == 200, reconcile
assert reconcile["data"]["balanced"] is True, reconcile
assert reconcile["data"]["outboundWriteback"]["totalSyncOutbounds"] == 3
assert reconcile["data"]["outboundWriteback"]["writtenBackCount"] == 3
assert reconcile["data"]["outboundWriteback"]["pendingOrFailedCodes"] == []

st, logs = http_json("GET", f"{app}/hyc/log/list?currentPage=1&pageSize=50", token=tok9001)
assert st == 200 and logs["data"]["total"] >= 14, logs

# Rotate the application only after the real workflow has completed.
assert save_cfg(appKey="replacement", appSecret=secret, certificate="fixture-override", encryptKey="Abcd1234Efgh5678")[1]["code"]==200
assert sql("SELECT COUNT(*) FROM hyc_auth_state WHERE enterpriseId=9001")=="0"
assert not auth_status()["ready"]
assert push("APP_TICKET","m6",now+800)[0]==403
assets=[x for x in zipfile.ZipFile(jar).namelist() if "/hyc-sync/" in x and not x.endswith("/")]
assert len(assets)==8 and all("/cassettes/" in x and x.endswith(".json") and "error-" not in x for x in assets)
journal=http_json("GET",wm+"/__admin/requests")[1]["requests"]
assert all(x["wasMatched"] for x in journal)
counts=collections.Counter(x["request"]["url"].split("?")[0] for x in journal)
assert counts[product]>1 and counts[cc+"salesorder/query/1001/9001"]>0
samples=[secret,"fixture-cert-9001","Abcd1234Efgh5678","fixture-override","e2e-local-acceptance-master-key-2026"]
samples.extend("fixture-%s-0%d"%(name,i) for name in ["access","refresh","ticket"] for i in [1,2,3])
scan=[app_log.read_text(errors="replace")+app_log.with_name("peer.log").read_text(errors="replace"),"\n".join(responses),sql("SELECT * FROM hyc_sync_log")]
hits=[sum(value.count(s) for s in samples) for value in scan]
assert hits==[0,0,0],hits
evidence = {
    "migrations":{"fresh":"01-06 twice","upgrade":"043e0cf then 03-06 twice, legacy config retained, outbound off"},
    "jarAssets":assets,"secretScan":{"samples":len(samples),"appLogResponsesAuditHits":hits,"responses":len(responses)},
    "archiveFailureIsolation":partial,"exactRetry":{"code":"HYC-G001","voucherCode":"HYC-SO-20261218-001"},
    "wireMockCounts":counts,"unmatched":0,
    "auth":{"initial":missing["data"]["errorCode"],"appTestMs":probe[2],"ticketMs":ticket[2],"ready":ready,
        "jvmInstances":2,"concurrentCalls":4,"refreshRequestsDuringRace":1,"rotation":rotation,"rotatedRefreshReused":True,"cleared4041":True,"ipErrors":["4047","4048"],"appKeyReset":True,
        "ambiguousCallbackRejected":True,"duplicateIdentityBlocked":True,"overrideIsolated":True,"duplicateAndOlderIgnored":True,"badKeyAndAppRejected":True,"anonymousConfigDenied":True},
    "detailIds":sql("SELECT id,hycOrderDetailId,goodsId,orderCount,price FROM order_item_sale ORDER BY id").splitlines(),
    "outboundStates":sql("SELECT externalKey,status,hycBillId,hycBillNo,targetBookId,LENGTH(payloadHash),verifiedAt FROM hyc_sync_idempotency WHERE bizType='SALE_OUTBOUND'").splitlines(),
    "outboundSafety":{"forcedCrash":"SIGKILL during delayed response -> SENDING -> VERIFY_REQUIRED -> SUCCESS","gateHits":0,"http500AttemptsIncludingRetriesAndRecovery":1,"check":checked["data"]["recommendation"],"normal":normal["data"]},

    "verifiedAt": datetime.datetime.now().isoformat(timespec="seconds"),
    "tenantId": 9001,
    "bystanderTenantIsolated": True,
    "configSecretEncryptedPrefix": enc_secret[:7],
    "configMaskedResponse": got_cfg["data"]["appSecretMasked"],
    "connectionTest": test_res["data"],
    "masterSync": master_run1["data"],
    "saleOrderSync": order_run1["data"],
    "downstreamMrpCreated": {"saleMrpId": int(mrp_id_after), "pretaskCount": 1, "purchaseRequestCount": 1},
    "downstreamLockBlockedOverwrite": True,
    "outboundWriteback": wb_run1["data"],
    "outboundWritebackIdempotentRerun": wb_run2["data"],
    "wireMockOutboundPushCount": wm_count["count"],
    "reconcileReport": reconcile["data"],
    "syncLogTotal": logs["data"]["total"],
    "forwardMigrationFrom043e0cf": "UPGRADE_MIGRATION_PASSED",
    "nativeWarehouseCodeCollisionAllocated": sql("SELECT code FROM inventory WHERE enterpriseId = 9001 AND hycCode = 'HYC-WH01';"),
    "tombstoneRestore": {
        "goodsHyc004DeleteStatus": int(sql("SELECT deleteStatus FROM goods WHERE enterpriseId = 9001 AND hycCode = 'HYC-G004';")),
        "supplierHycS003DeleteStatus": int(sql("SELECT deleteStatus FROM supplier WHERE enterpriseId = 9001 AND hycCode = 'HYC-S003';")),
    },
    "mappingChangeRefreshesUnchangedOrder": True,
    "foreignTenantDepartmentRejected": True,
    "retryEnforcesSyncSwitches": True,
    "fakeWritebackIsolated": {
        "simulatedIdempotencyKey": "FAKE:" + outbound_code,
        "wireMockPushCountAfterFakeDrill": 0,
        "realWriteback": wb_run1["data"],
    },
    "orderDateNoonConvention": True,
}
with open(evidence_out, "w", encoding="utf-8") as f:
    json.dump(evidence, f, ensure_ascii=False, indent=2)
print("E2E_ACCEPTANCE_PASSED")
print(json.dumps(reconcile["data"], ensure_ascii=False, indent=2))
