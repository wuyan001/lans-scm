package com.lans.scm.hycsync.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.GoodsUnitType;
import com.lans.scm.hycsync.adapter.HycClientRouter;
import com.lans.scm.hycsync.entity.HycSyncIdempotency;
import com.lans.scm.hycsync.exception.HycSyncException;
import com.lans.scm.hycsync.mapping.HycDomainMapper;
import com.lans.scm.hycsync.mapping.HycMappingTable;
import com.lans.scm.hycsync.mapping.MappedModels.*;
import com.lans.scm.hycsync.mapper.HycExternalLinkMapper;
import com.lans.scm.hycsync.model.*;
import com.lans.scm.hycsync.port.HycClient;
import com.lans.scm.service.*;
import com.lans.scm.util.PinyinHelperUtils;
import com.lans.scm.util.UnitCheckUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

@Service
public class HycMasterDataSyncService {
    /** Official page limits: products max 20, parties max 1000, warehouses 20, sale orders 20. */
    public static final int PAGE_SIZE_GOODS = 20;
    public static final int PAGE_SIZE_PARTY = 500;
    public static final int PAGE_SIZE_WAREHOUSE = 20;
    public static final int PAGE_SIZE_ORDER = 20;
    private static final int MAX_PAGES = 1000;

    private final HycClientRouter clientRouter;
    private final HycSyncAuditService auditService;
    private final GoodsService goodsService;
    private final GoodstypeService goodstypeService;
    private final UnitService unitService;
    private final GoodsUnitService goodsUnitService;
    private final UnitCheckUtils unitCheckUtils;
    private final SupplierService supplierService;
    private final SupplierTypeService supplierTypeService;
    private final InventoryService inventoryService;
    private final DeptService deptService;
    private final CustomerService customerService;
    private final CustomerTypeService customerTypeService;
    private final SettleCustomerService settleCustomerService;
    private final TransactionTemplate transactionTemplate;
    private final HycExternalLinkMapper externalLinkMapper;

    public HycMasterDataSyncService(
            HycClientRouter clientRouter,
            HycSyncAuditService auditService,
            GoodsService goodsService,
            GoodstypeService goodstypeService,
            UnitService unitService,
            GoodsUnitService goodsUnitService,
            UnitCheckUtils unitCheckUtils,
            SupplierService supplierService,
            SupplierTypeService supplierTypeService,
            InventoryService inventoryService,
            DeptService deptService,
            CustomerService customerService,
            CustomerTypeService customerTypeService,
            SettleCustomerService settleCustomerService,
            TransactionTemplate transactionTemplate,
            HycExternalLinkMapper externalLinkMapper
    ) {
        this.clientRouter = clientRouter;
        this.auditService = auditService;
        this.goodsService = goodsService;
        this.goodstypeService = goodstypeService;
        this.unitService = unitService;
        this.goodsUnitService = goodsUnitService;
        this.unitCheckUtils = unitCheckUtils;
        this.supplierService = supplierService;
        this.supplierTypeService = supplierTypeService;
        this.inventoryService = inventoryService;
        this.deptService = deptService;
        this.customerService = customerService;
        this.customerTypeService = customerTypeService;
        this.settleCustomerService = settleCustomerService;
        this.transactionTemplate = transactionTemplate;
        this.externalLinkMapper = externalLinkMapper;
    }

    public HycSyncSummary syncGoods(int enterpriseId, HycConnectionSpec spec, HycMappingTable table, String modifiedSince) {
        HycClient client = clientRouter.route(spec.adapterMode());
        List<HycGoodsRecord> records = fetchAllPages(spec, modifiedSince, PAGE_SIZE_GOODS, client::fetchGoods);
        HycSyncSummary summary = HycSyncSummary.empty();
        for (HycGoodsRecord record : records) {
            if (syncSingleGoods(enterpriseId, record, table)) {
                summary = summary.plusSynced();
            } else {
                summary = summary.plusFailed();
            }
        }
        return summary;
    }

    public boolean syncSingleGoods(int enterpriseId, HycGoodsRecord record, HycMappingTable table) {
        long start = System.currentTimeMillis();
        String key = record.inventoryCode();
        String hash = auditService.payloadHash(record);
        try {
            MappedGoods mapped = HycDomainMapper.mapGoods(record, table);
            transactionTemplate.executeWithoutResult(tx -> {
                Goodstype goodstype = mapped.categoryName() != null
                        ? ensureGoodstype(enterpriseId, mapped.categoryName())
                        : null;
                Unit unit = ensureUnit(enterpriseId, mapped.unitName());

                Goods existing = findExistingGoods(enterpriseId, key);
                Goods entity = existing != null ? existing : new Goods();
                entity.setEnterpriseId(enterpriseId);
                entity.setCode(mapped.code());
                entity.setHycCode(record.inventoryCode());
                entity.setName(mapped.name());
                entity.setJp(PinyinHelperUtils.getPinYinHeadChar(mapped.name()));
                entity.setSpec(mapped.spec());
                entity.setBarCode(mapped.barCode());
                entity.setTaxrate(mapped.taxRate());
                entity.setMaterialTypes(mapped.materialTypes());
                entity.setSaleType(mapped.saleType());
                entity.setStatus(mapped.status());
                entity.setDeleteStatus(0);
                if (goodstype != null) {
                    entity.setGoodsTypeId(goodstype.getId());
                    entity.setGoodsTypePath(goodstype.getPath());
                }

                if (existing == null) {
                    goodsService.save(entity);
                } else {
                    goodsService.updateById(entity);
                }
                ensureBaseGoodsUnit(entity.getId(), unit.getId());

                auditService.upsertIdempotency(
                        enterpriseId, HycBizType.GOODS, key,
                        entity.getId().longValue(), null, hash,
                        HycSyncStatus.SUCCESS, null, false,
                        record.lotCtrlEnabled() ? "{\"lotCtrlEnabled\":true}" : "{\"lotCtrlEnabled\":false}"
                );
            });
            auditService.recordLog(
                    enterpriseId, HycBizType.GOODS, HycSyncDirection.HYC_TO_LANS, key,
                    HycSyncStatus.SUCCESS, 0, record, mapped, null, System.currentTimeMillis() - start
            );
            return true;
        } catch (RuntimeException ex) {
            HycSyncIdempotency failed = auditService.upsertIdempotency(
                    enterpriseId, HycBizType.GOODS, key,
                    null, null, hash,
                    HycSyncStatus.FAILED, ex.getMessage(), true
            );
            auditService.recordLog(
                    enterpriseId, HycBizType.GOODS, HycSyncDirection.HYC_TO_LANS, key,
                    HycSyncStatus.FAILED, failed.getRetryCount(), record, null, ex.getMessage(),
                    System.currentTimeMillis() - start
            );
            return false;
        }
    }

    public HycSyncSummary syncSuppliers(int enterpriseId, HycConnectionSpec spec, HycMappingTable table, String modifiedSince) {
        HycClient client = clientRouter.route(spec.adapterMode());
        List<HycSupplierRecord> records = fetchAllPages(spec, modifiedSince, PAGE_SIZE_PARTY, client::fetchSuppliers);
        HycSyncSummary summary = HycSyncSummary.empty();
        for (HycSupplierRecord record : records) {
            if (syncSingleSupplier(enterpriseId, record, table)) {
                summary = summary.plusSynced();
            } else {
                summary = summary.plusFailed();
            }
        }
        return summary;
    }

    public boolean syncSingleSupplier(int enterpriseId, HycSupplierRecord record, HycMappingTable table) {
        long start = System.currentTimeMillis();
        String key = record.supplierCode();
        String hash = auditService.payloadHash(record);
        try {
            MappedSupplier mapped = HycDomainMapper.mapSupplier(record, table);
            transactionTemplate.executeWithoutResult(tx -> {
                SupplierTypes supplierTypeRow = mapped.supplierClassName() != null
                        ? ensureSupplierType(enterpriseId, mapped.supplierClassName())
                        : null;

                Supplier existing = findExistingSupplier(enterpriseId, key);
                Supplier entity = existing != null ? existing : new Supplier();
                entity.setEnterpriseId(enterpriseId);
                entity.setCode(mapped.code());
                entity.setHycCode(record.supplierCode());
                entity.setSupplierName(mapped.supplierName());
                entity.setType(mapped.supplierType());
                if (supplierTypeRow != null) {
                    entity.setSupplierTypeId(supplierTypeRow.getId());
                }
                entity.setLinkman(mapped.linkman());
                entity.setMobile(mapped.mobile());
                entity.setAddress(mapped.address());
                entity.setStatus(mapped.status());
                entity.setDeleteStatus(0);

                if (existing == null) {
                    supplierService.save(entity);
                } else {
                    supplierService.updateById(entity);
                }

                auditService.upsertIdempotency(
                        enterpriseId, HycBizType.SUPPLIER, key,
                        entity.getId().longValue(), null, hash,
                        HycSyncStatus.SUCCESS, null, false
                );
            });
            auditService.recordLog(
                    enterpriseId, HycBizType.SUPPLIER, HycSyncDirection.HYC_TO_LANS, key,
                    HycSyncStatus.SUCCESS, 0, record, mapped, null, System.currentTimeMillis() - start
            );
            return true;
        } catch (RuntimeException ex) {
            HycSyncIdempotency failed = auditService.upsertIdempotency(
                    enterpriseId, HycBizType.SUPPLIER, key,
                    null, null, hash,
                    HycSyncStatus.FAILED, ex.getMessage(), true
            );
            auditService.recordLog(
                    enterpriseId, HycBizType.SUPPLIER, HycSyncDirection.HYC_TO_LANS, key,
                    HycSyncStatus.FAILED, failed.getRetryCount(), record, null, ex.getMessage(),
                    System.currentTimeMillis() - start
            );
            return false;
        }
    }

    public HycSyncSummary syncWarehouses(int enterpriseId, HycConnectionSpec spec, HycMappingTable table, String modifiedSince) {
        HycClient client = clientRouter.route(spec.adapterMode());
        List<HycWarehouseRecord> records = fetchAllPages(spec, modifiedSince, PAGE_SIZE_WAREHOUSE, client::fetchWarehouses);
        HycSyncSummary summary = HycSyncSummary.empty();
        for (HycWarehouseRecord record : records) {
            if (syncSingleWarehouse(enterpriseId, record, table)) {
                summary = summary.plusSynced();
            } else {
                summary = summary.plusFailed();
            }
        }
        return summary;
    }

    public boolean syncSingleWarehouse(int enterpriseId, HycWarehouseRecord record, HycMappingTable table) {
        long start = System.currentTimeMillis();
        String key = record.warehouseCode();
        String hash = auditService.payloadHash(record);
        try {
            MappedWarehouse mapped = HycDomainMapper.mapWarehouse(record, table);
            transactionTemplate.executeWithoutResult(tx -> {
                Dept dept = resolveWarehouseDept(enterpriseId, mapped);

                Inventory existing = findExistingWarehouse(enterpriseId, key);
                Inventory entity = existing != null ? existing : new Inventory();
                entity.setEnterpriseId(enterpriseId);
                // A synced warehouse keeps its local business code once assigned:
                // a native warehouse may already own code == HYC code, in which
                // case a collision-free local code is allocated for the new row.
                entity.setCode(existing != null && !isBlank(existing.getCode())
                        ? existing.getCode()
                        : allocateWarehouseLocalCode(enterpriseId, record.warehouseCode()));
                entity.setHycCode(record.warehouseCode());
                entity.setInventoryName(mapped.inventoryName());
                entity.setDeptId(dept.getId());
                entity.setLinkman(mapped.linkman());
                entity.setMobile(mapped.mobile());
                entity.setStatus(mapped.status());

                if (existing == null) {
                    inventoryService.save(entity);
                } else {
                    inventoryService.updateById(entity);
                }

                auditService.upsertIdempotency(
                        enterpriseId, HycBizType.WAREHOUSE, key,
                        entity.getId().longValue(), null, hash,
                        HycSyncStatus.SUCCESS, null, false
                );
            });
            auditService.recordLog(
                    enterpriseId, HycBizType.WAREHOUSE, HycSyncDirection.HYC_TO_LANS, key,
                    HycSyncStatus.SUCCESS, 0, record, mapped, null, System.currentTimeMillis() - start
            );
            return true;
        } catch (RuntimeException ex) {
            HycSyncIdempotency failed = auditService.upsertIdempotency(
                    enterpriseId, HycBizType.WAREHOUSE, key,
                    null, null, hash,
                    HycSyncStatus.FAILED, ex.getMessage(), true
            );
            auditService.recordLog(
                    enterpriseId, HycBizType.WAREHOUSE, HycSyncDirection.HYC_TO_LANS, key,
                    HycSyncStatus.FAILED, failed.getRetryCount(), record, null, ex.getMessage(),
                    System.currentTimeMillis() - start
            );
            return false;
        }
    }

    public HycSyncSummary syncCustomers(int enterpriseId, HycConnectionSpec spec, HycMappingTable table, String modifiedSince) {
        HycClient client = clientRouter.route(spec.adapterMode());
        List<HycCustomerRecord> records = fetchAllPages(spec, modifiedSince, PAGE_SIZE_PARTY, client::fetchCustomers);
        HycSyncSummary summary = HycSyncSummary.empty();
        for (HycCustomerRecord record : records) {
            if (syncSingleCustomer(enterpriseId, record, table)) {
                summary = summary.plusSynced();
            } else {
                summary = summary.plusFailed();
            }
        }
        return summary;
    }

    public boolean syncSingleCustomer(int enterpriseId, HycCustomerRecord record, HycMappingTable table) {
        long start = System.currentTimeMillis();
        String key = record.customerCode();
        String hash = auditService.payloadHash(record);
        try {
            MappedCustomer mapped = HycDomainMapper.mapCustomer(record, table);
            transactionTemplate.executeWithoutResult(tx -> {
                CustomerType customerType = mapped.customerClass() != null
                        ? ensureCustomerType(enterpriseId, mapped.customerClass())
                        : null;

                Customer existing = findExistingCustomer(enterpriseId, key);
                Customer entity = existing != null ? existing : new Customer();
                entity.setEnterpriseId(enterpriseId);
                entity.setCode(mapped.code());
                entity.setHycCode(record.customerCode());
                entity.setName(mapped.name());
                entity.setJp(PinyinHelperUtils.getPinYinHeadChar(mapped.name()));
                entity.setLinkman(mapped.linkman());
                entity.setMobile(mapped.mobile());
                entity.setAddress(mapped.address());
                entity.setPs(mapped.ps());
                entity.setStatus(mapped.status());
                if (customerType != null) {
                    entity.setCustTypeId(customerType.getId());
                    entity.setCustTypePath(customerType.getPath());
                }

                if (existing == null) {
                    customerService.save(entity);
                } else {
                    customerService.updateById(entity);
                }
                ensureSelfSettleCustomer(entity.getId());

                auditService.upsertIdempotency(
                        enterpriseId, HycBizType.CUSTOMER, key,
                        entity.getId().longValue(), null, hash,
                        HycSyncStatus.SUCCESS, null, false
                );
            });
            auditService.recordLog(
                    enterpriseId, HycBizType.CUSTOMER, HycSyncDirection.HYC_TO_LANS, key,
                    HycSyncStatus.SUCCESS, 0, record, mapped, null, System.currentTimeMillis() - start
            );
            return true;
        } catch (RuntimeException ex) {
            HycSyncIdempotency failed = auditService.upsertIdempotency(
                    enterpriseId, HycBizType.CUSTOMER, key,
                    null, null, hash,
                    HycSyncStatus.FAILED, ex.getMessage(), true
            );
            auditService.recordLog(
                    enterpriseId, HycBizType.CUSTOMER, HycSyncDirection.HYC_TO_LANS, key,
                    HycSyncStatus.FAILED, failed.getRetryCount(), record, null, ex.getMessage(),
                    System.currentTimeMillis() - start
            );
            return false;
        }
    }

    public <T> List<T> fetchAllPages(
            HycConnectionSpec spec,
            String modifiedSince,
            int pageSize,
            BiFunction<HycConnectionSpec, HycPageRequest, HycPage<T>> pageFetcher
    ) {
        List<T> all = new ArrayList<>();
        int pageIndex = 1;
        while (pageIndex <= MAX_PAGES) {
            HycPage<T> page = pageFetcher.apply(spec, HycPageRequest.of(pageIndex, pageSize, modifiedSince));
            all.addAll(page.list());
            if (!page.hasMore()) {
                return all;
            }
            if (page.list().isEmpty()) {
                throw new HycSyncException("PAGINATION_STALLED", "HYC returned empty page with hasMore=true at page " + pageIndex);
            }
            pageIndex++;
        }
        throw new HycSyncException("PAGINATION_TRUNCATED", "HYC pagination exceeded max page limit of " + MAX_PAGES);
    }

    /**
     * Single-record retry lookup: one page request carrying the official {@code code} filter
     * (never a full-table scan). The first row with exactly that code wins; anything else is
     * reported as not found.
     */
    public HycGoodsRecord fetchGoodsByCode(HycConnectionSpec spec, String code) {
        HycPage<HycGoodsRecord> page = clientRouter.route(spec.adapterMode())
                .fetchGoods(spec, HycPageRequest.of(1, PAGE_SIZE_GOODS, null, code));
        return page.list().stream().filter(r -> code.equals(r.inventoryCode())).findFirst()
                .orElseThrow(() -> new HycSyncException("HYC_RECORD_NOT_FOUND", "Goods not found in HYC: " + code));
    }

    public HycSupplierRecord fetchSupplierByCode(HycConnectionSpec spec, String code) {
        HycPage<HycSupplierRecord> page = clientRouter.route(spec.adapterMode())
                .fetchSuppliers(spec, HycPageRequest.of(1, PAGE_SIZE_PARTY, null, code));
        return page.list().stream().filter(r -> code.equals(r.supplierCode())).findFirst()
                .orElseThrow(() -> new HycSyncException("HYC_RECORD_NOT_FOUND", "Supplier not found in HYC: " + code));
    }

    public HycCustomerRecord fetchCustomerByCode(HycConnectionSpec spec, String code) {
        HycPage<HycCustomerRecord> page = clientRouter.route(spec.adapterMode())
                .fetchCustomers(spec, HycPageRequest.of(1, PAGE_SIZE_PARTY, null, code));
        return page.list().stream().filter(r -> code.equals(r.customerCode())).findFirst()
                .orElseThrow(() -> new HycSyncException("HYC_RECORD_NOT_FOUND", "Customer not found in HYC: " + code));
    }

    public HycWarehouseRecord fetchWarehouseByCode(HycConnectionSpec spec, String code) {
        HycPage<HycWarehouseRecord> page = clientRouter.route(spec.adapterMode())
                .fetchWarehouses(spec, HycPageRequest.of(1, PAGE_SIZE_WAREHOUSE, null, code));
        return page.list().stream().filter(r -> code.equals(r.warehouseCode())).findFirst()
                .orElseThrow(() -> new HycSyncException("HYC_RECORD_NOT_FOUND", "Warehouse not found in HYC: " + code));
    }

    private Goods findExistingGoods(int enterpriseId, String hycCode) {
        Long lansId = auditService.findIdempotency(enterpriseId, HycBizType.GOODS, hycCode)
                .map(HycSyncIdempotency::getLansId)
                .orElse(null);
        if (lansId != null) {
            Goods byId = goodsService.getById(lansId.intValue());
            // The idempotency record must point at a row of this tenant that is
            // either not yet bound or already bound to this HYC code.
            if (byId != null && Integer.valueOf(enterpriseId).equals(byId.getEnterpriseId())
                    && ownsHycCode(byId.getHycCode(), hycCode)) {
                return byId;
            }
        }
        Goods byCode = goodsService.getOne(new LambdaQueryWrapper<Goods>()
                .eq(Goods::getEnterpriseId, enterpriseId)
                .eq(Goods::getHycCode, hycCode)
                .last("LIMIT 1"), false);
        if (byCode != null) {
            return byCode;
        }
        return restoreTombstone(
                externalLinkMapper.findDeletedGoodsId(enterpriseId, hycCode),
                id -> externalLinkMapper.restoreDeletedGoods(id, enterpriseId, hycCode),
                id -> goodsService.getById(id.intValue()));
    }

    private Supplier findExistingSupplier(int enterpriseId, String hycCode) {
        Long lansId = auditService.findIdempotency(enterpriseId, HycBizType.SUPPLIER, hycCode)
                .map(HycSyncIdempotency::getLansId)
                .orElse(null);
        if (lansId != null) {
            Supplier byId = supplierService.getById(lansId.intValue());
            if (byId != null && Integer.valueOf(enterpriseId).equals(byId.getEnterpriseId())
                    && ownsHycCode(byId.getHycCode(), hycCode)) {
                return byId;
            }
        }
        Supplier byCode = supplierService.getOne(new LambdaQueryWrapper<Supplier>()
                .eq(Supplier::getEnterpriseId, enterpriseId)
                .eq(Supplier::getHycCode, hycCode)
                .last("LIMIT 1"), false);
        if (byCode != null) {
            return byCode;
        }
        return restoreTombstone(
                externalLinkMapper.findDeletedSupplierId(enterpriseId, hycCode),
                id -> externalLinkMapper.restoreDeletedSupplier(id, enterpriseId, hycCode),
                id -> supplierService.getById(id.intValue()));
    }

    private Inventory findExistingWarehouse(int enterpriseId, String hycCode) {
        Long lansId = auditService.findIdempotency(enterpriseId, HycBizType.WAREHOUSE, hycCode)
                .map(HycSyncIdempotency::getLansId)
                .orElse(null);
        if (lansId != null) {
            Inventory byId = inventoryService.getById(lansId.intValue());
            if (byId != null && Integer.valueOf(enterpriseId).equals(byId.getEnterpriseId())
                    && ownsHycCode(byId.getHycCode(), hycCode)) {
                return byId;
            }
        }
        return inventoryService.getOne(new LambdaQueryWrapper<Inventory>()
                .eq(Inventory::getEnterpriseId, enterpriseId)
                .eq(Inventory::getHycCode, hycCode)
                .last("LIMIT 1"), false);
    }

    private Customer findExistingCustomer(int enterpriseId, String hycCode) {
        Long lansId = auditService.findIdempotency(enterpriseId, HycBizType.CUSTOMER, hycCode)
                .map(HycSyncIdempotency::getLansId)
                .orElse(null);
        if (lansId != null) {
            Customer byId = customerService.getById(lansId.intValue());
            if (byId != null && Integer.valueOf(enterpriseId).equals(byId.getEnterpriseId())
                    && ownsHycCode(byId.getHycCode(), hycCode)) {
                return byId;
            }
        }
        return customerService.getOne(new LambdaQueryWrapper<Customer>()
                .eq(Customer::getEnterpriseId, enterpriseId)
                .eq(Customer::getHycCode, hycCode)
                .last("LIMIT 1"), false);
    }

    /**
     * A row the idempotency record points at may only be reused when it carries
     * no external identity yet, or exactly the identity being synced.
     */
    private static boolean ownsHycCode(String existingHycCode, String hycCode) {
        return existingHycCode == null || existingHycCode.isBlank() || hycCode.equals(existingHycCode);
    }

    /**
     * Revives a logically deleted row that still occupies the tenant's unique
     * {@code (enterpriseId, hycCode)} key, so a re-sync updates it in place
     * instead of failing on the unique key with a second insert.
     */
    private static <T> T restoreTombstone(
            Long tombstoneId,
            java.util.function.ToLongFunction<Long> restore,
            java.util.function.Function<Long, T> reloader
    ) {
        if (tombstoneId == null || restore.applyAsLong(tombstoneId) != 1L) {
            return null;
        }
        return reloader.apply(tombstoneId);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static final int MAX_WAREHOUSE_CODE_ATTEMPTS = 500;

    /**
     * First free local warehouse business code: the HYC code itself, then
     * {@code <HYC code>-HYC}, {@code <HYC code>-HYC-2}, ...
     */
    private String allocateWarehouseLocalCode(int enterpriseId, String hycCode) {
        String candidate = hycCode;
        for (int attempt = 0; attempt < MAX_WAREHOUSE_CODE_ATTEMPTS; attempt++) {
            if (externalLinkMapper.countWarehouseCodeConflicts(enterpriseId, candidate, hycCode) == 0) {
                return candidate;
            }
            candidate = attempt == 0 ? hycCode + "-HYC" : hycCode + "-HYC-" + (attempt + 1);
        }
        throw new HycSyncException(
                "WAREHOUSE_CODE_CONFLICT",
                "No free local warehouse code for hycCode=" + hycCode + " in enterpriseId=" + enterpriseId
        );
    }

    private Goodstype ensureGoodstype(int enterpriseId, String categoryName) {
        Goodstype existing = goodstypeService.getOne(new LambdaQueryWrapper<Goodstype>()
                .eq(Goodstype::getEnterpriseId, enterpriseId)
                .eq(Goodstype::getName, categoryName)
                .last("LIMIT 1"), false);
        if (existing != null) {
            return existing;
        }
        Goodstype created = new Goodstype();
        created.setEnterpriseId(enterpriseId);
        created.setName(categoryName);
        created.setParentId(0);
        created.setStatus(1);
        created.setDeleteStatus(0);
        goodstypeService.save(created);
        created.setPath(String.valueOf(created.getId()));
        goodstypeService.updateById(created);
        return created;
    }

    private Unit ensureUnit(int enterpriseId, String unitName) {
        Unit existing = unitService.getOne(new LambdaQueryWrapper<Unit>()
                .eq(Unit::getName, unitName)
                .and(w -> w.eq(Unit::isEditable, false).or().eq(Unit::getEnterpriseId, enterpriseId))
                .last("LIMIT 1"), false);
        if (existing != null) {
            return existing;
        }
        Unit created = new Unit();
        created.setName(unitName);
        created.setEditable(true);
        created.setEnterpriseId(enterpriseId);
        created.setDeleteStatus(0);
        created.setParentId(resolveUnitParentId(enterpriseId, unitName));
        unitService.save(created);
        return created;
    }

    private Integer resolveUnitParentId(int enterpriseId, String unitName) {
        String parentName = unitCheckUtils.isWeightType(unitName) ? "重量" : "数量";
        Unit parent = unitService.getOne(new LambdaQueryWrapper<Unit>()
                .eq(Unit::getName, parentName)
                .and(w -> w.eq(Unit::isEditable, false).or().eq(Unit::getEnterpriseId, enterpriseId))
                .last("LIMIT 1"), false);
        return parent != null ? parent.getId() : 0;
    }

    private void ensureBaseGoodsUnit(Integer goodsId, Integer unitId) {
        GoodsUnit existing = goodsUnitService.getOne(new LambdaQueryWrapper<GoodsUnit>()
                .eq(GoodsUnit::getGoodId, goodsId)
                .eq(GoodsUnit::getType, GoodsUnitType.BASE.getType())
                .last("LIMIT 1"), false);
        if (existing == null) {
            GoodsUnit created = new GoodsUnit();
            created.setGoodId(goodsId);
            created.setUnitBaseId(unitId);
            created.setUnitId(unitId);
            created.setRatio(BigDecimal.ONE);
            created.setType(GoodsUnitType.BASE.getType());
            goodsUnitService.save(created);
            return;
        }
        if (!unitId.equals(existing.getUnitBaseId()) || !unitId.equals(existing.getUnitId())) {
            goodsUnitService.lambdaUpdate()
                    .eq(GoodsUnit::getGoodId, goodsId)
                    .eq(GoodsUnit::getType, GoodsUnitType.BASE.getType())
                    .set(GoodsUnit::getUnitBaseId, unitId)
                    .set(GoodsUnit::getUnitId, unitId)
                    .set(GoodsUnit::getRatio, BigDecimal.ONE)
                    .update();
        }
    }

    private SupplierTypes ensureSupplierType(int enterpriseId, String className) {
        SupplierTypes existing = supplierTypeService.getOne(new LambdaQueryWrapper<SupplierTypes>()
                .eq(SupplierTypes::getEnterpriseId, enterpriseId)
                .eq(SupplierTypes::getName, className)
                .last("LIMIT 1"), false);
        if (existing != null) {
            return existing;
        }
        SupplierTypes created = new SupplierTypes();
        created.setEnterpriseId(enterpriseId);
        created.setName(className);
        created.setParentId(0);
        created.setStatus(1);
        created.setDeleteStatus(0);
        supplierTypeService.save(created);
        created.setPath(String.valueOf(created.getId()));
        supplierTypeService.updateById(created);
        return created;
    }

    private Dept resolveWarehouseDept(int enterpriseId, MappedWarehouse mapped) {
        Dept byName = deptService.getOne(new LambdaQueryWrapper<Dept>()
                .eq(Dept::getEnterpriseId, enterpriseId)
                .eq(Dept::getDeptName, mapped.orgName())
                .last("LIMIT 1"), false);
        if (byName != null) {
            return byName;
        }
        if (mapped.deptType() != null) {
            Dept byType = deptService.getOne(new LambdaQueryWrapper<Dept>()
                    .eq(Dept::getEnterpriseId, enterpriseId)
                    .eq(Dept::getType, mapped.deptType())
                    .orderByAsc(Dept::getId)
                    .last("LIMIT 1"), false);
            if (byType != null) {
                return byType;
            }
        }
        throw new HycSyncException(
                "WAREHOUSE_DEPT_NOT_FOUND",
                "No matching dept for warehouseClass=" + mapped.warehouseClass()
                        + " (orgName=" + mapped.orgName() + ", deptType=" + mapped.deptType()
                        + ") in enterpriseId=" + enterpriseId
        );
    }

    private CustomerType ensureCustomerType(int enterpriseId, String className) {
        CustomerType existing = customerTypeService.getOne(new LambdaQueryWrapper<CustomerType>()
                .eq(CustomerType::getEnterpriseId, enterpriseId)
                .eq(CustomerType::getName, className)
                .last("LIMIT 1"), false);
        if (existing != null) {
            return existing;
        }
        CustomerType created = new CustomerType();
        created.setEnterpriseId(enterpriseId);
        created.setName(className);
        created.setParentId(0);
        customerTypeService.save(created);
        created.setPath(String.valueOf(created.getId()));
        customerTypeService.updateById(created);
        return created;
    }

    private void ensureSelfSettleCustomer(Integer customerId) {
        SettleCustomer existing = settleCustomerService.getOne(new LambdaQueryWrapper<SettleCustomer>()
                .eq(SettleCustomer::getCustomerId, customerId)
                .eq(SettleCustomer::getSettleCustomerId, customerId)
                .last("LIMIT 1"), false);
        if (existing == null) {
            SettleCustomer self = new SettleCustomer();
            self.setCustomerId(customerId);
            self.setSettleCustomerId(customerId);
            settleCustomerService.save(self);
        }
    }
}
