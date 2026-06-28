import type { ReactNode } from "react";
import {
  AppstoreOutlined,
  AuditOutlined,
  BarcodeOutlined,
  CalendarOutlined,
  DatabaseOutlined,
  ShopOutlined,
  HomeOutlined,
  HistoryOutlined,
  LockOutlined,
  PercentageOutlined,
  SafetyOutlined,
  ShoppingCartOutlined,
  SolutionOutlined,
  TagsOutlined,
  TeamOutlined,
  UserOutlined,
  AimOutlined,
} from "@ant-design/icons";

export type ResourceFieldType =
  | "input"
  | "password"
  | "textarea"
  | "number"
  | "select"
  | "multiselect"
  | "datetime"
  | "switch";

export type ResourceOption = {
  label: string;
  value: string | number | boolean;
};

export type ResourceField = {
  name: string;
  label: string;
  type: ResourceFieldType;
  required?: boolean;
  placeholder?: string;
  help?: string;
  options?: ResourceOption[];
};

export type ResourceColumn = {
  title: string;
  dataIndex?: string | string[];
  type?: "text" | "date" | "money" | "status" | "tags" | "boolean";
  render?: (record: any) => ReactNode;
};

export type ResourceAction = {
  label: string;
  method: "post" | "patch" | "delete";
  path: (record: any) => string;
  body?: (record: any) => unknown;
  confirm?: string;
  danger?: boolean;
};

export type ResourceConfig = {
  name: string;
  path: string;
  label: string;
  icon?: ReactNode;
  parent?: string;
  listColumns: ResourceColumn[];
  searchFields?: ResourceField[];
  formFields?: ResourceField[];
  showFields?: ResourceColumn[];
  creatable?: boolean;
  editable?: boolean;
  deletable?: boolean;
  customActions?: ResourceAction[];
};

const statusOptions = (values: string[]) =>
  values.map((value) => ({ label: value, value }));

export const menuCategoryConfigs = [
  {
    name: "catalog",
    path: "catalog",
    label: "Catalog",
    icon: <AppstoreOutlined />,
  },
  {
    name: "sales",
    path: "sales",
    label: "Sales",
    icon: <ShoppingCartOutlined />,
  },
  {
    name: "marketing",
    path: "marketing",
    label: "Marketing",
    icon: <PercentageOutlined />,
  },
  {
    name: "administration",
    path: "administration",
    label: "Administration",
    icon: <TeamOutlined />,
  },
  {
    name: "system",
    path: "system",
    label: "System",
    icon: <AuditOutlined />,
  },
] as const;

export const resourceConfigs: ResourceConfig[] = [
  {
    name: "products-commercial",
    path: "products-commercial",
    label: "Products",
    icon: <AppstoreOutlined />,
    parent: "catalog",
    creatable: true,
    editable: true,
    deletable: true,
    searchFields: [
      { name: "keyword", label: "Keyword", type: "input" },
      { name: "brand", label: "Brand", type: "input" },
      { name: "categoryId", label: "Category ID", type: "input" },
      {
        name: "status",
        label: "Status",
        type: "select",
        options: statusOptions(["ACTIVE", "INACTIVE", "DELETED"]),
      },
    ],
    formFields: [
      { name: "productCode", label: "Product code", type: "input", required: true },
      { name: "brand", label: "Brand", type: "input" },
      { name: "categoryId", label: "Category ID", type: "input" },
    ],
    listColumns: [
      { title: "ID", dataIndex: "id" },
      { title: "Product Code", dataIndex: "productCode" },
      { title: "Brand", dataIndex: "brand" },
      { title: "Category", dataIndex: "categoryId" },
      { title: "Status", dataIndex: "status", type: "status" },
      { title: "Source", dataIndex: "source", type: "text" },
      {
        title: "Current Price",
        render: (record) => record?.currentPrice?.currentPrice ?? record?.currentPrice?.basePrice ?? "-",
      },
      { title: "Created", dataIndex: "createdAt", type: "date" },
    ],
    showFields: [
      { title: "ID", dataIndex: "id" },
      { title: "Product Code", dataIndex: "productCode" },
      { title: "Brand", dataIndex: "brand" },
      { title: "Category", dataIndex: "categoryId" },
      { title: "Status", dataIndex: "status", type: "status" },
      { title: "Source", dataIndex: "source" },
      { title: "External Product", dataIndex: "externalProductId" },
      { title: "Created", dataIndex: "createdAt", type: "date" },
      { title: "Updated", dataIndex: "updatedAt", type: "date" },
    ],
    customActions: [
      {
        label: "Activate",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/products-commercial/${record.id}/activate`,
        confirm: "Activate this product?",
      },
      {
        label: "Deactivate",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/products-commercial/${record.id}/deactivate`,
        confirm: "Deactivate this product?",
      },
    ],
  },
  {
    name: "skus",
    path: "skus",
    label: "SKUs",
    icon: <BarcodeOutlined />,
    parent: "catalog",
    creatable: true,
    editable: true,
    deletable: true,
    searchFields: [
      { name: "keyword", label: "Keyword", type: "input" },
      { name: "productId", label: "Product ID", type: "input" },
      {
        name: "status",
        label: "Status",
        type: "select",
        options: statusOptions(["ACTIVE", "INACTIVE", "DISCONTINUED", "DELETED"]),
      },
    ],
    formFields: [
      { name: "productId", label: "Product ID", type: "input", required: true },
      { name: "skuCode", label: "SKU code", type: "input", required: true },
      { name: "name", label: "Name", type: "input", required: true },
      { name: "barcode", label: "Barcode", type: "input" },
      { name: "color", label: "Color", type: "input" },
      { name: "size", label: "Size", type: "input" },
      { name: "sellable", label: "Sellable", type: "switch" },
      { name: "currency", label: "Currency", type: "select", options: statusOptions(["VND"]) },
      { name: "basePrice", label: "Base price", type: "number", required: true },
      { name: "salePrice", label: "Sale price", type: "number" },
      { name: "effectiveFrom", label: "Effective from", type: "datetime" },
      { name: "effectiveTo", label: "Effective to", type: "datetime" },
      {
        name: "source",
        label: "Source",
        type: "select",
        options: statusOptions(["MANUAL", "D365"]),
      },
    ],
    listColumns: [
      { title: "ID", dataIndex: "id" },
      { title: "SKU Code", dataIndex: "skuCode" },
      { title: "Product", dataIndex: "productId" },
      { title: "Name", dataIndex: "name" },
      { title: "Status", dataIndex: "status", type: "status" },
      { title: "Sellable", dataIndex: "sellable", type: "boolean" },
      { title: "Currency", dataIndex: "currency" },
      { title: "Base Price", dataIndex: "basePrice", type: "money" },
      { title: "Sale Price", dataIndex: "salePrice", type: "money" },
      { title: "Current Price", dataIndex: "currentPrice", type: "money" },
      { title: "Created", dataIndex: "createdAt", type: "date" },
    ],
    showFields: [
      { title: "ID", dataIndex: "id" },
      { title: "Product ID", dataIndex: "productId" },
      { title: "SKU Code", dataIndex: "skuCode" },
      { title: "Barcode", dataIndex: "barcode" },
      { title: "Name", dataIndex: "name" },
      { title: "Color", dataIndex: "color" },
      { title: "Size", dataIndex: "size" },
      { title: "Status", dataIndex: "status", type: "status" },
      { title: "Sellable", dataIndex: "sellable", type: "boolean" },
      { title: "Currency", dataIndex: "currency" },
      { title: "Base Price", dataIndex: "basePrice", type: "money" },
      { title: "Sale Price", dataIndex: "salePrice", type: "money" },
      { title: "Current Price", dataIndex: "currentPrice", type: "money" },
      { title: "Effective From", dataIndex: "effectiveFrom", type: "date" },
      { title: "Effective To", dataIndex: "effectiveTo", type: "date" },
      { title: "Source", dataIndex: "source" },
    ],
    customActions: [
      {
        label: "Set Active",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/skus/${record.id}/status`,
        body: () => ({ status: "ACTIVE" }),
      },
      {
        label: "Set Inactive",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/skus/${record.id}/status`,
        body: () => ({ status: "INACTIVE" }),
      },
    ],
  },
  {
    name: "inventory-snapshots",
    path: "inventory-snapshots",
    label: "Inventory",
    icon: <DatabaseOutlined />,
    parent: "catalog",
    creatable: true,
    deletable: false,
    searchFields: [
      { name: "warehouseCode", label: "Warehouse Code", type: "input" },
      {
        name: "source",
        label: "Source",
        type: "select",
        options: statusOptions(["D365", "MANUAL", "SYSTEM"]),
      },
    ],
    formFields: [
      { name: "skuId", label: "SKU ID", type: "input", required: true },
      { name: "warehouseCode", label: "Warehouse Code", type: "input" },
      { name: "d365Stock", label: "D365 Stock", type: "number" },
      { name: "reservedStock", label: "Reserved Stock", type: "number" },
      { name: "safetyStock", label: "Safety Stock", type: "number" },
      { name: "source", label: "Source", type: "select", options: statusOptions(["D365", "MANUAL", "SYSTEM"]) },
    ],
    listColumns: [
      { title: "ID", dataIndex: "id" },
      { title: "SKU ID", dataIndex: "skuId" },
      { title: "Warehouse", dataIndex: "warehouseCode" },
      { title: "Available", dataIndex: "availableStock", type: "money" },
      { title: "Reserved", dataIndex: "reservedStock", type: "money" },
      { title: "Safety", dataIndex: "safetyStock", type: "money" },
      { title: "Source", dataIndex: "source" },
      { title: "Synced", dataIndex: "syncedAt", type: "date" },
    ],
  },
  {
    name: "virtual-stock-rules",
    path: "virtual-stock-rules",
    label: "Virtual Stock Rules",
    icon: <SafetyOutlined />,
    parent: "catalog",
    creatable: true,
    editable: true,
    deletable: true,
    searchFields: [
      { name: "skuId", label: "SKU ID", type: "input" },
      { name: "ruleName", label: "Rule Name", type: "input" },
      {
        name: "status",
        label: "Status",
        type: "select",
        options: statusOptions(["ACTIVE", "INACTIVE", "EXPIRED"]),
      },
    ],
    formFields: [
      { name: "skuId", label: "SKU ID", type: "input", required: true },
      { name: "ruleName", label: "Rule Name", type: "input", required: true },
      { name: "safetyStock", label: "Safety Stock", type: "number" },
      { name: "campaignReservedStock", label: "Campaign Reserved Stock", type: "number" },
      { name: "maxSellableStock", label: "Max Sellable Stock", type: "number" },
      { name: "startsAt", label: "Starts At", type: "datetime" },
      { name: "endsAt", label: "Ends At", type: "datetime" },
    ],
    listColumns: [
      { title: "ID", dataIndex: "id" },
      { title: "SKU ID", dataIndex: "skuId" },
      { title: "Rule Name", dataIndex: "ruleName" },
      { title: "Safety Stock", dataIndex: "safetyStock", type: "money" },
      { title: "Campaign", dataIndex: "campaignReservedStock", type: "money" },
      { title: "Max Sellable", dataIndex: "maxSellableStock", type: "money" },
      { title: "Status", dataIndex: "status", type: "status" },
      { title: "Starts", dataIndex: "startsAt", type: "date" },
      { title: "Ends", dataIndex: "endsAt", type: "date" },
    ],
    customActions: [
      {
        label: "Set Active",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/virtual-stock-rules/${record.id}/status`,
        body: () => ({ status: "ACTIVE" }),
      },
      {
        label: "Set Inactive",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/virtual-stock-rules/${record.id}/status`,
        body: () => ({ status: "INACTIVE" }),
      },
    ],
  },
  {
    name: "customers",
    path: "customers",
    label: "Customers",
    icon: <UserOutlined />,
    parent: "catalog",
    creatable: true,
    editable: true,
    deletable: true,
    searchFields: [
      { name: "keyword", label: "Keyword", type: "input" },
      {
        name: "status",
        label: "Status",
        type: "select",
        options: statusOptions(["ACTIVE", "INACTIVE", "BLOCKED"]),
      },
    ],
    formFields: [
      { name: "phone", label: "Phone", type: "input" },
      { name: "email", label: "Email", type: "input" },
      { name: "fullName", label: "Full name", type: "input" },
    ],
    listColumns: [
      { title: "ID", dataIndex: "id" },
      { title: "Full Name", dataIndex: "fullName" },
      { title: "Phone", dataIndex: "phone" },
      { title: "Email", dataIndex: "email" },
      { title: "Status", dataIndex: "status", type: "status" },
      { title: "Created", dataIndex: "createdAt", type: "date" },
    ],
    showFields: [
      { title: "ID", dataIndex: "id" },
      { title: "Full Name", dataIndex: "fullName" },
      { title: "Phone", dataIndex: "phone" },
      { title: "Email", dataIndex: "email" },
      { title: "Status", dataIndex: "status", type: "status" },
      { title: "Created", dataIndex: "createdAt", type: "date" },
      { title: "Updated", dataIndex: "updatedAt", type: "date" },
    ],
    customActions: [
      {
        label: "Activate",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/customers/${record.id}/status`,
        body: () => ({ status: "ACTIVE" }),
      },
      {
        label: "Block",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/customers/${record.id}/status`,
        body: () => ({ status: "BLOCKED" }),
      },
    ],
  },
  {
    name: "customer-addresses",
    path: "customer-addresses",
    label: "Customer Addresses",
    icon: <HomeOutlined />,
    parent: "catalog",
    creatable: true,
    editable: true,
    deletable: true,
    searchFields: [
      { name: "customerId", label: "Customer ID", type: "input" },
      { name: "receiverPhone", label: "Receiver Phone", type: "input" },
    ],
    formFields: [
      { name: "customerId", label: "Customer ID", type: "input", required: true },
      { name: "receiverName", label: "Receiver Name", type: "input", required: true },
      { name: "receiverPhone", label: "Receiver Phone", type: "input", required: true },
      { name: "province", label: "Province", type: "input" },
      { name: "district", label: "District", type: "input" },
      { name: "ward", label: "Ward", type: "input" },
      { name: "addressLine", label: "Address Line", type: "textarea", required: true },
      { name: "defaultAddress", label: "Default Address", type: "switch" },
    ],
    listColumns: [
      { title: "ID", dataIndex: "id" },
      { title: "Customer ID", dataIndex: "customerId" },
      { title: "Receiver", dataIndex: "receiverName" },
      { title: "Phone", dataIndex: "receiverPhone" },
      { title: "Default", dataIndex: "defaultAddress", type: "boolean" },
      { title: "Address", dataIndex: "addressLine" },
      { title: "Created", dataIndex: "createdAt", type: "date" },
    ],
    customActions: [
      {
        label: "Set Default",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/customer-addresses/${record.id}/default`,
      },
    ],
  },
  {
    name: "carts",
    path: "carts",
    label: "Carts",
    icon: <ShoppingCartOutlined />,
    parent: "sales",
    deletable: false,
    listColumns: [
      { title: "ID", dataIndex: "id" },
      { title: "Customer ID", dataIndex: "customerId" },
      { title: "Status", dataIndex: "status", type: "status" },
      { title: "Coupon", dataIndex: "couponCode" },
      { title: "Total", dataIndex: "totalAmount", type: "money" },
      { title: "Created", dataIndex: "createdAt", type: "date" },
    ],
    showFields: [
      { title: "ID", dataIndex: "id" },
      { title: "Customer ID", dataIndex: "customerId" },
      { title: "Guest Token", dataIndex: "guestToken" },
      { title: "Status", dataIndex: "status", type: "status" },
      { title: "Coupon", dataIndex: "couponCode" },
      { title: "Subtotal", dataIndex: "subtotalAmount", type: "money" },
      { title: "Item Discount", dataIndex: "itemDiscountAmount", type: "money" },
      { title: "Cart Discount", dataIndex: "cartDiscountAmount", type: "money" },
      { title: "Total Discount", dataIndex: "totalDiscountAmount", type: "money" },
      { title: "Total", dataIndex: "totalAmount", type: "money" },
      { title: "Expires", dataIndex: "expiresAt", type: "date" },
      { title: "Items", dataIndex: "items" },
    ],
    customActions: [
      {
        label: "Expire",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/carts/${record.id}/expire`,
      },
      {
        label: "Mark Checked Out",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/carts/${record.id}/checked-out`,
      },
    ],
  },
  {
    name: "checkout-sessions",
    path: "checkout-sessions",
    label: "Checkout Sessions",
    icon: <ShopOutlined />,
    parent: "sales",
    creatable: true,
    deletable: false,
    formFields: [
      { name: "cartId", label: "Cart ID", type: "input", required: true },
      { name: "customerId", label: "Customer ID", type: "input" },
      { name: "shippingFee", label: "Shipping Fee", type: "number" },
      { name: "installFee", label: "Install Fee", type: "number" },
      { name: "expiresAt", label: "Expires At", type: "datetime" },
    ],
    searchFields: [
      { name: "cartId", label: "Cart ID", type: "input" },
      { name: "customerId", label: "Customer ID", type: "input" },
      {
        name: "status",
        label: "Status",
        type: "select",
        options: statusOptions(["PREPARED", "RESERVED", "COMPLETED", "EXPIRED", "CANCELLED"]),
      },
    ],
    listColumns: [
      { title: "ID", dataIndex: "id" },
      { title: "Session Code", dataIndex: "sessionCode" },
      { title: "Cart ID", dataIndex: "cartId" },
      { title: "Customer ID", dataIndex: "customerId" },
      { title: "Status", dataIndex: "status", type: "status" },
      { title: "Total", dataIndex: "totalAmount", type: "money" },
      { title: "Reserved Until", dataIndex: "reservedUntil", type: "date" },
      { title: "Expires", dataIndex: "expiresAt", type: "date" },
    ],
    showFields: [
      { title: "ID", dataIndex: "id" },
      { title: "Session Code", dataIndex: "sessionCode" },
      { title: "Cart ID", dataIndex: "cartId" },
      { title: "Customer ID", dataIndex: "customerId" },
      { title: "Status", dataIndex: "status", type: "status" },
      { title: "Subtotal", dataIndex: "subtotalAmount", type: "money" },
      { title: "Discount", dataIndex: "discountAmount", type: "money" },
      { title: "Shipping Fee", dataIndex: "shippingFee", type: "money" },
      { title: "Install Fee", dataIndex: "installFee", type: "money" },
      { title: "Total", dataIndex: "totalAmount", type: "money" },
      { title: "Coupon", dataIndex: "couponCode" },
      { title: "Reserved Until", dataIndex: "reservedUntil", type: "date" },
      { title: "Expires", dataIndex: "expiresAt", type: "date" },
      { title: "Items", dataIndex: "items" },
    ],
    customActions: [
      {
        label: "Reserve",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/checkout-sessions/${record.id}/reserve`,
        body: () => ({ reservedUntil: new Date(Date.now() + 15 * 60 * 1000).toISOString() }),
      },
      {
        label: "Complete",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/checkout-sessions/${record.id}/complete`,
      },
      {
        label: "Cancel",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/checkout-sessions/${record.id}/cancel`,
      },
      {
        label: "Expire",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/checkout-sessions/${record.id}/expire`,
      },
    ],
  },
  {
    name: "bookings",
    path: "bookings",
    label: "Bookings",
    icon: <CalendarOutlined />,
    parent: "sales",
    creatable: true,
    editable: true,
    deletable: false,
    searchFields: [
      { name: "customerId", label: "Customer ID", type: "input" },
      { name: "phone", label: "Phone", type: "input" },
      { name: "email", label: "Email", type: "input" },
      { name: "showroomCode", label: "Showroom Code", type: "input" },
      {
        name: "status",
        label: "Status",
        type: "select",
        options: statusOptions([
          "PENDING_CONFIRMATION",
          "CONFIRMED",
          "COMPLETED",
          "CANCELLED",
          "NO_SHOW",
        ]),
      },
    ],
    formFields: [
      { name: "customerId", label: "Customer ID", type: "input" },
      { name: "fullName", label: "Full name", type: "input", required: true },
      { name: "phone", label: "Phone", type: "input", required: true },
      { name: "email", label: "Email", type: "input" },
      { name: "showroomCode", label: "Showroom Code", type: "input" },
      { name: "preferredTime", label: "Preferred Time", type: "datetime" },
      { name: "note", label: "Note", type: "textarea" },
      { name: "utmSource", label: "UTM Source", type: "input" },
      { name: "utmMedium", label: "UTM Medium", type: "input" },
      { name: "utmCampaign", label: "UTM Campaign", type: "input" },
    ],
    listColumns: [
      { title: "ID", dataIndex: "id" },
      { title: "Full Name", dataIndex: "fullName" },
      { title: "Phone", dataIndex: "phone" },
      { title: "Showroom", dataIndex: "showroomCode" },
      { title: "Status", dataIndex: "status", type: "status" },
      { title: "Preferred Time", dataIndex: "preferredTime", type: "date" },
      { title: "Created", dataIndex: "createdAt", type: "date" },
    ],
    showFields: [
      { title: "ID", dataIndex: "id" },
      { title: "Full Name", dataIndex: "fullName" },
      { title: "Phone", dataIndex: "phone" },
      { title: "Email", dataIndex: "email" },
      { title: "Showroom", dataIndex: "showroomCode" },
      { title: "Preferred Time", dataIndex: "preferredTime", type: "date" },
      { title: "Note", dataIndex: "note" },
      { title: "Status", dataIndex: "status", type: "status" },
      { title: "UTM Source", dataIndex: "utmSource" },
      { title: "UTM Medium", dataIndex: "utmMedium" },
      { title: "UTM Campaign", dataIndex: "utmCampaign" },
    ],
    customActions: [
      {
        label: "Confirm",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/bookings/${record.id}/status`,
        body: () => ({ status: "CONFIRMED" }),
      },
      {
        label: "Complete",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/bookings/${record.id}/status`,
        body: () => ({ status: "COMPLETED" }),
      },
      {
        label: "Cancel",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/bookings/${record.id}/status`,
        body: () => ({ status: "CANCELLED" }),
      },
    ],
  },
  {
    name: "leads",
    path: "leads",
    label: "Leads",
    icon: <SolutionOutlined />,
    parent: "sales",
    creatable: true,
    editable: true,
    deletable: false,
    searchFields: [
      { name: "customerId", label: "Customer ID", type: "input" },
      { name: "phone", label: "Phone", type: "input" },
      { name: "email", label: "Email", type: "input" },
      { name: "productCode", label: "Product Code", type: "input" },
      {
        name: "status",
        label: "Status",
        type: "select",
        options: statusOptions(["NEW", "ASSIGNED", "CONTACTED", "QUALIFIED", "CLOSED", "CANCELLED"]),
      },
    ],
    formFields: [
      { name: "customerId", label: "Customer ID", type: "input" },
      { name: "fullName", label: "Full name", type: "input", required: true },
      { name: "phone", label: "Phone", type: "input", required: true },
      { name: "email", label: "Email", type: "input" },
      { name: "productCode", label: "Product Code", type: "input" },
      { name: "message", label: "Message", type: "textarea" },
      { name: "utmSource", label: "UTM Source", type: "input" },
      { name: "utmMedium", label: "UTM Medium", type: "input" },
      { name: "utmCampaign", label: "UTM Campaign", type: "input" },
    ],
    listColumns: [
      { title: "ID", dataIndex: "id" },
      { title: "Full Name", dataIndex: "fullName" },
      { title: "Phone", dataIndex: "phone" },
      { title: "Product", dataIndex: "productCode" },
      { title: "Status", dataIndex: "status", type: "status" },
      { title: "Assigned Sales", dataIndex: "assignedSalesCode" },
      { title: "Created", dataIndex: "createdAt", type: "date" },
    ],
    showFields: [
      { title: "ID", dataIndex: "id" },
      { title: "Full Name", dataIndex: "fullName" },
      { title: "Phone", dataIndex: "phone" },
      { title: "Email", dataIndex: "email" },
      { title: "Product Code", dataIndex: "productCode" },
      { title: "Message", dataIndex: "message" },
      { title: "Status", dataIndex: "status", type: "status" },
      { title: "Assigned Sales", dataIndex: "assignedSalesCode" },
    ],
    customActions: [
      {
        label: "Assign",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/leads/${record.id}/status`,
        body: () => ({ status: "ASSIGNED" }),
      },
      {
        label: "Contacted",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/leads/${record.id}/status`,
        body: () => ({ status: "CONTACTED" }),
      },
      {
        label: "Qualified",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/leads/${record.id}/status`,
        body: () => ({ status: "QUALIFIED" }),
      },
      {
        label: "Closed",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/leads/${record.id}/status`,
        body: () => ({ status: "CLOSED" }),
      },
      {
        label: "Cancel",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/leads/${record.id}/status`,
        body: () => ({ status: "CANCELLED" }),
      },
    ],
  },
  {
    name: "promotions",
    path: "promotions",
    label: "Promotions",
    icon: <PercentageOutlined />,
    parent: "marketing",
    creatable: true,
    editable: true,
    deletable: true,
    searchFields: [
      { name: "keyword", label: "Keyword", type: "input" },
      {
        name: "status",
        label: "Status",
        type: "select",
        options: statusOptions(["ACTIVE", "INACTIVE", "EXPIRED"]),
      },
    ],
    formFields: [
      { name: "promotionCode", label: "Promotion code", type: "input", required: true },
      { name: "name", label: "Name", type: "input", required: true },
      { name: "description", label: "Description", type: "textarea" },
      {
        name: "discountType",
        label: "Discount Type",
        type: "select",
        options: statusOptions(["PERCENTAGE", "FIXED_AMOUNT"]),
      },
      { name: "discountValue", label: "Discount Value", type: "number", required: true },
      { name: "maxDiscountAmount", label: "Max Discount Amount", type: "number" },
      { name: "minOrderAmount", label: "Min Order Amount", type: "number" },
      { name: "startsAt", label: "Starts At", type: "datetime" },
      { name: "endsAt", label: "Ends At", type: "datetime" },
    ],
    listColumns: [
      { title: "ID", dataIndex: "id" },
      { title: "Code", dataIndex: "promotionCode" },
      { title: "Name", dataIndex: "name" },
      { title: "Discount Type", dataIndex: "discountType" },
      { title: "Discount Value", dataIndex: "discountValue", type: "money" },
      { title: "Status", dataIndex: "status", type: "status" },
      { title: "Starts", dataIndex: "startsAt", type: "date" },
      { title: "Ends", dataIndex: "endsAt", type: "date" },
    ],
    customActions: [
      {
        label: "Activate",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/promotions/${record.id}/status`,
        body: () => ({ status: "ACTIVE" }),
      },
      {
        label: "Deactivate",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/promotions/${record.id}/status`,
        body: () => ({ status: "INACTIVE" }),
      },
    ],
  },
  {
    name: "coupons",
    path: "coupons",
    label: "Coupons",
    icon: <TagsOutlined />,
    parent: "marketing",
    creatable: true,
    editable: true,
    deletable: true,
    searchFields: [
      { name: "promotionId", label: "Promotion ID", type: "input" },
      {
        name: "status",
        label: "Status",
        type: "select",
        options: statusOptions(["ACTIVE", "INACTIVE", "EXHAUSTED", "EXPIRED"]),
      },
    ],
    formFields: [
      { name: "promotionId", label: "Promotion ID", type: "input" },
      { name: "couponCode", label: "Coupon code", type: "input", required: true },
      { name: "totalQuota", label: "Total Quota", type: "number" },
      { name: "perCustomerLimit", label: "Per Customer Limit", type: "number" },
      { name: "startsAt", label: "Starts At", type: "datetime" },
      { name: "endsAt", label: "Ends At", type: "datetime" },
    ],
    listColumns: [
      { title: "ID", dataIndex: "id" },
      { title: "Code", dataIndex: "couponCode" },
      { title: "Promotion ID", dataIndex: "promotionId" },
      { title: "Total Quota", dataIndex: "totalQuota", type: "money" },
      { title: "Used Count", dataIndex: "usedCount", type: "money" },
      { title: "Status", dataIndex: "status", type: "status" },
      { title: "Starts", dataIndex: "startsAt", type: "date" },
      { title: "Ends", dataIndex: "endsAt", type: "date" },
    ],
    customActions: [
      {
        label: "Activate",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/coupons/${record.id}/status`,
        body: () => ({ status: "ACTIVE" }),
      },
      {
        label: "Deactivate",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/coupons/${record.id}/status`,
        body: () => ({ status: "INACTIVE" }),
      },
      {
        label: "Increment Used",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/coupons/${record.id}/used-count`,
      },
    ],
  },
  {
    name: "coupon-usages",
    path: "coupon-usages",
    label: "Coupon Usages",
    icon: <HistoryOutlined />,
    parent: "marketing",
    creatable: true,
    deletable: false,
    formFields: [
      { name: "couponCode", label: "Coupon Code", type: "input", required: true },
      { name: "customerId", label: "Customer ID", type: "input" },
      { name: "cartId", label: "Cart ID", type: "input" },
      { name: "checkoutSessionId", label: "Checkout Session ID", type: "input" },
      { name: "usedAmount", label: "Used Amount", type: "number" },
    ],
    searchFields: [
      { name: "couponId", label: "Coupon ID", type: "input" },
      { name: "customerId", label: "Customer ID", type: "input" },
      { name: "cartId", label: "Cart ID", type: "input" },
      { name: "checkoutSessionId", label: "Checkout Session ID", type: "input" },
    ],
    listColumns: [
      { title: "ID", dataIndex: "id" },
      { title: "Coupon ID", dataIndex: "couponId" },
      { title: "Customer ID", dataIndex: "customerId" },
      { title: "Cart ID", dataIndex: "cartId" },
      { title: "Session ID", dataIndex: "checkoutSessionId" },
      { title: "Used Amount", dataIndex: "usedAmount", type: "money" },
      { title: "Used At", dataIndex: "usedAt", type: "date" },
    ],
  },
  {
    name: "promotion-targets",
    path: "promotion-targets",
    label: "Promotion Targets",
    icon: <AimOutlined />,
    parent: "marketing",
    creatable: true,
    deletable: false,
    searchFields: [{ name: "promotionId", label: "Promotion ID", type: "input" }],
    formFields: [
      { name: "promotionId", label: "Promotion ID", type: "input", required: true },
      {
        name: "targetScope",
        label: "Target Scope",
        type: "select",
        options: statusOptions(["CART", "SKU", "PRODUCT", "CATEGORY"]),
      },
      { name: "targetId", label: "Target ID", type: "input" },
    ],
    listColumns: [
      { title: "ID", dataIndex: "id" },
      { title: "Promotion ID", dataIndex: "promotionId" },
      { title: "Scope", dataIndex: "targetScope" },
      { title: "Target ID", dataIndex: "targetId" },
    ],
  },
  {
    name: "admin-users",
    path: "admin-users",
    label: "Admin Users",
    icon: <TeamOutlined />,
    parent: "administration",
    creatable: true,
    deletable: true,
    searchFields: [
      { name: "keyword", label: "Keyword", type: "input" },
      {
        name: "status",
        label: "Status",
        type: "select",
        options: statusOptions(["ACTIVE", "INACTIVE", "LOCKED"]),
      },
    ],
    formFields: [
      { name: "email", label: "Email", type: "input", required: true },
      { name: "fullName", label: "Full name", type: "input", required: true },
      { name: "password", label: "Password", type: "password", required: true },
      {
        name: "roleIds",
        label: "Role IDs",
        type: "multiselect",
        help: "Comma-separated role UUIDs are accepted.",
      },
    ],
    listColumns: [
      { title: "ID", dataIndex: "id" },
      { title: "Email", dataIndex: "email" },
      { title: "Full Name", dataIndex: "fullName" },
      { title: "Status", dataIndex: "status", type: "status" },
      {
        title: "Roles",
        render: (record) => (record?.roles ?? []).map((role: any) => role.name ?? role.roleCode).join(", "),
      },
      { title: "Created", dataIndex: "createdAt", type: "date" },
    ],
    customActions: [
      {
        label: "Activate",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/admin-users/${record.id}/status`,
        body: () => ({ status: "ACTIVE" }),
      },
      {
        label: "Lock",
        method: "patch",
        path: (record) => `/api/v1/admin/commerce/admin-users/${record.id}/status`,
        body: () => ({ status: "LOCKED" }),
      },
    ],
  },
  {
    name: "roles",
    path: "roles",
    label: "Roles",
    icon: <LockOutlined />,
    parent: "administration",
    creatable: true,
    deletable: true,
    searchFields: [{ name: "keyword", label: "Keyword", type: "input" }],
    formFields: [
      { name: "roleCode", label: "Role code", type: "input", required: true },
      { name: "name", label: "Name", type: "input", required: true },
      { name: "description", label: "Description", type: "textarea" },
      {
        name: "permissionIds",
        label: "Permission IDs",
        type: "multiselect",
      },
    ],
    listColumns: [
      { title: "ID", dataIndex: "id" },
      { title: "Role Code", dataIndex: "roleCode" },
      { title: "Name", dataIndex: "name" },
      {
        title: "Permissions",
        render: (record) =>
          (record?.permissions ?? [])
            .map((permission: any) => permission.name ?? permission.permissionCode)
            .join(", "),
      },
      { title: "Created", dataIndex: "createdAt", type: "date" },
    ],
  },
  {
    name: "permissions",
    path: "permissions",
    label: "Permissions",
    icon: <SafetyOutlined />,
    parent: "administration",
    creatable: true,
    deletable: true,
    searchFields: [{ name: "keyword", label: "Keyword", type: "input" }],
    formFields: [
      { name: "permissionCode", label: "Permission code", type: "input", required: true },
      { name: "name", label: "Name", type: "input", required: true },
      { name: "description", label: "Description", type: "textarea" },
    ],
    listColumns: [
      { title: "ID", dataIndex: "id" },
      { title: "Permission Code", dataIndex: "permissionCode" },
      { title: "Name", dataIndex: "name" },
      { title: "Created", dataIndex: "createdAt", type: "date" },
    ],
  },
  {
    name: "audit-logs",
    path: "audit-logs",
    label: "Audit Logs",
    icon: <AuditOutlined />,
    parent: "system",
    deletable: false,
    searchFields: [
      { name: "actorId", label: "Actor ID", type: "input" },
      { name: "actorType", label: "Actor Type", type: "input" },
      { name: "action", label: "Action", type: "input" },
      { name: "resourceType", label: "Resource Type", type: "input" },
      { name: "resourceId", label: "Resource ID", type: "input" },
    ],
    listColumns: [
      { title: "ID", dataIndex: "id" },
      { title: "Actor Email", dataIndex: "actorEmail" },
      { title: "Actor Type", dataIndex: "actorType" },
      { title: "Action", dataIndex: "action" },
      { title: "Resource Type", dataIndex: "resourceType" },
      { title: "Resource ID", dataIndex: "resourceId" },
      { title: "Created", dataIndex: "createdAt", type: "date" },
    ],
    showFields: [
      { title: "ID", dataIndex: "id" },
      { title: "Actor ID", dataIndex: "actorId" },
      { title: "Actor Email", dataIndex: "actorEmail" },
      { title: "Actor Type", dataIndex: "actorType" },
      { title: "Action", dataIndex: "action" },
      { title: "Resource Type", dataIndex: "resourceType" },
      { title: "Resource ID", dataIndex: "resourceId" },
      { title: "IP Address", dataIndex: "ipAddress" },
      { title: "User Agent", dataIndex: "userAgent" },
      { title: "Before Data", dataIndex: "beforeData" },
      { title: "After Data", dataIndex: "afterData" },
      { title: "Created", dataIndex: "createdAt", type: "date" },
    ],
  },
];

export const resourcePathMap = Object.fromEntries(
  resourceConfigs.map((resource) => [resource.name, resource.path]),
);
