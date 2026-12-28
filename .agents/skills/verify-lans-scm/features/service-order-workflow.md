# Service order workflow

Service orders let customer service staff and technicians create, assign, track shipping and return-to-factory logistics, attach images, link ERP documents, close with summary/tags, append post-close corrections, and void wrongly created orders.

## Sub-features

- `order-create` creates an order from customer archive or free text, normalizes serial codes, auto-fills product info, warns on open duplicate orders (with customer name, owner and mismatch warning), supports image attachments, and submits owner choice atomically: `我自己处理` or `派给同事` with an assignee and optional handover note in the same create request (`assign`).
- `order-assign-todo` transfers ownership (`转派` / `转派给`, excluded current owner, nickname-only options unless duplicated), updates the sidebar todo badge, and enforces assignee-only operations.
- `order-logistics` supports multi-round shipping (with overdue detection and `开始第 N 轮寄件` confirmation) and 5-node return-to-factory tracking (including walk-in drop-off, self-pickup, separated `登记返厂进度` and `更正返厂记录`, `开始第 N 轮返厂` confirmation, `作废本轮寄件` / `作废本轮返厂`, and a preserved last completed round after a void).
- `order-doc-link` links and unlinks enterprise-scoped sales outbound, return, and exchange documents with single-owner uniqueness, separate preview and link actions, type filter tabs, customer tags (`本客户` / `其他客户`), cross-customer confirmation, in-app linked-order links, empty state, and unlink confirmation.
- `order-close-correct` closes orders with required summary/tag (fee validation `费用不能是负数，最多两位小数。`), asks for confirmation listing empty optional fields (`关闭服务`), supports `退回处理` with an optional reason, and permits post-close audited corrections: note, tag and stats by assignee or admin; fault cause, summary, warranty and fee by admin only, with old and new values kept.
- `order-void` lets an admin void a wrongly created order (required reason, no restore) once every shipping/return round is finished or voided and every linked doc is unlinked. Voided orders stay searchable but leave the monthly report, todo counts and serial/customer history.
- `order-concurrency-isolation` rejects stale optimistic-lock `version` submits without extra records and enforces strict enterprise and menu permission isolation.

## How to get to it (user POV)

- Sign in as `admin` or `chenfang`, then open `服务管理` -> `服务工单` (`#/servicedesk/order`).
- Click `+ 新建工单` to open the creation drawer, or click any order code row to open `#/servicedesk/order?id=<id>`.

## Driving it with control-lans-scm

Preconditions:

- Isolated stack is launched and `control-lans-scm.mjs doctor --run-id <RUN_ID>` reports `"healthy": true`.

- **Run full browser E2E journey.** Run `node .agents/skills/verify-lans-scm/scripts/control-lans-scm.mjs browser --run-id <RUN_ID> --journey scripts/journeys/service-desk-e2e.mjs`. Verifies atomic create/assign and cancel, customer archive auto-link, duplicate serial mismatch, transfer modal, todo badge, shipping/return rounds with confirmations and void/round preservation, calibration template block, image upload & lightbox, dirty-leave guard, summary/reopen/close confirmations, post-close correction, doc preview/filter/customer confirmation/link/unlink, two-tab optimistic lock conflict, read-only notes and calm non-owner next steps, status filter/scope/search, responsive widths (`1440`/`1280`/`768`/`390`) with zero overflow, mobile touch tip and form scroll, and `zhouting` zero-access isolation.
- **Run API & concurrency stress proof.** Run `node .agents/skills/verify-lans-scm/scripts/journeys/service-desk-api.mjs <RUN_ID>`. Verifies 6-image upload/readback, 6-way concurrent optimistic-lock race, 2-way concurrent doc-link race, fresh-tenant lazy dictionary init, cross-tenant `other_admin` refusal, and `zhouting` HTTP 200 `code=403` / `todoCount=0`.

## Gotchas

- `service-desk-e2e.mjs` and `service-desk-api.mjs` both mutate tenant `9001` order data; run each against a fresh `--run-id` instance.
- `zhouting` has no `ServiceOrder` menu bound and must never issue `/serviceOrder/todoCount`.
- The mobile drawer flow runs with `hasTouch: true` at 390px; the host double-layout rail is out of scope.
