import {
  CreateButton,
  DateField,
  DeleteButton,
  EditButton,
  Show,
  ShowButton,
  useForm,
  useTable,
  List,
} from "@refinedev/antd";
import {
  type BaseRecord,
  type CrudFilters,
  useCustomMutation,
  useShow,
} from "@refinedev/core";
import {
  Button,
  Card,
  Col,
  Descriptions,
  Form,
  Input,
  InputNumber,
  Popconfirm,
  Row,
  Select,
  Space,
  Switch,
  Table,
  Tag,
  DatePicker,
} from "antd";
import dayjs from "dayjs";
import type { Dayjs } from "dayjs";
import { useMemo } from "react";
import type { ResourceColumn, ResourceConfig, ResourceField } from "./admin-resources";
const { TextArea } = Input;

const moneyFormatter = new Intl.NumberFormat("vi-VN", {
  style: "currency",
  currency: "VND",
});

const formatMoney = (value: unknown) => {
  if (value === null || value === undefined || value === "") return "-";
  const number = Number(value);
  if (Number.isNaN(number)) return String(value);
  return moneyFormatter.format(number);
};

const formatDate = (value: unknown) => {
  if (!value) return "-";
  const date = new Date(String(value));
  if (Number.isNaN(date.getTime())) return String(value);
  return date.toLocaleString();
};

const getValue = (record: any, dataIndex?: string | string[]) => {
  if (!dataIndex) return record;
  if (Array.isArray(dataIndex)) {
    return dataIndex.reduce((acc, key) => (acc == null ? acc : acc[key]), record);
  }
  return dataIndex.split(".").reduce((acc, key) => (acc == null ? acc : acc[key]), record);
};

const statusColor = (value: unknown) => {
  const status = String(value ?? "").toUpperCase();
  if (["ACTIVE", "COMPLETED", "CONFIRMED", "PUBLISHED", "RESERVED"].includes(status)) {
    return "green";
  }
  if (["INACTIVE", "CANCELLED", "EXPIRED", "DISCONTINUED", "LOCKED", "BLOCKED"].includes(status)) {
    return "red";
  }
  if (["PENDING_CONFIRMATION", "NEW", "PREPARED", "ASSIGNED", "CONTACTED", "QUALIFIED"].includes(status)) {
    return "gold";
  }
  return "blue";
};

const parseFormValue = (field: ResourceField, value: unknown) => {
  if (value === undefined) return undefined;
  if (value === null) return null;

  if (field.type === "datetime") {
    return (value as Dayjs).toISOString();
  }

  if (field.type === "number") {
    return Number(value);
  }

  if (field.type === "switch") {
    return Boolean(value);
  }

  if (field.type === "multiselect") {
    if (Array.isArray(value)) {
      return value;
    }
    return String(value)
      .split(",")
      .map((item) => item.trim())
      .filter(Boolean);
  }

  return value;
};

const normalizeValues = (fields: ResourceField[], values: Record<string, unknown>) =>
  fields.reduce<Record<string, unknown>>((acc, field) => {
    const parsed = parseFormValue(field, values[field.name]);
    if (parsed !== undefined) {
      acc[field.name] = parsed;
    }
    return acc;
  }, {});

const renderField = (field: ResourceField) => {
  if (field.type === "select") {
    return (
      <Select
        options={field.options}
        placeholder={field.placeholder}
        allowClear
        style={{ width: "100%" }}
      />
    );
  }

  if (field.type === "multiselect") {
    return (
      <Select
        mode="tags"
        tokenSeparators={[","]}
        placeholder={field.placeholder}
        style={{ width: "100%" }}
      />
    );
  }

  if (field.type === "textarea") {
    return <TextArea rows={4} placeholder={field.placeholder} />;
  }

  if (field.type === "number") {
    return <InputNumber style={{ width: "100%" }} placeholder={field.placeholder} />;
  }

  if (field.type === "datetime") {
    return <DatePicker showTime style={{ width: "100%" }} placeholder={field.placeholder} />;
  }

  if (field.type === "password") {
    return <Input.Password placeholder={field.placeholder} />;
  }

  if (field.type === "switch") {
    return <Switch />;
  }

  return <Input placeholder={field.placeholder} />;
};

const renderColumn = (column: ResourceColumn, record: any) => {
  if (column.render) {
    return column.render(record);
  }

  const value = getValue(record, column.dataIndex);

  if (column.type === "date") {
    return <DateField value={value as any} />;
  }

  if (column.type === "money") {
    return formatMoney(value);
  }

  if (column.type === "status") {
    return <Tag color={statusColor(value)}>{String(value ?? "-")}</Tag>;
  }

  if (column.type === "boolean") {
    return <Tag color={value ? "green" : "default"}>{value ? "Yes" : "No"}</Tag>;
  }

  if (Array.isArray(value)) {
    return value.length ? value.map((item) => String(item)).join(", ") : "-";
  }

  return value === null || value === undefined || value === "" ? "-" : String(value);
};

const renderShowValue = (column: ResourceColumn, value: unknown) => {
  if (column.type === "date") {
    return formatDate(value);
  }

  if (column.type === "money") {
    return formatMoney(value);
  }

  if (column.type === "status") {
    return <Tag color={statusColor(value)}>{String(value ?? "-")}</Tag>;
  }

  if (column.type === "boolean") {
    return <Tag color={value ? "green" : "default"}>{value ? "Yes" : "No"}</Tag>;
  }

  if (Array.isArray(value)) {
    return value.map((item) => String(item)).join(", ");
  }

  if (value && typeof value === "object") {
    return (
      <pre style={{ margin: 0, whiteSpace: "pre-wrap" }}>
        {JSON.stringify(value, null, 2)}
      </pre>
    );
  }

  return value === null || value === undefined || value === "" ? "-" : String(value);
};

const searchToFilters = (
  values: Record<string, unknown>,
  fields: ResourceField[],
): CrudFilters =>
  Object.entries(values)
    .filter(([, value]) => value !== undefined && value !== null && value !== "")
    .map(([fieldName, value]) => {
      const field = fields.find((item) => item.name === fieldName);
      return {
        field: fieldName,
        operator: field?.type === "input" || field?.type === "textarea" ? "contains" : "eq",
        value,
      };
    });

export const ResourceListPage = ({ config }: { config: ResourceConfig }) => {
  const { tableProps, searchFormProps } = useTable({
    resource: config.name,
    syncWithLocation: true,
    onSearch: (values: Record<string, unknown>) =>
      searchToFilters(values, config.searchFields ?? []),
  });

  return (
    <List
      title={config.label}
      headerButtons={() =>
        config.creatable ? <CreateButton resource={config.name} /> : null
      }
    >
      {config.searchFields?.length ? (
        <Card size="small" style={{ marginBottom: 16 }}>
          <Form {...searchFormProps} layout="inline">
            <Row gutter={[12, 12]} style={{ width: "100%" }}>
              {config.searchFields.map((field) => (
                <Col key={field.name} xs={24} sm={12} md={8} lg={6}>
                  <Form.Item name={field.name} label={field.label} style={{ width: "100%" }}>
                    {renderField(field)}
                  </Form.Item>
                </Col>
              ))}
              <Col xs={24}>
                <Space>
                  <Button type="primary" htmlType="submit">
                    Search
                  </Button>
                  <Button
                    onClick={() => {
                      searchFormProps.form?.resetFields();
                      searchFormProps.form?.submit();
                    }}
                  >
                    Reset
                  </Button>
                </Space>
              </Col>
            </Row>
          </Form>
        </Card>
      ) : null}

      <Table {...tableProps} rowKey="id">
        {config.listColumns.map((column) => (
          <Table.Column
            key={column.title}
            title={column.title}
            dataIndex={column.dataIndex}
            render={(_, record: any) => renderColumn(column, record)}
          />
        ))}
        <Table.Column
          title="Actions"
          key="actions"
          render={(_, record: BaseRecord) => (
            <Space>
              <ShowButton hideText size="small" recordItemId={record.id} />
              {config.editable ? (
                <EditButton hideText size="small" recordItemId={record.id} />
              ) : null}
              {config.deletable ? (
                <DeleteButton hideText size="small" recordItemId={record.id} />
              ) : null}
            </Space>
          )}
        />
      </Table>
    </List>
  );
};

export const ResourceFormPage = ({
  config,
  mode,
}: {
  config: ResourceConfig;
  mode: "create" | "edit";
}) => {
  const { formProps, saveButtonProps, query, formLoading } = useForm({
    resource: config.name,
    action: mode,
    redirect: false,
    warnWhenUnsavedChanges: true,
  });

  const fields = config.formFields ?? [];
  const record = query?.data?.data;

  const normalizedInitialValues = useMemo(() => {
    if (!record) return undefined;
    return fields.reduce<Record<string, unknown>>((acc, field) => {
      const value = record[field.name];
      if (value === undefined || value === null) return acc;
      acc[field.name] = field.type === "datetime" ? dayjs(value) : value;
      return acc;
    }, {});
  }, [fields, record]);

  return (
    <Form
      {...formProps}
      initialValues={mode === "edit" ? normalizedInitialValues : undefined}
      layout="vertical"
      onFinish={async (values) => {
        const payload = normalizeValues(fields, values as Record<string, unknown>);
        await formProps.onFinish?.(payload as any);
      }}
    >
      <Card title={config.label} loading={formLoading}>
        {fields.map((field) => (
          <Form.Item
            key={field.name}
            label={field.label}
            name={field.name}
            rules={field.required ? [{ required: true }] : undefined}
            extra={field.help}
            valuePropName={field.type === "switch" ? "checked" : undefined}
          >
            {renderField(field)}
          </Form.Item>
        ))}
        <Button type="primary" {...saveButtonProps}>
          Save
        </Button>
      </Card>
    </Form>
  );
};

const ActionButtons = ({
  config,
  record,
  onChanged,
}: {
  config: ResourceConfig;
  record: any;
  onChanged: () => void;
}) => {
  const { mutateAsync, mutation } = useCustomMutation({
    mutationOptions: {
      onSuccess: () => onChanged(),
    },
  });

  if (!config.customActions?.length) return null;

  return (
    <Space wrap>
      {config.customActions.map((action) => {
        const trigger = async () => {
          await mutateAsync({
            url: action.path(record),
            method: action.method,
            values: action.body?.(record) as any,
          });
        };

        const button = (
          <Button danger={action.danger} loading={mutation.isPending} onClick={trigger}>
            {action.label}
          </Button>
        );

        if (action.confirm) {
          return (
            <Popconfirm
              key={action.label}
              title={action.confirm}
              onConfirm={trigger}
            >
              {button}
            </Popconfirm>
          );
        }

        return (
          <Button
            key={action.label}
            danger={action.danger}
            loading={mutation.isPending}
            onClick={trigger}
          >
            {action.label}
          </Button>
        );
      })}
    </Space>
  );
};

export const ResourceShowPage = ({ config }: { config: ResourceConfig }) => {
  const { query, result } = useShow({
    resource: config.name,
  });
  const record = result;

  return (
    <Show
      isLoading={query.isLoading}
      title={config.label}
      headerButtons={() =>
        config.editable ? <EditButton recordItemId={record?.id} /> : null
      }
    >
      <Space direction="vertical" size="middle" style={{ width: "100%" }}>
        {record ? (
          <ActionButtons
            config={config}
            record={record}
            onChanged={() => query.refetch()}
          />
        ) : null}

        <Descriptions bordered column={1} size="small">
          {(config.showFields ?? config.listColumns).map((column) => {
            const value = getValue(record, column.dataIndex);
            return (
              <Descriptions.Item key={column.title} label={column.title}>
                {renderShowValue(column, value)}
              </Descriptions.Item>
            );
          })}
        </Descriptions>
      </Space>
    </Show>
  );
};
